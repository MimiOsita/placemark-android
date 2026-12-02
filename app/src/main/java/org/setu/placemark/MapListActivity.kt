package org.setu.placemark

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import org.setu.placemark.models.PlacedMark

class MapListActivity : AppCompatActivity() {

    private lateinit var mapView: MapView
    private lateinit var txtTitle: TextView
    private lateinit var txtDescription: TextView
    private lateinit var imgPlace: ImageView
    private lateinit var editButton: Button

    private var selectedPlacemark: PlacedMark? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // osmdroid needs this, or the map tiles may not load
        Configuration.getInstance().userAgentValue = packageName
        setContentView(R.layout.activity_map_list)

        // Initialise views
        mapView = findViewById(R.id.mapList)
        txtTitle = findViewById(R.id.mapTitleText)
        txtDescription = findViewById(R.id.mapDescText)
        imgPlace = findViewById(R.id.mapImageView)
        editButton = findViewById(R.id.mapEditButton)

        // Configure OpenStreetMap
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)
        mapView.overlays.add(CopyrightOverlay(this))

        // Extra 2: navigation button
        findViewById<Button>(R.id.mapBackButton).setOnClickListener {
            finish()
        }

        // Extra 4: edit the selected placemark
        editButton.isEnabled = false
        editButton.setOnClickListener {
            val placemark = selectedPlacemark ?: return@setOnClickListener
            val intent = Intent(this, AddEditActivity::class.java)
            intent.putExtra("id", placemark.id)
            startActivity(intent)
        }

        // Markers are loaded in onResume, so they refresh after editing
    }

    private fun loadMarkers() {
        // Remove old markers before adding them again
        mapView.overlays.removeAll { it is Marker }

        val placemarks = AppData.placedMarks.findAll()

        // Extra 1: handle an empty list
        if (placemarks.isEmpty()) {
            txtTitle.text = "No placemarks yet"
            txtDescription.text = "Add a placemark to see it on the map."
            imgPlace.setImageDrawable(null)
            editButton.isEnabled = false
            mapView.controller.setZoom(12.0)
            mapView.controller.setCenter(GeoPoint(52.245954, -7.139539))
            mapView.invalidate()
            return
        }

        placemarks.forEach { placemark ->
            val marker = Marker(mapView)
            marker.position = GeoPoint(placemark.x, placemark.y)
            marker.title = placemark.title
            marker.snippet = placemark.description
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)

            marker.setOnMarkerClickListener { clickedMarker, _ ->
                displayPlace(placemark)
                true
            }

            mapView.overlays.add(marker)
        }

        // Extra 3: zoom to show every marker
        zoomToShowAll(placemarks)

        // After editing, refresh the details of the selected placemark
        selectedPlacemark?.let { old ->
            val updated = AppData.placedMarks.findOne(old.id)
            if (updated != null) displayPlace(updated)
        }

        mapView.invalidate()
    }

    private fun zoomToShowAll(placemarks: List<PlacedMark>) {
        val points = placemarks.map { GeoPoint(it.x, it.y) }

        if (points.size == 1) {
            mapView.controller.setZoom(15.0)
            mapView.controller.setCenter(points[0])
        } else {
            val box = BoundingBox.fromGeoPoints(points)
            // Wait until the map has its size, then zoom
            mapView.post {
                mapView.zoomToBoundingBox(box, false, 100)
            }
        }
    }

    private fun displayPlace(placemark: PlacedMark) {
        selectedPlacemark = placemark
        editButton.isEnabled = true

        txtTitle.text = placemark.title
        txtDescription.text = placemark.description

        if (placemark.imageUri != null) {
            imgPlace.setImageURI(Uri.parse(placemark.imageUri))
        } else {
            imgPlace.setImageDrawable(null)
        }
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
        loadMarkers()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }

    override fun onDestroy() {
        mapView.onDetach()
        super.onDestroy()
    }
}