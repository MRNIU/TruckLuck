// Copyright The TruckLuck Contributors

package com.mrniu.truckluck

import com.mrniu.truckluck.content.GameStage
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.DefaultStage
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope

fun mainApp(scope: SpatialAppScope) =
    with(scope) {
        DefaultStage {
            PicoTheme {
                GameStage()
            }
        }
    }
