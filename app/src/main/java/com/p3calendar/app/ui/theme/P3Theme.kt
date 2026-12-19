// Creado: 2026-12-19 00:27
package com.p3calendar.app.ui.theme

import androidx.compose.ui.graphics.Color

object P3Colors {
    val Sky = Color(0xFF15C2FC)
    val Royal = Color(0xFF0642F4)
    val Cobalt = Color(0xFF042A9E)
    val Navy = Color(0xFF080343)
    val NavyDeep = Color(0xFF03113C)
    val OceanTop = Color(0xFF0E76F2)
    val OceanMid = Color(0xFF0536C8)
    val OceanBot = Color(0xFF02145C)
    val GlassDark = Color(0xD1040E3A)
    val GlassStrong = Color(0xF5040E3A)
    val GlassRow = Color(0xCC040E3A)
    val White = Color(0xFFFFFFFF)
    val Cyan = Color(0xFF3AF4FD)
    val CyanMenu = Color(0xFF43EDFF)
    val SatCyan = Color(0xFF6CF8FF)
    val SunCoral = Color(0xFFFF6E8A)
    val Magenta = Color(0xFFF844D9)
    val Crimson = Color(0xFFEF1646)
    val CrimsonSoft = Color(0xFFFF5C7A)
    val Yellow = Color(0xFFFEF047)
    val Gold = Color(0xFFF3C64F)
    val RoyalAccent = Color(0xFF4E95FF)
    val TextMuted = Color(0xFFC4E4FF)
    val TextDim = Color(0x88FFFFFF)
    val Divider = Color(0x28FFFFFF)

    fun accent(type: String): Color = when (type) {
        "crimson" -> CrimsonSoft
        "amber" -> Yellow
        "royal" -> RoyalAccent
        "magenta" -> Magenta
        else -> Cyan
    }
}
