package com.interactimuse.spatial.content.leonardo

import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Slider
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.gesture.detectSpatialTransformGesture
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal enum class CompareMode(val label: String) {
    Curtain("卷帘对比"),
    Overlay("透明叠加"),
    SideBySide("并置对照"),
}

internal enum class CollectionFilter(val label: String) {
    All("全部 20 件"),
    Core("核心细读 6 件"),
    Extended("合作与存疑"),
}

internal data class ArtImage(
    val bitmap: ImageBitmap? = null,
    val loading: Boolean = true,
    val sourceWidth: Int = 0,
    val sourceHeight: Int = 0,
)

@Composable
internal fun artImage(id: String, maxEdge: Int): ArtImage {
    val assets = LocalContext.current.assets
    return produceState(ArtImage(), id, maxEdge) {
        value = ArtImage()
        value = withContext(Dispatchers.IO) {
            try {
                val path = "leonardo/$id.jpg"
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                assets.open(path).use { BitmapFactory.decodeStream(it, null, bounds) }
                val size = maxOf(bounds.outWidth, bounds.outHeight)
                var sample = 1
                while (size / sample > maxEdge) sample *= 2
                val options = BitmapFactory.Options().apply { inSampleSize = sample }
                val bitmap = assets.open(path).use { BitmapFactory.decodeStream(it, null, options) }
                ArtImage(bitmap?.asImageBitmap(), false, bounds.outWidth, bounds.outHeight)
            } catch (error: java.io.IOException) {
                Log.w("LeonardoGallery", "Image unavailable: $id", error)
                ArtImage(loading = false)
            }
        }
    }.value
}

internal data class ImagePose(
    val scale: Float = 1f,
    val x: Float = 0f,
    val y: Float = 0f,
    val rotation: Float = 0f,
) {
    fun change(zoom: Float = 1f, dx: Float = 0f, dy: Float = 0f, turn: Float = 0f) =
        ImagePose(
            (scale * zoom).coerceIn(.35f, 10f),
            (x + dx).coerceIn(-2f, 2f),
            (y + dy).coerceIn(-2f, 2f),
            (rotation + turn) % 360,
        )

    companion object {
        fun focus(hotspot: Hotspot, image: ImageBitmap?, viewport: IntSize): ImagePose {
            if (image == null || viewport.width == 0 || viewport.height == 0) return ImagePose(3.5f)
            val point = fittedPoint(image, viewport, hotspot.x to hotspot.y)
            return ImagePose(3.5f, -point.x * 3.5f / viewport.width, -point.y * 3.5f / viewport.height)
        }
    }
}

private fun fittedPoint(image: ImageBitmap, viewport: IntSize, point: Pair<Float, Float>): Offset {
    val factor = minOf(viewport.width.toFloat() / image.width, viewport.height.toFloat() / image.height)
    return Offset((point.first - .5f) * image.width * factor, (point.second - .5f) * image.height * factor)
}

internal fun alignEyeLine(
    painting: ImageBitmap,
    reference: ImageBitmap,
    viewport: IntSize,
    eyes: List<Pair<Float, Float>>,
    referenceEyes: List<Pair<Float, Float>>,
): ImagePose {
    val first = fittedPoint(painting, viewport, eyes[0])
    val sketchFirst = fittedPoint(reference, viewport, referenceEyes[0])
    val baseline = fittedPoint(painting, viewport, eyes[1]) - first
    val sketchBaseline = fittedPoint(reference, viewport, referenceEyes[1]) - sketchFirst
    val zoom = (baseline.getDistance() / sketchBaseline.getDistance()).coerceIn(.35f, 10f)
    val angle = atan2(baseline.y, baseline.x) - atan2(sketchBaseline.y, sketchBaseline.x)
    val rotated = Offset(
        sketchFirst.x * cos(angle) - sketchFirst.y * sin(angle),
        sketchFirst.x * sin(angle) + sketchFirst.y * cos(angle),
    )
    val move = first - rotated * zoom
    return ImagePose(zoom, move.x / viewport.width, move.y / viewport.height, angle * (180 / Math.PI).toFloat())
}

@Composable
private fun rememberDisplayPose(target: ImagePose, animateCamera: Boolean): ImagePose {
    val spec = tween<Float>(durationMillis = if (animateCamera) 500 else 0, easing = FastOutSlowInEasing)
    val scale by animateFloatAsState(target.scale, spec, label = "poseScale")
    val x by animateFloatAsState(target.x, spec, label = "poseX")
    val y by animateFloatAsState(target.y, spec, label = "poseY")
    val rot by animateFloatAsState(target.rotation, spec, label = "poseRot")
    return if (animateCamera) ImagePose(scale, x, y, rot) else target
}

@Composable
internal fun PaintingPage(
    work: Artwork,
    pose: ImagePose,
    animateCamera: Boolean,
    hotspot: Hotspot?,
    palette: CuratorPalette,
    onPoseChange: (ImagePose, Boolean) -> Unit,
    onViewportChanged: (IntSize, ImageBitmap?) -> Unit,
    onOpenCompare: () -> Unit,
) {
    val image = artImage(work.id, 3600)
    val displayPose = rememberDisplayPose(pose, animateCamera)
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    onViewportChanged(viewport, image.bitmap)

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.fillMaxWidth().weight(1f)) {
            ArtViewport(
                modifier = Modifier.fillMaxSize().onSizeChanged { viewport = it },
                primary = image,
                primaryName = work.name,
                primaryPose = displayPose,
                detailId = work.id,
                markers = work.hotspots,
                currentMarker = hotspot,
                palette = palette,
                onTransform = { zoom, x, y, turn ->
                    onPoseChange(pose.change(zoom, x, y, turn), false)
                },
            )
            // Floating caption badge at top-left of canvas
            Row(
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CuratorBadge("${work.name} · ${(displayPose.scale * 100).roundToInt()}%", palette)
                hotspot?.let {
                    CuratorBadge("聚焦：${it.name}", palette)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PoseControls(
                pose = pose,
                palette = palette,
                onPose = { next, animate -> onPoseChange(next, animate) },
            )
            if (work.evidence.isNotEmpty()) {
                Button(
                    onClick = onOpenCompare,
                    colors = primaryActionColors(palette),
                ) { Text("进入物证比对 →") }
            }
        }
    }
}

@Composable
internal fun EvidencePage(
    work: Artwork,
    evidence: Evidence,
    mode: CompareMode,
    showGuides: Boolean,
    opacity: Float,
    curtainSplit: Float,
    pose: ImagePose,
    animateCamera: Boolean,
    palette: CuratorPalette,
    onWorkChanged: (Artwork) -> Unit,
    onModeChanged: (CompareMode) -> Unit,
    onOpacityChanged: (Float) -> Unit,
    onCurtainSplitChanged: (Float) -> Unit,
    onPoseChanged: (ImagePose, Boolean) -> Unit,
    onViewportChanged: (IntSize, ImageBitmap?, ImageBitmap?) -> Unit,
) {
    val painting = artImage(work.id, 3600)
    val reference = artImage(evidence.id, 3600)
    val displayPose = rememberDisplayPose(pose, animateCamera)
    var overlayViewport by remember { mutableStateOf(IntSize.Zero) }
    onViewportChanged(overlayViewport, painting.bitmap, reference.bitmap)

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Artwork quick-selector bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                coreWorks.forEach { item ->
                    CuratorTabChip(
                        label = item.name,
                        isSelected = work.id == item.id,
                        palette = palette,
                        onClick = { onWorkChanged(item) },
                    )
                }
            }
        }

        // Main comparison canvas
        Box(Modifier.fillMaxWidth().weight(1f)) {
            when (mode) {
                CompareMode.Curtain -> {
                    CurtainCompareViewport(
                        modifier = Modifier.fillMaxSize().onSizeChanged { overlayViewport = it },
                        primary = painting,
                        primaryName = work.name,
                        primaryGuide = if (showGuides) work.guide else emptyList(),
                        secondary = reference,
                        secondaryName = evidence.name,
                        secondaryPose = displayPose,
                        secondaryGuide = if (showGuides) evidence.guide else emptyList(),
                        splitRatio = curtainSplit,
                        palette = palette,
                        onSplitChange = onCurtainSplitChanged,
                        onTransform = { zoom, x, y, turn ->
                            onPoseChanged(pose.change(zoom, x, y, turn), false)
                        },
                    )
                }
                CompareMode.Overlay -> {
                    ArtViewport(
                        modifier = Modifier.fillMaxSize().onSizeChanged { overlayViewport = it },
                        primary = painting,
                        primaryName = work.name,
                        primaryGuide = if (showGuides) work.guide else emptyList(),
                        secondary = reference,
                        secondaryName = evidence.name,
                        secondaryPose = displayPose,
                        secondaryGuide = if (showGuides) evidence.guide else emptyList(),
                        opacity = opacity,
                        palette = palette,
                        onTransform = { zoom, x, y, turn ->
                            onPoseChanged(pose.change(zoom, x, y, turn), false)
                        },
                    )
                }
                CompareMode.SideBySide -> {
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            CuratorBadge("真迹 · ${work.name}", palette)
                            ArtViewport(
                                modifier = Modifier.fillMaxSize(),
                                primary = painting,
                                primaryName = work.name,
                                primaryGuide = if (showGuides) work.guide else emptyList(),
                                palette = palette,
                            )
                        }
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            CuratorBadge("${evidence.kind} · ${evidence.name}", palette)
                            ArtViewport(
                                modifier = Modifier.fillMaxSize(),
                                primary = reference,
                                primaryName = evidence.name,
                                primaryPose = displayPose,
                                primaryGuide = if (showGuides) evidence.guide else emptyList(),
                                palette = palette,
                                onTransform = { zoom, x, y, turn ->
                                    onPoseChanged(pose.change(zoom, x, y, turn), false)
                                },
                            )
                        }
                    }
                }
            }
        }

        // Clean two-row bottom toolbar (no overflow or cramped wrapping)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                CompareMode.entries.forEach { option ->
                    CuratorTabChip(
                        label = option.label,
                        isSelected = mode == option,
                        palette = palette,
                        onClick = { onModeChanged(option) },
                    )
                }
            }
            if (mode == CompareMode.Curtain) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GalleryText("卷帘 ${(curtainSplit * 100).roundToInt()}%", palette, muted = true)
                    Slider(
                        value = curtainSplit,
                        onValueChange = onCurtainSplitChanged,
                        valueRange = 0.05f..0.95f,
                        modifier = Modifier.width(200.dp),
                    )
                }
            } else if (mode == CompareMode.Overlay) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GalleryText("叠层 ${(opacity * 100).roundToInt()}%", palette, muted = true)
                    Slider(
                        value = opacity,
                        onValueChange = onOpacityChanged,
                        valueRange = 0.1f..0.95f,
                        modifier = Modifier.width(200.dp),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GalleryText("微调比对图", palette, muted = true)
            PoseControls(
                pose = pose,
                palette = palette,
                compact = true,
                onPose = { next, animate -> onPoseChanged(next, animate) },
            )
        }
    }
}

@Composable
private fun CurtainCompareViewport(
    modifier: Modifier,
    primary: ArtImage,
    primaryName: String,
    primaryGuide: List<Pair<Float, Float>>,
    secondary: ArtImage,
    secondaryName: String,
    secondaryPose: ImagePose,
    secondaryGuide: List<Pair<Float, Float>>,
    splitRatio: Float,
    palette: CuratorPalette,
    onSplitChange: (Float) -> Unit,
    onTransform: (Float, Float, Float, Float) -> Unit,
) {
    val context = LocalContext.current
    BoxWithConstraints(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.canvasBg)
            .clipToBounds()
            .pointerInput(primaryName, secondaryName, context) {
                detectSpatialTransformGesture(context) { value ->
                    onTransform(
                        value.scaleValue,
                        value.dragAmount.x / size.width.coerceAtLeast(1),
                        value.dragAmount.y / size.height.coerceAtLeast(1),
                        value.rotation.toQuaternion().toEulerAngles().roll,
                    )
                }
            }
            .pointerInput(primaryName, secondaryName) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    val delta = dragAmount / size.width.coerceAtLeast(1)
                    onSplitChange((splitRatio + delta).coerceIn(0.05f, 0.95f))
                }
            },
    ) {
        val viewport = with(LocalDensity.current) { Offset(maxWidth.toPx(), maxHeight.toPx()) }
        val baseBitmap = primary.bitmap
        val refBitmap = secondary.bitmap

        if (baseBitmap == null) {
            GalleryText(
                if (primary.loading) "正在载入真迹图像" else "暂无可用图像",
                palette,
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            ArtworkLayer(baseBitmap, primaryName, ImagePose(), viewport, 1f, primaryGuide, Gold)
        }

        if (refBitmap != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        clipRect(left = size.width * splitRatio) {
                            this@drawWithContent.drawContent()
                        }
                    },
            ) {
                this@BoxWithConstraints.ArtworkLayer(refBitmap, secondaryName, secondaryPose, viewport, 1f, secondaryGuide, GoldBright)
            }
        }

        // Golden curtain divider line + draggable handle
        Canvas(Modifier.fillMaxSize()) {
            val splitX = size.width * splitRatio
            drawLine(
                color = GoldBright,
                start = Offset(splitX, 0f),
                end = Offset(splitX, size.height),
                strokeWidth = 3.dp.toPx(),
            )
            drawCircle(
                color = Gold,
                radius = 16.dp.toPx(),
                center = Offset(splitX, size.height / 2f),
            )
            drawCircle(
                color = PaperElevated,
                radius = 6.dp.toPx(),
                center = Offset(splitX, size.height / 2f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CuratorBadge("左侧：真迹 · $primaryName", palette)
            CuratorBadge("右侧：物证 · $secondaryName", palette)
        }
    }
}

@Composable
private fun PoseControls(
    pose: ImagePose,
    palette: CuratorPalette,
    compact: Boolean = false,
    onPose: (ImagePose, Boolean) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Button(onClick = { onPose(pose.change(zoom = .77f), true) }, colors = secondaryActionColors(palette)) {
            Text(if (compact) "−" else "缩小 −")
        }
        if (!compact) {
            GalleryText("${(pose.scale * 100).roundToInt()}%", palette, emphasis = true)
        }
        Button(onClick = { onPose(pose.change(zoom = 1.3f), true) }, colors = secondaryActionColors(palette)) {
            Text(if (compact) "＋" else "放大 ＋")
        }
        Button(onClick = { onPose(pose.change(turn = 15f), true) }, colors = secondaryActionColors(palette)) {
            Text("旋转")
        }
        if (compact) {
            Button(onClick = { onPose(pose.change(dx = -.025f), false) }, colors = secondaryActionColors(palette)) { Text("←") }
            Button(onClick = { onPose(pose.change(dx = .025f), false) }, colors = secondaryActionColors(palette)) { Text("→") }
            Button(onClick = { onPose(pose.change(dy = -.025f), false) }, colors = secondaryActionColors(palette)) { Text("↑") }
            Button(onClick = { onPose(pose.change(dy = .025f), false) }, colors = secondaryActionColors(palette)) { Text("↓") }
        }
        Button(onClick = { onPose(ImagePose(), true) }, colors = secondaryActionColors(palette)) {
            Text("复位")
        }
    }
}

@Composable
private fun ArtViewport(
    modifier: Modifier,
    primary: ArtImage,
    primaryName: String,
    primaryPose: ImagePose = ImagePose(),
    primaryGuide: List<Pair<Float, Float>> = emptyList(),
    secondary: ArtImage? = null,
    secondaryName: String = "",
    secondaryPose: ImagePose = ImagePose(),
    secondaryGuide: List<Pair<Float, Float>> = emptyList(),
    opacity: Float = 1f,
    markers: List<Hotspot> = emptyList(),
    currentMarker: Hotspot? = null,
    detailId: String? = null,
    palette: CuratorPalette,
    onTransform: ((Float, Float, Float, Float) -> Unit)? = null,
) {
    val context = LocalContext.current
    val input = if (onTransform == null) Modifier else {
        Modifier.pointerInput(primaryName, secondaryName, context) {
            detectSpatialTransformGesture(context) { value ->
                onTransform(
                    value.scaleValue,
                    value.dragAmount.x / size.width.coerceAtLeast(1),
                    value.dragAmount.y / size.height.coerceAtLeast(1),
                    value.rotation.toQuaternion().toEulerAngles().roll,
                )
            }
        }.pointerInput(primaryName, secondaryName) {
            detectTransformGestures { _, pan, zoom, turn ->
                if (zoom != 1f || turn != 0f || pan != Offset.Zero) {
                    onTransform(zoom, pan.x / size.width.coerceAtLeast(1), pan.y / size.height.coerceAtLeast(1), turn)
                }
            }
        }
    }
    BoxWithConstraints(modifier.clip(RoundedCornerShape(12.dp)).background(palette.canvasBg).clipToBounds().then(input)) {
        val viewport = with(LocalDensity.current) { Offset(maxWidth.toPx(), maxHeight.toPx()) }
        val bitmap = primary.bitmap
        if (bitmap == null) {
            GalleryText(
                if (primary.loading) "正在载入高清画作…" else "暂无可用图像",
                palette,
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            ArtworkLayer(
                bitmap, primaryName, primaryPose, viewport, 1f, primaryGuide, Gold, markers, currentMarker,
                detailId, primary.sourceWidth, primary.sourceHeight,
            )
        }
        if (secondary != null) {
            secondary.bitmap?.let {
                ArtworkLayer(it, secondaryName, secondaryPose, viewport, opacity, secondaryGuide, GoldBright)
            } ?: GalleryText(
                if (secondary.loading) "正在载入比对物证…" else "暂无比对图像",
                palette,
                modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
            )
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxWithConstraintsScope.ArtworkLayer(
    bitmap: ImageBitmap,
    name: String,
    pose: ImagePose,
    viewport: Offset,
    opacity: Float,
    guide: List<Pair<Float, Float>>,
    guideColor: Color,
    markers: List<Hotspot> = emptyList(),
    currentMarker: Hotspot? = null,
    detailId: String? = null,
    sourceWidth: Int = 0,
    sourceHeight: Int = 0,
) {
    val ratio = bitmap.width.toFloat() / bitmap.height
    val width = minOf(maxWidth, maxHeight * ratio)
    val height = width / ratio
    val displaySize = with(LocalDensity.current) { Offset(width.toPx(), height.toPx()) }
    val region = if (pose.scale >= 2.5f && sourceWidth > bitmap.width) {
        visibleSourceRegion(
            viewport, displaySize, sourceWidth, sourceHeight, pose.scale,
            Offset(pose.x * viewport.x, pose.y * viewport.y), pose.rotation,
        )
    } else {
        null
    }
    val tile = detailId?.let { detailTile(it, region) }
    Box(
        Modifier.align(Alignment.Center).width(width).height(height)
            .graphicsLayer {
                scaleX = pose.scale
                scaleY = pose.scale
                translationX = pose.x * viewport.x
                translationY = pose.y * viewport.y
                rotationZ = pose.rotation
                alpha = opacity
            },
    ) {
        Image(bitmap, contentDescription = name, modifier = Modifier.fillMaxSize())
        tile?.let {
            Image(
                it.bitmap,
                contentDescription = null,
                modifier = Modifier
                    .offset(width * (it.pixels.left.toFloat() / sourceWidth), height * (it.pixels.top.toFloat() / sourceHeight))
                    .size(width * (it.pixels.width().toFloat() / sourceWidth), height * (it.pixels.height().toFloat() / sourceHeight)),
            )
        }
        if (guide.isNotEmpty() || markers.isNotEmpty()) {
            Canvas(Modifier.fillMaxSize()) {
                guide.zipWithNext().forEach { (a, b) ->
                    drawLine(
                        guideColor,
                        Offset(a.first * size.width, a.second * size.height),
                        Offset(b.first * size.width, b.second * size.height),
                        2.5.dp.toPx(),
                    )
                }
                markers.forEach { marker ->
                    val center = Offset(marker.x * size.width, marker.y * size.height)
                    val isCurrent = marker == currentMarker
                    val outerRadius = (if (isCurrent) 11.dp else 6.dp).toPx() / pose.scale
                    val innerRadius = (if (isCurrent) 4.dp else 2.5.dp).toPx() / pose.scale
                    drawCircle(
                        color = if (isCurrent) GoldBright else Gold,
                        radius = outerRadius,
                        center = center,
                        style = Stroke(2.dp.toPx() / pose.scale),
                    )
                    drawCircle(
                        color = if (isCurrent) PaperElevated else Gold.copy(alpha = 0.85f),
                        radius = innerRadius,
                        center = center,
                    )
                }
            }
        }
    }
}

@Composable
internal fun CollectionPage(
    palette: CuratorPalette,
    onOpenWork: (Artwork) -> Unit,
) {
    var filter by remember { mutableStateOf(CollectionFilter.All) }
    val coreIds = remember { coreWorks.map { it.id }.toSet() }
    val filtered = when (filter) {
        CollectionFilter.All -> allWorks
        CollectionFilter.Core -> coreWorks
        CollectionFilter.Extended -> allWorks.filter { it.id !in coreIds }
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GalleryText("收录 20 件达芬奇作品与版本，点击卡片进入真迹细读。", palette, muted = true)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CollectionFilter.entries.forEach { option ->
                    CuratorTabChip(
                        label = option.label,
                        isSelected = filter == option,
                        palette = palette,
                        onClick = { filter = option },
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            repeat(3) { lane ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    filtered.filterIndexed { index, _ -> index % 3 == lane }.forEach { work ->
                        CollectionTile(work, work.id in coreIds, palette) { onOpenWork(work) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionTile(
    work: Artwork,
    isCore: Boolean,
    palette: CuratorPalette,
    onOpen: () -> Unit,
) {
    val image = artImage(work.id, 520)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .spatialHoverEffect()
            .background(palette.cardBg)
            .semantics { contentDescription = "打开作品《${work.name}》" }
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val bitmap = image.bitmap
        if (bitmap != null) {
            Image(
                bitmap,
                contentDescription = work.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .aspectRatio((bitmap.width.toFloat() / bitmap.height).coerceIn(.7f, 2.2f)),
            )
        } else {
            Box(
                Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(8.dp)).background(palette.canvasBg),
                contentAlignment = Alignment.Center,
            ) {
                GalleryText(if (image.loading) "载入中…" else "暂无缩略图", palette, muted = true)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GalleryText(work.name, palette, emphasis = true, maxLines = 1, modifier = Modifier.weight(1f))
            if (isCore) {
                Spacer(Modifier.width(6.dp))
                CuratorBadge("热点细读", palette)
            }
        }
        GalleryText(work.catalog, palette, muted = true, maxLines = 2)
    }
}

@Composable
internal fun StationArtwork(work: Artwork, palette: CuratorPalette, onOpen: () -> Unit) {
    val image = artImage(work.id, 360)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .spatialHoverEffect()
            .background(palette.cardActiveBg)
            .semantics { contentDescription = "展牌作品：${work.name}" }
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        image.bitmap?.let { bitmap ->
            Image(
                bitmap,
                contentDescription = work.name,
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(6.dp)),
            )
        }
        Column(Modifier.width(96.dp)) {
            GalleryText(work.name, palette, emphasis = true, maxLines = 1)
            GalleryText("点击细读", palette, muted = true, maxLines = 1)
        }
    }
}

@Composable
internal fun EvidencePreviewCard(
    evidence: Evidence,
    isSelected: Boolean,
    palette: CuratorPalette,
    onSelect: () -> Unit,
) {
    val thumb = artImage(evidence.id, 280)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .spatialHoverEffect()
            .background(if (isSelected) palette.cardActiveBg else palette.cardBg)
            .semantics { contentDescription = "物证 ${evidence.kind} ${evidence.name}" }
            .clickable(role = Role.Button, onClick = onSelect)
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        thumb.bitmap?.let { bmp ->
            Image(
                bmp,
                contentDescription = evidence.name,
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)),
            )
        } ?: Box(
            Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)).background(palette.canvasBg),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(palette.accent))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            CuratorBadge(evidence.kind, palette)
            GalleryText(evidence.name, palette, emphasis = isSelected, maxLines = 2)
        }
    }
}
