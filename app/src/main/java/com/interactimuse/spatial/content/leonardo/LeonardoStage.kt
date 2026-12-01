package com.interactimuse.spatial.content.leonardo

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Enlarged 1:1 Spatial VR exhibition hall with rich frosted-glass pastel gradients,
 * progressive staggered 9-panel reveal animation, and synthesized museum chimes.
 */
@Composable
internal fun LeonardoStage() {
    val audio = rememberMuseumAudioEngine()
    var soundEnabled by remember { mutableStateOf(true) }

    var tab by remember { mutableStateOf(ExhibitionTab.Auth) }
    var eventIndex by remember { mutableIntStateOf(2) }
    var hotspotKey by remember { mutableStateOf("smile") }
    var zoom by remember { mutableFloatStateOf(1f) }
    var rotationDeg by remember { mutableFloatStateOf(0f) }
    var curtainSplit by remember { mutableFloatStateOf(0.50f) }

    // Progressive staggered entrance state (1..9 panels emerging sequentially)
    var revealEpoch by remember { mutableIntStateOf(0) }
    var revealedStage by remember { mutableIntStateOf(0) }

    LaunchedEffect(revealEpoch) {
        revealedStage = 0
        audio.playEntranceArpeggio()
        for (step in 1..9) {
            delay(if (step == 1) 80L else 175L)
            revealedStage = step
        }
    }

    // Subtle spatial elevation float during the progressive entrance
    val spatialLift by animateFloatAsState(
        targetValue = if (revealedStage >= 3) 0f else -0.06f,
        animationSpec = tween(durationMillis = 850, easing = EntranceEasing),
        label = "spatialLift",
    )

    val activeHotspot = monaHotspots.firstOrNull { it.key == hotspotKey } ?: monaHotspots.first()
    val focus = resolveFocusSummary(tab, eventIndex, activeHotspot)

    fun switchTab(next: ExhibitionTab) {
        if (next == ExhibitionTab.Cmp && tab != ExhibitionTab.Cmp) {
            audio.playCompareToggle(entering = true)
        } else if (tab == ExhibitionTab.Cmp && next != ExhibitionTab.Cmp) {
            audio.playCompareToggle(entering = false)
        } else {
            audio.playTabSwitch(next.ordinal)
        }
        tab = next
    }

    fun selectHotspot(spot: MonaHotspot) {
        hotspotKey = spot.key
        tab = ExhibitionTab.Auth
        if (zoom < 1.6f) {
            zoom = 1.6f
        }
        audio.playHotspotFocus()
    }

    SpatialView(
        initial = { content, attachments ->
            content.addEntity(buildPastelExhibitionHall())

            // Enlarged & closer spatial placement (~45% larger apparent FOV size!)
            attachments.entity("panel-top-nav")?.let { panel ->
                panel.placeSpatial(x = 0.06f, y = 2.34f, z = -2.06f, scale = 2.48f)
                content.addEntity(panel)
            }
            attachments.entity("panel-center-art")?.let { panel ->
                panel.placeSpatial(x = 0f, y = 1.66f, z = -2.14f, scale = 2.55f)
                content.addEntity(panel)
            }
            attachments.entity("panel-art-dock")?.let { panel ->
                panel.placeSpatial(x = 0f, y = 0.96f, z = -2.04f, scale = 2.48f)
                content.addEntity(panel)
            }
            attachments.entity("panel-left-timeline")?.let { panel ->
                panel.placeSpatial(x = -0.82f, y = 1.88f, z = -2.02f, yaw = 9f, scale = 2.50f)
                content.addEntity(panel)
            }
            attachments.entity("panel-left-hotspots")?.let { panel ->
                panel.placeSpatial(x = -0.74f, y = 1.28f, z = -2.00f, yaw = 9f, scale = 2.50f)
                content.addEntity(panel)
            }
            attachments.entity("panel-right-info")?.let { panel ->
                panel.placeSpatial(x = 0.68f, y = 1.84f, z = -2.06f, yaw = -8f, scale = 2.38f)
                content.addEntity(panel)
            }
            attachments.entity("panel-right-cmp")?.let { panel ->
                panel.placeSpatial(x = 0.66f, y = 1.24f, z = -2.04f, yaw = -8f, scale = 2.38f)
                content.addEntity(panel)
            }
            attachments.entity("panel-far-right-detail")?.let { panel ->
                panel.placeSpatial(x = 1.16f, y = 1.50f, z = -2.00f, yaw = -14f, scale = 2.22f)
                content.addEntity(panel)
            }
            attachments.entity("panel-front-footer")?.let { panel ->
                panel.placeSpatial(x = 0f, y = 0.56f, z = -1.84f, pitch = -14f, scale = 2.42f)
                content.addEntity(panel)
            }
        },
        update = { _, attachments ->
            attachments.entity("panel-top-nav")?.placeSpatial(x = 0.06f, y = 2.34f - spatialLift * 0.6f, z = -2.06f, scale = 2.48f)
            attachments.entity("panel-left-timeline")?.placeSpatial(x = -0.82f, y = 1.88f + spatialLift, z = -2.02f, yaw = 9f, scale = 2.50f)
            attachments.entity("panel-left-hotspots")?.placeSpatial(x = -0.74f, y = 1.28f + spatialLift, z = -2.00f, yaw = 9f, scale = 2.50f)
            attachments.entity("panel-right-info")?.placeSpatial(x = 0.68f, y = 1.84f + spatialLift, z = -2.06f, yaw = -8f, scale = 2.38f)
            attachments.entity("panel-right-cmp")?.placeSpatial(x = 0.66f, y = 1.24f + spatialLift, z = -2.04f, yaw = -8f, scale = 2.38f)
            attachments.entity("panel-far-right-detail")?.placeSpatial(x = 1.16f, y = 1.50f + spatialLift, z = -2.00f, yaw = -14f, scale = 2.22f)
            attachments.entity("panel-art-dock")?.placeSpatial(x = 0f, y = 0.96f + spatialLift, z = -2.04f, scale = 2.48f)
            attachments.entity("panel-front-footer")?.placeSpatial(x = 0f, y = 0.56f + spatialLift, z = -1.84f, pitch = -14f, scale = 2.42f)
        },
        attachments = {
            // 1. CENTER FRAMED MONA LISA BOARD (Stage 1)
            AttachmentPanel("panel-center-art") {
                ProgressiveRevealBox(visible = revealedStage >= 1) {
                    MonaArtworkBoard(
                        tab = tab,
                        activeHotspot = activeHotspot,
                        zoom = zoom,
                        rotationDeg = rotationDeg,
                        curtainSplit = curtainSplit,
                        onSelectHotspot = ::selectHotspot,
                        onGestureZoomRotate = { dz, dr ->
                            zoom = (zoom * dz).coerceIn(1f, 3.5f)
                            rotationDeg = (rotationDeg + dr) % 360f
                        },
                        onCurtainChange = { curtainSplit = it },
                        modifier = Modifier.size(width = 382.dp, height = 546.dp),
                    )
                }
            }

            // 2. TOP CAPSULE NAVIGATION BAR (Stage 2)
            AttachmentPanel("panel-top-nav") {
                ProgressiveRevealBox(visible = revealedStage >= 2) {
                    GlassCard(
                        tint = GlassTint.NavCapsuleFrost,
                        cornerRadius = 99.dp,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 9.dp),
                        modifier = Modifier.width(640.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "智触博物 · 达芬奇",
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .spatialHoverEffect()
                                    .semantics { heading() }
                                    .clickable(role = Role.Button) { revealEpoch += 1 }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                color = Bark,
                                style = PicoTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ExhibitionTab.entries.forEach { destination ->
                                    GlassPillButton(
                                        label = destination.title,
                                        active = tab == destination,
                                        onClick = { switchTab(destination) },
                                    )
                                }
                                GlassPillButton(
                                    label = if (soundEnabled) "音效 开" else "静音",
                                    active = soundEnabled,
                                    onClick = {
                                        soundEnabled = !soundEnabled
                                        audio.muted = !soundEnabled
                                        if (soundEnabled) audio.playTap()
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // 3. UPPER-LEFT ROSE QUARTZ CARD: 生平时间线 (Stage 3)
            AttachmentPanel("panel-left-timeline") {
                ProgressiveRevealBox(visible = revealedStage >= 3) {
                    GlassCard(
                        tint = GlassTint.RoseQuartz,
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(18.dp),
                        modifier = Modifier.size(width = 248.dp, height = 276.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            GlassHeading("生平时间线")
                            monaTimelineEvents.forEachIndexed { idx, ev ->
                                GlassFrostChip(
                                    prefix = ev.shortYear,
                                    label = ev.title,
                                    active = tab == ExhibitionTab.Life && eventIndex == idx,
                                    onClick = {
                                        eventIndex = idx
                                        tab = ExhibitionTab.Life
                                        audio.playTap()
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // 4. LOWER-LEFT WARM ROSE CARD: 观察热点 (Stage 4)
            AttachmentPanel("panel-left-hotspots") {
                ProgressiveRevealBox(visible = revealedStage >= 4) {
                    GlassCard(
                        tint = GlassTint.RoseWarmSoft,
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(18.dp),
                        modifier = Modifier.size(width = 216.dp, height = 216.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            GlassHeading("观察热点")
                            monaHotspots.forEach { spot ->
                                GlassFrostChip(
                                    label = spot.name,
                                    active = tab == ExhibitionTab.Auth && activeHotspot.key == spot.key,
                                    onClick = { selectHotspot(spot) },
                                )
                            }
                        }
                    }
                }
            }

            // 5. UPPER-RIGHT MEADOW-GLOW CARD: FOCUS SUMMARY (Stage 5)
            AttachmentPanel("panel-right-info") {
                ProgressiveRevealBox(visible = revealedStage >= 5) {
                    GlassCard(
                        tint = GlassTint.MeadowGlow,
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(18.dp),
                        modifier = Modifier.size(width = 232.dp, height = 262.dp),
                    ) {
                        AnimatedContent(
                            targetState = focus,
                            transitionSpec = {
                                fadeIn(tween(260)) togetherWith fadeOut(tween(180))
                            },
                            label = "infoCrossfade",
                        ) { currentFocus ->
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                GlassHeading(currentFocus.title)
                                GlassSubheading(currentFocus.meta)
                                Spacer(Modifier.height(2.dp))
                                GlassBody(currentFocus.shortDesc, maxLines = 6)
                            }
                        }
                    }
                }
            }

            // 6. LOWER-RIGHT BROOK GREEN ACTION CARD: 论证比对 (Stage 6)
            AttachmentPanel("panel-right-cmp") {
                ProgressiveRevealBox(visible = revealedStage >= 6) {
                    GlassCard(
                        tint = GlassTint.BrookGreen,
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(18.dp),
                        onClick = {
                            val next = if (tab == ExhibitionTab.Cmp) ExhibitionTab.Auth else ExhibitionTab.Cmp
                            switchTab(next)
                        },
                        modifier = Modifier.size(width = 204.dp, height = 182.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            GlassHeading("论证比对")
                            GlassBody(
                                text = if (tab == ExhibitionTab.Cmp) {
                                    "正在对照中。"
                                } else {
                                    "点击对照《吉内薇拉·班琪》。"
                                },
                                maxLines = 4,
                            )
                        }
                    }
                }
            }

            // 7. OUTER-RIGHT BLUSH-PEARL MAGNIFIER CARD: 细节对照 (Stage 7)
            AttachmentPanel("panel-far-right-detail") {
                ProgressiveRevealBox(visible = revealedStage >= 7) {
                    GlassCard(
                        tint = GlassTint.DetailBlushMist,
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.size(width = 216.dp, height = 328.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            GlassHeading("细节对照")
                            CroppedDetailWindow(
                                artworkId = if (tab == ExhibitionTab.Cmp) "ginevra" else "mona",
                                focusX = if (tab == ExhibitionTab.Cmp) 0.50f else activeHotspot.xPercent,
                                focusY = if (tab == ExhibitionTab.Cmp) 0.34f else activeHotspot.yPercent,
                                magnification = 2.6f,
                                cornerRadiusDp = 12f,
                                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                            )
                            GlassBody(
                                text = if (tab == ExhibitionTab.Cmp) {
                                    "班琪肖像轮廓更清晰，没有渐隐。"
                                } else {
                                    "局部：${activeHotspot.name}"
                                },
                                maxLines = 3,
                            )
                        }
                    }
                }
            }

            // 8. BOTTOM ZOOM / ROTATE / COMPARE GLASS DOCK (Stage 8)
            AttachmentPanel("panel-art-dock") {
                ProgressiveRevealBox(visible = revealedStage >= 8) {
                    GlassCard(
                        tint = GlassTint.DockWarmFrost,
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier.width(418.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CroppedDetailWindow(
                                artworkId = if (tab == ExhibitionTab.Cmp) "ginevra" else "mona",
                                focusX = if (tab == ExhibitionTab.Cmp) 0.50f else activeHotspot.xPercent,
                                focusY = if (tab == ExhibitionTab.Cmp) 0.34f else activeHotspot.yPercent,
                                magnification = 3.1f,
                                badgeText = formatZoomPercent(zoom),
                                cornerRadiusDp = 10f,
                                modifier = Modifier.width(164.dp).height(50.dp),
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                GlassPillButton(
                                    label = "缩小 −",
                                    onClick = {
                                        zoom = (((zoom - 0.25f) * 100f).roundToInt() / 100f).coerceAtLeast(1f)
                                        audio.playTap()
                                    },
                                )
                                GlassPillButton(
                                    label = "放大 +",
                                    onClick = {
                                        zoom = (((zoom + 0.25f) * 100f).roundToInt() / 100f).coerceAtMost(3.5f)
                                        audio.playTap()
                                    },
                                )
                                GlassPillButton(
                                    label = "旋转",
                                    onClick = {
                                        rotationDeg = (rotationDeg + 90f) % 360f
                                        audio.playTap()
                                    },
                                )
                                GlassPillButton(
                                    label = "复位",
                                    onClick = {
                                        zoom = 1f
                                        rotationDeg = 0f
                                        audio.playTap()
                                    },
                                )
                                GlassPillButton(
                                    label = "论证",
                                    active = true,
                                    onClick = { switchTab(ExhibitionTab.Cmp) },
                                )
                            }
                        }
                    }
                }
            }

            // 9. FOREGROUND WIDE ROSE->MEADOW GLASSMORPHISM FOOTER PLACARD (Stage 9)
            AttachmentPanel("panel-front-footer") {
                ProgressiveRevealBox(visible = revealedStage >= 9) {
                    GlassCard(
                        tint = GlassTint.FooterDuo,
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 22.dp),
                        modifier = Modifier.size(width = 836.dp, height = 212.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                        ) {
                            AnimatedContent(
                                targetState = focus,
                                transitionSpec = {
                                    fadeIn(tween(260)) togetherWith fadeOut(tween(180))
                                },
                                modifier = Modifier.weight(1.4f),
                                label = "footerCrossfade",
                            ) { currentFocus ->
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GlassHeading(currentFocus.title, large = true)
                                    GlassBody(currentFocus.longDesc, maxLines = 4)
                                }
                            }
                            Column(
                                modifier = Modifier.weight(0.92f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = focus.category,
                                    color = Bark,
                                    style = PicoTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                GlassSubheading(focus.meta)
                            }
                            Box(
                                modifier = Modifier
                                    .size(width = 160.dp, height = 104.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .spatialHoverEffect()
                                    .clickable(role = Role.Button) {
                                        val next = if (tab == ExhibitionTab.Cmp) ExhibitionTab.Auth else ExhibitionTab.Cmp
                                        switchTab(next)
                                    }
                                    .background(MeadowGreen)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Text(
                                    text = if (tab == ExhibitionTab.Cmp) "返回真迹解读" else "打开对应论证",
                                    color = Bark,
                                    style = PicoTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                )
                            }
                        }
                    }
                }
            }
        },
    )
}

private fun Entity.placeSpatial(
    x: Float,
    y: Float,
    z: Float,
    yaw: Float = 0f,
    pitch: Float = 0f,
    scale: Float = 1f,
) {
    components[TransformComponent::class.java]?.apply {
        setPosition(Vector3(x, y, z))
        setEulerAngles(EulerAngles(pitch, yaw, 0f))
        setScaleVector(Vector3(scale))
    }
}
