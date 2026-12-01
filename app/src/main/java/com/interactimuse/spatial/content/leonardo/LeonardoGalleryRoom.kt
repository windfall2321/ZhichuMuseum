package com.interactimuse.spatial.content.leonardo

import android.util.Log
import com.pico.spatial.core.ecs.DirectionalLightComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.PointLightComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import kotlinx.coroutines.CancellationException
import kotlin.math.cos
import kotlin.math.sin

private const val HallWidth = 6.5f
private const val HallDepth = 7.4f
private const val HallHeight = 3.55f
private const val CornerRadius = 1.08f

/**
 * Builds the warm minimalist pastel VR exhibition hall 1:1 from the HTML reference:
 * - Split curved front wall: Rose Quartz left + Brook/Meadow Green right
 * - Light warm-beige matte microcement floor & soft Meadow-mist ceiling
 * - Bright warm diffuse gallery lighting
 * - Left lush green tree + moss & boulders + acrylic plaque stand
 * - Right blooming sakura tree + moss & boulders
 */
internal suspend fun buildPastelExhibitionHall(): Entity {
    val root = Entity()

    val roseWallMat = loadTexturedUnlit("textures/wall-rose-quartz.png", Color4(0.78f, 0.48f, 0.55f, 1f))
    val brookWallMat = loadTexturedUnlit("textures/wall-brook-green.png", Color4(0.61f, 0.69f, 0.62f, 1f))
    val floorMat = loadTexturedUnlit("textures/floor-microcement.png", Color4(0.83f, 0.80f, 0.76f, 1f))
    val ceilingMat = loadTexturedUnlit("textures/ceiling-meadow-mist.png", Color4(0.71f, 0.77f, 0.68f, 1f))

    val warmRightWallMat = solidUnlit(0.88f, 0.85f, 0.82f)
    val daylightWindowMat = solidUnlit(0.84f, 0.91f, 0.90f)
    val softCoveMat = solidUnlit(0.66f, 0.73f, 0.65f)
    val barkStandMat = solidUnlit(0.36f, 0.27f, 0.21f)
    val plaqueFrostMat = solidUnlit(0.90f, 0.93f, 0.90f)

    // 1. Matte microcement floor & soft sage-green ceiling
    root.addBox(floorMat, HallWidth + 1.2f, 0.16f, HallDepth + 1.2f, 0f, -0.08f, -0.4f)
    root.addBox(ceilingMat, HallWidth + 1.2f, 0.16f, HallDepth + 1.2f, 0f, HallHeight + 0.08f, -0.4f)

    // Soft ceiling cove transition rim
    val frontZ = -3.75f
    val backZ = 3.25f
    root.addBox(softCoveMat, HallWidth, 0.12f, 0.22f, 0f, HallHeight - 0.05f, frontZ + 0.12f)

    // 2. Front color-blocked exhibition wall (split at x = 0 behind Mona Lisa)
    val flatHalfSpan = HallWidth / 2f - CornerRadius
    // Left half: Rose Quartz
    root.addBox(
        roseWallMat,
        flatHalfSpan,
        HallHeight,
        0.10f,
        -flatHalfSpan / 2f,
        HallHeight / 2f,
        frontZ,
    )
    // Right half: Brook / Meadow Green
    root.addBox(
        brookWallMat,
        flatHalfSpan,
        HallHeight,
        0.10f,
        flatHalfSpan / 2f,
        HallHeight / 2f,
        frontZ,
    )

    // Smooth curved left corner (Rose Quartz, 12 segments)
    val arcSegments = 12
    val segArcWidth = (0.5 * Math.PI * CornerRadius / arcSegments).toFloat() + 0.025f
    val segMesh = MeshResource.createBox(Vector3(segArcWidth, HallHeight, 0.10f))
    val leftArcCenterX = -flatHalfSpan
    val arcCenterZ = frontZ + CornerRadius
    for (i in 0 until arcSegments) {
        val theta = (i + 0.5f) / arcSegments * (Math.PI / 2.0).toFloat()
        val x = leftArcCenterX - sin(theta) * CornerRadius
        val z = arcCenterZ - cos(theta) * CornerRadius
        val yawDeg = theta * (180f / Math.PI.toFloat())
        root.addChild(ModelEntity(mesh = segMesh, material = roseWallMat).apply {
            setPose(x, HallHeight / 2f, z, yaw = yawDeg)
        })
    }

    // Smooth curved right corner (Brook Green, 12 segments)
    val rightArcCenterX = flatHalfSpan
    for (i in 0 until arcSegments) {
        val theta = (i + 0.5f) / arcSegments * (Math.PI / 2.0).toFloat()
        val x = rightArcCenterX + sin(theta) * CornerRadius
        val z = arcCenterZ - cos(theta) * CornerRadius
        val yawDeg = -theta * (180f / Math.PI.toFloat())
        root.addChild(ModelEntity(mesh = segMesh, material = brookWallMat).apply {
            setPose(x, HallHeight / 2f, z, yaw = yawDeg)
        })
    }

    // 3. Left daylight window wall, right warm off-white plaster wall & rear closure wall
    val sideSpan = backZ - arcCenterZ
    val sideCenterZ = (arcCenterZ + backZ) / 2f
    // Left sunlit frosted window bay
    root.addBox(daylightWindowMat, 0.10f, HallHeight, sideSpan, -HallWidth / 2f, HallHeight / 2f, sideCenterZ)
    // Right warm off-white microcement wall behind the sakura tree
    root.addBox(warmRightWallMat, 0.10f, HallHeight, sideSpan, HallWidth / 2f, HallHeight / 2f, sideCenterZ)
    // Subtle rear wall behind the viewer
    root.addBox(warmRightWallMat, HallWidth, HallHeight, 0.10f, 0f, HallHeight / 2f, backZ)

    // 4. Small angled pedestal plaque stand beside the left garden (matching HTML reference)
    val stand = Entity().apply {
        setPose(-1.98f, 0f, -2.76f, yaw = 24f)
    }
    stand.addBox(barkStandMat, 0.024f, 0.56f, 0.024f, 0f, 0.28f, 0f)
    stand.addChild(ModelEntity(
        mesh = MeshResource.createBox(Vector3(0.34f, 0.24f, 0.010f)),
        material = plaqueFrostMat,
    ).apply {
        setPose(0f, 0.58f, 0.03f, pitch = -34f)
    })
    root.addChild(stand)

    // 5. Bright warm diffuse lighting (key directional + warm side bounces + artwork wash)
    root.addChild(Entity().apply {
        setPose(0f, 0f, 0f, yaw = 16f, pitch = -45f)
        components.set(DirectionalLightComponent(Color4(1f, 0.97f, 0.91f, 1f), 2600f, false))
    })
    root.addChild(Entity().apply {
        setPose(-2.1f, 2.60f, -1.8f)
        components.set(PointLightComponent(Color4(0.98f, 1f, 0.95f, 1f), 2800f, 6.5f))
    })
    root.addChild(Entity().apply {
        setPose(2.1f, 2.60f, -1.8f)
        components.set(PointLightComponent(Color4(1f, 0.95f, 0.94f, 1f), 2800f, 6.5f))
    })
    root.addChild(Entity().apply {
        setPose(0f, 2.55f, -1.5f)
        components.set(PointLightComponent(Color4(1f, 0.96f, 0.90f, 1f), 2200f, 5.5f))
    })

    // 6. Load organic 3D left lush tree & right blooming sakura garden models
    try {
        val leftGarden = Entity.loadSuspend("asset://models/garden-left-tree.glb")
        leftGarden.setPose(-2.52f, 0f, -2.82f, yaw = 12f)
        leftGarden.components[TransformComponent::class.java]?.setScaleVector(Vector3(1.02f, 1.06f, 1.02f))
        root.addChild(leftGarden)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Log.w("PastelHall", "Unable to load garden-left-tree.glb", error)
    }

    try {
        val rightSakura = Entity.loadSuspend("asset://models/garden-right-sakura.glb")
        rightSakura.setPose(2.58f, 0f, -2.86f, yaw = -12f)
        rightSakura.components[TransformComponent::class.java]?.setScaleVector(Vector3(1.00f, 1.04f, 1.00f))
        root.addChild(rightSakura)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Log.w("PastelHall", "Unable to load garden-right-sakura.glb", error)
    }

    return root
}

private fun loadTexturedUnlit(assetPath: String, fallback: Color4): UnlitMaterial =
    UnlitMaterial.create().apply {
        setApplyToneMapping(false)
        try {
            setBaseColorTexture(TextureResource.load(assetPath))
        } catch (error: Exception) {
            Log.w("PastelHall", "Fallback color for $assetPath", error)
            setBaseColor(fallback)
        }
    }

private fun solidUnlit(r: Float, g: Float, b: Float): UnlitMaterial =
    UnlitMaterial.create().apply {
        setApplyToneMapping(false)
        setBaseColor(Color4(r, g, b, 1f))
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
