package com.example.modes.flight

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.PetCompanion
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

class FlightRenderer(
    private val world: FlightWorldState
) : GLSurfaceView.Renderer {

    private lateinit var skyDomeShader: SkyDomeShader
    private lateinit var worldShader: StylizedWorldShader
    private lateinit var outlineShader: OutlineShader
    private lateinit var unlitShader: UnlitTintShader
    private lateinit var textures: TextureBundle

    private lateinit var skyDomeMesh: Mesh
    private lateinit var smoothSphereMesh: Mesh
    private lateinit var capsuleMesh: Mesh
    private lateinit var cylinderMesh: Mesh
    private lateinit var coneMesh: Mesh
    private lateinit var starMesh: Mesh
    private lateinit var torusMesh: Mesh
    private lateinit var unitBoxMesh: Mesh
    private lateinit var discMesh: Mesh
    private lateinit var crystalMesh: Mesh

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val identityMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var lastFrameNs = 0L

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.05f, 0.08f, 0.22f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        skyDomeShader = SkyDomeShader()
        worldShader = StylizedWorldShader()
        outlineShader = OutlineShader()
        unlitShader = UnlitTintShader()
        textures = TextureBundle()

        skyDomeMesh = MeshFactory.createSkyDome()
        smoothSphereMesh = MeshFactory.createSmoothSphere(0.5f, 14, 22)
        capsuleMesh = MeshFactory.createCapsule()
        cylinderMesh = MeshFactory.createCylinder()
        coneMesh = MeshFactory.createCone()
        starMesh = MeshFactory.createBeveledStarMesh()
        torusMesh = MeshFactory.createTorusRing()
        unitBoxMesh = MeshFactory.createUnitBox()
        discMesh = MeshFactory.createDisc(24)
        crystalMesh = MeshFactory.createCrystalMesh()

        Matrix.setIdentityM(identityMatrix, 0)
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 58f, aspect, 0.4f, 260f)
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

        val sec = world.activeSector

        // 1. Deep Space Starry SkyDome
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glCullFace(GLES20.GL_FRONT)
        GLES20.glUseProgram(skyDomeShader.programId)
        Math3D.setTransform(modelMatrix, world.camPos.x, world.camPos.y, world.camPos.z, sx = 120f, sy = 120f, sz = 120f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(skyDomeShader.uMvpMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniform3f(skyDomeShader.uSunDir, 0.35f, 0.75f, -0.55f)
        GLES20.glUniform1f(skyDomeShader.uTime, world.worldTime)
        skyDomeShader.applySkyPalette(
            sec.skyHorizon[0], sec.skyHorizon[1], sec.skyHorizon[2],
            sec.skyMid[0], sec.skyMid[1], sec.skyMid[2],
            sec.skyZenith[0], sec.skyZenith[1], sec.skyZenith[2],
            sec.starIntensity
        )
        skyDomeMesh.draw(skyDomeShader.aPosition)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)

        // 2. Stylized 3D World Pass
        GLES20.glUseProgram(worldShader.programId)
        GLES20.glUniformMatrix4fv(worldShader.uLightVpMatrix, 1, false, identityMatrix, 0)
        GLES20.glUniform1f(worldShader.uUseShadows, 0f)
        GLES20.glUniform3f(worldShader.uLightDir, 0.45f, 0.80f, 0.40f)
        GLES20.glUniform3f(worldShader.uCameraPos, world.camPos.x, world.camPos.y, world.camPos.z)
        GLES20.glUniform3f(worldShader.uFogColor, sec.fogColor[0], sec.fogColor[1], sec.fogColor[2])
        GLES20.glUniform1f(worldShader.uFogDensity, 0.0055f)

        drawPlanets(sec)
        drawRingsAndWarpGate(sec)
        drawAsteroids(sec)
        drawHeroRocket(outlinePass = false)

        // 3. Crisp Toon Outline on Hero Rocket & Asteroids
        if (!world.lowGraphics) {
            GLES20.glUseProgram(outlineShader.programId)
            GLES20.glCullFace(GLES20.GL_FRONT)
            GLES20.glUniform1f(outlineShader.uOutlineWidth, 0.036f)
            GLES20.glUniform4f(outlineShader.uOutlineColor, 0.05f, 0.09f, 0.22f, 1f)
            drawHeroRocket(outlinePass = true)
            GLES20.glCullFace(GLES20.GL_BACK)
        }

        // 4. Translucent Energy Beams, Shockwave & Particles
        drawTranslucentEffects(sec)
    }

    private fun drawPlanets(sec: FlightSectorSpec) {
        for (p in sec.planets) {
            Math3D.setTransform(
                modelMatrix,
                p.x, p.y, world.shipPos.z * 0.35f + p.z * 0.65f,
                rotYDeg = world.worldTime * 8f,
                sx = p.radius * 2f, sy = p.radius * 2f, sz = p.radius * 2f
            )
            drawMesh(smoothSphereMesh, textures.rockTex, p.r, p.g, p.b, 0.22f)
            if (p.hasRing) {
                Math3D.setTransform(
                    modelMatrix,
                    p.x, p.y, world.shipPos.z * 0.35f + p.z * 0.65f,
                    rotXDeg = 18f, rotZDeg = 24f,
                    sx = p.radius * 3.4f, sy = 0.6f, sz = p.radius * 3.4f
                )
                drawMesh(torusMesh, textures.rainbowTex, 1f, 0.94f, 0.80f, 0.38f)
            }
        }
    }

    private fun drawRingsAndWarpGate(sec: FlightSectorSpec) {
        for (i in sec.rings.indices) {
            if (world.passedRings[i]) continue
            val r = sec.rings[i]
            val spin = world.worldTime * 75f + i * 24f
            Math3D.setTransform(
                modelMatrix,
                r.x, r.y, r.z,
                rotXDeg = 90f, rotZDeg = spin,
                sx = r.radius * 2.0f, sy = 0.55f, sz = r.radius * 2.0f
            )
            if (r.isTurboGate) {
                drawMesh(torusMesh, textures.metalTex, 0.26f, 0.94f, 1.0f, 0.72f)
            } else {
                drawMesh(torusMesh, textures.metalTex, 1.0f, 0.84f, 0.22f, 0.65f)
            }
            // Inner floating star icon
            Math3D.setTransform(modelMatrix, r.x, r.y, r.z, rotYDeg = -spin, sx = 0.75f, sy = 0.75f, sz = 0.75f)
            drawMesh(starMesh, textures.whiteTex, 1.0f, 0.96f, 0.45f, 0.70f)
        }

        // Giant Warp Goal Portal at -sec.length
        val gz = -sec.length
        val spin = world.worldTime * 60f
        Math3D.setTransform(modelMatrix, 0f, 4.6f, gz, rotXDeg = 90f, rotZDeg = spin, sx = 10.5f, sy = 1.1f, sz = 10.5f)
        drawMesh(torusMesh, textures.rainbowTex, 0.55f, 0.95f, 1.0f, 0.78f)
        Math3D.setTransform(modelMatrix, 0f, 4.6f, gz, rotXDeg = 90f, rotZDeg = -spin * 1.4f, sx = 7.4f, sy = 0.8f, sz = 7.4f)
        drawMesh(torusMesh, textures.metalTex, 1.0f, 0.88f, 0.30f, 0.78f)
    }

    private fun drawAsteroids(sec: FlightSectorSpec) {
        for (i in sec.asteroids.indices) {
            if (world.clearedAsteroids[i]) continue
            val a = sec.asteroids[i]
            val ax = world.asteroidWorldX[i]
            val spin = world.worldTime * 55f + i * 35f
            Math3D.setTransform(
                modelMatrix,
                ax, a.y, a.z,
                rotYDeg = spin, rotXDeg = spin * 0.6f,
                sx = a.radius * 2.1f, sy = a.radius * 1.85f, sz = a.radius * 2.0f
            )
            drawMesh(smoothSphereMesh, textures.rockTex, 0.68f, 0.62f, 0.78f, 0.25f)
            // Glowing faceted crystal spire protruding from asteroid
            Math3D.setTransform(
                modelMatrix,
                ax, a.y + a.radius * 0.45f, a.z,
                rotYDeg = spin,
                sx = a.radius * 1.15f, sy = a.radius * 1.35f, sz = a.radius * 1.15f
            )
            drawMesh(crystalMesh, textures.metalTex, 0.96f, 0.38f, 0.68f, 0.78f)
        }
    }

    private fun drawHeroRocket(outlinePass: Boolean) {
        val x = world.shipPos.x
        val y = world.shipPos.y
        val z = world.shipPos.z
        val roll = world.shipRollDeg
        val pitch = world.shipPitchDeg
        val outfit = world.selectedOutfit

        fun emit(mesh: Mesh, tex: Int, r: Float, g: Float, b: Float, spec: Float = 0.45f) {
            if (outlinePass) {
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(outlineShader.uMvpMatrix, 1, false, mvpMatrix, 0)
                mesh.draw(outlineShader.aPosition, outlineShader.aNormal)
            } else {
                drawMesh(mesh, tex, r, g, b, spec)
            }
        }

        // Sleek Rocket Fuselage (pointing forward toward -Z)
        Math3D.setTransform(
            modelMatrix,
            x, y, z,
            rotXDeg = -90f + pitch, rotZDeg = roll,
            sx = 0.95f, sy = 2.0f, sz = 0.95f
        )
        emit(capsuleMesh, textures.metalTex, outfit.glR, outfit.glG, outfit.glB, 0.58f)

        // Nose Cone
        Math3D.setTransform(
            modelMatrix,
            x, y + sin(pitch * Math3D.DEG_TO_RAD) * 0.85f, z - 1.25f,
            rotXDeg = -90f + pitch, rotZDeg = roll,
            sx = 0.82f, sy = 1.05f, sz = 0.82f
        )
        emit(coneMesh, textures.whiteTex, 1.0f, 0.82f, 0.18f, 0.65f)

        // Swept Starfighter Wings (Left & Right)
        for (side in -1..1 step 2) {
            val sf = side.toFloat()
            Math3D.setTransform(
                modelMatrix,
                x + sf * 0.95f, y - 0.05f, z + 0.25f,
                rotZDeg = roll - sf * 12f, rotYDeg = sf * 24f,
                sx = 1.35f, sy = 0.12f, sz = 0.85f
            )
            emit(unitBoxMesh, textures.metalTex, 0.96f, 0.98f, 1.0f, 0.52f)

            // Wingtip Boost Pods
            Math3D.setTransform(
                modelMatrix,
                x + sf * 1.55f, y - 0.08f, z + 0.35f,
                rotXDeg = 90f, rotZDeg = roll,
                sx = 0.30f, sy = 0.85f, sz = 0.30f
            )
            emit(cylinderMesh, textures.metalTex, 1.0f, 0.42f, 0.28f, 0.60f)
        }

        // Dorsal Tail Fin
        Math3D.setTransform(
            modelMatrix,
            x, y + 0.52f, z + 0.55f,
            rotZDeg = roll,
            sx = 0.12f, sy = 0.72f, sz = 0.78f
        )
        emit(unitBoxMesh, textures.metalTex, 1.0f, 0.42f, 0.28f, 0.52f)

        if (!outlinePass) {
            // Glowing Cyan Cockpit Canopy
            Math3D.setTransform(
                modelMatrix,
                x, y + 0.34f, z - 0.25f,
                rotXDeg = pitch, rotZDeg = roll,
                sx = 0.55f, sy = 0.42f, sz = 0.96f
            )
            emit(smoothSphereMesh, textures.whiteTex, 0.22f, 0.92f, 1.0f, 0.82f)

            // Engine Nozzle Glow
            val flicker = 0.85f + 0.25f * sin(world.worldTime * 28f)
            Math3D.setTransform(
                modelMatrix,
                x, y, z + 1.25f,
                rotXDeg = 90f,
                sx = 0.48f * flicker, sy = 0.95f * flicker, sz = 0.48f * flicker
            )
            emit(coneMesh, textures.whiteTex, 0.32f, 0.95f, 1.0f, 0.85f)

            // Full Multi-Part Pet Wingman Orbiting Beside Rocket
            if (world.selectedPet != PetCompanion.NONE) {
                val px = x - 1.75f
                val py = y + 0.55f + sin(world.worldTime * 4.2f) * 0.22f
                val pz = z + 0.6f
                KidCharacterRenderer3D.drawPetCompanion3D(
                    px = px,
                    py = py,
                    pz = pz,
                    yawDeg = 180f,
                    worldTime = world.worldTime,
                    pet = world.selectedPet,
                    shadowPass = false,
                    outlinePass = false,
                    modelMatrix = modelMatrix,
                    mvpMatrix = mvpMatrix,
                    vpMatrix = vpMatrix,
                    outlineShader = outlineShader,
                    textures = textures,
                    smoothSphereMesh = smoothSphereMesh,
                    capsuleMesh = capsuleMesh,
                    coneMesh = coneMesh,
                    drawMesh = { m, _, r, g, b, spec -> drawMesh(m, textures.whiteTex, r, g, b, spec) }
                )
            }
        }
    }

    private fun drawTranslucentEffects(sec: FlightSectorSpec) {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUseProgram(unlitShader.programId)

        // Goal Portal Energy Core
        Math3D.setTransform(modelMatrix, 0f, 4.6f, -sec.length, rotXDeg = 90f, sx = 8.4f, sy = 1f, sz = 8.4f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(unlitShader.uMvpMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(unlitShader.uColor, 0.28f, 0.92f, 1.0f, 0.35f)
        discMesh.draw(unlitShader.aPosition)

        // Active Shockwave Pulse Sphere
        if (world.pulseWaveTimer > 0f) {
            val alpha = (world.pulseWaveTimer / 0.55f).coerceIn(0f, 1f) * 0.42f
            val r = world.pulseWaveRadius
            Math3D.setTransform(modelMatrix, world.shipPos.x, world.shipPos.y, world.shipPos.z, sx = r, sy = r, sz = r)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(unlitShader.uMvpMatrix, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(unlitShader.uColor, 0.35f, 0.95f, 1.0f, alpha)
            torusMesh.draw(unlitShader.aPosition)
        }

        // Particles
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
