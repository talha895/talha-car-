package com.example.ui

fun formatLapTime(ms: Long?): String {
    if (ms == null || ms < 0L) return "--:--.--"
    val totalHundredths = ms / 10L
    val hundredths = totalHundredths % 100L
    val totalSeconds = totalHundredths / 100L
    val seconds = totalSeconds % 60L
    val minutes = totalSeconds / 60L
    return String.format("%02d:%02d.%02d", minutes, seconds, hundredths)
}

fun formatPositionOrdinal(pos: Int): String = when (pos) {
    1 -> "1ST"
    2 -> "2ND"
    3 -> "3RD"
    else -> "${pos}TH"
}
