package com.interactimuse.spatial.content.leonardo

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

// Strict tri-family palette extracted 1:1 from HTML prototype & user specification:
// Rose Quartz + Bark (#5B4636) + Meadow / Brook Green + frosted white rim glow.
internal val Bark = Color(0xFF5B4636) // design-style: fixed-figma-color Bark primary ink & wood frame
internal val BarkMuted = Color(0xCC5B4636) // design-style: fixed-figma-color Bark secondary metadata
internal val BarkPillIdle = Color(0xAD5B4636) // design-style: fixed-figma-color translucent Bark pill fill
internal val CreamOnBark = Color(0xFFFFF8EA) // design-style: fixed-figma-color warm cream text on Bark pill
internal val MeadowGreen = Color(0xFFA9C47F) // design-style: fixed-figma-color HTML --olive Meadow Green CTA

// Rich multi-stop frosted-glass gradient colors (matching html_img_0.jpeg frosted glow!)
internal val RoseFrostTop = Color(0xE0F4B9CB) // design-style: fixed-figma-color Rose Quartz frosted top
internal val RoseFrostMid = Color(0xDCE39AB0) // design-style: fixed-figma-color Rose Quartz frosted core
internal val RoseFrostBottom = Color(0xD8D4879E) // design-style: fixed-figma-color Rose Quartz frosted base
internal val RoseSoftTop = Color(0xDCF0C1CE) // design-style: fixed-figma-color lower-left warm rose top
internal val RoseSoftBottom = Color(0xD8D6BEC0) // design-style: fixed-figma-color lower-left warm taupe-rose base

internal val MeadowFrostTop = Color(0xDFD5DF9E) // design-style: fixed-figma-color sunlit Meadow frosted top
internal val MeadowFrostMid = Color(0xDCBFD194) // design-style: fixed-figma-color Meadow frosted core
internal val MeadowFrostBottom = Color(0xD8A7BE92) // design-style: fixed-figma-color Brook Green frosted base

internal val BrookFrostTop = Color(0xDFB7CE9E) // design-style: fixed-figma-color Brook Green card top
internal val BrookFrostBottom = Color(0xDA98B48F) // design-style: fixed-figma-color Brook Green card base

internal val DetailFrostTop = Color(0xE0EDD0DB) // design-style: fixed-figma-color detail card blush frost top
internal val DetailFrostMid = Color(0xDCE4DAD8) // design-style: fixed-figma-color detail card pearl mist mid
internal val DetailFrostBottom = Color(0xD8CEC4C2) // design-style: fixed-figma-color detail card warm stone base

internal val DockFrostLeft = Color(0xDCD5C7C3) // design-style: fixed-figma-color dock frosted left
internal val DockFrostCenter = Color(0xD8C7B2A1) // design-style: fixed-figma-color dock warm painting reflection
internal val DockFrostRight = Color(0xDCD6CCB8) // design-style: fixed-figma-color dock frosted right

internal val FooterRoseLeft = Color(0xE3E8A4B8) // design-style: fixed-figma-color footer rich Rose Quartz left
internal val FooterRoseMid = Color(0xDFEDC2CE) // design-style: fixed-figma-color footer soft blush transition
internal val FooterCreamCenter = Color(0xDCE6E0D4) // design-style: fixed-figma-color footer warm mist center
internal val FooterMeadowRight = Color(0xE0C4D8A4) // design-style: fixed-figma-color footer Meadow Green right
internal val FooterMeadowSpot = Color(0x8FA9C47F) // design-style: fixed-figma-color footer inner Meadow glow cloud

internal val RoseRadialCloud = Color(0x70FFE3EC) // design-style: fixed-figma-color frosted rose inner cloud
internal val MeadowRadialCloud = Color(0x68EFF9CA) // design-style: fixed-figma-color frosted meadow inner cloud
internal val RoseRimGlow = Color(0x8CFFCEE0) // design-style: fixed-figma-color HTML .pk pink rim glow
internal val MeadowRimGlow = Color(0x8CE8F8B8) // design-style: fixed-figma-color HTML .yl/.gr green-warm rim glow
internal val GlassWhiteStroke = Color(0xEBFFFFFF) // design-style: fixed-figma-color crisp 92% white glass rim stroke
internal val GlassSoftGlow = Color(0x5CFFFFFF) // design-style: fixed-figma-color inner white frosted halo
internal val GlassSheenTop = Color(0x5EFFFFFF) // design-style: fixed-figma-color specular top glass sheen
internal val GlassSheenClear = Color(0x08FFFFFF) // design-style: fixed-figma-color specular fade

internal val ChipIdleFill = Color(0x6BFFFFFF) // design-style: fixed-figma-color HTML .chip translucent white
internal val ChipActiveFill = Color(0xEBFFFFFF) // design-style: fixed-figma-color HTML .chip.on bright frosted white
internal val HotspotRingIdle = Color(0x5CA9C47F) // design-style: fixed-figma-color HTML .hs Meadow ring fill
internal val HotspotRingActive = Color(0xB8A9C47F) // design-style: fixed-figma-color active Meadow hotspot ring
internal val HotspotDotLight = Color(0xFFEAF6D2) // design-style: fixed-figma-color HTML .hs center dot

internal val EntranceEasing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

internal enum class GlassTint {
    RoseQuartz,
    RoseWarmSoft,
    MeadowGlow,
    BrookGreen,
    DetailBlushMist,
    DockWarmFrost,
    NavCapsuleFrost,
    FooterDuo,
}

/**
 * Staggered progressive reveal wrapper: smoothly fades in, rises gently, and expands from 0.91x -> 1.0x.
 */
@Composable
internal fun ProgressiveRevealBox(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 680, easing = EntranceEasing),
        label = "panelReveal",
    )
    Box(
        modifier = modifier.graphicsLayer {
            alpha = progress
            val s = 0.90f + 0.10f * progress
            scaleX = s
            scaleY = s
            translationY = (1f - progress) * 28.dp.toPx()
        },
        content = content,
    )
}

/**
 * Rich multi-layered Glassmorphism surface 1:1 matching the dreamy frosted pastel gradients,
 * soft colored inner glow, and crisp white light rim stroke of `html_img_0.jpeg`.
 */
@Composable
internal fun GlassCard(
    tint: GlassTint,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .clip(shape)
        .let { m -> if (onClick != null) m.spatialHoverEffect() else m }
        .let { m -> if (onClick != null) m.clickable(role = Role.Button, onClick = onClick) else m }
        .drawWithContent {
            val cr = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
            val w = size.width.coerceAtLeast(1f)
            val h = size.height.coerceAtLeast(1f)

            // 1. Primary rich frosted pastel gradient wash
            val baseBrush = when (tint) {
                GlassTint.RoseQuartz -> Brush.linearGradient(
                    listOf(RoseFrostTop, RoseFrostMid, RoseFrostBottom),
                    start = Offset.Zero,
                    end = Offset(w, h),
                )
                GlassTint.RoseWarmSoft -> Brush.linearGradient(
                    listOf(RoseSoftTop, RoseSoftBottom),
                    start = Offset(0f, 0f),
                    end = Offset(w * 0.8f, h),
                )
                GlassTint.MeadowGlow -> Brush.linearGradient(
                    listOf(MeadowFrostTop, MeadowFrostMid, MeadowFrostBottom),
                    start = Offset.Zero,
                    end = Offset(w, h),
                )
                GlassTint.BrookGreen -> Brush.linearGradient(
                    listOf(BrookFrostTop, BrookFrostBottom),
                    start = Offset.Zero,
                    end = Offset(w * 0.7f, h),
                )
                GlassTint.DetailBlushMist -> Brush.linearGradient(
                    listOf(DetailFrostTop, DetailFrostMid, DetailFrostBottom),
                    start = Offset.Zero,
                    end = Offset(w, h),
                )
                GlassTint.DockWarmFrost -> Brush.horizontalGradient(
                    listOf(DockFrostLeft, DockFrostCenter, DockFrostRight),
                )
                GlassTint.NavCapsuleFrost -> Brush.horizontalGradient(
                    listOf(RoseSoftTop, FooterCreamCenter, MeadowFrostMid),
                )
                GlassTint.FooterDuo -> Brush.horizontalGradient(
                    0.0f to FooterRoseLeft,
                    0.34f to FooterRoseMid,
                    0.62f to FooterCreamCenter,
                    1.0f to FooterMeadowRight,
                )
            }
            drawRoundRect(brush = baseBrush, cornerRadius = cr)

            // 2. Soft radial frosted cloud bloom (creates authentic Glassmorphism depth!)
            val cloudColor = when (tint) {
                GlassTint.RoseQuartz, GlassTint.RoseWarmSoft, GlassTint.DetailBlushMist -> RoseRadialCloud
                GlassTint.MeadowGlow, GlassTint.BrookGreen -> MeadowRadialCloud
                GlassTint.FooterDuo -> FooterMeadowSpot
                GlassTint.DockWarmFrost, GlassTint.NavCapsuleFrost -> GlassSoftGlow
            }
            val cloudCenter = if (tint == GlassTint.FooterDuo) {
                Offset(w * 0.82f, h * 0.52f)
            } else {
                Offset(w * 0.28f, h * 0.25f)
            }
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(cloudColor, Color.Transparent),
                    center = cloudCenter,
                    radius = maxOf(w, h) * 0.68f,
                ),
                cornerRadius = cr,
            )

            // 3. Top-left diagonal frosted glass specular sheen
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(GlassSheenTop, GlassSheenClear),
                    start = Offset.Zero,
                    end = Offset(w * 0.55f, h * 0.75f),
                ),
                cornerRadius = cr,
            )

            drawContent()

            // 4. Colored inner luminous rim glow (HTML `--glow`)
            val rimGlowColor = when (tint) {
                GlassTint.RoseQuartz, GlassTint.RoseWarmSoft -> RoseRimGlow
                GlassTint.MeadowGlow, GlassTint.BrookGreen -> MeadowRimGlow
                else -> GlassSoftGlow
            }
            val haloWidth = 6.dp.toPx()
            drawRoundRect(
                color = rimGlowColor,
                topLeft = Offset(haloWidth / 2f, haloWidth / 2f),
                size = Size((w - haloWidth).coerceAtLeast(0f), (h - haloWidth).coerceAtLeast(0f)),
                cornerRadius = cr,
                style = Stroke(width = haloWidth),
            )

            // 5. Crisp 1.8dp white light rim stroke
            val strokeWidth = 1.8.dp.toPx()
            drawRoundRect(
                color = GlassWhiteStroke,
                topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
                size = Size((w - strokeWidth).coerceAtLeast(0f), (h - strokeWidth).coerceAtLeast(0f)),
                cornerRadius = cr,
                style = Stroke(width = strokeWidth),
            )
        }

    Box(modifier = baseModifier) {
        Box(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

@Composable
internal fun GlassHeading(
    text: String,
    large: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier.semantics { heading() },
        color = Bark,
        style = if (large) PicoTheme.typography.headlineSmall else PicoTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun GlassSubheading(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        color = BarkMuted,
        style = PicoTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun GlassBody(
    text: String,
    maxLines: Int = 5,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        color = Bark,
        style = PicoTheme.typography.bodyLarge,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Translucent Bark / Meadow Green capsule button with enlarged readable typography.
 */
@Composable
internal fun GlassPillButton(
    label: String,
    active: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (active) MeadowGreen else BarkPillIdle
    val fg = if (active) Bark else CreamOnBark
    Row(
        modifier = modifier
            .clip(CircleShape)
            .spatialHoverEffect()
            .semantics { selected = active }
            .clickable(role = Role.Button, onClick = onClick)
            .background(bg)
            .padding(horizontal = 15.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            color = fg,
            style = PicoTheme.typography.bodyMedium,
            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Frosted white capsule list chip with larger readable typography.
 */
@Composable
internal fun GlassFrostChip(
    prefix: String? = null,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .spatialHoverEffect()
            .semantics { selected = active }
            .clickable(role = Role.Button, onClick = onClick)
            .background(if (active) ChipActiveFill else ChipIdleFill)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (prefix != null) {
            Text(
                text = prefix,
                color = BarkMuted,
                style = PicoTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
        Text(
            text = label,
            color = Bark,
            style = PicoTheme.typography.bodyLarge,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
