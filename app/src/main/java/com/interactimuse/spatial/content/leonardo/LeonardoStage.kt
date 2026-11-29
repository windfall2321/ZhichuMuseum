package com.interactimuse.spatial.content.leonardo

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.setAccessibilityActions
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

private enum class GalleryPage(val title: String) {
    Timeline("生平时间线"),
    Study("真迹细读"),
    Compare("物证比对"),
    Collection("作品瀑布流"),
}

@Composable
internal fun LeonardoStage() {
    val context = LocalContext.current
    var atmosphere by remember { mutableStateOf(GalleryAtmosphere.RenaissanceDark) }
    val palette = curatorPalette(atmosphere)

    var page by remember { mutableStateOf(GalleryPage.Timeline) }
    var selectedEvent by remember { mutableIntStateOf(0) }
    var station by remember { mutableIntStateOf(-1) }
    var selectedWork by remember { mutableStateOf(coreWorks.first { it.id == "mona" }) }

    // Shared state across center canvas & right curator wing
    var studyPose by remember(selectedWork.id) { mutableStateOf(ImagePose()) }
    var studyAnimate by remember(selectedWork.id) { mutableStateOf(false) }
    var activeHotspot by remember(selectedWork.id) { mutableStateOf<Hotspot?>(null) }
    var studyViewport by remember { mutableStateOf(IntSize.Zero) }
    var studyBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    val compareWork = if (selectedWork.evidence.isEmpty()) coreWorks.first { it.id == "mona" } else selectedWork
    var activeEvidence by remember(compareWork.id) { mutableStateOf(compareWork.evidence.first()) }
    var compareMode by remember { mutableStateOf(CompareMode.Curtain) }
    var showGuides by remember { mutableStateOf(false) }
    var overlayOpacity by remember { mutableFloatStateOf(0.55f) }
    var curtainSplit by remember { mutableFloatStateOf(0.5f) }
    var comparePose by remember(compareWork.id, activeEvidence.id) { mutableStateOf(ImagePose()) }
    var compareAnimate by remember(compareWork.id, activeEvidence.id) { mutableStateOf(false) }
    var compareViewport by remember { mutableStateOf(IntSize.Zero) }
    var compareBaseBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var compareRefBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    var galleryRoom by remember { mutableStateOf<LeonardoGalleryRoom?>(null) }

    fun openWork(work: Artwork, moveToPhase: Int? = null) {
        selectedWork = work
        studyPose = ImagePose()
        studyAnimate = false
        activeHotspot = null
        if (moveToPhase != null) {
            station = moveToPhase
        }
        page = GalleryPage.Study
    }

    fun selectPhase(phaseIndex: Int, focusStation: Boolean = true) {
        val clamped = ((phaseIndex % phases.size) + phases.size) % phases.size
        val eventIdx = lifeEvents.indexOfFirst { it.phase == clamped }.coerceAtLeast(0)
        selectedEvent = eventIdx
        if (focusStation) station = clamped
        val anchoredWorkId = lifeEvents.firstOrNull { it.phase == clamped && it.art != null }?.art
        if (anchoredWorkId != null) {
            coreWorks.firstOrNull { it.id == anchoredWorkId }?.let { selectedWork = it }
        }
    }

    fun focusHotspot(point: Hotspot) {
        activeHotspot = point
        if (page != GalleryPage.Study) {
            page = GalleryPage.Study
        }
        studyPose = ImagePose.focus(point, studyBitmap, studyViewport)
        studyAnimate = true
    }

    // Smoothly orbit the curved 3-panel workspace toward the active gallery station
    val targetAngle = if (station < 0) 0f else stationAngle(station)
    val animatedAngle by animateFloatAsState(
        targetValue = targetAngle,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "workspaceOrbit",
    )

    // Sync 3D gallery atmosphere & spotlight highlight on the active 3D framed painting
    LaunchedEffect(atmosphere, galleryRoom) {
        galleryRoom?.applyAtmosphere(atmosphere)
    }
    LaunchedEffect(selectedWork.id, page, galleryRoom) {
        val room = galleryRoom ?: return@LaunchedEffect
        val activeId = selectedWork.id
        coroutineScope {
            room.paintings.forEach { painting ->
                launch { painting.setHighlighted(painting.work.id == activeId) }
            }
        }
    }

    SpatialView(
        modifier = Modifier.pointerInput(context, galleryRoom) {
            detectSpatialTapGesture(
                context,
                TargetEntity.any { target ->
                    galleryRoom?.paintings?.any { it.hitTarget == target } == true
                },
            ) { hit ->
                galleryRoom?.paintings?.firstOrNull { it.hitTarget == hit.targetEntity }?.let { painting ->
                    selectedEvent = painting.eventIndex
                    openWork(painting.work, moveToPhase = painting.phaseIndex)
                }
            }
        },
        initial = { content, attachments ->
            val room = buildLeonardoGalleryRoom(atmosphere)
            galleryRoom = room
            content.addEntity(room.root)

            room.paintings.forEach { painting ->
                content.setAccessibilityActions(painting.hitTarget, semanticId = "painting.${painting.work.id}") {
                    onClick(label = "细读《${painting.work.name}》") {
                        selectedEvent = painting.eventIndex
                        openWork(painting.work, moveToPhase = painting.phaseIndex)
                        true
                    }
                }
            }

            attachments.entity("leonardo-gallery")?.let { panel ->
                panel.placeAroundViewer(0f, 2.52f, 1.56f, 2.75f)
                content.addEntity(panel)
            }
            attachments.entity("leonardo-wing-left")?.let { panel ->
                panel.placeAroundViewer(-34f, 2.42f, 1.56f, 2.55f)
                content.addEntity(panel)
            }
            attachments.entity("leonardo-wing-right")?.let { panel ->
                panel.placeAroundViewer(34f, 2.42f, 1.56f, 2.55f)
                content.addEntity(panel)
            }
            phases.indices.forEach { index ->
                attachments.entity("phase-$index")?.let { panel ->
                    panel.placeAroundViewer(stationAngle(index), 3.36f, 1.06f, 3.0f)
                    content.addEntity(panel)
                }
            }
        },
        update = { _, attachments ->
            attachments.entity("leonardo-gallery")?.placeAroundViewer(animatedAngle, 2.52f, 1.56f, 2.75f)
            attachments.entity("leonardo-wing-left")?.placeAroundViewer(animatedAngle - 34f, 2.42f, 1.56f, 2.55f)
            attachments.entity("leonardo-wing-right")?.placeAroundViewer(animatedAngle + 34f, 2.42f, 1.56f, 2.55f)
        },
        attachments = {
            // LEFT WING: Curator Tour, Route Map & Atmosphere Switch
            AttachmentPanel("leonardo-wing-left") {
                CuratorLeftWing(
                    selectedEvent = selectedEvent,
                    atmosphere = atmosphere,
                    palette = palette,
                    onToggleAtmosphere = {
                        atmosphere = if (atmosphere == GalleryAtmosphere.RenaissanceDark) {
                            GalleryAtmosphere.WarmSandstone
                        } else {
                            GalleryAtmosphere.RenaissanceDark
                        }
                    },
                    onSelectPhase = { selectPhase(it) },
                    onStepPhase = { delta ->
                        val currentPhase = lifeEvents[selectedEvent].phase
                        selectPhase(currentPhase + delta)
                    },
                    onResetOrbit = { station = -1 },
                    onOpenWork = { openWork(it) },
                )
            }

            // CENTER STAGE: Main Exhibition Canvas
            AttachmentPanel("leonardo-gallery") {
                LeonardoCenterStage(
                    page = page,
                    palette = palette,
                    selectedEvent = selectedEvent,
                    selectedWork = selectedWork,
                    studyPose = studyPose,
                    studyAnimate = studyAnimate,
                    activeHotspot = activeHotspot,
                    compareWork = compareWork,
                    activeEvidence = activeEvidence,
                    compareMode = compareMode,
                    showGuides = showGuides,
                    overlayOpacity = overlayOpacity,
                    curtainSplit = curtainSplit,
                    comparePose = comparePose,
                    compareAnimate = compareAnimate,
                    onOpenPage = { page = it },
                    onSelectEvent = { idx ->
                        selectedEvent = idx
                        lifeEvents[idx].art?.let { artId ->
                            coreWorks.firstOrNull { it.id == artId }?.let { selectedWork = it }
                        }
                    },
                    onOpenWork = { openWork(it) },
                    onStudyPoseChange = { next, anim ->
                        studyPose = next
                        studyAnimate = anim
                    },
                    onStudyViewportChanged = { vp, bmp ->
                        studyViewport = vp
                        studyBitmap = bmp
                    },
                    onCompareWorkChanged = { selectedWork = it },
                    onCompareModeChanged = { compareMode = it },
                    onOverlayOpacityChanged = { overlayOpacity = it },
                    onCurtainSplitChanged = { curtainSplit = it },
                    onComparePoseChanged = { next, anim ->
                        comparePose = next
                        compareAnimate = anim
                    },
                    onCompareViewportChanged = { vp, base, ref ->
                        compareViewport = vp
                        compareBaseBitmap = base
                        compareRefBitmap = ref
                    },
                )
            }

            // RIGHT WING: Independent Floating Hotspots & Evidence Inspector
            AttachmentPanel("leonardo-wing-right") {
                CuratorRightWing(
                    page = page,
                    work = selectedWork,
                    compareWork = compareWork,
                    activeHotspot = activeHotspot,
                    activeEvidence = activeEvidence,
                    showGuides = showGuides,
                    canAlignEyes = compareWork.id == "mona" && activeEvidence.id == "portrait-study" &&
                        compareBaseBitmap != null && compareRefBitmap != null &&
                        compareViewport.width > 0 && compareViewport.height > 0,
                    palette = palette,
                    onFocusHotspot = ::focusHotspot,
                    onResetStudy = {
                        activeHotspot = null
                        studyPose = ImagePose()
                        studyAnimate = true
                    },
                    onSelectEvidence = { ev ->
                        activeEvidence = ev
                        if (page != GalleryPage.Compare) {
                            page = GalleryPage.Compare
                        }
                    },
                    onToggleGuides = { showGuides = !showGuides },
                    onAlignEyes = {
                        val base = compareBaseBitmap
                        val ref = compareRefBitmap
                        if (base != null && ref != null && compareViewport.width > 0 && compareViewport.height > 0) {
                            comparePose = alignEyeLine(base, ref, compareViewport, compareWork.guide, activeEvidence.guide)
                            compareAnimate = true
                            showGuides = true
                        }
                    },
                )
            }

            // 7 SURROUNDING PHASE PLAQUES (mounted below the 3D framed paintings)
            phases.forEachIndexed { index, phase ->
                AttachmentPanel("phase-$index") {
                    val anchors = lifeEvents.withIndex().filter { (_, event) -> event.phase == index && event.art != null }
                    Column(
                        Modifier
                            .width(300.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.panelBg)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CuratorBadge("阶段 ${index + 1} · ${phase.city}", palette)
                            GalleryText(phase.period, palette, muted = true, maxLines = 1)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SectionHeading(phase.name, palette, modifier = Modifier.weight(1f))
                            Button(
                                onClick = {
                                    selectPhase(index, focusStation = true)
                                    page = GalleryPage.Timeline
                                },
                                colors = primaryActionColors(palette),
                            ) { Text("驻足此展区") }
                        }
                        if (anchors.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                anchors.forEach { (eventIndex, event) ->
                                    val work = coreWorks.first { it.id == event.art }
                                    StationArtwork(work, palette) {
                                        selectedEvent = eventIndex
                                        openWork(work, moveToPhase = index)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
    )
}

internal fun stationAngle(index: Int) = 45f * (index + 1)

private fun Entity.placeAroundViewer(angle: Float, radius: Float, height: Float, scale: Float) {
    val radians = angle * (Math.PI / 180).toFloat()
    components[TransformComponent::class.java]?.apply {
        setPosition(Vector3(sin(radians) * radius, height, -cos(radians) * radius))
        setEulerAngles(EulerAngles(0f, -angle, 0f))
        setScaleVector(Vector3(scale))
    }
}

@Composable
private fun CuratorLeftWing(
    selectedEvent: Int,
    atmosphere: GalleryAtmosphere,
    palette: CuratorPalette,
    onToggleAtmosphere: () -> Unit,
    onSelectPhase: (Int) -> Unit,
    onStepPhase: (Int) -> Unit,
    onResetOrbit: () -> Unit,
    onOpenWork: (Artwork) -> Unit,
) {
    val event = lifeEvents[selectedEvent]
    val activePhase = phases[event.phase]
    val work = coreWorks.firstOrNull { it.id == event.art }

    Column(
        modifier = Modifier
            .size(340.dp, 600.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(palette.panelBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionHeading("策展导览", palette)
            CuratorTabChip(
                label = "氛围：${atmosphere.label}",
                isSelected = atmosphere == GalleryAtmosphere.RenaissanceDark,
                palette = palette,
                onClick = onToggleAtmosphere,
            )
        }

        // Guided 360° gallery tour controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = { onStepPhase(-1) },
                colors = secondaryActionColors(palette),
                modifier = Modifier.weight(1f),
            ) { Text("← 上一站") }
            Button(
                onClick = onResetOrbit,
                colors = secondaryActionColors(palette),
            ) { Text("正中") }
            Button(
                onClick = { onStepPhase(1) },
                colors = primaryActionColors(palette),
                modifier = Modifier.weight(1f),
            ) { Text("下一站 →") }
        }

        RouteMap(event.phase, palette, onSelectPhase)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.cardBg)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CuratorBadge("阶段 ${event.phase + 1}/7", palette)
                CuratorBadge(activePhase.city, palette)
            }
            SectionHeading("${event.date}  ${event.title}", palette)
            GalleryText(event.story, palette)
            GalleryText("转身可环视 3D 装裱真迹，点击画框本体即可聚光细读。", palette, muted = true)
            work?.let {
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = { onOpenWork(it) },
                    colors = primaryActionColors(palette),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("细读《${it.name}》") }
            }
        }
    }
}

@Composable
private fun LeonardoCenterStage(
    page: GalleryPage,
    palette: CuratorPalette,
    selectedEvent: Int,
    selectedWork: Artwork,
    studyPose: ImagePose,
    studyAnimate: Boolean,
    activeHotspot: Hotspot?,
    compareWork: Artwork,
    activeEvidence: Evidence,
    compareMode: CompareMode,
    showGuides: Boolean,
    overlayOpacity: Float,
    curtainSplit: Float,
    comparePose: ImagePose,
    compareAnimate: Boolean,
    onOpenPage: (GalleryPage) -> Unit,
    onSelectEvent: (Int) -> Unit,
    onOpenWork: (Artwork) -> Unit,
    onStudyPoseChange: (ImagePose, Boolean) -> Unit,
    onStudyViewportChanged: (IntSize, ImageBitmap?) -> Unit,
    onCompareWorkChanged: (Artwork) -> Unit,
    onCompareModeChanged: (CompareMode) -> Unit,
    onOverlayOpacityChanged: (Float) -> Unit,
    onCurtainSplitChanged: (Float) -> Unit,
    onComparePoseChanged: (ImagePose, Boolean) -> Unit,
    onCompareViewportChanged: (IntSize, ImageBitmap?, ImageBitmap?) -> Unit,
) {
    Column(
        modifier = Modifier
            .size(880.dp, 600.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(palette.panelBg)
            .padding(horizontal = 22.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionHeading("智触博物 · 达芬奇", palette)
                CuratorBadge("空间三联展台", palette)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GalleryPage.entries.forEach { destination ->
                    CuratorTabChip(
                        label = destination.title,
                        isSelected = page == destination,
                        palette = palette,
                        onClick = { onOpenPage(destination) },
                    )
                }
            }
        }

        Box(Modifier.fillMaxWidth().weight(1f)) {
            when (page) {
                GalleryPage.Timeline -> TimelineCenterList(selectedEvent, palette, onSelectEvent, onOpenWork)
                GalleryPage.Study -> PaintingPage(
                    work = selectedWork,
                    pose = studyPose,
                    animateCamera = studyAnimate,
                    hotspot = activeHotspot,
                    palette = palette,
                    onPoseChange = onStudyPoseChange,
                    onViewportChanged = onStudyViewportChanged,
                    onOpenCompare = { onOpenPage(GalleryPage.Compare) },
                )
                GalleryPage.Compare -> EvidencePage(
                    work = compareWork,
                    evidence = activeEvidence,
                    mode = compareMode,
                    showGuides = showGuides,
                    opacity = overlayOpacity,
                    curtainSplit = curtainSplit,
                    pose = comparePose,
                    animateCamera = compareAnimate,
                    palette = palette,
                    onWorkChanged = onCompareWorkChanged,
                    onModeChanged = onCompareModeChanged,
                    onOpacityChanged = onOverlayOpacityChanged,
                    onCurtainSplitChanged = onCurtainSplitChanged,
                    onPoseChanged = onComparePoseChanged,
                    onViewportChanged = onCompareViewportChanged,
                )
                GalleryPage.Collection -> CollectionPage(palette, onOpenWork)
            }
        }
    }
}

@Composable
private fun CuratorRightWing(
    page: GalleryPage,
    work: Artwork,
    compareWork: Artwork,
    activeHotspot: Hotspot?,
    activeEvidence: Evidence,
    showGuides: Boolean,
    canAlignEyes: Boolean,
    palette: CuratorPalette,
    onFocusHotspot: (Hotspot) -> Unit,
    onResetStudy: () -> Unit,
    onSelectEvidence: (Evidence) -> Unit,
    onToggleGuides: () -> Unit,
    onAlignEyes: () -> Unit,
) {
    val inspected = if (page == GalleryPage.Compare) compareWork else work

    Column(
        modifier = Modifier
            .size(340.dp, 600.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(palette.panelBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionHeading(if (page == GalleryPage.Compare) "物证比对台" else "观察与物证台", palette)
            CuratorBadge(if (page == GalleryPage.Compare) "多维对照" else "热点细读", palette)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.cardBg)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SectionHeading("《${inspected.name}》", palette)
            GalleryText(inspected.catalog, palette, muted = true)
        }

        Column(
            modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (page == GalleryPage.Compare) {
                GalleryText("选择比对物证", palette, emphasis = true)
                inspected.evidence.forEach { option ->
                    EvidencePreviewCard(
                        evidence = option,
                        isSelected = activeEvidence.id == option.id,
                        palette = palette,
                        onSelect = { onSelectEvidence(option) },
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.cardBg)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GalleryText("学术观察提示", palette, emphasis = true)
                    GalleryText(activeEvidence.prompt, palette)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onToggleGuides,
                        colors = secondaryActionColors(palette),
                        modifier = Modifier.weight(1f),
                    ) { Text(if (showGuides) "隐藏轮廓线" else "显示轮廓线") }
                    if (canAlignEyes) {
                        Button(
                            onClick = onAlignEyes,
                            colors = primaryActionColors(palette),
                            modifier = Modifier.weight(1f),
                        ) { Text("眼线初对齐") }
                    }
                }
            } else {
                if (inspected.hotspots.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GalleryText("观察热点（点击平滑推进）", palette, emphasis = true)
                        if (activeHotspot != null) {
                            CuratorTabChip("全景", false, palette, onResetStudy)
                        }
                    }
                    inspected.hotspots.forEachIndexed { idx, point ->
                        val isCurrent = activeHotspot == point
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .spatialHoverEffect()
                                .background(if (isCurrent) palette.cardActiveBg else palette.cardBg)
                                .semantics { contentDescription = "观察热点 ${idx + 1} ${point.name}" }
                                .clickable(role = Role.Button) { onFocusHotspot(point) }
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (isCurrent) palette.accent else palette.badgeBg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "${idx + 1}",
                                        color = if (isCurrent) palette.accentContent else palette.badgeText,
                                        style = PicoTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                GalleryText(point.name, palette, emphasis = true)
                            }
                            GalleryText(point.note, palette, muted = !isCurrent)
                        }
                    }
                } else {
                    GalleryText("此作品为扩展藏品目录，可在中屏进行高清缩放与自由细读。", palette, muted = true)
                }

                if (inspected.evidence.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    GalleryText("关联物证（点击进入卷帘/叠加比对）", palette, emphasis = true)
                    inspected.evidence.forEach { ev ->
                        EvidencePreviewCard(
                            evidence = ev,
                            isSelected = false,
                            palette = palette,
                            onSelect = { onSelectEvidence(ev) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineCenterList(
    selected: Int,
    palette: CuratorPalette,
    onSelect: (Int) -> Unit,
    onOpenWork: (Artwork) -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GalleryText("生平七阶段十三节点", palette, emphasis = true, modifier = Modifier.weight(1.45f))
            GalleryText("阶段挂接核心画作", palette, emphasis = true, modifier = Modifier.weight(1f))
        }
        var lastPhase = -1
        lifeEvents.forEachIndexed { index, event ->
            if (event.phase != lastPhase) {
                val phase = phases[event.phase]
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = if (lastPhase == -1) 2.dp else 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CuratorBadge("0${event.phase + 1}", palette)
                    GalleryText("${phase.name} · ${phase.period} · ${phase.city}", palette, emphasis = true)
                }
                lastPhase = event.phase
            }
            val isCurrent = index == selected
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1.45f)
                        .clip(RoundedCornerShape(12.dp))
                        .spatialHoverEffect()
                        .background(if (isCurrent) palette.accent else palette.cardBg)
                        .semantics { contentDescription = "${event.date} ${event.title}" }
                        .clickable(role = Role.Button) { onSelect(index) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        event.date,
                        color = if (isCurrent) palette.accentContent else palette.title,
                        style = PicoTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        event.title,
                        color = if (isCurrent) palette.accentContent else palette.text,
                        style = PicoTheme.typography.bodyMedium,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
                val eventWork = coreWorks.firstOrNull { it.id == event.art }
                Box(Modifier.weight(1f)) {
                    if (eventWork != null) {
                        Button(
                            onClick = { onSelect(index); onOpenWork(eventWork) },
                            colors = primaryActionColors(palette),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("细读《${eventWork.name}》", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteMap(
    active: Int,
    palette: CuratorPalette,
    onPhase: (Int) -> Unit,
) {
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(216.dp).clip(RoundedCornerShape(14.dp)).background(palette.mapSea),
    ) {
        val nodeSize = 34.dp
        Canvas(Modifier.fillMaxSize()) {
            val coast = Path().apply {
                moveTo(size.width * .05f, size.height * .56f)
                lineTo(size.width * .28f, size.height * .53f)
                lineTo(size.width * .43f, size.height * .45f)
                lineTo(size.width * .59f, size.height * .50f)
                lineTo(size.width * .66f, size.height * .62f)
                lineTo(size.width * .73f, size.height * .68f)
                lineTo(size.width * .77f, size.height * .91f)
                lineTo(size.width * .91f, size.height)
                lineTo(size.width, size.height)
                lineTo(size.width, 0f)
                lineTo(0f, 0f)
                lineTo(0f, size.height * .56f)
                close()
            }
            drawPath(coast, palette.mapLand.copy(alpha = .78f))
            val dash = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))
            phases.zipWithNext().forEach { (a, b) ->
                drawLine(
                    Gold,
                    Offset(a.x * size.width, a.y * size.height),
                    Offset(b.x * size.width, b.y * size.height),
                    2.dp.toPx(),
                    pathEffect = dash,
                )
            }
            val point = phases[active]
            val center = Offset(point.x * size.width, point.y * size.height)
            drawCircle(GoldBright.copy(alpha = .28f), 26.dp.toPx(), center)
            drawCircle(Gold.copy(alpha = .55f), 19.dp.toPx(), center)
        }
        GalleryText("法国 · 昂布瓦斯", palette, muted = true, modifier = Modifier.padding(10.dp))
        GalleryText("意大利", palette, muted = true, modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp))
        phases.forEachIndexed { index, phase ->
            val isActive = index == active
            Box(
                Modifier
                    .padding(
                        start = (maxWidth * phase.x - nodeSize / 2).coerceAtLeast(0.dp),
                        top = (maxHeight * phase.y - nodeSize / 2).coerceAtLeast(0.dp),
                    )
                    .size(nodeSize)
                    .clip(CircleShape)
                    .spatialHoverEffect()
                    .background(if (isActive) palette.accent else palette.cardActiveBg)
                    .semantics { contentDescription = "阶段 ${index + 1} ${phase.city}" }
                    .clickable(role = Role.Button) { onPhase(index) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "${index + 1}",
                    color = if (isActive) palette.accentContent else palette.text,
                    style = PicoTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
