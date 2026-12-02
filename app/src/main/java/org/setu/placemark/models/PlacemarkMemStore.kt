package org.setu.placemark.models

import java.util.concurrent.atomic.AtomicLong
import com.google.gson.GsonBuilder
import java.io.File
import com.google.gson.reflect.TypeToken

class PlacemarkMemStore(private val file: File) {
    private val placemarks = ArrayList<PlacedMark>()
    private val lastId = AtomicLong(0L)

    private val gson = GsonBuilder()
        .setPrettyPrinting()
        .create()

    init {
        load()
    }

    fun findAll(): List<PlacedMark> {
        return placemarks
    }

    fun create(placemark: PlacedMark) {
        placemark.validate()
        placemark.id = lastId.incrementAndGet()
        placemarks.add(placemark)
        save()
    }

    fun update(placemark: PlacedMark): Boolean {
        placemark.validate()

        val foundPlacedMark = findOne(placemark.id)
        return if (foundPlacedMark != null) {
            foundPlacedMark.title = placemark.title
            foundPlacedMark.description = placemark.description
            foundPlacedMark.x = placemark.x
            foundPlacedMark.y = placemark.y
            foundPlacedMark.imageUri = placemark.imageUri
            save()
            true
        } else {
            false
        }
    }

    fun delete(id: Long): Boolean {
        val foundPlacedMark = findOne(id)
        return if (foundPlacedMark != null) {
            placemarks.remove(foundPlacedMark)
            save()
            true
        } else {
            false
        }
    }

    fun findOne(id: Long): PlacedMark? {
        return placemarks.find { p -> p.id == id }
    }

    private fun load() {
        if (!file.exists()) return

        val type = object : TypeToken<ArrayList<PlacedMark>>() {}.type
        val loaded: ArrayList<PlacedMark> =
            gson.fromJson(file.readText(), type) ?: arrayListOf()

        placemarks.clear()
        placemarks.addAll(loaded)
        lastId.set(placemarks.maxOfOrNull { it.id } ?: 0L)
    }

    private fun save() {
        file.parentFile?.mkdirs()
        file.writeText(gson.toJson(placemarks))
    }
}