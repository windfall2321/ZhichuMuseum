package com.interactimuse.spatial.content.leonardo

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.ButtonColors
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

internal enum class GalleryAtmosphere(val label: String) {
    RenaissanceDark("暗调聚光"),
    WarmSandstone("暖沙明廊"),
}

// Exhibition curator palette extending the original warm paper & terracotta museum identity.
internal val Paper = Color(0xFFF9EFE2) // design-style: fixed-figma-color existing gallery palette
internal val PaperElevated = Color(0xFFFDF8F0) // design-style: fixed-figma-color elevated parchment card
internal val Ink = Color(0xFF213A36) // design-style: fixed-figma-color existing gallery palette
internal val InkMuted = Color(0xFF536661) // design-style: fixed-figma-color secondary curator copy
internal val Oxide = Color(0xFF834838) // design-style: fixed-figma-color exhibition titles
internal val OxideDeep = Color(0xFF5F2F23) // design-style: fixed-figma-color active tab accent
internal val Gold = Color(0xFFC29045) // design-style: fixed-figma-color gold itinerary from brief
internal val GoldBright = Color(0xFFE0B46B) // design-style: fixed-figma-color active gold highlight
internal val GoldSoft = Color(0xFFEDD9B4) // design-style: fixed-figma-color subtle gold badge fill
internal val Sienna = Color(0xFFE8D6C3) // design-style: fixed-figma-color warm exhibition panels
internal val SiennaDeep = Color(0xFFD9C0A6) // design-style: fixed-figma-color recessed exhibition tray
internal val GreenWash = Color(0xFFDAE2D6) // design-style: fixed-figma-color map wash
internal val DarkPanelBg = Color(0xF21D1A18) // design-style: fixed-figma-color renaissance dark gallery panel
internal val DarkCardBg = Color(0xFF2B2521) // design-style: fixed-figma-color renaissance dark card surface
internal val DarkCardElevated = Color(0xFF38302A) // design-style: fixed-figma-color renaissance dark active card
internal val DarkInk = Color(0xFFF3E9DC) // design-style: fixed-figma-color renaissance dark primary text
internal val DarkInkMuted = Color(0xFFC4B4A2) // design-style: fixed-figma-color renaissance dark secondary text
internal val DarkMapWash = Color(0xFF283230) // design-style: fixed-figma-color renaissance dark map sea
internal val DarkMapLand = Color(0xFF3E372F) // design-style: fixed-figma-color renaissance dark map land

internal data class CuratorPalette(
    val panelBg: Color,
    val cardBg: Color,
    val cardActiveBg: Color,
    val canvasBg: Color,
    val title: Color,
    val text: Color,
    val textMuted: Color,
    val accent: Color,
    val accentContent: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val mapSea: Color,
    val mapLand: Color,
    val buttonBg: Color,
    val buttonContent: Color,
)

internal fun curatorPalette(atmosphere: GalleryAtmosphere): CuratorPalette =
    when (atmosphere) {
        GalleryAtmosphere.RenaissanceDark -> CuratorPalette(
            panelBg = DarkPanelBg,
            cardBg = DarkCardBg,
            cardActiveBg = DarkCardElevated,
            canvasBg = Color(0xFF151312), // design-style: fixed-figma-color dark artwork frame mat
            title = GoldBright,
            text = DarkInk,
            textMuted = DarkInkMuted,
            accent = Gold,
            accentContent = Color(0xFF1A1512), // design-style: fixed-figma-color dark text on gold button
            badgeBg = Color(0xFF473724), // design-style: fixed-figma-color warm bronze badge
            badgeText = GoldBright,
            mapSea = DarkMapWash,
            mapLand = DarkMapLand,
            buttonBg = DarkCardElevated,
            buttonContent = DarkInk,
        )
        GalleryAtmosphere.WarmSandstone -> CuratorPalette(
            panelBg = Paper,
            cardBg = Sienna,
            cardActiveBg = PaperElevated,
            canvasBg = SiennaDeep,
            title = Oxide,
            text = Ink,
            textMuted = InkMuted,
            accent = Oxide,
            accentContent = PaperElevated,
            badgeBg = GoldSoft,
            badgeText = OxideDeep,
            mapSea = GreenWash,
            mapLand = Paper,
            buttonBg = SiennaDeep,
            buttonContent = Ink,
        )
    }

@Composable
internal fun primaryActionColors(palette: CuratorPalette): ButtonColors =
    ButtonDefaults.buttonColors(
        containerColor = palette.accent,
        contentColor = palette.accentContent,
    )

@Composable
internal fun secondaryActionColors(palette: CuratorPalette): ButtonColors =
    ButtonDefaults.buttonColors(
        containerColor = palette.buttonBg,
        contentColor = palette.buttonContent,
    )

@Composable
internal fun SectionHeading(
    text: String,
    palette: CuratorPalette,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier.semantics { heading() },
        color = palette.title,
        style = PicoTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun GalleryText(
    text: String,
    palette: CuratorPalette,
    emphasis: Boolean = false,
    muted: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        color = if (muted) palette.textMuted else palette.text,
        style = if (emphasis) PicoTheme.typography.titleSmall else PicoTheme.typography.bodyMedium,
        fontWeight = if (emphasis) FontWeight.SemiBold else FontWeight.Normal,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun CuratorBadge(
    text: String,
    palette: CuratorPalette,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(palette.badgeBg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            color = palette.badgeText,
            style = PicoTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun CuratorTabChip(
    label: String,
    isSelected: Boolean,
    palette: CuratorPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (isSelected) palette.accent else palette.buttonBg
    val fg = if (isSelected) palette.accentContent else palette.buttonContent
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .spatialHoverEffect()
            .background(bg)
            .semantics { selected = isSelected }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            color = fg,
            style = PicoTheme.typography.bodyMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
