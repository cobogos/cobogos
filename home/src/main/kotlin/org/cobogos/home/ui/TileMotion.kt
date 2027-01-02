package org.cobogos.home.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt
import org.cobogos.brise.BriseTokens
import org.cobogos.brise.MotionLevel
import org.cobogos.home.grid.Cell
import org.cobogos.home.grid.TileId

/** How much of a Feather step each unit of distance from the top left adds. */
private const val STEP_SHARE = 0.6f

/** Which Tiles are on their way, and how far along the whole motion is. */
@Stable
class TileMotion {
    enum class Phase { Still, Arriving, Leaving, Gone }

    var phase by mutableStateOf(Phase.Still)
        private set
    private val clock = Animatable(0f)
    private var tapped: TileId? = null
    private var delays: Map<TileId, Float> = emptyMap()

    /** Every Tile turns in from the left edge, those nearest the top and the left first. */
    suspend fun arrive(onScreen: Map<TileId, Cell>, tokens: BriseTokens) = run(Phase.Arriving, Phase.Still, onScreen, null, tokens)

    /**
     * The same in reverse. The Tile that was tapped is the last to go. [onLast] is called when it starts to: Android
     * takes about as long to bring an app as a Tile to turn, and nothing is left alone on the screen in between.
     */
    suspend fun leave(onScreen: Map<TileId, Cell>, tapped: TileId?, tokens: BriseTokens, onLast: () -> Unit) =
        run(Phase.Leaving, Phase.Gone, onScreen, tapped, tokens, onLast)

    fun settle() {
        phase = Phase.Still
    }

    private suspend fun run(during: Phase, after: Phase, onScreen: Map<TileId, Cell>, last: TileId?, tokens: BriseTokens, onLast: (() -> Unit)? = null) {
        tapped = last
        delays = delaysOf(onScreen, last, tokens)
        val length = (delays.values.maxOrNull() ?: 0f) + tokens.motionDurationTurnstile
        clock.snapTo(0f)
        phase = during
        var waiting = onLast
        clock.animateTo(length, tween(length.roundToInt(), easing = LinearEasing)) {
            if (value >= length - tokens.motionDurationTurnstile) waiting?.also { waiting = null }?.invoke()
        }
        // It may have been settled on the way.
        if (phase == during) phase = after
    }

    /** 0 when the Tile is in its place, 1 when it is out of sight. */
    fun turned(id: TileId, tokens: BriseTokens): Float {
        if (phase == Phase.Still) return 0f
        if (phase == Phase.Gone) return 1f
        // A Tile that is not on screen takes no part.
        val delay = delays[id] ?: return 0f
        val along = tokens.motionEasingStandard.transform(((clock.value - delay) / tokens.motionDurationTurnstile).coerceIn(0f, 1f))
        return if (phase == Phase.Arriving) 1 - along else along
    }
}

/** When each Tile starts, in milliseconds. With Reduced motion there is no cascade. */
internal fun delaysOf(onScreen: Map<TileId, Cell>, tapped: TileId?, tokens: BriseTokens): Map<TileId, Float> {
    if (tokens.motion == MotionLevel.Reduced) return onScreen.mapValues { 0f }
    val top = onScreen.values.minOfOrNull { it.row } ?: 0
    val delays = onScreen.mapValues { (_, cell) -> (cell.row - top + cell.column) * tokens.motionDurationFeatherStep * STEP_SHARE }
    if (tapped == null || tapped !in delays) return delays
    return delays + (tapped to (delays.values.max() + tokens.motionDurationFeatherStep * 2))
}
