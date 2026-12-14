// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content.i18n

internal data class Strings(
    val title: String,
    val start: String,
    val result: String,
    val retry: String,
    val score: String,
    val back: String,
    val exit: String,
    val lanes: List<String>,
) {
    companion object {
        fun forLanguage(language: String) = if (language == "zh") {
            Strings(
                "大运临头", "开局", "起飞了！", "再来一局", "躲过", "返回", "退出",
                listOf("左道来车", "中道来车", "右道来车"),
            )
        } else {
            Strings(
                "TruckLuck", "Play", "Airborne!", "Retry", "Dodged", "Back", "Exit",
                listOf("TRUCK LEFT", "TRUCK CENTER", "TRUCK RIGHT"),
            )
        }
    }
}
