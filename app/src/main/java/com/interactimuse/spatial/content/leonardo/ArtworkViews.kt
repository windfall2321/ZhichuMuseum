package com.interactimuse.spatial.content.leonardo

import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.gesture.detectSpatialTransformGesture
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

// 1:1 Data model extracted from the HTML prototype `var D = { ... }`
internal enum class ExhibitionTab(val title: String) {
    Life("生平时间线"),
    Auth("真迹解读"),
    Cmp("论证比对"),
}

internal data class MonaTimelineEvent(
    val year: String,
    val shortYear: String,
    val title: String,
    val shortDesc: String,
    val longDesc: String,
)

internal val monaTimelineEvents = listOf(
    MonaTimelineEvent(
        year = "1452",
        shortYear = "1452",
        title = "出生",
        shortDesc = "托斯卡纳的芬奇镇。",
        longDesc = "列奥纳多·达·芬奇出生于托斯卡纳的芬奇镇。",
    ),
    MonaTimelineEvent(
        year = "约1469",
        shortYear = "1469",
        title = "学徒",
        shortDesc = "入韦罗基奥工坊。",
        longDesc = "进入佛罗伦萨韦罗基奥的工坊，学习绘画与雕塑。",
    ),
    MonaTimelineEvent(
        year = "约1503",
        shortYear = "1503",
        title = "开笔",
        shortDesc = "开始创作，多年修改。",
        longDesc = "开始创作《蒙娜丽莎》，此后多年反复修改，终身带在身边。",
    ),
    MonaTimelineEvent(
        year = "1519",
        shortYear = "1519",
        title = "逝世",
        shortDesc = "逝于昂布瓦斯。",
        longDesc = "在法国昂布瓦斯去世，《蒙娜丽莎》后入藏卢浮宫。",
    ),
)

internal data class MonaHotspot(
    val key: String,
    val name: String,
    val shortDesc: String,
    val longDesc: String,
    val xPercent: Float,
    val yPercent: Float,
)

internal val monaHotspots = listOf(
    MonaHotspot(
        key = "smile",
        name = "嘴角渐隐法",
        shortDesc = "轮廓融进阴影，没有清晰边线。",
        longDesc = "嘴角与眼角的轮廓被层层薄涂的半透明颜料融进阴影，没有清晰的边线，所以表情会随视线微妙变化。",
        xPercent = 0.45f,
        yPercent = 0.31f,
    ),
    MonaHotspot(
        key = "hands",
        name = "交叠双手",
        shortDesc = "右手搭左手，构成金字塔构图。",
        longDesc = "右手轻搭在左手上，身体与手构成稳定的金字塔式构图，让画面重心落在人物中央。",
        xPercent = 0.48f,
        yPercent = 0.76f,
    ),
    MonaHotspot(
        key = "land",
        name = "背景风景",
        shortDesc = "远景偏蓝偏淡，衬出人物。",
        longDesc = "远景用偏蓝偏淡的色调表现空气的层次，使人物从深远的风景中被衬托出来。",
        xPercent = 0.84f,
        yPercent = 0.22f,
    ),
)

internal const val CompareShortSummary = "同为四分之三侧面肖像的两幅作品。"
internal const val CompareLongSummary = "《吉内薇拉·班琪》约1474—1478年，背景是杜松丛，轮廓更清晰，可见早期风格。"

internal data class FocusSummary(
    val title: String,
    val meta: String,
    val shortDesc: String,
    val longDesc: String,
    val category: String,
)

internal fun resolveFocusSummary(
    tab: ExhibitionTab,
    eventIndex: Int,
    hotspot: MonaHotspot,
): FocusSummary =
    when (tab) {
        ExhibitionTab.Life -> {
            val ev = monaTimelineEvents[eventIndex.coerceIn(0, monaTimelineEvents.lastIndex)]
            FocusSummary(
                title = "${ev.year} · ${ev.title}",
                meta = "达·芬奇生平",
                shortDesc = ev.shortDesc,
                longDesc = ev.longDesc,
                category = "生平时间线",
            )
        }
        ExhibitionTab.Cmp -> FocusSummary(
            title = "论证比对",
            meta = "蒙娜丽莎 与 吉内薇拉·班琪",
            shortDesc = CompareShortSummary,
            longDesc = CompareLongSummary,
            category = "论证比对",
        )
        ExhibitionTab.Auth -> FocusSummary(
            title = hotspot.name,
            meta = "蒙娜丽莎 · 约1503年起 · 卢浮宫",
            shortDesc = hotspot.shortDesc,
            longDesc = hotspot.longDesc,
            category = "真迹解读",
        )
    }

internal data class ArtImage(
    val bitmap: ImageBitmap? = null,
    val loading: Boolean = true,
)

@Composable
internal fun rememberArtBitmap(id: String, maxEdge: Int): ArtImage {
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
                ArtImage(bitmap?.asImageBitmap(), loading = false)
            } catch (error: java.io.IOException) {
                Log.w("MonaHall", "Image unavailable: $id", error)
                ArtImage(loading = false)
            }
        }
    }.value
}

/**
 * Center framed artwork panel with gentle breathing hotspot rings, smooth focal zoom/rotate,
 * and interactive curtain comparison with Ginevra de' Benci when `tab == Cmp`.
 */
@Composable
internal fun MonaArtworkBoard(
    tab: ExhibitionTab,
    activeHotspot: MonaHotspot,
    zoom: Float,
    rotationDeg: Float,
    curtainSplit: Float,
    onSelectHotspot: (MonaHotspot) -> Unit,
    onGestureZoomRotate: (Float, Float) -> Unit,
    onCurtainChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val mona = rememberArtBitmap("mona", 2800)
    val ginevra = rememberArtBitmap("ginevra", 2200)

    val animSpec = tween<Float>(durationMillis = 420, easing = FastOutSlowInEasing)
    val smoothZoom by animateFloatAsState(zoom, animSpec, label = "monaZoom")
    val smoothRot by animateFloatAsState(rotationDeg, animSpec, label = "monaRot")
    val smoothOx by animateFloatAsState(activeHotspot.xPercent, animSpec, label = "monaOx")
    val smoothOy by animateFloatAsState(activeHotspot.yPercent, animSpec, label = "monaOy")

    val pulseTransition = rememberInfiniteTransition(label = "hotspotPulse")
    val pulseFactor by pulseTransition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseFactor",
    )

    Box(
        modifier = modifier
            .background(Bark)
            .padding(7.dp)
            .clipToBounds()
            .pointerInput(tab, context) {
                detectSpatialTransformGesture(context) { value ->
                    onGestureZoomRotate(
                        value.scaleValue,
                        value.rotation.toQuaternion().toEulerAngles().roll,
                    )
                }
            }
            .pointerInput(tab) {
                if (tab == ExhibitionTab.Cmp) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        val delta = dragAmount / size.width.coerceAtLeast(1)
                        onCurtainChange((curtainSplit + delta).coerceIn(0.12f, 0.88f))
                    }
                } else {
                    detectTransformGestures { _, _, gestureZoom, turn ->
                        if (gestureZoom != 1f || turn != 0f) {
                            onGestureZoomRotate(gestureZoom, turn)
                        }
                    }
                }
            },
    ) {
        val monaBmp = mona.bitmap
        if (monaBmp == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (mona.loading) "正在载入《蒙娜丽莎》…" else "画作暂不可用",
                    color = CreamOnBark,
                    style = PicoTheme.typography.bodyLarge,
                )
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(smoothOx, smoothOy)
                        scaleX = smoothZoom
                        scaleY = smoothZoom
                        rotationZ = smoothRot
                    },
            ) {
                Image(
                    bitmap = monaBmp,
                    contentDescription = "《蒙娜丽莎》真迹画作",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )

                if (tab == ExhibitionTab.Cmp && ginevra.bitmap != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                clipRect(left = size.width * curtainSplit) {
                                    this@drawWithContent.drawContent()
                                }
                            },
                    ) {
                        Image(
                            bitmap = ginevra.bitmap,
                            contentDescription = "《吉内薇拉·班琪》对照画作",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Canvas(Modifier.fillMaxSize()) {
                        val sx = size.width * curtainSplit
                        drawLine(
                            color = GlassWhiteStroke,
                            start = Offset(sx, 0f),
                            end = Offset(sx, size.height),
                            strokeWidth = 2.4.dp.toPx() / smoothZoom,
                        )
                        drawCircle(
                            color = MeadowGreen,
                            radius = 12.dp.toPx() / smoothZoom,
                            center = Offset(sx, size.height * 0.5f),
                        )
                        drawCircle(
                            color = GlassWhiteStroke,
                            radius = 12.dp.toPx() / smoothZoom,
                            center = Offset(sx, size.height * 0.5f),
                            style = Stroke(width = 1.8.dp.toPx() / smoothZoom),
                        )
                    }
                }

                if (tab != ExhibitionTab.Cmp) {
                    val markerSize = 32.dp
                    monaHotspots.forEach { spot ->
                        val isActive = tab == ExhibitionTab.Auth && spot.key == activeHotspot.key
                        Box(
                            modifier = Modifier
                                .offset(
                                    x = maxWidth * spot.xPercent - markerSize / 2,
                                    y = maxHeight * spot.yPercent - markerSize / 2,
                                )
                                .size(markerSize)
                                .clip(CircleShape)
                                .spatialHoverEffect()
                                .semantics { contentDescription = "热点：${spot.name}" }
                                .clickable(role = Role.Button) { onSelectHotspot(spot) }
                                .drawWithContent {
                                    val r = (size.minDimension / 2f) * (if (isActive) pulseFactor.coerceAtMost(1.0f) else 0.88f)
                                    drawCircle(
                                        color = if (isActive) HotspotRingActive else HotspotRingIdle,
                                        radius = r,
                                    )
                                    drawCircle(
                                        color = if (isActive) GlassWhiteStroke else HotspotDotLight,
                                        radius = r - 1.5.dp.toPx(),
                                        style = Stroke(width = 2.dp.toPx()),
                                    )
                                    drawCircle(
                                        color = HotspotDotLight,
                                        radius = 4.dp.toPx(),
                                    )
                                },
                        )
                    }
                }
            }

            if (tab == ExhibitionTab.Cmp) {
                Row(
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        Modifier.clip(CircleShape).background(BarkPillIdle).padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text("蒙娜丽莎", color = CreamOnBark, style = PicoTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        Modifier.clip(CircleShape).background(BarkPillIdle).padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text("吉内薇拉·班琪", color = CreamOnBark, style = PicoTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/**
 * Cropped focal detail window matching HTML `.thumb` & `.sq` with enlarged percentage badge.
 */
@Composable
internal fun CroppedDetailWindow(
    artworkId: String,
    focusX: Float,
    focusY: Float,
    magnification: Float,
    badgeText: String? = null,
    cornerRadiusDp: Float = 12f,
    modifier: Modifier = Modifier,
) {
    val art = rememberArtBitmap(artworkId, 1600)
    val shape = RoundedCornerShape(cornerRadiusDp.dp)

    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .background(BarkPillIdle)
            .clipToBounds()
            .drawWithContent {
                drawContent()
                val sw = 1.5.dp.toPx()
                val cr = CornerRadius(cornerRadiusDp.dp.toPx(), cornerRadiusDp.dp.toPx())
                drawRoundRect(
                    color = GlassWhiteStroke,
                    topLeft = Offset(sw / 2f, sw / 2f),
                    size = Size(
                        (size.width - sw).coerceAtLeast(0f),
                        (size.height - sw).coerceAtLeast(0f),
                    ),
                    cornerRadius = cr,
                    style = Stroke(width = sw),
                )
            },
    ) {
        val bmp = art.bitmap
        if (bmp != null) {
            val px = ((focusX - 0.16f) / 0.68f).coerceIn(0f, 1f)
            val py = focusY.coerceIn(0f, 1f)
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(px, py)
                        scaleX = magnification
                        scaleY = magnification
                    },
            )
        }
        if (badgeText != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .clip(CircleShape)
                    .background(BarkPillIdle)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = badgeText,
                    color = CreamOnBark,
                    style = PicoTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

internal fun formatZoomPercent(zoom: Float): String = "${(zoom * 100f).roundToInt()}%"
