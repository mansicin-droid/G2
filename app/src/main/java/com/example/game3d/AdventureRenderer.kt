package com.example.game3d

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

class AdventureRenderer(
    private val world: AdventureWorldState
) : GLSurfaceView.Renderer {

    private lateinit var skyDomeShader: SkyDomeShader
    private lateinit var shadowShader: ShadowDepthShader
    private lateinit var worldShader: StylizedWorldShader
    private lateinit var outlineShader: OutlineShader
    private lateinit var waveShader: WaveShader
    private lateinit var grassShader: GrassShader
    private lateinit var unlitShader: UnlitTintShader
    private lateinit var textures: TextureBundle

    // High-detail smooth meshes
    private lateinit var skyDomeMesh: Mesh
    private lateinit var islandTopMesh: Mesh
    private lateinit var islandUnderMesh: Mesh
    private lateinit var unitBoxMesh: Mesh
    private lateinit var smoothSphereMesh: Mesh
    private lateinit var capsuleMesh: Mesh
    private lateinit var cylinderMesh: Mesh
    private lateinit var coneMesh: Mesh
    private lateinit var starMesh: Mesh
    private lateinit var torusMesh: Mesh
    private lateinit var waterGridMesh: Mesh
    private lateinit var grassTuftMesh: Mesh
    private lateinit var discMesh: Mesh
    private lateinit var faceDiscMesh: Mesh
    private lateinit var rainbowSlideMesh: Mesh

    // Dynamic on-device face texture (never uploaded to cloud)
    private var customFaceTex = 0
    private var uploadedFaceVersion = -1L

    // 1024x1024 RGBA-packed Shadow Map FBO
    private val shadowSize = 1024
    private var shadowFbo = 0
    private var shadowColorTex = 0
    private var shadowDepthRb = 0
    private var screenW = 1280
    private var screenH = 720

    // Pre-allocated matrices
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val lightProjMatrix = FloatArray(16)
    private val lightViewMatrix = FloatArray(16)
    private val lightVpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private val sunDirX = 0.42f
    private val sunDirY = 0.80f
    private val sunDirZ = 0.42f

    private var lastFrameNs = 0L

    private data class DistantIsland(val x: Float, val y: Float, val z: Float, val w: Float, val h: Float)
    private val distantIslands = listOf(
        DistantIsland(-34f, 6f, -24f, 12f, 4f),
        DistantIsland(36f, 10f, -38f, 14f, 4.5f),
        DistantIsland(-28f, 12f, -66f, 16f, 5f),
        DistantIsland(30f, 4f, -74f, 11f, 3.8f)
    )

    private data class FlowerProp(val x: Float, val y: Float, val z: Float, val r: Float, val g: Float, val b: Float)
    private val flowers = listOf(
        FlowerProp(-2.4f, 0f, 2.8f, 1.0f, 0.42f, 0.68f),
        FlowerProp(2.5f, 0f, 2.3f, 1.0f, 0.85f, 0.22f),
        FlowerProp(-3.8f, 0f, 1.4f, 0.48f, 0.78f, 1.0f),
        FlowerProp(2.2f, 0f, -3.6f, 1.0f, 0.50f, 0.35f),
        FlowerProp(-2.8f, 0.2f, -19.2f, 1.0f, 0.45f, 0.72f),
        FlowerProp(2.4f, 0.2f, -20.5f, 1.0f, 0.88f, 0.24f),
        FlowerProp(-2.5f, 6.0f, -31.5f, 0.50f, 0.82f, 1.0f),
        FlowerProp(2.5f, 6.0f, -28.0f, 1.0f, 0.45f, 0.65f),
        FlowerProp(-2.6f, 1.0f, -47.0f, 1.0f, 0.86f, 0.24f),
        FlowerProp(2.2f, 2.0f, -61.5f, 1.0f, 0.44f, 0.68f),
        FlowerProp(-2.2f, 2.0f, -61.5f, 0.52f, 0.84f, 1.0f)
    )

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.38f, 0.76f, 0.98f, 1.0f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        skyDomeShader = SkyDomeShader()
        shadowShader = ShadowDepthShader()
        worldShader = StylizedWorldShader()
        outlineShader = OutlineShader()
        waveShader = WaveShader()
        grassShader = GrassShader()
        unlitShader = UnlitTintShader()
        textures = TextureBundle()

        skyDomeMesh = MeshFactory.createSkyDome()
        islandTopMesh = MeshFactory.createRoundedIslandTop(24)
        islandUnderMesh = MeshFactory.createRockyIslandUnder(24)
        unitBoxMesh = MeshFactory.createUnitBox()
        smoothSphereMesh = MeshFactory.createSmoothSphere(0.5f, 16, 22)
        capsuleMesh = MeshFactory.createCapsule()
        cylinderMesh = MeshFactory.createCylinder()
        coneMesh = MeshFactory.createCone()
        starMesh = MeshFactory.createBeveledStarMesh()
        torusMesh = MeshFactory.createTorusRing()
        waterGridMesh = MeshFactory.createWaterGrid(16)
        grassTuftMesh = MeshFactory.createGrassTuft()
        discMesh = MeshFactory.createDisc(24)
        faceDiscMesh = MeshFactory.createVerticalFaceDisc(24)
        rainbowSlideMesh = MeshFactory.createRainbowSlideMesh()

        initShadowFbo()
        lastFrameNs = System.nanoTime()
    }

    private fun syncCustomFaceTexture() {
        val desiredVer = world.customFaceVersion
        if (desiredVer == uploadedFaceVersion) return
        uploadedFaceVersion = desiredVer
        val bmp = world.customFaceBitmap
        if (bmp == null || bmp.isRecycled) {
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
        android.opengl.GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
    }

    private fun initShadowFbo() {
        val fbos = IntArray(1)
        val texs = IntArray(1)
        val rbs = IntArray(1)
        GLES20.glGenFramebuffers(1, fbos, 0)
        GLES20.glGenTextures(1, texs, 0)
        GLES20.glGenRenderbuffers(1, rbs, 0)

        shadowFbo = fbos[0]
        shadowColorTex = texs[0]
        shadowDepthRb = rbs[0]

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, shadowColorTex)
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA,
            shadowSize, shadowSize, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null
        )
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

        GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, shadowDepthRb)
        GLES20.glRenderbufferStorage(GLES20.GL_RENDERBUFFER, GLES20.GL_DEPTH_COMPONENT16, shadowSize, shadowSize)

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, shadowFbo)
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, shadowColorTex, 0)
        GLES20.glFramebufferRenderbuffer(GLES20.GL_FRAMEBUFFER, GLES20.GL_DEPTH_ATTACHMENT, GLES20.GL_RENDERBUFFER, shadowDepthRb)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        screenW = width.coerceAtLeast(1)
        screenH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, screenW, screenH)
        val aspect = screenW.toFloat() / screenH
        Matrix.perspectiveM(projMatrix, 0, 50f, aspect, 0.5f, 220f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000.0).toFloat()
        lastFrameNs = now

        world.step(dt)
        syncCustomFaceTexture()

        val useShadows = !world.lowGraphics && shadowFbo != 0

        // 1. Directional Sun Shadow Pass (centered around player for sharp shadows!)
        if (useShadows) {
            renderShadowPass()
        }

        // 2. Main Camera Pass
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glViewport(0, 0, screenW, screenH)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        Matrix.setLookAtM(
            viewMatrix, 0,
            world.camPos.x, world.camPos.y, world.camPos.z,
            world.camTarget.x, world.camTarget.y, world.camTarget.z,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // Sky Dome first (no depth write)
        drawSkyDome()

        // Main Textured + Shadowed Stylized World Pass
        beginWorldPass(useShadows)
        drawWorldGeometry(shadowPass = false)

        // Crisp Cartoon Ink Outlines on hero character & interactive items
        if (!world.lowGraphics) {
            drawHeroOutlines()
        }

        // Waving Grass & Flowers
        if (!world.lowGraphics) {
            drawGrassPass()
        }

        // Animated Caustic Water Ponds
        drawWaterPass()

        // Soft Contact Shadow, Wind Tunnel Ribbons & Particles
        drawTranslucentPass()
    }

    private fun renderShadowPass() {
        val cx = world.playerPos.x
        val cy = world.playerPos.y
        val cz = world.playerPos.z

        Matrix.orthoM(lightProjMatrix, 0, -24f, 24f, -24f, 24f, 2f, 70f)
        Matrix.setLookAtM(
            lightViewMatrix, 0,
            cx + sunDirX * 26f, cy + sunDirY * 26f, cz + sunDirZ * 26f,
            cx, cy, cz,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(lightVpMatrix, 0, lightProjMatrix, 0, lightViewMatrix, 0)

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, shadowFbo)
        GLES20.glViewport(0, 0, shadowSize, shadowSize)
        GLES20.glClearColor(1f, 1f, 1f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(shadowShader.programId)

        drawWorldGeometry(shadowPass = true)
    }

    private fun drawSkyDome() {
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUseProgram(skyDomeShader.programId)
        Math3D.setTransform(modelMatrix, world.camPos.x, world.camPos.y, world.camPos.z)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(skyDomeShader.uMvpMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniform3f(skyDomeShader.uSunDir, sunDirX, sunDirY, sunDirZ)
        GLES20.glUniform1f(skyDomeShader.uTime, world.worldTime)
        skyDomeMesh.draw(skyDomeShader.aPosition)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)
    }

    private fun beginWorldPass(useShadows: Boolean) {
        GLES20.glUseProgram(worldShader.programId)
        GLES20.glUniformMatrix4fv(worldShader.uLightVpMatrix, 1, false, lightVpMatrix, 0)
        GLES20.glUniform1f(worldShader.uUseShadows, if (useShadows) 1f else 0f)
        GLES20.glUniform3f(worldShader.uLightDir, sunDirX, sunDirY, sunDirZ)
        GLES20.glUniform3f(worldShader.uCameraPos, world.camPos.x, world.camPos.y, world.camPos.z)
        GLES20.glUniform3f(worldShader.uFogColor, 0.72f, 0.90f, 1.0f)
        GLES20.glUniform1f(worldShader.uFogDensity, 0.0085f)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, shadowColorTex)
        GLES20.glUniform1i(worldShader.uShadowMap, 1)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1i(worldShader.uDiffuseTex, 0)
    }

    private fun drawMesh(
        mesh: Mesh,
        texId: Int,
        r: Float,
        g: Float,
        b: Float,
        spec: Float = 0.14f,
        shadowPass: Boolean
    ) {
        if (shadowPass) {
            Matrix.multiplyMM(mvpMatrix, 0, lightVpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(shadowShader.uLightMvp, 1, false, mvpMatrix, 0)
            mesh.draw(shadowShader.aPosition)
        } else {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uMvpMatrix, 1, false, mvpMatrix, 0)
            GLES20.glUniformMatrix4fv(worldShader.uModelMatrix, 1, false, modelMatrix, 0)
            GLES20.glUniform4f(worldShader.uTint, r, g, b, 1f)
            GLES20.glUniform1f(worldShader.uSpecularStrength, spec)
            mesh.draw(worldShader.aPosition, worldShader.aNormal, worldShader.aUv, worldShader.aColor)
        }
    }

    private fun drawWorldGeometry(shadowPass: Boolean) {
        // Distant atmospheric background islands (skip in shadow pass)
        if (!shadowPass) {
            for (di in distantIslands) {
                Math3D.setTransform(modelMatrix, di.x, di.y, di.z, sx = di.w, sy = di.h, sz = di.w)
                drawMesh(islandTopMesh, textures.grassTex, 0.85f, 0.96f, 0.94f, 0.04f, false)
                drawMesh(islandUnderMesh, textures.rockTex, 0.82f, 0.88f, 0.96f, 0.02f, false)
            }
        }

        // 1. Organic Floating Islands (rounded lush grassy cap + tapered cliff spire)
        for (isl in LevelOneData.islands) {
            Math3D.setTransform(modelMatrix, isl.x, isl.topY, isl.z, sx = isl.width, sy = isl.thickness, sz = isl.depth)
            drawMesh(islandTopMesh, textures.grassTex, 1f, 1f, 1f, 0.08f, shadowPass)
            drawMesh(islandUnderMesh, textures.rockTex, 1f, 1f, 1f, 0.06f, shadowPass)
        }

        // 2. Moving Wooden Sky-Bridge Platforms
        for (i in LevelOneData.movingPlatforms.indices) {
            val mp = LevelOneData.movingPlatforms[i]
            val pos = world.movingPositions[i]
            Math3D.setTransform(modelMatrix, pos.x, pos.y - mp.thickness * 0.45f, pos.z, sx = mp.width, sy = mp.thickness * 0.85f, sz = mp.depth)
            drawMesh(unitBoxMesh, textures.woodTex, 1f, 1f, 1f, 0.16f, shadowPass)
            // Golden corner trims
            Math3D.setTransform(modelMatrix, pos.x, pos.y - 0.04f, pos.z, sx = mp.width * 1.02f, sy = 0.12f, sz = mp.depth * 0.22f)
            drawMesh(unitBoxMesh, textures.whiteTex, 1.0f, 0.82f, 0.25f, 0.42f, shadowPass)
        }

        // 3. Rainbow Slide with White Safety Rails
        for (sl in LevelOneData.slides) {
            val midY = (sl.startY + sl.endY) * 0.5f
            val midZ = (sl.startZ + sl.endZ) * 0.5f
            val height = sl.startY - sl.endY
            val lenZ = sl.startZ - sl.endZ
            Math3D.setTransform(modelMatrix, sl.x, midY, midZ, sx = sl.width, sy = height, sz = lenZ)
            drawMesh(rainbowSlideMesh, textures.rainbowTex, 1f, 1f, 1f, 0.35f, shadowPass)
        }

        // 4. Stylized Multi-Tier Trees
        for (i in LevelOneData.trees.indices) {
            val tree = LevelOneData.trees[i]
            val s = tree.scale
            val sway = sin(world.worldTime * 1.6f + i) * 1.8f
            // Trunk
            Math3D.setTransform(modelMatrix, tree.x, tree.y + 0.85f * s, tree.z, sx = 0.46f * s, sy = 1.7f * s, sz = 0.46f * s)
            drawMesh(cylinderMesh, textures.woodTex, 0.72f, 0.52f, 0.38f, 0.08f, shadowPass)

            if (i % 2 == 0) {
                // Lush layered pine tree with leaf foliage texture
                Math3D.setTransform(modelMatrix, tree.x, tree.y + 1.95f * s, tree.z, rotZDeg = sway, sx = 2.0f * s, sy = 1.5f * s, sz = 2.0f * s)
                drawMesh(coneMesh, textures.leafTex, 0.18f, 0.78f, 0.36f, 0.14f, shadowPass)
                Math3D.setTransform(modelMatrix, tree.x, tree.y + 2.75f * s, tree.z, rotZDeg = sway * 1.2f, sx = 1.5f * s, sy = 1.3f * s, sz = 1.5f * s)
                drawMesh(coneMesh, textures.leafTex, 0.28f, 0.90f, 0.44f, 0.16f, shadowPass)
            } else {
                // Puffy triple-crown leafy tree with leaf foliage texture
                Math3D.setTransform(modelMatrix, tree.x, tree.y + 2.15f * s, tree.z, rotZDeg = sway, sx = 1.95f * s, sy = 1.65f * s, sz = 1.95f * s)
                drawMesh(smoothSphereMesh, textures.leafTex, 0.20f, 0.82f, 0.34f, 0.14f, shadowPass)
                Math3D.setTransform(modelMatrix, tree.x + 0.48f * s, tree.y + 2.65f * s, tree.z - 0.25f * s, sx = 1.35f * s, sy = 1.25f * s, sz = 1.35f * s)
                drawMesh(smoothSphereMesh, textures.leafTex, 0.30f, 0.92f, 0.40f, 0.16f, shadowPass)
                Math3D.setTransform(modelMatrix, tree.x - 0.45f * s, tree.y + 2.50f * s, tree.z + 0.30f * s, sx = 1.20f * s, sy = 1.15f * s, sz = 1.20f * s)
                drawMesh(smoothSphereMesh, textures.leafTex, 0.24f, 0.86f, 0.38f, 0.16f, shadowPass)
            }
        }

        // 5. 3D Meadow Flowers
        if (!shadowPass) {
            for (fl in flowers) {
                Math3D.setTransform(modelMatrix, fl.x, fl.y + 0.16f, fl.z, sx = 0.06f, sy = 0.32f, sz = 0.06f)
                drawMesh(cylinderMesh, textures.whiteTex, 0.20f, 0.76f, 0.28f, 0.05f, false)
                Math3D.setTransform(modelMatrix, fl.x, fl.y + 0.34f, fl.z, sx = 0.34f, sy = 0.14f, sz = 0.34f)
                drawMesh(smoothSphereMesh, textures.whiteTex, fl.r, fl.g, fl.b, 0.22f, false)
                Math3D.setTransform(modelMatrix, fl.x, fl.y + 0.40f, fl.z, sx = 0.14f, sy = 0.12f, sz = 0.14f)
                drawMesh(smoothSphereMesh, textures.whiteTex, 1.0f, 0.90f, 0.20f, 0.28f, false)
            }
        }

        // 6. Puffy Sky Clouds (skip in shadow pass)
        if (!shadowPass) {
            for (i in LevelOneData.clouds.indices) {
                val cl = LevelOneData.clouds[i]
                val bob = sin(world.worldTime * 0.7f + i) * 0.45f
                val s = cl.scale
                Math3D.setTransform(modelMatrix, cl.x, cl.y + bob, cl.z, sx = s * 1.7f, sy = s * 0.85f, sz = s * 1.2f)
                drawMesh(smoothSphereMesh, textures.whiteTex, 1f, 1f, 1f, 0.04f, false)
                Math3D.setTransform(modelMatrix, cl.x - s * 0.62f, cl.y + bob - 0.15f, cl.z, sx = s * 1.2f, sy = s * 0.70f, sz = s * 0.95f)
                drawMesh(smoothSphereMesh, textures.whiteTex, 0.97f, 0.99f, 1f, 0.04f, false)
                Math3D.setTransform(modelMatrix, cl.x + s * 0.62f, cl.y + bob - 0.12f, cl.z, sx = s * 1.25f, sy = s * 0.74f, sz = s * 0.95f)
                drawMesh(smoothSphereMesh, textures.whiteTex, 0.97f, 0.99f, 1f, 0.04f, false)
            }
        }

        // 7. Detailed Mushroom Trampolines with Spring Collar
        for (i in LevelOneData.trampolines.indices) {
            val tr = LevelOneData.trampolines[i]
            val comp = world.trampolineCompress[i]
            val sy = 1.0f - comp * 0.38f
            // Stem + spring collar
            Math3D.setTransform(modelMatrix, tr.x, tr.y + 0.20f * sy, tr.z, sx = tr.radius * 0.95f, sy = 0.40f * sy, sz = tr.radius * 0.95f)
            drawMesh(cylinderMesh, textures.whiteTex, 0.96f, 0.94f, 0.88f, 0.16f, shadowPass)
            Math3D.setTransform(modelMatrix, tr.x, tr.y + 0.22f * sy, tr.z, sx = tr.radius * 1.15f, sy = 0.35f * sy, sz = tr.radius * 1.15f)
            drawMesh(torusMesh, textures.whiteTex, 1.0f, 0.82f, 0.20f, 0.45f, shadowPass)
            // Smooth rounded spotted toadstool mushroom cap
            Math3D.setTransform(modelMatrix, tr.x, tr.y + 0.44f * sy, tr.z, sx = tr.radius * 2.15f, sy = 0.42f * sy, sz = tr.radius * 2.15f)
            drawMesh(smoothSphereMesh, textures.mushroomTex, 1.0f, 1.0f, 1.0f, 0.38f, shadowPass)
            // Center golden star target ring
            Math3D.setTransform(modelMatrix, tr.x, tr.y + 0.62f * sy, tr.z, sx = tr.radius * 0.95f, sy = 0.24f * sy, sz = tr.radius * 0.95f)
            drawMesh(torusMesh, textures.metalTex, 1.0f, 0.95f, 0.45f, 0.48f, shadowPass)
        }

        // 8. Checkpoint Flags
        for (cp in LevelOneData.checkpoints) {
            Math3D.setTransform(modelMatrix, cp.x, cp.y + 1.25f, cp.z, sx = 0.14f, sy = 2.5f, sz = 0.14f)
            drawMesh(cylinderMesh, textures.whiteTex, 0.92f, 0.95f, 1.0f, 0.45f, shadowPass)
            Math3D.setTransform(modelMatrix, cp.x, cp.y + 2.55f, cp.z, sx = 0.28f, sy = 0.28f, sz = 0.28f)
            drawMesh(smoothSphereMesh, textures.whiteTex, 1.0f, 0.84f, 0.18f, 0.50f, shadowPass)

            val raised = world.activeCheckpointId >= cp.id
            val flagY = if (raised) cp.y + 2.12f else cp.y + 1.08f
            val waveYaw = sin(world.worldTime * 5.2f + cp.id) * 14f
            Math3D.setTransform(modelMatrix, cp.x + 0.52f, flagY, cp.z, rotYDeg = waveYaw, sx = 1.02f, sy = 0.60f, sz = 0.08f)
            if (raised) {
                drawMesh(unitBoxMesh, textures.whiteTex, 0.14f, 0.88f, 0.44f, 0.25f, shadowPass)
            } else {
                drawMesh(unitBoxMesh, textures.whiteTex, 1.0f, 0.55f, 0.18f, 0.25f, shadowPass)
            }
            if (!shadowPass) {
                Math3D.setTransform(modelMatrix, cp.x + 0.52f, flagY, cp.z + 0.05f, rotYDeg = waveYaw, sx = 0.30f, sy = 0.30f, sz = 0.10f)
                drawMesh(starMesh, textures.whiteTex, 1.0f, 0.94f, 0.30f, 0.55f, false)
            }
        }

        // 9. Ornate Goal Gate Arch
        drawGoalGate(shadowPass)

        // 10. Collectibles (Beveled 3D Stars & Halo Rings)
        for (i in LevelOneData.bigStars.indices) {
            if (!world.collectedBigStars[i]) {
                val st = LevelOneData.bigStars[i]
                val bob = sin(world.worldTime * 3.0f + i) * 0.22f
                val spin = (world.worldTime * 95f + i * 45f) % 360f
                Math3D.setTransform(modelMatrix, st.x, st.y + bob, st.z, rotYDeg = spin, sx = 1.25f, sy = 1.25f, sz = 1.25f)
                drawMesh(starMesh, textures.whiteTex, 1.0f, 0.96f, 0.55f, 0.55f, shadowPass)
                if (!shadowPass) {
                    Math3D.setTransform(modelMatrix, st.x, st.y + bob, st.z, rotXDeg = 70f, rotYDeg = -spin, sx = 1.6f, sy = 1.6f, sz = 1.6f)
                    drawMesh(torusMesh, textures.whiteTex, 1.0f, 0.94f, 0.45f, 0.6f, false)
                }
            }
        }
        for (i in LevelOneData.starShards.indices) {
            if (!world.collectedShards[i]) {
                val sh = LevelOneData.starShards[i]
                val bob = sin(world.worldTime * 3.8f + i * 0.6f) * 0.14f
                val spin = (world.worldTime * 130f + i * 30f) % 360f
                Math3D.setTransform(modelMatrix, sh.x, sh.y + bob, sh.z, rotYDeg = spin, sx = 0.52f, sy = 0.52f, sz = 0.52f)
                drawMesh(starMesh, textures.whiteTex, 1.0f, 0.92f, 0.42f, 0.48f, shadowPass)
            }
        }

        // Hidden Galaxy Relics (revealed brightly when Pet Companion is equipped)
        val hasPet = world.selectedPet != com.example.data.PetCompanion.NONE
        for (i in LevelOneData.hiddenRelics.indices) {
            if (!world.collectedHiddenRelics[i]) {
                val rel = LevelOneData.hiddenRelics[i]
                val bob = sin(world.worldTime * 3.2f + i * 1.1f) * 0.20f
                val spin = (world.worldTime * 110f + i * 60f) % 360f
                Math3D.setTransform(modelMatrix, rel.x, rel.y + bob, rel.z, rotYDeg = spin, sx = 0.68f, sy = 0.68f, sz = 0.68f)
                drawMesh(starMesh, textures.whiteTex, 0.28f, 0.92f, 1.0f, 0.65f, shadowPass)
                if (!shadowPass && hasPet) {
                    val pulse = 1.15f + 0.25f * sin(world.worldTime * 5.0f + i)
                    Math3D.setTransform(modelMatrix, rel.x, rel.y + bob, rel.z, rotXDeg = 75f, rotYDeg = -spin, sx = pulse, sy = pulse, sz = pulse)
                    drawMesh(torusMesh, textures.whiteTex, 0.35f, 1.0f, 0.88f, 0.65f, false)
                }
            }
        }

        // 11. Expressive Explorer Character ("Kaan" / "Elif" + Outfit/Hat/Custom Face)
        drawExplorerCharacter(shadowPass, outlinePass = false)

        // 11b. 3D Pet Companion (Robot Cat / Mini Dragon)
        if (world.selectedPet != com.example.data.PetCompanion.NONE) {
            drawPetCompanion(shadowPass, outlinePass = false)
        }

        // 12. Co-op Partner or Bot Explorer
        if (world.partnerActive) {
            drawPartnerExplorer(shadowPass, outlinePass = false)
        }
    }

    private fun drawGoalGate(shadowPass: Boolean) {
        val g = LevelOneData.goalGatePos
        // Stone pedestals
        Math3D.setTransform(modelMatrix, g.x - 1.95f, g.y + 0.35f, g.z, sx = 0.95f, sy = 0.70f, sz = 0.95f)
        drawMesh(unitBoxMesh, textures.rockTex, 1.0f, 0.98f, 0.95f, 0.12f, shadowPass)
        Math3D.setTransform(modelMatrix, g.x + 1.95f, g.y + 0.35f, g.z, sx = 0.95f, sy = 0.70f, sz = 0.95f)
        drawMesh(unitBoxMesh, textures.rockTex, 1.0f, 0.98f, 0.95f, 0.12f, shadowPass)
        // Pillars with brushed metal/marble finish
        Math3D.setTransform(modelMatrix, g.x - 1.95f, g.y + 2.0f, g.z, sx = 0.52f, sy = 2.8f, sz = 0.52f)
        drawMesh(cylinderMesh, textures.metalTex, 0.98f, 0.96f, 0.90f, 0.45f, shadowPass)
        Math3D.setTransform(modelMatrix, g.x + 1.95f, g.y + 2.0f, g.z, sx = 0.52f, sy = 2.8f, sz = 0.52f)
        drawMesh(cylinderMesh, textures.metalTex, 0.98f, 0.96f, 0.90f, 0.45f, shadowPass)
        // Curved Portal Ring & Crown
        Math3D.setTransform(modelMatrix, g.x, g.y + 3.45f, g.z, rotXDeg = 90f, sx = 3.85f, sy = 0.65f, sz = 2.35f)
        drawMesh(torusMesh, textures.metalTex, 0.24f, 0.76f, 1.0f, 0.60f, shadowPass)
        val spin = (world.worldTime * 80f) % 360f
        Math3D.setTransform(modelMatrix, g.x, g.y + 4.85f, g.z, rotYDeg = spin, sx = 1.25f, sy = 1.25f, sz = 1.25f)
        drawMesh(starMesh, textures.metalTex, 1.0f, 0.95f, 0.42f, 0.72f, shadowPass)
    }

    private fun drawExplorerCharacter(shadowPass: Boolean, outlinePass: Boolean) {
        val px = world.playerPos.x
        val py = world.playerPos.y
        val pz = world.playerPos.z
        val yaw = world.playerYawDeg
        val sx = world.scaleX
        val sy = world.scaleY
        val sz = world.scaleZ

        val swing = sin(world.runPhase) * 30f
        val rad = yaw * Math3D.DEG_TO_RAD
        val fwdX = sin(rad)
        val fwdZ = cos(rad)
        val rightX = cos(rad)
        val rightZ = -sin(rad)

        fun emitPart(mesh: Mesh, r: Float, g: Float, b: Float, spec: Float = 0.22f) {
            if (outlinePass) {
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(outlineShader.uMvpMatrix, 1, false, mvpMatrix, 0)
                mesh.draw(outlineShader.aPosition, outlineShader.aNormal)
            } else {
                drawMesh(mesh, textures.whiteTex, r, g, b, spec, shadowPass)
            }
        }

        // Boots + Legs (capsule legs + rounded shoes)
        for (side in -1..1 step 2) {
            val sideF = side.toFloat()
            val legSwing = swing * sideF
            Math3D.setTransform(
                modelMatrix,
                px + rightX * 0.15f * sideF, py + 0.34f * sy, pz + rightZ * 0.15f * sideF,
                rotYDeg = yaw, rotXDeg = legSwing,
                sx = 0.34f * sx, sy = 0.42f * sy, sz = 0.34f * sz
            )
            emitPart(capsuleMesh, 0.16f, 0.34f, 0.72f)

            val footOffset = sin(legSwing * Math3D.DEG_TO_RAD) * 0.14f
            Math3D.setTransform(
                modelMatrix,
                px + rightX * 0.15f * sideF + fwdX * (0.04f + footOffset),
                py + 0.11f * sy,
                pz + rightZ * 0.15f * sideF + fwdZ * (0.04f + footOffset),
                rotYDeg = yaw,
                sx = 0.23f * sx, sy = 0.20f * sy, sz = 0.32f * sz
            )
            emitPart(smoothSphereMesh, 1.0f, 0.45f, 0.16f, 0.32f)
        }

        val outfit = world.selectedOutfit
        val isElif = world.selectedCharacter == com.example.data.ExplorerCharacter.ELIF
        val hat = world.selectedHat

        // Rounded Tunic Torso + Belt (uses selected outfit colors)
        Math3D.setTransform(
            modelMatrix,
            px, py + 0.72f * sy, pz,
            rotYDeg = yaw,
            sx = 0.86f * sx, sy = 0.64f * sy, sz = 0.66f * sz
        )
        emitPart(capsuleMesh, outfit.glR, outfit.glG, outfit.glB, 0.24f)

        if (!outlinePass && !shadowPass) {
            Math3D.setTransform(
                modelMatrix,
                px, py + 0.56f * sy, pz,
                rotYDeg = yaw,
                sx = 0.48f * sx, sy = 0.10f * sy, sz = 0.36f * sz
            )
            emitPart(cylinderMesh, 1.0f, 0.80f, 0.20f, 0.48f)
        }

        // Explorer Backpack & Twin Thrusters
        Math3D.setTransform(
            modelMatrix,
            px - fwdX * 0.23f, py + 0.76f * sy, pz - fwdZ * 0.23f,
            rotYDeg = yaw,
            sx = 0.36f * sx, sy = 0.42f * sy, sz = 0.22f * sz
        )
        emitPart(smoothSphereMesh, 1.0f, 0.36f, 0.28f, 0.28f)

        // Fluttering Cape!
        val capeFlutter = -22f - sin(world.worldTime * 8f + world.runPhase) * 8f
        Math3D.setTransform(
            modelMatrix,
            px - fwdX * 0.24f, py + 0.62f * sy, pz - fwdZ * 0.24f,
            rotYDeg = yaw, rotXDeg = capeFlutter,
            sx = 0.50f * sx, sy = 0.56f * sy, sz = 0.06f * sz
        )
        emitPart(unitBoxMesh, if (isElif) 0.96f else outfit.glR * 0.9f, if (isElif) 0.32f else 0.26f, if (isElif) 0.72f else 0.32f, 0.16f)

        // Capsule Arms + Gloved Hands
        for (side in -1..1 step 2) {
            val sideF = side.toFloat()
            val armSwing = -swing * 0.85f * sideF
            Math3D.setTransform(
                modelMatrix,
                px + rightX * 0.34f * sideF, py + 0.72f * sy, pz + rightZ * 0.34f * sideF,
                rotYDeg = yaw, rotXDeg = armSwing,
                sx = 0.26f * sx, sy = 0.40f * sy, sz = 0.26f * sz
            )
            emitPart(capsuleMesh, (outfit.glR + 0.12f).coerceAtMost(1f), (outfit.glG + 0.10f).coerceAtMost(1f), (outfit.glB + 0.10f).coerceAtMost(1f))

            val handFwd = sin(armSwing * Math3D.DEG_TO_RAD) * 0.16f
            Math3D.setTransform(
                modelMatrix,
                px + rightX * 0.36f * sideF + fwdX * handFwd,
                py + 0.50f * sy,
                pz + rightZ * 0.36f * sideF + fwdZ * handFwd,
                rotYDeg = yaw,
                sx = 0.18f * sx, sy = 0.18f * sy, sz = 0.18f * sz
            )
            emitPart(smoothSphereMesh, 1.0f, 0.94f, 0.86f)
        }

        // Sculpted Rounded Head
        Math3D.setTransform(
            modelMatrix,
            px, py + 1.28f * sy, pz,
            rotYDeg = yaw,
            sx = 0.66f * sx, sy = 0.62f * sy, sz = 0.64f * sz
        )
        emitPart(smoothSphereMesh, 1.0f, 0.84f, 0.72f, 0.16f)

        val isMina = world.selectedCharacter == com.example.data.ExplorerCharacter.MINA
        val isAtlas = world.selectedCharacter == com.example.data.ExplorerCharacter.ATLAS

        // Elif / Mina twin side hair buns
        if (isElif || isMina) {
            for (side in -1..1 step 2) {
                val sf = side.toFloat()
                Math3D.setTransform(
                    modelMatrix,
                    px - fwdX * 0.10f + rightX * 0.33f * sf,
                    py + 1.26f * sy,
                    pz - fwdZ * 0.10f + rightZ * 0.33f * sf,
                    rotYDeg = yaw,
                    sx = 0.24f * sx, sy = 0.26f * sy, sz = 0.24f * sz
                )
                emitPart(
                    smoothSphereMesh,
                    if (isMina) 0.48f else 0.32f,
                    if (isMina) 0.24f else 0.18f,
                    if (isMina) 0.62f else 0.12f,
                    0.14f
                )
            }
        }
        // Atlas pilot visor band
        if (isAtlas && !outlinePass && !shadowPass) {
            Math3D.setTransform(
                modelMatrix,
                px + fwdX * 0.28f, py + 1.28f * sy, pz + fwdZ * 0.28f,
                rotYDeg = yaw,
                sx = 0.46f * sx, sy = 0.14f * sy, sz = 0.14f * sz
            )
            emitPart(smoothSphereMesh, 0.16f, 0.88f, 1.0f, 0.72f)
        }

        // Selected Hat
        when (hat) {
            com.example.data.ExplorerHat.EXPLORER_CAP -> {
                Math3D.setTransform(
                    modelMatrix,
                    px - fwdX * 0.02f, py + 1.44f * sy, pz - fwdZ * 0.02f,
                    rotYDeg = yaw,
                    sx = 0.68f * sx, sy = 0.38f * sy, sz = 0.68f * sz
                )
                emitPart(smoothSphereMesh, 1.0f, 0.76f, 0.14f, 0.32f)

                Math3D.setTransform(
                    modelMatrix,
                    px + fwdX * 0.20f, py + 1.39f * sy, pz + fwdZ * 0.20f,
                    rotYDeg = yaw, rotXDeg = -8f,
                    sx = 0.54f * sx, sy = 0.08f * sy, sz = 0.42f * sz
                )
                emitPart(smoothSphereMesh, 0.98f, 0.64f, 0.10f, 0.28f)
            }
            com.example.data.ExplorerHat.STAR_CROWN -> {
                Math3D.setTransform(
                    modelMatrix,
                    px, py + 1.54f * sy, pz,
                    rotYDeg = yaw,
                    sx = 0.54f * sx, sy = 0.32f * sy, sz = 0.54f * sz
                )
                emitPart(torusMesh, 1.0f, 0.86f, 0.18f, 0.60f)
                Math3D.setTransform(
                    modelMatrix,
                    px + fwdX * 0.14f, py + 1.66f * sy, pz + fwdZ * 0.14f,
                    rotYDeg = yaw,
                    sx = 0.32f * sx, sy = 0.32f * sy, sz = 0.32f * sz
                )
                emitPart(starMesh, 1.0f, 0.92f, 0.30f, 0.65f)
            }
            com.example.data.ExplorerHat.AVIATOR -> {
                Math3D.setTransform(
                    modelMatrix,
                    px, py + 1.44f * sy, pz,
                    rotYDeg = yaw,
                    sx = 0.68f * sx, sy = 0.40f * sy, sz = 0.68f * sz
                )
                emitPart(smoothSphereMesh, 0.24f, 0.62f, 0.98f, 0.38f)
                Math3D.setTransform(
                    modelMatrix,
                    px + fwdX * 0.26f, py + 1.42f * sy, pz + fwdZ * 0.26f,
                    rotYDeg = yaw,
                    sx = 0.46f * sx, sy = 0.15f * sy, sz = 0.16f * sz
                )
                emitPart(smoothSphereMesh, 0.28f, 0.92f, 1.0f, 0.65f)
            }
            com.example.data.ExplorerHat.NONE -> {
                Math3D.setTransform(
                    modelMatrix,
                    px - fwdX * 0.04f, py + 1.42f * sy, pz - fwdZ * 0.04f,
                    rotYDeg = yaw,
                    sx = 0.64f * sx, sy = 0.32f * sy, sz = 0.64f * sz
                )
                emitPart(smoothSphereMesh, 0.30f, 0.18f, 0.12f, 0.15f)
            }
        }

        // Expressive Face Details OR On-Device Custom Face Medallion
        if (!outlinePass && !shadowPass) {
            if (customFaceTex != 0) {
                Math3D.setTransform(
                    modelMatrix,
                    px + fwdX * 0.335f,
                    py + 1.27f * sy,
                    pz + fwdZ * 0.335f,
                    rotYDeg = yaw,
                    sx = 0.44f * sx, sy = 0.44f * sy, sz = 1f
                )
                drawMesh(faceDiscMesh, customFaceTex, 1f, 1f, 1f, 0.12f, false)
            } else {
                for (side in -1..1 step 2) {
                    val sideF = side.toFloat()
                    Math3D.setTransform(
                        modelMatrix,
                        px + fwdX * 0.28f + rightX * 0.11f * sideF,
                        py + 1.27f * sy,
                        pz + fwdZ * 0.28f + rightZ * 0.11f * sideF,
                        rotYDeg = yaw,
                        sx = 0.13f * sx, sy = 0.15f * sy, sz = 0.08f * sz
                    )
                    emitPart(smoothSphereMesh, 1f, 1f, 1f, 0.55f)

                    Math3D.setTransform(
                        modelMatrix,
                        px + fwdX * 0.31f + rightX * 0.11f * sideF,
                        py + 1.27f * sy,
                        pz + fwdZ * 0.31f + rightZ * 0.11f * sideF,
                        rotYDeg = yaw,
                        sx = 0.08f * sx, sy = 0.10f * sy, sz = 0.06f * sz
                    )
                    emitPart(smoothSphereMesh, 0.10f, 0.14f, 0.28f, 0.65f)

                    Math3D.setTransform(
                        modelMatrix,
                        px + fwdX * 0.25f + rightX * 0.18f * sideF,
                        py + 1.19f * sy,
                        pz + fwdZ * 0.25f + rightZ * 0.18f * sideF,
                        rotYDeg = yaw,
                        sx = 0.10f * sx, sy = 0.07f * sy, sz = 0.06f * sz
                    )
                    emitPart(smoothSphereMesh, 1.0f, 0.56f, 0.58f, 0.1f)
                }

                Math3D.setTransform(
                    modelMatrix,
                    px + fwdX * 0.32f, py + 1.21f * sy, pz + fwdZ * 0.32f,
                    rotYDeg = yaw,
                    sx = 0.08f * sx, sy = 0.07f * sy, sz = 0.08f * sz
                )
                emitPart(smoothSphereMesh, 0.98f, 0.70f, 0.58f, 0.18f)
            }
        }
    }

    private fun drawPetCompanion(shadowPass: Boolean, outlinePass: Boolean) {
        val px = world.petPos.x
        val py = world.petPos.y
        val pz = world.petPos.z
        val yaw = world.petYawDeg
        val rad = yaw * Math3D.DEG_TO_RAD
        val fwdX = sin(rad)
        val fwdZ = cos(rad)
        val rightX = cos(rad)
        val rightZ = -sin(rad)

        fun emitPart(mesh: Mesh, r: Float, g: Float, b: Float, spec: Float = 0.35f) {
            if (outlinePass) {
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(outlineShader.uMvpMatrix, 1, false, mvpMatrix, 0)
                mesh.draw(outlineShader.aPosition, outlineShader.aNormal)
            } else {
                drawMesh(mesh, textures.whiteTex, r, g, b, spec, shadowPass)
            }
        }

        if (world.selectedPet == com.example.data.PetCompanion.ROBOT_CAT) {
            // Sleek Robot Cat (metallic sky-white & cyan visor)
            Math3D.setTransform(modelMatrix, px, py, pz, rotYDeg = yaw, sx = 0.44f, sy = 0.36f, sz = 0.56f)
            emitPart(smoothSphereMesh, 0.90f, 0.95f, 1.0f, 0.55f)
            Math3D.setTransform(modelMatrix, px + fwdX * 0.22f, py + 0.24f, pz + fwdZ * 0.22f, rotYDeg = yaw, sx = 0.38f, sy = 0.36f, sz = 0.38f)
            emitPart(smoothSphereMesh, 0.94f, 0.97f, 1.0f, 0.55f)
            for (side in -1..1 step 2) {
                val sf = side.toFloat()
                Math3D.setTransform(modelMatrix, px + fwdX * 0.20f + rightX * 0.12f * sf, py + 0.44f, pz + fwdZ * 0.20f + rightZ * 0.12f * sf, rotYDeg = yaw, sx = 0.14f, sy = 0.18f, sz = 0.14f)
                emitPart(coneMesh, 0.22f, 0.84f, 1.0f, 0.6f)
            }
            if (!outlinePass && !shadowPass) {
                Math3D.setTransform(modelMatrix, px + fwdX * 0.36f, py + 0.24f, pz + fwdZ * 0.36f, rotYDeg = yaw, sx = 0.28f, sy = 0.12f, sz = 0.10f)
                emitPart(smoothSphereMesh, 0.12f, 0.96f, 0.92f, 0.75f)
            }
            val tailWag = sin(world.worldTime * 7f) * 28f
            Math3D.setTransform(modelMatrix, px - fwdX * 0.28f, py + 0.18f, pz - fwdZ * 0.28f, rotYDeg = yaw + tailWag, rotXDeg = -35f, sx = 0.10f, sy = 0.34f, sz = 0.10f)
            emitPart(capsuleMesh, 0.22f, 0.84f, 1.0f, 0.5f)
        } else {
            // Cheerful Mini Dragon (emerald body + flapping golden wings)
            Math3D.setTransform(modelMatrix, px, py, pz, rotYDeg = yaw, sx = 0.44f, sy = 0.36f, sz = 0.58f)
            emitPart(smoothSphereMesh, 0.22f, 0.84f, 0.44f, 0.42f)
            Math3D.setTransform(modelMatrix, px + fwdX * 0.24f, py + 0.22f, pz + fwdZ * 0.24f, rotYDeg = yaw, sx = 0.36f, sy = 0.32f, sz = 0.42f)
            emitPart(smoothSphereMesh, 0.26f, 0.88f, 0.48f, 0.42f)
            val flap = sin(world.worldTime * 11f) * 26f
            for (side in -1..1 step 2) {
                val sf = side.toFloat()
                Math3D.setTransform(modelMatrix, px + rightX * 0.26f * sf, py + 0.14f, pz + rightZ * 0.26f * sf, rotYDeg = yaw, rotZDeg = flap * sf, sx = 0.42f, sy = 0.06f, sz = 0.26f)
                emitPart(smoothSphereMesh, 1.0f, 0.76f, 0.18f, 0.48f)
            }
            Math3D.setTransform(modelMatrix, px - fwdX * 0.30f, py + 0.06f, pz - fwdZ * 0.30f, rotYDeg = yaw, rotXDeg = 55f, sx = 0.14f, sy = 0.38f, sz = 0.14f)
            emitPart(coneMesh, 1.0f, 0.76f, 0.18f, 0.42f)
        }
    }

    private fun drawPartnerExplorer(shadowPass: Boolean, outlinePass: Boolean) {
        val px = world.partnerPos.x
        val py = world.partnerPos.y
        val pz = world.partnerPos.z
        val yaw = world.partnerYawDeg
        val swing = sin(world.partnerRunPhase) * 26f
        val rad = yaw * Math3D.DEG_TO_RAD
        val fwdX = sin(rad)
        val fwdZ = cos(rad)
        val rightX = cos(rad)
        val rightZ = -sin(rad)

        val suitR = if (world.partnerIsBot) 0.12f else 0.56f
        val suitG = if (world.partnerIsBot) 0.78f else 0.34f
        val suitB = if (world.partnerIsBot) 0.86f else 0.96f

        fun emitPart(mesh: Mesh, r: Float, g: Float, b: Float, spec: Float = 0.28f) {
            if (outlinePass) {
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(outlineShader.uMvpMatrix, 1, false, mvpMatrix, 0)
                mesh.draw(outlineShader.aPosition, outlineShader.aNormal)
            } else {
                drawMesh(mesh, textures.whiteTex, r, g, b, spec, shadowPass)
            }
        }

        for (side in -1..1 step 2) {
            val sideF = side.toFloat()
            Math3D.setTransform(
                modelMatrix,
                px + rightX * 0.14f * sideF, py + 0.34f, pz + rightZ * 0.14f * sideF,
                rotYDeg = yaw, rotXDeg = swing * sideF,
                sx = 0.32f, sy = 0.40f, sz = 0.32f
            )
            emitPart(capsuleMesh, 0.24f, 0.26f, 0.45f)
        }

        Math3D.setTransform(modelMatrix, px, py + 0.72f, pz, rotYDeg = yaw, sx = 0.82f, sy = 0.62f, sz = 0.64f)
        emitPart(capsuleMesh, suitR, suitG, suitB, 0.32f)

        for (side in -1..1 step 2) {
            val sideF = side.toFloat()
            Math3D.setTransform(
                modelMatrix,
                px + rightX * 0.33f * sideF, py + 0.72f, pz + rightZ * 0.33f * sideF,
                rotYDeg = yaw, rotXDeg = -swing * 0.8f * sideF,
                sx = 0.24f, sy = 0.38f, sz = 0.24f
            )
            emitPart(capsuleMesh, suitR * 1.05f, suitG * 1.05f, suitB * 1.05f)
        }

        Math3D.setTransform(modelMatrix, px, py + 1.26f, pz, rotYDeg = yaw, sx = 0.64f, sy = 0.60f, sz = 0.62f)
        emitPart(
            smoothSphereMesh,
            if (world.partnerIsBot) 0.84f else 1.0f,
            if (world.partnerIsBot) 0.92f else 0.84f,
            if (world.partnerIsBot) 0.98f else 0.72f
        )

        if (world.partnerIsBot) {
            // Glowing Bot Antenna + Visor
            Math3D.setTransform(modelMatrix, px, py + 1.62f, pz, sx = 0.08f, sy = 0.34f, sz = 0.08f)
            emitPart(cylinderMesh, 0.45f, 0.55f, 0.68f)
            Math3D.setTransform(modelMatrix, px, py + 1.82f, pz, sx = 0.18f, sy = 0.18f, sz = 0.18f)
            emitPart(smoothSphereMesh, 1.0f, 0.85f, 0.20f, 0.70f)
            if (!outlinePass && !shadowPass) {
                Math3D.setTransform(modelMatrix, px + fwdX * 0.26f, py + 1.27f, pz + fwdZ * 0.26f, rotYDeg = yaw, sx = 0.44f, sy = 0.16f, sz = 0.14f)
                emitPart(smoothSphereMesh, 0.10f, 0.95f, 1.0f, 0.75f)
            }
        } else if (!outlinePass && !shadowPass) {
            Math3D.setTransform(modelMatrix, px, py + 1.42f, pz, rotYDeg = yaw, sx = 0.66f, sy = 0.36f, sz = 0.66f)
            emitPart(smoothSphereMesh, 0.56f, 0.34f, 0.96f)
            for (side in -1..1 step 2) {
                val sf = side.toFloat()
                Math3D.setTransform(modelMatrix, px + fwdX * 0.28f + rightX * 0.11f * sf, py + 1.26f, pz + fwdZ * 0.28f + rightZ * 0.11f * sf, rotYDeg = yaw, sx = 0.10f, sy = 0.12f, sz = 0.07f)
                emitPart(smoothSphereMesh, 0.12f, 0.16f, 0.30f)
            }
        }
    }

    private fun drawHeroOutlines() {
        GLES20.glUseProgram(outlineShader.programId)
        GLES20.glCullFace(GLES20.GL_FRONT)
        GLES20.glUniform1f(outlineShader.uOutlineWidth, 0.036f)
        GLES20.glUniform4f(outlineShader.uOutlineColor, 0.06f, 0.10f, 0.24f, 1f)
        drawExplorerCharacter(shadowPass = false, outlinePass = true)
        if (world.selectedPet != com.example.data.PetCompanion.NONE) {
            drawPetCompanion(shadowPass = false, outlinePass = true)
        }
        if (world.partnerActive) {
            drawPartnerExplorer(shadowPass = false, outlinePass = true)
        }
        // Subtle toon outlines on Big Stars & Trampoline Caps for strong Nintendo Switch readability
        for (i in LevelOneData.bigStars.indices) {
            if (!world.collectedBigStars[i]) {
                val st = LevelOneData.bigStars[i]
                val bob = sin(world.worldTime * 3.0f + i) * 0.22f
                val spin = (world.worldTime * 95f + i * 45f) % 360f
                Math3D.setTransform(modelMatrix, st.x, st.y + bob, st.z, rotYDeg = spin, sx = 1.25f, sy = 1.25f, sz = 1.25f)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(outlineShader.uMvpMatrix, 1, false, mvpMatrix, 0)
                starMesh.draw(outlineShader.aPosition, outlineShader.aNormal)
            }
        }
        for (i in LevelOneData.trampolines.indices) {
            val tr = LevelOneData.trampolines[i]
            val comp = world.trampolineCompress[i]
            val sy = 1.0f - comp * 0.38f
            Math3D.setTransform(modelMatrix, tr.x, tr.y + 0.44f * sy, tr.z, sx = tr.radius * 2.15f, sy = 0.42f * sy, sz = tr.radius * 2.15f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(outlineShader.uMvpMatrix, 1, false, mvpMatrix, 0)
            smoothSphereMesh.draw(outlineShader.aPosition, outlineShader.aNormal)
        }
        GLES20.glCullFace(GLES20.GL_BACK)
    }

    private fun drawGrassPass() {
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUseProgram(grassShader.programId)
        GLES20.glUniform1f(grassShader.uTime, world.worldTime)
        for (gt in LevelOneData.grassTufts) {
            Math3D.setTransform(modelMatrix, gt.x, gt.y, gt.z, sx = gt.scale, sy = gt.scale, sz = gt.scale)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(grassShader.uMvpMatrix, 1, false, mvpMatrix, 0)
            GLES20.glUniform3f(grassShader.uWorldOffset, gt.x, gt.y, gt.z)
            grassTuftMesh.draw(grassShader.aPosition, grassShader.aNormal, aColor = grassShader.aColor)
        }
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun drawWaterPass() {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glUseProgram(waveShader.programId)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.waterTex)
        GLES20.glUniform1i(waveShader.uWaterTex, 0)
        GLES20.glUniform1f(waveShader.uTime, world.worldTime)
        GLES20.glUniform1f(waveShader.uWaveAmp, if (world.lowGraphics) 0.0f else 0.05f)
        GLES20.glUniform4f(waveShader.uTint, 1f, 1f, 1f, 0.88f)
        for (pond in LevelOneData.waterPonds) {
            Math3D.setTransform(modelMatrix, pond.x, pond.y, pond.z, sx = pond.width, sy = 1f, sz = pond.depth)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(waveShader.uMvpMatrix, 1, false, mvpMatrix, 0)
            waterGridMesh.draw(waveShader.aPosition, waveShader.aNormal, waveShader.aUv, waveShader.aColor)
        }
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawTranslucentPass() {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUseProgram(unlitShader.programId)

        // Contact Drop Shadow directly under explorer
        if (world.shadowVisible) {
            val s = 0.58f * world.shadowScale
            Math3D.setTransform(modelMatrix, world.playerPos.x, world.shadowY, world.playerPos.z, sx = s, sy = 1f, sz = s)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(unlitShader.uMvpMatrix, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(unlitShader.uColor, 0.05f, 0.10f, 0.22f, 0.34f * world.shadowScale)
            discMesh.draw(unlitShader.aPosition)
        }

        // Glowing Goal Portal Energy Rings & Core Disc
        run {
            val g = LevelOneData.goalGatePos
            val pulse = 1.0f + 0.08f * sin(world.worldTime * 3.5f)
            Math3D.setTransform(modelMatrix, g.x, g.y + 2.15f, g.z, rotXDeg = 90f, sx = 3.15f * pulse, sy = 1f, sz = 3.35f * pulse)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(unlitShader.uMvpMatrix, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(unlitShader.uColor, 0.34f, 0.88f, 1.0f, 0.34f)
            discMesh.draw(unlitShader.aPosition)

            for (ringIdx in 0 until 2) {
                val spin = world.worldTime * (65f + ringIdx * 45f)
                val rs = (2.4f - ringIdx * 0.7f) * pulse
                Math3D.setTransform(modelMatrix, g.x, g.y + 2.15f, g.z, rotXDeg = 90f, rotZDeg = spin, sx = rs, sy = 0.35f, sz = rs)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(unlitShader.uMvpMatrix, 1, false, mvpMatrix, 0)
                GLES20.glUniform4f(unlitShader.uColor, if (ringIdx == 0) 0.55f else 1.0f, 0.96f, if (ringIdx == 0) 1.0f else 0.55f, 0.52f)
                torusMesh.draw(unlitShader.aPosition)
            }
        }

        // Swirling Wind Tunnel Rings
        for (wt in LevelOneData.windTunnels) {
            for (ring in 0 until 5) {
                val frac = ((world.worldTime * 0.50f + ring * 0.20f) % 1.0f)
                val ry = wt.baseY + frac * wt.height
                val alpha = sin(frac * 3.14159f) * 0.38f
                val rScale = wt.radius * (1.2f + 0.3f * sin(frac * 6.28f))
                Math3D.setTransform(modelMatrix, wt.x, ry, wt.z, rotYDeg = world.worldTime * 90f, sx = rScale, sy = 0.45f, sz = rScale)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(unlitShader.uMvpMatrix, 1, false, mvpMatrix, 0)
                GLES20.glUniform4f(unlitShader.uColor, 0.72f, 0.96f, 1.0f, alpha)
                torusMesh.draw(unlitShader.aPosition)
            }
        }

        // 3D Dust & Star Sparkle Particles
        for (p in world.particles) {
            if (!p.active) continue
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            val s = p.size * (0.6f + 0.5f * alpha)
            Math3D.setTransform(modelMatrix, p.x, p.y, p.z, sx = s, sy = s, sz = s)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(unlitShader.uMvpMatrix, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(unlitShader.uColor, p.r, p.g, p.b, alpha * 0.92f)
            smoothSphereMesh.draw(unlitShader.aPosition)
        }

        // Ambient Magical Sun-Motes / Fireflies drifting near islands
        if (!world.lowGraphics) {
            for (idx in LevelOneData.bigStars.indices) {
                val st = LevelOneData.bigStars[idx]
                for (m in 0 until 4) {
                    val phase = world.worldTime * 1.4f + idx * 1.7f + m * 1.57f
                    val mx = st.x + cos(phase) * 2.1f
                    val my = st.y + 0.6f + sin(phase * 1.6f) * 0.55f
                    val mz = st.z + sin(phase * 0.9f) * 2.1f
                    val pulseAlpha = (0.35f + 0.35f * sin(phase * 2.4f)).coerceIn(0.1f, 0.75f)
                    Math3D.setTransform(modelMatrix, mx, my, mz, sx = 0.14f, sy = 0.14f, sz = 0.14f)
                    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                    GLES20.glUniformMatrix4fv(unlitShader.uMvpMatrix, 1, false, mvpMatrix, 0)
                    GLES20.glUniform4f(unlitShader.uColor, 1.0f, 0.96f, 0.55f, pulseAlpha)
                    smoothSphereMesh.draw(unlitShader.aPosition)
                }
            }
        }

        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }
}
