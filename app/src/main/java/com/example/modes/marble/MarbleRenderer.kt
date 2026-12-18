package com.example.modes.marble

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game3d.KidCharacterRenderer3D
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
import kotlin.math.sin

class MarbleRenderer(
    private val world: MarbleWorldState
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
    private lateinit var starMesh: Mesh
    private lateinit var torusMesh: Mesh
    private lateinit var discMesh: Mesh
    private lateinit var smileArcMesh: Mesh
    private lateinit var faceDiscMesh: Mesh
    private lateinit var crystalMesh: Mesh

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val identityMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var lastFrameNs = 0L

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.36f, 0.74f, 0.98f, 1f)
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
        smoothSphereMesh = MeshFactory.createSmoothSphere(0.5f, 16, 22)
        capsuleMesh = MeshFactory.createCapsule()
        cylinderMesh = MeshFactory.createCylinder()
        starMesh = MeshFactory.createBeveledStarMesh()
        torusMesh = MeshFactory.createTorusRing()
        discMesh = MeshFactory.createDisc(24)
        smileArcMesh = MeshFactory.createSmileArcMesh()
        faceDiscMesh = MeshFactory.createVerticalFaceDisc(24)
        crystalMesh = MeshFactory.createCrystalMesh()

        Matrix.setIdentityM(identityMatrix, 0)
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 52f, aspect, 0.4f, 220f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        world.step(dt)

        Matrix.setLookAtM(
            viewMatrix, 0,
            world.camPos.x, world.camPos.y, world.camPos.z,
            world.camTarget.x, world.camTarget.y, world.camTarget.z,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val course = world.activeCourse

        // 1. Sky Dome
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glCullFace(GLES20.GL_FRONT)
        GLES20.glUseProgram(skyDomeShader.programId)
        Math3D.setTransform(modelMatrix, world.camPos.x, world.camPos.y, world.camPos.z, sx = 120f, sy = 120f, sz = 120f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(skyDomeShader.uMvpMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniform3f(skyDomeShader.uSunDir, 0.42f, 0.80f, 0.42f)
        GLES20.glUniform1f(skyDomeShader.uTime, world.worldTime)
        skyDomeShader.applySkyPalette(
            course.skyHorizon[0], course.skyHorizon[1], course.skyHorizon[2],
            course.skyMid[0], course.skyMid[1], course.skyMid[2],
            course.skyZenith[0], course.skyZenith[1], course.skyZenith[2],
            course.starIntensity
        )
        skyDomeMesh.draw(skyDomeShader.aPosition)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)

        // 2. Stylized World Pass
        GLES20.glUseProgram(worldShader.programId)
        GLES20.glUniformMatrix4fv(worldShader.uLightVpMatrix, 1, false, identityMatrix, 0)
        GLES20.glUniform1f(worldShader.uUseShadows, 0f)
        GLES20.glUniform3f(worldShader.uLightDir, 0.45f, 0.82f, 0.40f)
        GLES20.glUniform3f(worldShader.uCameraPos, world.camPos.x, world.camPos.y, world.camPos.z)
        GLES20.glUniform3f(worldShader.uFogColor, course.fogColor[0], course.fogColor[1], course.fogColor[2])
        GLES20.glUniform1f(worldShader.uFogDensity, 0.008f)

        drawCourse(course)
        drawInnerHeroPilot()

        // 3. Translucent Marble Crystal Shell, Shadow, Goal Vortex & Particles
        drawTranslucentLayer(course)
    }

    private fun drawCourse(c: MarbleCourseSpec) {
        // Static decks with checkered sky tiles & crystal corners
        for (d in c.decks) {
            Math3D.setTransform(modelMatrix, d.x, d.topY - d.thickness * 0.5f, d.z, sx = d.width, sy = d.thickness, sz = d.depth)
            drawMesh(unitBoxMesh, textures.marbleTileTex, d.r, d.g, d.b, 0.40f)
            Math3D.setTransform(modelMatrix, d.x, d.topY - 0.06f, d.z, sx = d.width + 0.14f, sy = 0.14f, sz = d.depth + 0.14f)
            drawMesh(unitBoxMesh, textures.whiteTex, 1.0f, 0.96f, 0.90f, 0.42f)
            Math3D.setTransform(modelMatrix, d.x - d.width * 0.46f, d.topY, d.z + d.depth * 0.44f, sx = 0.45f, sy = 0.72f, sz = 0.45f)
            drawMesh(crystalMesh, textures.metalTex, 0.45f, 0.94f, 1.0f, 0.75f)
            Math3D.setTransform(modelMatrix, d.x + d.width * 0.46f, d.topY, d.z + d.depth * 0.44f, sx = 0.45f, sy = 0.72f, sz = 0.45f)
            drawMesh(crystalMesh, textures.metalTex, 1.0f, 0.65f, 0.88f, 0.75f)
        }

        // Moving bridges
        for (i in c.movers.indices) {
            val m = c.movers[i]
            val mp = world.moverPositions[i]
            Math3D.setTransform(modelMatrix, mp.x, mp.y - 0.42f, mp.z, sx = m.width, sy = 0.84f, sz = m.depth)
            drawMesh(unitBoxMesh, textures.woodTex, 1.0f, 0.88f, 0.42f, 0.34f)
        }

        // Bouncy neon pinball bumpers
        for (i in c.bumpers.indices) {
            val b = c.bumpers[i]
            val pulse = 1.0f + 0.10f * sin(world.worldTime * 6f + i)
            Math3D.setTransform(modelMatrix, b.x, b.y - 0.25f, b.z, sx = b.radius * 1.4f, sy = 0.6f, sz = b.radius * 1.4f)
            drawMesh(cylinderMesh, textures.metalTex, 0.92f, 0.95f, 1.0f, 0.55f)
            Math3D.setTransform(modelMatrix, b.x, b.y + 0.15f, b.z, sx = b.radius * 2.0f * pulse, sy = 0.65f, sz = b.radius * 2.0f * pulse)
            drawMesh(torusMesh, textures.metalTex, 1.0f, 0.28f, 0.72f, 0.72f)
            Math3D.setTransform(modelMatrix, b.x, b.y + 0.25f, b.z, sx = b.radius * 1.2f, sy = 0.55f, sz = b.radius * 1.2f)
            drawMesh(smoothSphereMesh, textures.whiteTex, 1.0f, 0.88f, 0.24f, 0.68f)
        }

        // Boost pads
        for (bp in c.boosts) {
            Math3D.setTransform(modelMatrix, bp.x, bp.y + 0.04f, bp.z, sx = 2.0f, sy = 0.10f, sz = 2.8f)
            drawMesh(unitBoxMesh, textures.rainbowTex, 0.4f, 1.0f, 0.92f, 0.72f)
        }

        // Checkpoints
        for (cp in c.checkpoints) {
            Math3D.setTransform(modelMatrix, cp.x, cp.y + 1.0f, cp.z, sx = 0.14f, sy = 2.0f, sz = 0.14f)
            drawMesh(cylinderMesh, textures.whiteTex, 0.95f, 0.95f, 1f, 0.4f)
            Math3D.setTransform(modelMatrix, cp.x + 0.45f, cp.y + 1.75f, cp.z, sx = 0.9f, sy = 0.5f, sz = 0.08f)
            drawMesh(unitBoxMesh, textures.whiteTex, 0.24f, 0.92f, 0.52f, 0.35f)
        }

        // Stars & Gems
        for (i in c.bigStars.indices) {
            if (!world.collectedBigStars[i]) {
                val st = c.bigStars[i]
                val spin = world.worldTime * 95f + i * 40f
                val bob = sin(world.worldTime * 3.2f + i) * 0.22f
                Math3D.setTransform(modelMatrix, st.x, st.y + bob, st.z, rotYDeg = spin, sx = 1.25f, sy = 1.25f, sz = 1.25f)
                drawMesh(starMesh, textures.whiteTex, 1.0f, 0.94f, 0.42f, 0.65f)
            }
        }
        for (i in c.gems.indices) {
            if (!world.collectedGems[i]) {
                val g = c.gems[i]
                val spin = world.worldTime * 130f + i * 32f
                Math3D.setTransform(modelMatrix, g.x, g.y + sin(world.worldTime * 3.8f + i) * 0.12f, g.z, rotYDeg = spin, sx = 0.55f, sy = 0.55f, sz = 0.55f)
                drawMesh(starMesh, textures.whiteTex, 0.36f, 0.95f, 1.0f, 0.70f)
            }
        }

        // Goal Portal Arch
        val g = c.goalPos
        Math3D.setTransform(modelMatrix, g.x, g.y + 1.8f, g.z, rotXDeg = 90f, rotZDeg = world.worldTime * 70f, sx = 3.6f, sy = 0.6f, sz = 3.6f)
        drawMesh(torusMesh, textures.rainbowTex, 1.0f, 0.94f, 0.60f, 0.75f)
        Math3D.setTransform(modelMatrix, g.x, g.y + 3.6f, g.z, rotYDeg = world.worldTime * 85f, sx = 1.15f, sy = 1.15f, sz = 1.15f)
        drawMesh(starMesh, textures.metalTex, 1.0f, 0.92f, 0.25f, 0.78f)
    }

    private fun drawInnerHeroPilot() {
        val bx = world.ballPos.x
        val by = world.ballPos.y
        val bz = world.ballPos.z

        // Adorable 4-year-old toddler explorer sitting inside the crystal marble!
        KidCharacterRenderer3D.drawKidExplorer(
            px = bx,
            py = by - 0.34f,
            pz = bz,
            yawDeg = world.rollYawDeg,
            runPhase = world.worldTime * 3.5f,
            worldTime = world.worldTime,
            scaleX = 1f,
            scaleY = 1f,
            scaleZ = 1f,
            heroScale = 0.44f,
            character = world.selectedCharacter,
            outfit = world.selectedOutfit,
            hat = world.selectedHat,
            customFaceTex = 0,
            shadowPass = false,
            outlinePass = false,
            modelMatrix = modelMatrix,
            mvpMatrix = mvpMatrix,
            vpMatrix = vpMatrix,
            outlineShader = outlineShader,
            textures = textures,
            smoothSphereMesh = smoothSphereMesh,
            capsuleMesh = capsuleMesh,
            cylinderMesh = cylinderMesh,
            torusMesh = torusMesh,
            starMesh = starMesh,
            unitBoxMesh = unitBoxMesh,
            smileArcMesh = smileArcMesh,
            faceDiscMesh = faceDiscMesh,
            drawMesh = { m, tex, r, g, b, spec -> drawMesh(m, tex, r, g, b, spec) }
        )

        // Rotating gyro energy ring around the marble showing roll velocity!
        Math3D.setTransform(
            modelMatrix,
            bx, by, bz,
            rotYDeg = world.rollYawDeg, rotXDeg = world.rollPitchDeg,
            sx = 1.38f, sy = 0.24f, sz = 1.38f
        )
        drawMesh(torusMesh, textures.metalTex, 1.0f, 0.85f, 0.24f, 0.72f)
    }

    private fun drawTranslucentLayer(c: MarbleCourseSpec) {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUseProgram(unlitShader.programId)

        // Contact shadow
        if (world.shadowVisible) {
            val s = 0.65f * world.shadowScale
            Math3D.setTransform(modelMatrix, world.ballPos.x, world.shadowY, world.ballPos.z, sx = s, sy = 1f, sz = s)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(unlitShader.uMvpMatrix, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(unlitShader.uColor, 0.05f, 0.10f, 0.22f, 0.34f * world.shadowScale)
            discMesh.draw(unlitShader.aPosition)
        }

        // Glossy Translucent Crystal Marble Sphere
        val r = world.ballRadius * 2.0f
        Math3D.setTransform(
            modelMatrix,
            world.ballPos.x, world.ballPos.y, world.ballPos.z,
            rotYDeg = world.rollYawDeg, rotXDeg = world.rollPitchDeg,
            sx = r, sy = r, sz = r
        )
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(unlitShader.uMvpMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(unlitShader.uColor, 0.36f, 0.90f, 1.0f, 0.38f)
        smoothSphereMesh.draw(unlitShader.aPosition)

        // Goal portal glowing disc
        val g = c.goalPos
        Math3D.setTransform(modelMatrix, g.x, g.y + 1.8f, g.z, rotXDeg = 90f, sx = 3.0f, sy = 1f, sz = 3.0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(unlitShader.uMvpMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(unlitShader.uColor, 0.34f, 0.95f, 1.0f, 0.36f)
        discMesh.draw(unlitShader.aPosition)

        // Sparkles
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

        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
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
}
