package org.setu.placemark


import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.PersistableBundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.setu.placemark.models.PlacedMark
import timber.log.Timber
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts

class AddEditActivity : AppCompatActivity() {

    private lateinit var titleInput: EditText
    private lateinit var descriptionInput: EditText
    private lateinit var xInput: EditText
    private lateinit var yInput: EditText
    private lateinit var imagePreview: ImageView


    private var editingId: Long? = null
    private var selectedImageUri: Uri? = null

    private var selectedLatitude: Double? = null

    private var selectedLongitude: Double? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_add_edit)

        titleInput =
            findViewById(R.id.titleInput)

        descriptionInput =
            findViewById(R.id.descriptionInput)

        xInput =
            findViewById(R.id.xInput)

        yInput =
            findViewById(R.id.yInput)

        imagePreview = findViewById(R.id.imageView)

        findViewById<Button>(R.id.selectImageButton).setOnClickListener {
            imagePicker.launch(arrayOf("image/*"))
        }

        findViewById<Button>(R.id.confirmLocation).setOnClickListener {
            val intent = Intent(this, MapPickerActivity::class.java)

            val lat = xInput.text.toString().toDoubleOrNull()
            val lon = yInput.text.toString().toDoubleOrNull()
            if (lat != null && lon != null) {
                intent.putExtra("latitude", lat)
                intent.putExtra("longitude", lon)
            }

            intent.putExtra("title", titleInput.text.toString().trim())
            mapPicker.launch(intent)
        }

        val saveButton =
            findViewById<Button>(R.id.saveButton)

        val cancelButton =
            findViewById<Button>(R.id.cancelButton)

        editingId =
            intent.getLongExtra("id", -1L)
                .takeIf { it != -1L }

        if (editingId != null) {

            findViewById<TextView>(R.id.formTitle)
                .text = "Edit Mark"

            loadExistingMark(editingId!!)
        }


        saveButton.setOnClickListener {
            saveMark()
        }

        cancelButton.setOnClickListener {
            finish()
        }

    }

    val imagePicker =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) {

                }

                selectedImageUri = uri
                imagePreview.setImageURI(uri)
            }
        }

    val mapPicker =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == RESULT_OK) {
                val data = result.data ?: return@registerForActivityResult
                selectedLatitude = data.getDoubleExtra("latitude", 0.0)
                selectedLongitude = data.getDoubleExtra("longitude", 0.0)

                selectedLatitude?.let {
                    xInput.setText(it.toString())
                }

                selectedLongitude?.let {
                    yInput.setText(it.toString())
                }
            }
        }


    private fun loadExistingMark(id: Long) {

        val mark =
            AppData.placedMarks.findOne(id)

        if (mark == null) {

            Toast.makeText(
                this,
                "Mark not found",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        titleInput.setText(mark.title)
        descriptionInput.setText(mark.description)
        xInput.setText(mark.x.toString())
        yInput.setText(mark.y.toString())

        selectedImageUri = mark.imageUri?.let { Uri.parse(it) }

        if (selectedImageUri != null) {
            imagePreview.setImageURI(selectedImageUri)
        } else {
            imagePreview.setImageResource(android.R.drawable.ic_menu_gallery)
        }
    }

    private fun saveMark() {

        val title =
            titleInput.text.toString().trim()

        val description =
            descriptionInput.text.toString().trim()

        if (title.isEmpty()) {
            titleInput.error = "Title is required"
            return
        }

        val x =
            xInput.text.toString().toDoubleOrNull()

        if (x == null) {
            xInput.error = "Enter a valid number"
            return
        }

        val y =
            yInput.text.toString().toDoubleOrNull()

        if (y == null) {
            yInput.error = "Enter a valid number"
            return
        }


        try {
            if (editingId == null) {

                val mark = PlacedMark(
                    title = title,
                    description = description,
                    x = x,
                    y = y,
                    imageUri = selectedImageUri?.toString()
                )

                AppData.placedMarks.create(mark)

                Timber.i("Created mark id=${mark.id}, title=${mark.title}")

                Toast.makeText(
                    this,
                    "Mark created",
                    Toast.LENGTH_SHORT
                ).show()

            } else {

                val mark = PlacedMark(
                    id = editingId!!,
                    title = title,
                    description = description,
                    x = x,
                    y = y,
                    imageUri = selectedImageUri?.toString()
                )

                AppData.placedMarks.update(mark)

                Timber.d("Editing mark id=${mark.id}, title=${mark.title}")

                Toast.makeText(
                    this,
                    "Mark updated",
                    Toast.LENGTH_SHORT
                ).show()
            }

            finish()

        } catch (e: IllegalArgumentException) {
            android.widget.Toast.makeText(
                this,
                e.message ?: "Please check the entered values.",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }
}