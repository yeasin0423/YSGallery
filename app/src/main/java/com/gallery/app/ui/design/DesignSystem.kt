package com.gallery.app.ui.design

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gallery.app.GalleryApplication
import com.gallery.app.PerformanceProfile
import com.gallery.app.ui.theme.LocalAppTheme
import com.gallery.app.ui.theme.isLight
import com.gallery.app.ui.theme.frost
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.CompositionLocalProvider

/**
 * Backdrop of the tab content (the grid, album list, menu). Bottom bars and tab-level top bars blur
 * it. Provided by MainActivity.
 */
val LocalContentHaze = staticCompositionLocalOf<HazeState?> { null }

/** Backdrop of the whole app window - what dialogs, sheets and popup menus blur behind them. */
val LocalRootHaze = staticCompositionLocalOf<HazeState?> { null }

/**
 * Blur backdrops whose recorded content encloses the current composition. Haze throws if a glass
 * surface draws inside the very backdrop it blurs, so [glass] falls back to its solid tint for those.
 */
val LocalEnclosingHazeSources = staticCompositionLocalOf<Set<HazeState>> { emptySet() }

/** A Box whose content becomes the blur backdrop [state]; glass inside it won't try to blur it. */
@Composable
fun HazeSource(
    state: HazeState,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val enclosing = LocalEnclosingHazeSources.current
    // Without real blur (LOW/MEDIUM, API < 31) nothing samples the backdrop, so don't record the content
    // into an extra backdrop layer on every frame at all.
    val recordBackdrop = glassEnabled()
    Box(modifier = (if (recordBackdrop) Modifier.haze(state) else Modifier).then(modifier)) {
        CompositionLocalProvider(LocalEnclosingHazeSources provides if (recordBackdrop) enclosing + state else enclosing) {
            content()
        }
    }
}

/** Live graphics quality, so a tier change recomposes every glass surface immediately. */
val LocalGraphicsQuality = compositionLocalOf { GalleryApplication.performanceProfile }

/** Real blur needs RenderEffect (API 31+) and is part of the HIGH/ULTRA effect budget only. */
@Composable
@ReadOnlyComposable
fun glassEnabled(): Boolean {
    val quality = LocalGraphicsQuality.current
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        (quality == PerformanceProfile.HIGH || quality == PerformanceProfile.ULTRA)
}

/** ULTRA-only flourishes: continuously animated waves, refraction sheen, parallax. */
@Composable
@ReadOnlyComposable
fun ultraEffects(): Boolean = LocalGraphicsQuality.current == PerformanceProfile.ULTRA

enum class GlassRim {
    /** Flat frosted surface, no highlight. */
    None,
    /** Faint edge highlight (One UI frosted glass). */
    Subtle
}

data class GlassSpec(
    /** Translucent tint laid over the blurred backdrop. */
    val tint: Color,
    /** Opaque-ish color used when blur is unavailable (LOW/MEDIUM, API < 31). */
    val fallback: Color,
    val blur: Dp,
    val rim: GlassRim,
    val noise: Float = 0f
)

/** The glass used for floating bars (bottom navigation, selection toolbars, top bars). */
@Composable
@ReadOnlyComposable
fun barGlass(): GlassSpec {
    val palette = LocalAppTheme.current.palette
    val light = palette.isLight
    return GlassSpec(
        tint = palette.frost(Color(0xFF1E1E1E), if (light) 0.72f else 0.66f),
        fallback = palette.frost(Color(0xFF1E1E1E), 0.97f),
        blur = 30.dp,
        rim = GlassRim.Subtle
    )
}

/**
 * Draws a glass surface in [shape]: the blurred [state] backdrop (or [GlassSpec.fallback] when blur is
 * off), the tint, and the rim highlight. Content placed inside draws on top.
 */
@Composable
fun Modifier.glass(
    shape: Shape,
    spec: GlassSpec = barGlass(),
    state: HazeState? = LocalContentHaze.current,
    mask: Brush? = null
): Modifier {
    val theme = LocalAppTheme.current
    val palette = theme.palette
    val blur = spec.blur > 0.dp && glassEnabled() &&
        state !in LocalEnclosingHazeSources.current
    var result = this.clip(shape)
    result = if (blur && state != null) {
        val style = HazeStyle(
            backgroundColor = palette.background,
            tint = HazeTint(spec.tint),
            blurRadius = spec.blur,
            noiseFactor = spec.noise,
            fallbackTint = HazeTint(spec.fallback)
        )
        if (mask != null) result.hazeChild(state, style) { this.mask = mask } else result.hazeChild(state, style)
    } else {
        result.background(spec.fallback)
    }
    if (spec.rim != GlassRim.None) {
        result = result.glassRim(shape, spec.rim, palette.isLight)
    }
    return result
}

/** Specular rim + sheen that turns a frosted rectangle into a piece of glass. Drawn behind content. */
fun Modifier.glassRim(shape: Shape, rim: GlassRim, light: Boolean): Modifier =
    frostedGlassRim(shape, rim, light)

private fun Modifier.frostedGlassRim(shape: Shape, rim: GlassRim, light: Boolean): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    // The stroke is centred on the (already clipped) edge, so double it to get the visible width.
    val rimStroke = Stroke(width = 0.8.dp.toPx() * 2f)
    val hairline = Stroke(width = 0.5.dp.toPx() * 2f)
    val rimBrush = Brush.linearGradient(
        0f to Color.White.copy(alpha = 0.20f),
        0.28f to Color.White.copy(alpha = 0.05f),
        0.72f to Color.White.copy(alpha = 0.03f),
        1f to Color.White.copy(alpha = 0.08f),
        start = Offset.Zero,
        end = Offset(size.width, size.height)
    )
    val sheen = Brush.verticalGradient(
        0f to Color.White.copy(alpha = 0.04f),
        0.45f to Color.Transparent,
        0.88f to Color.Transparent,
        1f to Color.White.copy(alpha = 0f)
    )
    onDrawWithContent {
        drawOutline(outline, sheen)
        drawOutline(outline, rimBrush, style = rimStroke)
        if (light) drawOutline(outline, Color.Black.copy(alpha = 0.07f), style = hairline)
        drawContent()
    }
}

/** Screen background: the flat palette background. */
@Composable
fun Modifier.screenBackground(): Modifier {
    val palette = LocalAppTheme.current.palette
    return this.background(palette.background)
}

/**
 * Opaque strip behind the status bar. Content is drawn edge-to-edge, so without this a grid or list
 * scrolling up would show through the clock and battery icons. Fullscreen viewers cover it.
 */
@Composable
fun StatusBarScrim(modifier: Modifier = Modifier) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    if (top > 0.dp) {
        val palette = LocalAppTheme.current.palette
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(top)
                .background(palette.background)
        )
    }
}

/** Bottom content padding so the last row can scroll clear of the (floating) bottom bar. */
@Composable
fun bottomBarContentPadding(extra: Dp = 0.dp): Dp {
    val inset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return LocalAppTheme.current.shapes.bottomBarHeight + inset + extra
}

/** Springy press feedback for tappable controls. */
@Composable
fun Modifier.pressScale(interactionSource: MutableInteractionSource, pressedScale: Float = 0.94f): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 700f),
        label = "press_scale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
