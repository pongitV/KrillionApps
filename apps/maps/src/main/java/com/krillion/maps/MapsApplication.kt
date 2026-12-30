package com.krillion.maps

import android.app.Application
import org.maplibre.android.MapLibre

class MapsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)
    }
}
