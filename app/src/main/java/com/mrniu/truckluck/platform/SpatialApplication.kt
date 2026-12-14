// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.platform

import android.app.Application
import com.pico.spatial.ui.foundation.dsl.launch
import com.mrniu.truckluck.mainApp

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::mainApp)
    }
}
