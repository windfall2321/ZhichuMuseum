package com.interactimuse.spatial.content.leonardo

import android.util.Log
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import com.pico.spatial.core.ecs.AccessibilityComponent
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.DirectionalLightComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.PointLightComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import kotlin.math.cos
import kotlin.math.sin

private const val GalleryWidth = 8.2f
private const val GalleryHeight = 3.8f
private const val PaintingRadius = 3.55f
private const val PaintingHeight = 2.02f

internal data class PaintingAspect(val width: Float, val height: Float)

private val paintingSizes = mapOf(
    "annunciation" to PaintingAspect(1.26f, 0.62f),
    "ginevra" to PaintingAspect(0.76f, 0.78f),
    "rocks" to PaintingAspect(0.74f, 1.18f),
    "mona" to PaintingAspect(0.72f, 1.04f),
    "anne" to PaintingAspect(0.84f, 1.08f),
    "john" to PaintingAspect(0.72f, 0.96f),
)

internal data class FramedMasterpiece(
    val work: Artwork,
    val phaseIndex: Int,
    val eventIndex: Int,
    val angle: Float,
    val root: Entity,
    val hitTarget: Entity,
    val spotlight: PointLightComponent,
    val halo: Entity,
) {
    private var highlightAmount = 0f

    suspend fun setHighlighted(active: Boolean) {
        val target = if (active) 1f else 0f
        if (target == highlightAmount) return
        hitTarget.components[AccessibilityComponent::class.java]?.value =
            if (active) "聚光点亮中 · 点击细读" else "点击细读《${work.name}》"
        halo.enabled = true
        animate(highlightAmount, target, animationSpec = tween(if (active) 480 else 240)) { v, _ ->
            highlightAmount = v
            spotlight.intensity = 1600f + 4200f * v
            val r = PaintingRadius - 0.14f * v
            val rad = angle * (Math.PI / 180).toFloat()
            root.components[TransformComponent::class.java]?.setPosition(
                Vector3(sin(rad) * r, PaintingHeight + 0.04f * v, -cos(rad) * r),
            )
            halo.components[TransformComponent::class.java]?.apply {
                setScaleVector(Vector3(0.86f + 0.14f * v))
                setEulerAngles(EulerAngles(0f, 0f, 10f * v))
            }
        }
        halo.enabled = active
    }
}

internal class LeonardoGalleryRoom(
    val root: Entity,
    val paintings: List<FramedMasterpiece>,
    private val wallMat: UnlitMaterial,
    private val floorMat: UnlitMaterial,
    private val ceilingMat: UnlitMaterial,
    private val trimMat: UnlitMaterial,
    private val brassMat: UnlitMaterial,
    private val coveLightMat: UnlitMaterial,
    private val ambientLight: DirectionalLightComponent,
    private val roseTexture: TextureResource?,
    private val sandstoneTexture: TextureResource?,
) {
    fun applyAtmosphere(atmosphere: GalleryAtmosphere) {
        when (atmosphere) {
            GalleryAtmosphere.RenaissanceDark -> {
                wallMat.setBaseColor(Color4(0.14f, 0.13f, 0.13f, 1f))
                floorMat.setBaseColor(Color4(0.11f, 0.10f, 0.095f, 1f))
                ceilingMat.setBaseColor(Color4(0.09f, 0.085f, 0.085f, 1f))
                trimMat.setBaseColor(Color4(0.24f, 0.17f, 0.12f, 1f))
                brassMat.setBaseColor(Color4(0.80f, 0.62f, 0.34f, 1f))
                coveLightMat.setBaseColor(Color4(0.95f, 0.78f, 0.48f, 1f))
                ambientLight.intensity = 1350f
            }
            GalleryAtmosphere.WarmSandstone -> {
                if (roseTexture != null) {
                    wallMat.setBaseColorTexture(roseTexture)
                    wallMat.setBaseColor(Color4(0.96f, 0.90f, 0.87f, 1f))
                } else {
                    wallMat.setBaseColor(Color4(0.88f, 0.77f, 0.72f, 1f))
                }
                if (sandstoneTexture != null) {
                    floorMat.setBaseColorTexture(sandstoneTexture)
                    ceilingMat.setBaseColorTexture(sandstoneTexture)
                    floorMat.setBaseColor(Color4(0.95f, 0.92f, 0.86f, 1f))
                    ceilingMat.setBaseColor(Color4(0.96f, 0.94f, 0.90f, 1f))
                } else {
                    floorMat.setBaseColor(Color4(0.87f, 0.82f, 0.74f, 1f))
                    ceilingMat.setBaseColor(Color4(0.92f, 0.88f, 0.82f, 1f))
                }
                trimMat.setBaseColor(Color4(0.62f, 0.44f, 0.29f, 1f))
                brassMat.setBaseColor(Color4(0.82f, 0.62f, 0.38f, 1f))
                coveLightMat.setBaseColor(Color4(1f, 0.90f, 0.70f, 1f))
                ambientLight.intensity = 2100f
            }
        }
    }
}

internal fun buildLeonardoGalleryRoom(initialAtmosphere: GalleryAtmosphere): LeonardoGalleryRoom {
    val root = Entity()
    val roseTexture = runCatching { TextureResource.load("textures/rose-watercolor.png") }.getOrNull()
    val sandstoneTexture = runCatching { TextureResource.load("textures/sand-limestone.png") }.getOrNull()

    val wallMat = UnlitMaterial.create().apply { setApplyToneMapping(false) }
    val floorMat = UnlitMaterial.create().apply { setApplyToneMapping(false) }
    val ceilingMat = UnlitMaterial.create().apply { setApplyToneMapping(false) }
    val trimMat = UnlitMaterial.create().apply { setApplyToneMapping(false) }
    val brassMat = UnlitMaterial.create().apply { setApplyToneMapping(false) }
    val coveLightMat = UnlitMaterial.create().apply { setApplyToneMapping(false) }

    // Floor & ceiling
    root.addBox(floorMat, GalleryWidth, 0.16f, GalleryWidth, 0f, -0.08f, 0f)
    root.addBox(ceilingMat, GalleryWidth, 0.16f, GalleryWidth, 0f, GalleryHeight + 0.08f, 0f)

    // Four clean architectural gallery walls (no protruding vertical bars behind the front panel)
    repeat(4) { side ->
        val wall = Entity().apply {
            setPose(0f, 0f, 0f, yaw = -90f * side)
        }
        root.addChild(wall)
        val edge = -GalleryWidth / 2f
        wall.addBox(wallMat, GalleryWidth, GalleryHeight, 0.12f, 0f, GalleryHeight / 2f, edge)
        // Baseboard & crown molding
        wall.addBox(trimMat, GalleryWidth, 0.10f, 0.06f, 0f, 0.05f, edge + 0.07f)
        wall.addBox(trimMat, GalleryWidth, 0.09f, 0.18f, 0f, GalleryHeight - 0.045f, edge + 0.15f)
        // Warm recessed gallery cove light strip
        wall.addBox(coveLightMat, GalleryWidth - 0.36f, 0.018f, 0.035f, 0f, GalleryHeight - 0.10f, edge + 0.18f)
        // Subtle dado rail at waist height
        wall.addBox(brassMat, GalleryWidth - 0.24f, 0.016f, 0.03f, 0f, 0.88f, edge + 0.075f)
    }

    // Circular brass gallery floor & ceiling orbit rings linking all 7 life phases
    val ringSegments = 36
    val floorRingRadius = 2.92f
    val ceilingRingRadius = 3.15f
    val segLenFloor = (2.0 * Math.PI * floorRingRadius / ringSegments).toFloat() + 0.02f
    val segLenCeil = (2.0 * Math.PI * ceilingRingRadius / ringSegments).toFloat() + 0.02f
    val floorSegMesh = MeshResource.createBox(Vector3(segLenFloor, 0.008f, 0.024f))
    val ceilSegMesh = MeshResource.createBox(Vector3(segLenCeil, 0.018f, 0.026f))
    for (i in 0 until ringSegments) {
        val deg = i * (360f / ringSegments)
        val rad = deg * (Math.PI / 180).toFloat()
        root.addChild(ModelEntity(mesh = floorSegMesh, material = brassMat).apply {
            setPose(sin(rad) * floorRingRadius, 0.006f, -cos(rad) * floorRingRadius, yaw = -deg)
        })
        root.addChild(ModelEntity(mesh = ceilSegMesh, material = coveLightMat).apply {
            setPose(sin(rad) * ceilingRingRadius, GalleryHeight - 0.22f, -cos(rad) * ceilingRingRadius, yaw = -deg)
        })
    }

    val ambientLight = DirectionalLightComponent(Color4(1f, 0.92f, 0.80f, 1f), 1400f, false)
    root.addChild(Entity().apply {
        setPose(0f, 0f, 0f, yaw = 30f, pitch = -45f)
        components.set(ambientLight)
    })

    // Build 3D framed masterpieces around the circular gallery, aligned with each life phase
    val walnutMat = UnlitMaterial.create().apply {
        setApplyToneMapping(false)
        setBaseColor(Color4(0.18f, 0.12f, 0.08f, 1f))
    }
    val lampMat = UnlitMaterial.create().apply {
        setApplyToneMapping(false)
        setBaseColor(Color4(1f, 0.90f, 0.66f, 1f))
    }

    val paintings = mutableListOf<FramedMasterpiece>()
    val anchoredEvents = lifeEvents.withIndex().filter { it.value.art != null }
    val seenPhaseSlots = mutableMapOf<Int, Int>()

    anchoredEvents.forEach { (eventIndex, event) ->
        val work = coreWorks.firstOrNull { it.id == event.art } ?: return@forEach
        val slotInPhase = seenPhaseSlots.getOrDefault(event.phase, 0)
        seenPhaseSlots[event.phase] = slotInPhase + 1
        val baseAngle = stationAngle(event.phase)
        // Spread two paintings in the same phase cleanly side-by-side in 3D space
        val countInPhase = anchoredEvents.count { it.value.phase == event.phase }
        val angleOffset = if (countInPhase > 1) (slotInPhase - 0.5f) * 20f else 0f
        val angle = baseAngle + angleOffset

        val aspect = paintingSizes[work.id] ?: PaintingAspect(0.80f, 1.0f)
        val paintingRoot = Entity().apply {
            val rad = angle * (Math.PI / 180).toFloat()
            setPose(sin(rad) * PaintingRadius, PaintingHeight, -cos(rad) * PaintingRadius, yaw = -angle)
        }
        root.addChild(paintingRoot)

        val frameThickness = 0.048f
        val frameDepth = 0.055f
        val w = aspect.width
        val h = aspect.height

        // Deep walnut backing board
        paintingRoot.addBox(walnutMat, w + frameThickness * 2.2f, h + frameThickness * 2.2f, 0.025f, 0f, 0f, -0.02f)

        // Four sculpted brass museum frame rails
        paintingRoot.addBox(brassMat, w + frameThickness * 2f, frameThickness, frameDepth, 0f, h / 2f + frameThickness / 2f, 0.01f)
        paintingRoot.addBox(brassMat, w + frameThickness * 2f, frameThickness, frameDepth, 0f, -h / 2f - frameThickness / 2f, 0.01f)
        paintingRoot.addBox(brassMat, frameThickness, h, frameDepth, -w / 2f - frameThickness / 2f, 0f, 0.01f)
        paintingRoot.addBox(brassMat, frameThickness, h, frameDepth, w / 2f + frameThickness / 2f, 0f, 0.01f)

        // Textured artwork canvas
        val canvasMat = UnlitMaterial.create().apply {
            setApplyToneMapping(false)
            try {
                setBaseColorTexture(TextureResource.load("leonardo/${work.id}.jpg"))
            } catch (error: Exception) {
                Log.w("LeonardoGalleryRoom", "Fallback canvas color for ${work.id}", error)
                setBaseColor(Color4(0.32f, 0.25f, 0.19f, 1f))
            }
        }
        paintingRoot.addBox(canvasMat, w, h, 0.008f, 0f, 0f, 0.006f)

        // Brass picture lamp mounted above the frame
        paintingRoot.addBox(brassMat, 0.022f, 0.022f, 0.18f, 0f, h / 2f + 0.14f, 0.08f)
        paintingRoot.addBox(brassMat, 0.34f, 0.032f, 0.05f, 0f, h / 2f + 0.14f, 0.18f)
        paintingRoot.addBox(lampMat, 0.30f, 0.010f, 0.03f, 0f, h / 2f + 0.12f, 0.18f)

        // Dedicated gallery spotlight for this painting
        val spotlight = PointLightComponent(Color4(1f, 0.93f, 0.80f, 1f), 1600f, 2.8f)
        paintingRoot.addChild(Entity().apply {
            setPose(0f, h / 2f + 0.26f, 0.55f)
            components.set(spotlight)
        })

        // Subtle golden leaf halo particles shown when highlighted
        val halo = buildGoldenHalo(w + 0.22f, h + 0.22f).apply {
            enabled = false
        }
        paintingRoot.addChild(halo)

        // Interactive spatial hit box & accessibility declaration
        val hitTarget = Entity().apply {
            setPose(0f, 0f, 0.03f)
            components.set(InteractableComponent())
            components.set(
                CollisionComponent(
                    collisionShape = listOf(ShapeResource.createBox(Vector3(w + 0.12f, h + 0.12f, 0.12f))),
                    physicsMaterial = PhysicsMaterialResource(),
                ),
            )
            components.set(
                AccessibilityComponent(
                    label = "3D展画：${work.name}",
                    value = "点击细读《${work.name}》",
                ),
            )
        }
        paintingRoot.addChild(hitTarget)

        paintings.add(
            FramedMasterpiece(
                work = work,
                phaseIndex = event.phase,
                eventIndex = eventIndex,
                angle = angle,
                root = paintingRoot,
                hitTarget = hitTarget,
                spotlight = spotlight,
                halo = halo,
            ),
        )
    }

    return LeonardoGalleryRoom(
        root = root,
        paintings = paintings,
        wallMat = wallMat,
        floorMat = floorMat,
        ceilingMat = ceilingMat,
        trimMat = trimMat,
        brassMat = brassMat,
        coveLightMat = coveLightMat,
        ambientLight = ambientLight,
        roseTexture = roseTexture,
        sandstoneTexture = sandstoneTexture,
    ).apply {
        applyAtmosphere(initialAtmosphere)
    }
}

private fun buildGoldenHalo(width: Float, height: Float): Entity = Entity().apply {
    val goldMat = UnlitMaterial.create().apply {
        setApplyToneMapping(false)
        setBaseColor(Color4(0.96f, 0.80f, 0.44f, 1f))
    }
    val sparkMesh = MeshResource.createBox(Vector3(0.018f, 0.018f, 0.018f))
    val count = 16
    for (i in 0 until count) {
        val t = i.toFloat() / count
        val angle = t * (Math.PI * 2.0).toFloat()
        val x = cos(angle) * (width * 0.54f)
        val y = sin(angle) * (height * 0.54f)
        addChild(ModelEntity(mesh = sparkMesh, material = goldMat).apply {
            setPose(x, y, 0.06f)
            components[TransformComponent::class.java]?.setEulerAngles(EulerAngles(35f, i * 22f, 45f))
        })
    }
}

private fun Entity.addBox(
    material: UnlitMaterial,
    width: Float,
    height: Float,
    depth: Float,
    x: Float,
    y: Float,
    z: Float,
) {
    val box = ModelEntity(mesh = MeshResource.createBox(Vector3(width, height, depth)), material = material)
    box.setPose(x, y, z)
    addChild(box)
}

private fun Entity.setPose(x: Float, y: Float, z: Float, yaw: Float = 0f, pitch: Float = 0f) {
    components[TransformComponent::class.java]?.apply {
        setPosition(Vector3(x, y, z))
        setEulerAngles(EulerAngles(pitch, yaw, 0f))
    }
}
