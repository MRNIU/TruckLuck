// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.platform

import android.content.Context
import com.mrniu.truckluck.content.Records
import com.mrniu.truckluck.core.Mode

internal class ScoreStore(context: Context) {
    private val prefs = context.getSharedPreferences("records", Context.MODE_PRIVATE)

    fun read() = Records(
        prefs.getInt("games", 0),
        prefs.getInt("dodged", 0),
        prefs.getInt("combo", 0),
        prefs.getFloat("farthest", 0f),
        prefs.getInt("wins", 0),
        Mode.entries.associateWith { prefs.getInt(it.name, 0) },
    )

    fun save(records: Records) {
        val edit = prefs.edit()
            .putInt("games", records.games)
            .putInt("dodged", records.dodged)
            .putInt("combo", records.combo)
            .putFloat("farthest", records.farthest)
            .putInt("wins", records.wins)
        records.best.forEach { (mode, score) -> edit.putInt(mode.name, score) }
        edit.apply()
    }
}
