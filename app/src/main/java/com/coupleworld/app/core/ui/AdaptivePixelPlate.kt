package com.coupleworld.app.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource

private const val SourceWidth = 941f

/** Canonical design-space dimensions of one text-free visual plate. */
@Immutable
data class PixelPageSpec(val sourceHeight: Float)

internal val LocalPixelPageSpec = staticCompositionLocalOf { PixelPageSpec(1479f) }

/**
 * Maps a Y coordinate from the canonical design plate into the current viewport.
 * X and Y deliberately have independent scale factors: this is the same responsive
 * transform used by the plate, native text, controls, semantics and pointer targets.
 */
internal fun mappedPixelY(
    sourceY: Float,
    viewportWidth: Float,
    viewportHeight: Float,
    spec: PixelPageSpec,
): Float {
    val naturalHeight = viewportWidth * spec.sourceHeight / SourceWidth
    val isTallViewport = viewportHeight > naturalHeight * 1.10f
    return if (isTallViewport) {
        sourceY * viewportHeight / spec.sourceHeight
    } else {
        sourceY * viewportWidth / SourceWidth
    }
}

/**
 * Full-viewport plate used by the pixel-locked screens.
 *
 * The source screenshot is never split, tiled or padded. Dynamic Compose overlays use
 * [LocalPixelPageSpec], so their geometry remains locked to the same transform on every
 * aspect ratio and no unowned strip is left at the bottom of tall Android displays.
 */
@Composable
fun AdaptivePixelPlate(
    @DrawableRes drawable: Int,
    spec: PixelPageSpec,
    modifier: Modifier = Modifier,
    content: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    CompositionLocalProvider(LocalPixelPageSpec provides spec) {
        BoxWithConstraints(modifier.fillMaxSize()) {
            val naturalHeight = maxWidth.value * spec.sourceHeight / SourceWidth
            val isTallViewport = maxHeight.value > naturalHeight * 1.10f
            Image(
                painter = painterResource(drawable),
                contentDescription = null,
                modifier = if (isTallViewport) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier.fillMaxWidth().aspectRatio(SourceWidth / spec.sourceHeight)
                },
                contentScale = ContentScale.FillBounds,
            )
            BoxWithConstraints(Modifier.fillMaxSize()) { content() }
        }
    }
}

object PixelPageSpecs {
    val Welcome = PixelPageSpec(1570f)
    val Pairing = PixelPageSpec(1570f)
    val Permissions = PixelPageSpec(1570f)
    val Home = PixelPageSpec(1479f)
    val Footprint = PixelPageSpec(1479f)
    val Map = PixelPageSpec(1479f)
    val Trends = PixelPageSpec(1570f)
    val Notifications = PixelPageSpec(1570f)
    val Settings = PixelPageSpec(1479f)
}
