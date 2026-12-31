package org.cobogos.brise

/** The full matrix every surface is verified in: three Corner Styles, two themes. */
val MATRIX: List<BrisePreferences> = Theme.entries.flatMap { theme ->
    CornerStyle.entries.map { BrisePreferences(theme = theme, corner = it, motion = MotionLevel.Reduced) }
}

val BrisePreferences.slug: String get() = "${theme}_$corner".lowercase()
