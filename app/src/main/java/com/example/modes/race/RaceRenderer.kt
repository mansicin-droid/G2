package com.example.modes.race

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import com.example.data.ExplorerCharacter
import com.example.data.ExplorerHat
import com.example.data.PetCompanion
import com.example.game3d.Math3D
import com.example.game3d.Mesh
import com.example.game3d.MeshFactory
import com.example.game3d.OutlineShader
import com.example.game3d.SkyDomeShader
import com.example.game3d.StylizedWorldShader
import com.example.game3d.TextureBundle
import com.example.game3d.UnlitTintShader
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

class RaceRenderer(
    private val world: RaceWorldState
) : GLSurfaceView.Renderer {

    private lateinit var skyDomeShader: SkyDomeShader
    private lateinit var worldShader: StylizedWorldShader
    private lateinit var outlineShader: OutlineShader
    private lateinit var unlitShader: UnlitTintShader
    private lateinit var textures: TextureBundle

    private lateinit var skyDomeMesh: Mesh
    private lateinit var unitBoxMesh: Mesh
    private lateinit var smoothSphereMesh: Mesh
    private lateinit var capsuleMesh: Mesh
    private lateinit var cylinderMesh: Mesh
    private lateinit var coneMesh: Mesh
    private lateinit var starMesh: Mesh
    private lateinit var torusMesh: Mesh
    private lateinit var discMesh: Mesh
    private lateinit var faceDiscMesh: Mesh

    private var customFaceTex = 0
    private var uploadedFaceVersion = -1L

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val identityMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var lastFrameNs = 0L

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.38f, 0.76f, 0.98f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        skyDomeShader = SkyDomeShader()
        worldShader = StylizedWorldShader()
        outlineShader = OutlineShader()
        unlitShader = UnlitTintShader()
        textures = TextureBundle()

        skyDomeMesh = MeshFactory.createSkyDome()
        unitBoxMesh = MeshFactory.createUnitBox()
        smoothSphereMesh = MeshFactory.createSmoothSphere(0.5f, 14, 20)
        capsuleMesh = MeshFactory.createCapsule()
        cylinderMesh = MeshFactory.createCylinder()
        coneMesh = MeshFactory.createCone()
        starMesh = MeshFactory.createBeveledStarMesh()
        torusMesh = MeshFactory.createTorusRing()
        discMesh = MeshFactory.createDisc(20)
        faceDiscMesh = MeshFactory.createVerticalFaceDisc(24)

        Matrix.setIdentityM(identityMatrix, 0)
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val ratio = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 56f, ratio, 0.4f, 220f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        world.step(dt)
        syncCustomFaceTexture()

        Matrix.setLookAtM(
            viewMatrix, 0,
            world.camPos.x, world.camPos.y, world.camPos.z,
            world.camTarget.x, world.camTarget.y, world.camTarget.z,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // Sky dome
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glCullFace(GLES20.GL_FRONT)
        GLES20.glUseProgram(skyDomeShader.programId)
        Math3D.setTransform(modelMatrix, world.camPos.x, world.camPos.y, world.camPos.z, sx = 120f, sy = 120f, sz = 120f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(skyDomeShader.uMvpMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniform3f(skyDomeShader.uSunDir, 0.4f, 0.8f, 0.4f)
        GLES20.glUniform1f(skyDomeShader.uTime, world.worldTime)
        skyDomeMesh.draw(skyDomeShader.aPosition)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)

        // Stylized World Pass
        GLES20.glUseProgram(worldShader.programId)
        GLES20.glUniformMatrix4fv(worldShader.uLightVpMatrix, 1, false, identityMatrix, 0)
        GLES20.glUniform1f(worldShader.uUseShadows, 0f)
        GLES20.glUniform3f(worldShader.uLightDir, 0.4f, 0.82f, 0.4f)
        GLES20.glUniform3f(worldShader.uCameraPos, world.camPos.x, world.camPos.y, world.camPos.z)
        GLES20.glUniform3f(worldShader.uFogColor, 0.68f, 0.90f, 1.0f)
        GLES20.glUniform1f(worldShader.uFogDensity, 0.008f)

        drawTrackAndObstacles()
        drawRacer(
            px = world.playerPos.x,
            py = world.playerPos.y,
            pz = world.playerPos.z,
            yaw = world.playerYawDeg,
            phase = world.runPhase,
            sx = world.scaleX,
            sy = world.scaleY,
            sz = world.scaleZ,
            isPlayer = true,
            outlinePass = false
        )
        drawRacer(
            px = world.botPos.x,
            py = world.botPos.y,
            pz = world.botPos.z,
            yaw = world.botYawDeg,
            phase = world.botRunPhase,
            sx = 1f, sy = 1f, sz = 1f,
            isPlayer = false,
            outlinePass = false
        )
        if (world.selectedPet != PetCompanion.NONE) {
            drawPet()
        }

        // Cel-shading outlines for heroes & race obstacles
        GLES20.glUseProgram(outlineShader.programId)
        GLES20.glCullFace(GLES20.GL_FRONT)
        GLES20.glUniform1f(outlineShader.uOutlineWidth, 0.034f)
        GLES20.glUniform4f(outlineShader.uOutlineColor, 0.06f, 0.10f, 0.24f, 1f)
        drawRacer(world.playerPos.x, world.playerPos.y, world.playerPos.z, world.playerYawDeg, world.runPhase, world.scaleX, world.scaleY, world.scaleZ, true, true)
        drawRacer(world.botPos.x, world.botPos.y, world.botPos.z, world.botYawDeg, world.botRunPhase, 1f, 1f, 1f, false, true)
        drawObstacleOutlines()
        GLES20.glCullFace(GLES20.GL_BACK)

        // Contact drop shadows
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUseProgram(unlitShader.programId)

        val pShadowScale = (1f - world.playerPos.y * 0.08f).coerceIn(0.45f, 1f) * 0.56f
        Math3D.setTransform(modelMatrix, world.playerPos.x, 0.03f, world.playerPos.z, sx = pShadowScale, sy = 1f, sz = pShadowScale)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(unlitShader.uMvpMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(unlitShader.uColor, 0.05f, 0.10f, 0.24f, 0.34f)
        discMesh.draw(unlitShader.aPosition)

        val bShadowScale = (1f - world.botPos.y * 0.08f).coerceIn(0.45f, 1f) * 0.54f
        Math3D.setTransform(modelMatrix, world.botPos.x, 0.03f, world.botPos.z, sx = bShadowScale, sy = 1f, sz = bShadowScale)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(unlitShader.uMvpMatrix, 1, false, mvpMatrix, 0)
        discMesh.draw(unlitShader.aPosition)

        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawTrackAndObstacles() {
        // Long skyway deck segments with crisp raceTrackTex lane & curb art
        val segCount = 10
        val segLen = 10.4f
        for (i in 0 until segCount) {
            val zMid = -i * 10f - 4f
            Math3D.setTransform(modelMatrix, 0f, -0.45f, zMid, sx = world.halfWidth * 2f, sy = 0.9f, sz = segLen)
            val shade = if (i % 2 == 0) 1.0f else 0.92f
            drawMesh(unitBoxMesh, textures.raceTrackTex, shade, shade, 1.0f, 0.22f)

            // Side rainbow guard bumpers + glowing race pylons
            for (side in -1..1 step 2) {
                val railX = side * (world.halfWidth + 0.18f)
                Math3D.setTransform(modelMatrix, railX, 0.28f, zMid, sx = 0.36f, sy = 0.48f, sz = segLen)
                drawMesh(unitBoxMesh, textures.whiteTex, 1.0f, if (i % 2 == 0) 0.78f else 0.64f, 0.18f, 0.38f)

                Math3D.setTransform(modelMatrix, railX, 0.85f, zMid + 4.5f, sx = 0.26f, sy = 0.95f, sz = 0.26f)
                drawMesh(cylinderMesh, textures.whiteTex, 0.96f, 0.98f, 1.0f, 0.42f)
                Math3D.setTransform(modelMatrix, railX, 1.45f, zMid + 4.5f, sx = 0.42f, sy = 0.42f, sz = 0.42f)
                drawMesh(smoothSphereMesh, textures.whiteTex, 0.26f, 0.88f, 1.0f, 0.65f)
            }

            // Scenic puffy clouds floating beside the skyway for depth & parallax
            val sideSign = if (i % 2 == 0) 1f else -1f
            val cx = sideSign * (world.halfWidth + 6.5f + (i % 3) * 2.1f)
            val cy = 1.6f + (i % 3) * 1.3f + sin(world.worldTime * 0.85f + i) * 0.45f
            Math3D.setTransform(modelMatrix, cx, cy, zMid, sx = 4.6f, sy = 2.0f, sz = 3.6f)
            drawMesh(smoothSphereMesh, textures.whiteTex, 1.0f, 1.0f, 1.0f, 0.05f)
            Math3D.setTransform(modelMatrix, cx - 1.6f, cy - 0.35f, zMid + 0.6f, sx = 3.1f, sy = 1.6f, sz = 2.6f)
            drawMesh(smoothSphereMesh, textures.whiteTex, 0.95f, 0.98f, 1.0f, 0.05f)
            Math3D.setTransform(modelMatrix, cx + 1.5f, cy - 0.25f, zMid - 0.5f, sx = 3.3f, sy = 1.7f, sz = 2.7f)
            drawMesh(smoothSphereMesh, textures.whiteTex, 0.95f, 0.98f, 1.0f, 0.05f)
        }

        // Hurdles
        for (h in world.hurdles) {
            Math3D.setTransform(modelMatrix, h.xCenter, h.height * 0.5f, h.z, sx = h.width, sy = h.height, sz = 0.55f)
            drawMesh(unitBoxMesh, textures.whiteTex, 1.0f, 0.38f, 0.32f, 0.38f)
            Math3D.setTransform(modelMatrix, h.xCenter, h.height + 0.10f, h.z, sx = h.width + 0.12f, sy = 0.22f, sz = 0.66f)
            drawMesh(unitBoxMesh, textures.whiteTex, 1.0f, 0.92f, 0.22f, 0.52f)
        }

        // Moving soft bumper spheres with equatorial glowing ring
        for (i in world.movers.indices) {
            val m = world.movers[i]
            val mx = world.moverPositionsX[i]
            val spin = world.worldTime * 80f
            Math3D.setTransform(modelMatrix, mx, 0.85f, m.z, rotYDeg = spin, sx = m.radius * 1.9f, sy = m.radius * 1.9f, sz = m.radius * 1.9f)
            drawMesh(smoothSphereMesh, textures.metalTex, 0.68f, 0.34f, 1.0f, 0.62f)
            Math3D.setTransform(modelMatrix, mx, 0.85f, m.z, rotXDeg = 75f, rotYDeg = -spin, sx = m.radius * 2.15f, sy = 0.38f, sz = m.radius * 2.15f)
            drawMesh(torusMesh, textures.metalTex, 1.0f, 0.86f, 0.24f, 0.72f)
        }

        // Pads (Trampolines & Speed Pads)
        for (p in world.pads) {
            if (p.isTrampoline) {
                Math3D.setTransform(modelMatrix, p.x, 0.25f, p.z, sx = 2.4f, sy = 0.45f, sz = 2.4f)
                drawMesh(cylinderMesh, textures.metalTex, 1.0f, 0.44f, 0.20f, 0.50f)
                Math3D.setTransform(modelMatrix, p.x, 0.46f, p.z, sx = 1.9f, sy = 0.20f, sz = 1.9f)
                drawMesh(cylinderMesh, textures.mushroomTex, 1.0f, 0.94f, 0.45f, 0.58f)
            } else {
                Math3D.setTransform(modelMatrix, p.x, 0.08f, p.z, sx = 2.2f, sy = 0.12f, sz = 3.2f)
                drawMesh(unitBoxMesh, textures.rainbowTex, 0.46f, 1.0f, 0.92f, 0.65f)
                val pulse = 1.0f + 0.12f * sin(world.worldTime * 6f)
                Math3D.setTransform(modelMatrix, p.x, 0.35f, p.z, rotYDeg = world.worldTime * 110f, sx = 0.72f * pulse, sy = 0.72f * pulse, sz = 0.72f * pulse)
                drawMesh(starMesh, textures.metalTex, 1.0f, 0.95f, 0.35f, 0.74f)
            }
        }

        // Finish Arch at z = -trackLength
        val fz = -world.trackLength
        for (side in -1..1 step 2) {
            Math3D.setTransform(modelMatrix, side * 3.8f, 2.5f, fz, sx = 0.65f, sy = 5.0f, sz = 0.65f)
            drawMesh(cylinderMesh, textures.metalTex, 1.0f, 0.84f, 0.22f, 0.62f)
        }
        Math3D.setTransform(modelMatrix, 0f, 5.1f, fz, sx = 8.4f, sy = 0.8f, sz = 0.8f)
        drawMesh(unitBoxMesh, textures.rainbowTex, 1f, 1f, 1f, 0.55f)
        Math3D.setTransform(modelMatrix, 0f, 6.2f + sin(world.worldTime * 3f) * 0.2f, fz, rotYDeg = world.worldTime * 75f, sx = 1.3f, sy = 1.3f, sz = 1.3f)
        drawMesh(starMesh, textures.metalTex, 1.0f, 0.92f, 0.24f, 0.76f)
    }

    private fun drawObstacleOutlines() {
        for (h in world.hurdles) {
            Math3D.setTransform(modelMatrix, h.xCenter, h.height * 0.5f, h.z, sx = h.width, sy = h.height, sz = 0.55f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(outlineShader.uMvpMatrix, 1, false, mvpMatrix, 0)
            unitBoxMesh.draw(outlineShader.aPosition, outlineShader.aNormal)
        }
        for (i in world.movers.indices) {
            val m = world.movers[i]
            val mx = world.moverPositionsX[i]
            Math3D.setTransform(modelMatrix, mx, 0.85f, m.z, rotYDeg = world.worldTime * 80f, sx = m.radius * 1.9f, sy = m.radius * 1.9f, sz = m.radius * 1.9f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(outlineShader.uMvpMatrix, 1, false, mvpMatrix, 0)
            smoothSphereMesh.draw(outlineShader.aPosition, outlineShader.aNormal)
        }
    }

    private fun drawRacer(
        px: Float, py: Float, pz: Float,
        yaw: Float, phase: Float,
        sx: Float, sy: Float, sz: Float,
        isPlayer: Boolean,
        outlinePass: Boolean
    ) {
        val swing = sin(phase) * 28f
        val rad = yaw * Math3D.DEG_TO_RAD
        val fwdX = sin(rad)
        val fwdZ = cos(rad)
        val rightX = cos(rad)
        val rightZ = -sin(rad)

        fun emit(mesh: Mesh, r: Float, g: Float, b: Float, spec: Float = 0.25f) {
            if (outlinePass) {
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(outlineShader.uMvpMatrix, 1, false, mvpMatrix, 0)
                mesh.draw(outlineShader.aPosition, outlineShader.aNormal)
            } else {
                drawMesh(mesh, textures.whiteTex, r, g, b, spec)
            }
        }

        val outfit = world.selectedOutfit
        val suitR = if (isPlayer) outfit.glR else 0.14f
        val suitG = if (isPlayer) outfit.glG else 0.76f
        val suitB = if (isPlayer) outfit.glB else 0.88f

        for (side in -1..1 step 2) {
            val sf = side.toFloat()
            Math3D.setTransform(modelMatrix, px + rightX * 0.15f * sf, py + 0.34f * sy, pz + rightZ * 0.15f * sf, rotYDeg = yaw, rotXDeg = swing * sf, sx = 0.34f * sx, sy = 0.42f * sy, sz = 0.34f * sz)
            emit(capsuleMesh, 0.16f, 0.30f, 0.65f)
        }

        Math3D.setTransform(modelMatrix, px, py + 0.72f * sy, pz, rotYDeg = yaw, sx = 0.84f * sx, sy = 0.62f * sy, sz = 0.64f * sz)
        emit(capsuleMesh, suitR, suitG, suitB, 0.32f)

        for (side in -1..1 step 2) {
            val sf = side.toFloat()
            Math3D.setTransform(modelMatrix, px + rightX * 0.33f * sf, py + 0.72f * sy, pz + rightZ * 0.33f * sf, rotYDeg = yaw, rotXDeg = -swing * 0.85f * sf, sx = 0.25f * sx, sy = 0.38f * sy, sz = 0.25f * sz)
            emit(capsuleMesh, suitR, suitG, suitB)
        }

        Math3D.setTransform(modelMatrix, px, py + 1.26f * sy, pz, rotYDeg = yaw, sx = 0.64f * sx, sy = 0.60f * sy, sz = 0.62f * sz)
        emit(smoothSphereMesh, if (isPlayer) 1f else 0.86f, if (isPlayer) 0.84f else 0.94f, if (isPlayer) 0.72f else 1f)

        if (isPlayer) {
            if (world.selectedCharacter == ExplorerCharacter.ELIF) {
                for (side in -1..1 step 2) {
                    val sf = side.toFloat()
                    Math3D.setTransform(modelMatrix, px - fwdX * 0.10f + rightX * 0.32f * sf, py + 1.26f * sy, pz - fwdZ * 0.10f + rightZ * 0.32f * sf, rotYDeg = yaw, sx = 0.24f * sx, sy = 0.25f * sy, sz = 0.24f * sz)
                    emit(smoothSphereMesh, 0.32f, 0.18f, 0.12f)
                }
            }
            when (world.selectedHat) {
                ExplorerHat.EXPLORER_CAP -> {
                    Math3D.setTransform(modelMatrix, px, py + 1.44f * sy, pz, rotYDeg = yaw, sx = 0.66f * sx, sy = 0.36f * sy, sz = 0.66f * sz)
                    emit(smoothSphereMesh, 1.0f, 0.76f, 0.16f)
                }
                ExplorerHat.STAR_CROWN -> {
                    Math3D.setTransform(modelMatrix, px, py + 1.54f * sy, pz, rotYDeg = yaw, sx = 0.54f * sx, sy = 0.30f * sy, sz = 0.54f * sz)
                    emit(torusMesh, 1.0f, 0.86f, 0.18f)
                }
                ExplorerHat.AVIATOR -> {
                    Math3D.setTransform(modelMatrix, px, py + 1.44f * sy, pz, rotYDeg = yaw, sx = 0.66f * sx, sy = 0.38f * sy, sz = 0.66f * sz)
                    emit(smoothSphereMesh, 0.24f, 0.62f, 0.98f)
                }
                ExplorerHat.NONE -> Unit
            }
            if (!outlinePass) {
                if (customFaceTex != 0) {
                    Math3D.setTransform(modelMatrix, px + fwdX * 0.33f, py + 1.26f * sy, pz + fwdZ * 0.33f, rotYDeg = yaw, sx = 0.42f * sx, sy = 0.42f * sy, sz = 1f)
                    drawMesh(faceDiscMesh, customFaceTex, 1f, 1f, 1f, 0.12f)
                } else {
                    for (side in -1..1 step 2) {
                        val sf = side.toFloat()
                        Math3D.setTransform(modelMatrix, px + fwdX * 0.27f + rightX * 0.11f * sf, py + 1.27f * sy, pz + fwdZ * 0.27f + rightZ * 0.11f * sf, rotYDeg = yaw, sx = 0.12f * sx, sy = 0.14f * sy, sz = 0.08f * sz)
                        emit(smoothSphereMesh, 1f, 1f, 1f, 0.55f)
                        Math3D.setTransform(modelMatrix, px + fwdX * 0.30f + rightX * 0.11f * sf, py + 1.27f * sy, pz + fwdZ * 0.30f + rightZ * 0.11f * sf, rotYDeg = yaw, sx = 0.07f * sx, sy = 0.09f * sy, sz = 0.06f * sz)
                        emit(smoothSphereMesh, 0.08f, 0.12f, 0.26f, 0.65f)
                    }
                }
            }
        } else {
            // Bot antenna + glowing visor
            Math3D.setTransform(modelMatrix, px, py + 1.66f, pz, sx = 0.08f, sy = 0.34f, sz = 0.08f)
            emit(cylinderMesh, 0.48f, 0.58f, 0.72f)
            Math3D.setTransform(modelMatrix, px, py + 1.86f, pz, sx = 0.18f, sy = 0.18f, sz = 0.18f)
            emit(smoothSphereMesh, 1.0f, 0.84f, 0.22f, 0.70f)
            if (!outlinePass) {
                Math3D.setTransform(modelMatrix, px + fwdX * 0.26f, py + 1.27f, pz + fwdZ * 0.26f, rotYDeg = yaw, sx = 0.42f, sy = 0.16f, sz = 0.14f)
                emit(smoothSphereMesh, 0.10f, 0.95f, 1.0f, 0.75f)
            }
        }
    }

    private fun drawPet() {
        val px = world.petPos.x
        val py = world.petPos.y
        val pz = world.petPos.z
        val yaw = world.petYawDeg
        Math3D.setTransform(modelMatrix, px, py, pz, rotYDeg = yaw, sx = 0.42f, sy = 0.35f, sz = 0.54f)
        if (world.selectedPet == PetCompanion.ROBOT_CAT) {
            drawMesh(smoothSphereMesh, textures.whiteTex, 0.92f, 0.96f, 1f, 0.5f)
        } else {
            drawMesh(smoothSphereMesh, textures.whiteTex, 0.22f, 0.84f, 0.44f, 0.45f)
        }
    }

    private fun drawMesh(mesh: Mesh, texId: Int, r: Float, g: Float, b: Float, spec: Float) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(worldShader.uMvpMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(worldShader.uModelMatrix, 1, false, modelMatrix, 0)
        GLES20.glUniform4f(worldShader.uTint, r, g, b, 1f)
        GLES20.glUniform1f(worldShader.uSpecularStrength, spec)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(worldShader.uDiffuseTex, 0)
        mesh.draw(worldShader.aPosition, worldShader.aNormal, worldShader.aUv, worldShader.aColor)
    }

    private fun syncCustomFaceTexture() {
        val ver = world.customFaceVersion
        if (ver == uploadedFaceVersion) return
        uploadedFaceVersion = ver
        val bmp = world.customFaceBitmap
        if (bmp == null) {
            if (customFaceTex != 0) {
                GLES20.glDeleteTextures(1, intArrayOf(customFaceTex), 0)
                customFaceTex = 0
            }
            return
        }
        if (customFaceTex == 0) {
            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0)
            customFaceTex = ids[0]
        }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, customFaceTex)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
    }
}
