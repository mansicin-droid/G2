package com.example.modes.marble

import com.example.audio.SoundEffect
import com.example.data.ExplorerCharacter
import com.example.data.ExplorerHat
import com.example.data.ExplorerOutfit
import com.example.data.PetCompanion
import com.example.game3d.Math3D
import com.example.game3d.Particle
import com.example.game3d.Vec3
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class MarbleDeck(
    val x: Float,
    val topY: Float,
    val z: Float,
    val width: Float,
    val thickness: Float,
    val depth: Float,
    val r: Float = 0.42f,
    val g: Float = 0.86f,
    val b: Float = 0.98f
)

data class MarbleMover(
    val startX: Float,
    val startY: Float,
    val startZ: Float,
    val endX: Float,
    val endY: Float,
    val endZ: Float,
    val width: Float,
    val depth: Float,
    val speed: Float
)

data class MarbleBumper(
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float = 0.85f
)

data class MarbleBoostPad(
    val x: Float,
    val y: Float,
    val z: Float
)

data class MarbleStar(
    val x: Float,
    val y: Float,
    val z: Float
)

data class MarbleCourseSpec(
    val id: Int,
    val title: String,
    val subtitle: String,
    val skyHorizon: FloatArray,
    val skyMid: FloatArray,
    val skyZenith: FloatArray,
    val starIntensity: Float,
    val fogColor: FloatArray,
    val startPos: Vec3,
    val decks: List<MarbleDeck>,
    val movers: List<MarbleMover>,
    val bumpers: List<MarbleBumper>,
    val boosts: List<MarbleBoostPad>,
    val checkpoints: List<Vec3>,
    val bigStars: List<MarbleStar>,
    val gems: List<MarbleStar>,
    val goalPos: Vec3
)

object MarbleCourses {
    val course1 = MarbleCourseSpec(
        id = 1,
        title = "Bulut Köprüsü",
        subtitle = "Hız bantları ve geniş gökyüzü köprülerinde yuvarlan",
        skyHorizon = floatArrayOf(0.84f, 0.96f, 1.00f),
        skyMid = floatArrayOf(0.28f, 0.72f, 0.98f),
        skyZenith = floatArrayOf(0.10f, 0.36f, 0.84f),
        starIntensity = 0f,
        fogColor = floatArrayOf(0.70f, 0.90f, 1.0f),
        startPos = Vec3(0f, 0.7f, 2f),
        decks = listOf(
            MarbleDeck(0f, 0f, 0f, 7.2f, 1.0f, 10.5f, 0.34f, 0.86f, 0.98f),
            MarbleDeck(0f, 0f, -15.0f, 5.2f, 1.0f, 13.0f, 0.42f, 0.90f, 0.62f),
            MarbleDeck(3.2f, 0.4f, -29.0f, 6.0f, 1.0f, 10.0f, 1.0f, 0.78f, 0.32f),
            MarbleDeck(-2.4f, 0.8f, -43.0f, 5.6f, 1.0f, 10.5f, 0.68f, 0.56f, 1.0f),
            MarbleDeck(0f, 1.2f, -62.0f, 8.6f, 1.2f, 11.0f, 0.28f, 0.92f, 0.78f)
        ),
        movers = listOf(
            MarbleMover(startX = -2.2f, startY = 0.8f, startZ = -52.5f, endX = 2.0f, endY = 1.2f, endZ = -52.5f, width = 4.2f, depth = 4.6f, speed = 1.3f)
        ),
        bumpers = listOf(
            MarbleBumper(0f, 0.6f, -15.0f, 0.9f),
            MarbleBumper(3.2f, 1.0f, -29.0f, 0.9f),
            MarbleBumper(-2.4f, 1.4f, -43.0f, 0.9f)
        ),
        boosts = listOf(
            MarbleBoostPad(0f, 0.05f, -3.5f),
            MarbleBoostPad(0f, 0.05f, -19.5f),
            MarbleBoostPad(-2.4f, 0.85f, -46.5f)
        ),
        checkpoints = listOf(
            Vec3(0f, 0.6f, -11.0f),
            Vec3(-2.4f, 1.4f, -40.0f)
        ),
        bigStars = listOf(
            MarbleStar(0f, 1.8f, -15.0f),
            MarbleStar(4.6f, 1.4f, -29.0f),
            MarbleStar(0f, 2.2f, -52.5f)
        ),
        gems = listOf(
            MarbleStar(0f, 0.8f, -1f),
            MarbleStar(0f, 0.8f, -6f),
            MarbleStar(-1.4f, 0.8f, -13f),
            MarbleStar(1.4f, 0.8f, -17f),
            MarbleStar(2.0f, 1.2f, -26f),
            MarbleStar(2.8f, 1.2f, -32f),
            MarbleStar(-1.2f, 1.6f, -41f),
            MarbleStar(-2.8f, 1.6f, -45f),
            MarbleStar(0f, 2.0f, -58f),
            MarbleStar(0f, 2.0f, -61f)
        ),
        goalPos = Vec3(0f, 1.2f, -65.0f)
    )

    val course2 = MarbleCourseSpec(
        id = 2,
        title = "Pinball Kulesi",
        subtitle = "Neon çarpıştırıcılar ve yükselen platformlarda ustalaş",
        skyHorizon = floatArrayOf(1.00f, 0.68f, 0.62f),
        skyMid = floatArrayOf(0.76f, 0.36f, 0.78f),
        skyZenith = floatArrayOf(0.20f, 0.12f, 0.46f),
        starIntensity = 0.42f,
        fogColor = floatArrayOf(0.86f, 0.58f, 0.76f),
        startPos = Vec3(0f, 0.7f, 2f),
        decks = listOf(
            MarbleDeck(0f, 0f, 0f, 6.8f, 1.0f, 9.6f, 1.0f, 0.58f, 0.42f),
            MarbleDeck(0f, 0.6f, -14.5f, 6.6f, 1.0f, 11.5f, 0.96f, 0.40f, 0.72f),
            MarbleDeck(-3.0f, 1.4f, -32.0f, 5.4f, 1.0f, 10.0f, 0.34f, 0.86f, 0.98f),
            MarbleDeck(3.0f, 2.2f, -46.0f, 5.4f, 1.0f, 10.0f, 1.0f, 0.82f, 0.28f),
            MarbleDeck(0f, 2.8f, -66.0f, 9.0f, 1.2f, 11.5f, 0.42f, 0.92f, 0.68f)
        ),
        movers = listOf(
            MarbleMover(startX = -2.0f, startY = 1.0f, startZ = -23.5f, endX = 2.0f, endY = 1.4f, endZ = -23.5f, width = 4.0f, depth = 4.4f, speed = 1.45f),
            MarbleMover(startX = 2.6f, startY = 2.4f, startZ = -56.0f, endX = -2.2f, endY = 2.8f, endZ = -56.0f, width = 4.0f, depth = 4.6f, speed = 1.55f)
        ),
        bumpers = listOf(
            MarbleBumper(-1.4f, 1.2f, -13.0f, 0.95f),
            MarbleBumper(1.4f, 1.2f, -16.5f, 0.95f),
            MarbleBumper(-3.0f, 2.0f, -32.0f, 0.95f),
            MarbleBumper(3.0f, 2.8f, -46.0f, 0.95f),
            MarbleBumper(-1.5f, 3.4f, -63.0f, 0.90f),
            MarbleBumper(1.5f, 3.4f, -63.0f, 0.90f)
        ),
        boosts = listOf(
            MarbleBoostPad(0f, 0.05f, -3.2f),
            MarbleBoostPad(-3.0f, 1.45f, -35.5f),
            MarbleBoostPad(3.0f, 2.25f, -49.5f)
        ),
        checkpoints = listOf(
            Vec3(0f, 1.2f, -10.5f),
            Vec3(3.0f, 2.8f, -42.5f)
        ),
        bigStars = listOf(
            MarbleStar(0f, 2.2f, -14.8f),
            MarbleStar(-3.0f, 3.0f, -32.0f),
            MarbleStar(0f, 3.8f, -56.0f)
        ),
        gems = listOf(
            MarbleStar(0f, 0.8f, -1f),
            MarbleStar(0f, 1.4f, -11f),
            MarbleStar(1.6f, 1.4f, -14.5f),
            MarbleStar(-1.6f, 1.4f, -17.5f),
            MarbleStar(0f, 2.0f, -23.5f),
            MarbleStar(-2.2f, 2.2f, -29.5f),
            MarbleStar(-3.4f, 2.2f, -34.5f),
            MarbleStar(2.4f, 3.0f, -44f),
            MarbleStar(3.2f, 3.0f, -48f),
            MarbleStar(0f, 3.6f, -63f)
        ),
        goalPos = Vec3(0f, 2.8f, -69.5f)
    )

    val course3 = MarbleCourseSpec(
        id = 3,
        title = "Süper Spiral",
        subtitle = "Yıldızlı galakside zikzak gökyüzü parkuru",
        skyHorizon = floatArrayOf(0.42f, 0.24f, 0.78f),
        skyMid = floatArrayOf(0.14f, 0.10f, 0.44f),
        skyZenith = floatArrayOf(0.03f, 0.03f, 0.14f),
        starIntensity = 1.0f,
        fogColor = floatArrayOf(0.24f, 0.14f, 0.52f),
        startPos = Vec3(0f, 0.7f, 2f),
        decks = listOf(
            MarbleDeck(0f, 0f, 0f, 6.4f, 1.0f, 9.2f, 0.36f, 0.90f, 1.0f),
            MarbleDeck(-3.4f, 0.8f, -15.0f, 4.8f, 1.0f, 10.5f, 0.78f, 0.48f, 1.0f),
            MarbleDeck(3.4f, 1.6f, -30.5f, 4.8f, 1.0f, 10.5f, 1.0f, 0.48f, 0.72f),
            MarbleDeck(0f, 2.4f, -47.0f, 5.4f, 1.0f, 11.0f, 0.42f, 0.92f, 0.84f),
            MarbleDeck(0f, 3.4f, -69.0f, 9.6f, 1.3f, 12.0f, 1.0f, 0.84f, 0.30f)
        ),
        movers = listOf(
            MarbleMover(startX = -2.4f, startY = 1.0f, startZ = -22.5f, endX = 2.4f, endY = 1.5f, endZ = -22.5f, width = 3.8f, depth = 4.2f, speed = 1.65f),
            MarbleMover(startX = 2.6f, startY = 1.8f, startZ = -38.5f, endX = -1.8f, endY = 2.4f, endZ = -38.5f, width = 3.8f, depth = 4.2f, speed = 1.65f),
            MarbleMover(startX = 0f, startY = 2.6f, startZ = -57.5f, endX = 0f, endY = 3.4f, endZ = -60.5f, width = 4.2f, depth = 4.4f, speed = 1.45f)
        ),
        bumpers = listOf(
            MarbleBumper(-3.4f, 1.4f, -15.0f, 0.95f),
            MarbleBumper(3.4f, 2.2f, -30.5f, 0.95f),
            MarbleBumper(-1.4f, 3.0f, -46.5f, 0.95f),
            MarbleBumper(1.4f, 3.0f, -48.5f, 0.95f)
        ),
        boosts = listOf(
            MarbleBoostPad(0f, 0.05f, -3.0f),
            MarbleBoostPad(-3.4f, 0.85f, -18.5f),
            MarbleBoostPad(3.4f, 1.65f, -34.0f),
            MarbleBoostPad(0f, 2.45f, -50.8f)
        ),
        checkpoints = listOf(
            Vec3(-3.4f, 1.4f, -12.0f),
            Vec3(0f, 3.0f, -43.5f)
        ),
        bigStars = listOf(
            MarbleStar(-3.4f, 2.3f, -15.0f),
            MarbleStar(3.4f, 3.1f, -30.5f),
            MarbleStar(0f, 4.4f, -58.5f)
        ),
        gems = listOf(
            MarbleStar(0f, 0.8f, -1f),
            MarbleStar(-1.5f, 1.1f, -7f),
            MarbleStar(-3.4f, 1.6f, -13f),
            MarbleStar(-3.4f, 1.6f, -17f),
            MarbleStar(0f, 2.0f, -22.5f),
            MarbleStar(3.4f, 2.4f, -28.5f),
            MarbleStar(3.4f, 2.4f, -32.5f),
            MarbleStar(0f, 3.2f, -45f),
            MarbleStar(0f, 3.2f, -49f),
            MarbleStar(0f, 4.2f, -66f)
        ),
        goalPos = Vec3(0f, 3.4f, -72.5f)
    )

    val all: List<MarbleCourseSpec> = listOf(course1, course2, course3)

    fun forIndex(index: Int): MarbleCourseSpec =
        all.firstOrNull { it.id == index } ?: course1
}

data class MarbleHudState(
    val levelIndex: Int = 1,
    val levelTitle: String = MarbleCourses.course1.title,
    val starsCollected: Int = 0,
    val gemsCollected: Int = 0,
    val totalGems: Int = MarbleCourses.course1.gems.size,
    val progressFraction: Float = 0f,
    val isCompleted: Boolean = false,
    val starsEarned: Int = 0,
    val hintText: String = "Topu yuvarla, yıldızları topla ve portala gir!"
)

class MarbleWorldState(
    private val onSound: (SoundEffect) -> Unit,
    private val onHapticLight: () -> Unit,
    private val onHapticBounce: () -> Unit,
    private val onHapticVictory: () -> Unit,
    private val onHudChanged: (MarbleHudState) -> Unit
) {
    @Volatile
    var currentLevelIndex: Int = 1
        private set

    @Volatile
    var activeCourse: MarbleCourseSpec = MarbleCourses.course1
        private set

    val ballPos = Vec3()
    val ballVel = Vec3()
    val ballRadius = 0.65f
    var rollPitchDeg = 0f
    var rollYawDeg = 0f
    var cameraOrbitYawDeg = 0f
    var shadowY = 0f
    var shadowVisible = true
    var shadowScale = 1f

    val camPos = Vec3(0f, 6f, 10f)
    val camTarget = Vec3(0f, 1f, -4f)

    @Volatile var selectedCharacter = ExplorerCharacter.KAAN
    @Volatile var selectedOutfit = ExplorerOutfit.SKY_BLUE
    @Volatile var selectedHat = ExplorerHat.EXPLORER_CAP
    @Volatile var selectedPet = PetCompanion.ROBOT_CAT
    @Volatile var moveInputX = 0f
    @Volatile var moveInputY = 0f
    @Volatile var dashHeld = false
    @Volatile var paused = false
    @Volatile var lowGraphics = false
    @Volatile private var jumpRequested = false
    @Volatile private var cameraTurnDelta = 0f

    val collectedBigStars = BooleanArray(8)
    val collectedGems = BooleanArray(16)
    val moverPositions = Array(8) { Vec3() }
    private val prevMoverPositions = Array(8) { Vec3() }
    val particles = Array(100) { Particle() }

    private val respawnPos = Vec3()
    private var activeCheckpointIdx = 0
    private var grounded = false
    private var jumpsRemaining = 2
    private var boostTimer = 0f
    var worldTime = 0f
    private var isCompleted = false
    private var earnedStars = 0
    private var hudDirtyTimer = 0f
    private var hintMsg = "Topu yuvarla ve portala ulaş!"
    private var hintTimer = 3.2f

    init {
        resetCourse(1)
    }

    fun applyCustomization(
        outfit: ExplorerOutfit,
        pet: PetCompanion,
        character: ExplorerCharacter = ExplorerCharacter.KAAN,
        hat: ExplorerHat = ExplorerHat.EXPLORER_CAP
    ) {
        selectedOutfit = outfit
        selectedPet = pet
        selectedCharacter = character
        selectedHat = hat
    }

    fun requestJump() {
        jumpRequested = true
    }

    fun addCameraTurn(deltaDeg: Float) {
        cameraTurnDelta += deltaDeg
    }

    fun resetCourse(levelIndex: Int = currentLevelIndex) {
        val c = MarbleCourses.forIndex(levelIndex)
        currentLevelIndex = c.id
        activeCourse = c
        ballPos.copyFrom(c.startPos)
        ballVel.set(0f, 0f, 0f)
        respawnPos.copyFrom(c.startPos)
        activeCheckpointIdx = 0
        rollPitchDeg = 0f
        rollYawDeg = 180f
        cameraOrbitYawDeg = 0f
        collectedBigStars.fill(false)
        collectedGems.fill(false)
        for (p in particles) p.active = false
        worldTime = 0f
        updateMovers(0f, c)
        for (i in moverPositions.indices) {
            prevMoverPositions[i].copyFrom(moverPositions[i])
        }
        grounded = false
        jumpsRemaining = 2
        boostTimer = 0f
        isCompleted = false
        earnedStars = 0
        paused = false
        hintMsg = "Parkur ${c.id}: ${c.title}!"
        hintTimer = 3.2f
        publishHud()
    }

    fun step(rawDt: Float) {
        val dt = Math3D.clamp(rawDt, 0.001f, 0.04f)
        if (paused) return

        worldTime += dt
        val c = activeCourse
        updateMovers(worldTime, c)
        updateParticles(dt)

        if (boostTimer > 0f) boostTimer = (boostTimer - dt).coerceAtLeast(0f)
        if (hintTimer > 0f) {
            hintTimer -= dt
            if (hintTimer <= 0f) hintMsg = ""
        }

        if (!isCompleted) {
            stepPhysics(dt, c)
            checkInteractions(c)
        }

        stepCamera(dt)

        hudDirtyTimer += dt
        if (hudDirtyTimer >= 0.1f) {
            hudDirtyTimer = 0f
            publishHud()
        }
    }

    private fun updateMovers(t: Float, c: MarbleCourseSpec) {
        for (i in c.movers.indices) {
            prevMoverPositions[i].copyFrom(moverPositions[i])
            val m = c.movers[i]
            val f = 0.5f - 0.5f * Math3D.cosF(t * m.speed)
            moverPositions[i].set(
                Math3D.lerp(m.startX, m.endX, f),
                Math3D.lerp(m.startY, m.endY, f),
                Math3D.lerp(m.startZ, m.endZ, f)
            )
        }
    }

    private fun stepPhysics(dt: Float, c: MarbleCourseSpec) {
        if (cameraTurnDelta != 0f) {
            cameraOrbitYawDeg = (cameraOrbitYawDeg + cameraTurnDelta) % 360f
            cameraTurnDelta = 0f
        }

        val camYawRad = cameraOrbitYawDeg * Math3D.DEG_TO_RAD
        val fwdX = -sin(camYawRad)
        val fwdZ = -cos(camYawRad)
        val rightX = cos(camYawRad)
        val rightZ = -sin(camYawRad)

        val wishX = rightX * moveInputX + fwdX * moveInputY
        val wishZ = rightZ * moveInputX + fwdZ * moveInputY
        val wishLen = Math3D.length2D(wishX, wishZ)

        val accel = if (boostTimer > 0f) 38f else if (dashHeld) 28f else 21f
        val maxSpeed = if (boostTimer > 0f) 16.5f else if (dashHeld) 12.5f else 9.5f

        if (wishLen > 0.05f) {
            val nx = wishX / wishLen
            val nz = wishZ / wishLen
            ballVel.x += nx * accel * dt
            ballVel.z += nz * accel * dt
            val curSpd = Math3D.length2D(ballVel.x, ballVel.z)
            if (curSpd > maxSpeed) {
                ballVel.x = (ballVel.x / curSpd) * maxSpeed
                ballVel.z = (ballVel.z / curSpd) * maxSpeed
            }
        } else {
            val drag = if (grounded) 4.2f else 1.2f
            ballVel.x = Math3D.lerp(ballVel.x, 0f, Math3D.clamp(drag * dt, 0f, 1f))
            ballVel.z = Math3D.lerp(ballVel.z, 0f, Math3D.clamp(drag * dt, 0f, 1f))
        }

        if (jumpRequested) {
            jumpRequested = false
            if (grounded) {
                ballVel.y = 12.6f
                grounded = false
                jumpsRemaining = 1
                onSound(SoundEffect.JUMP)
                onHapticLight()
                emitSparkles(ballPos.x, ballPos.y - ballRadius, ballPos.z, 0.9f, 0.95f, 1.0f, 8)
            } else if (jumpsRemaining > 0) {
                ballVel.y = 11.4f
                jumpsRemaining = 0
                onSound(SoundEffect.JUMP)
                emitSparkles(ballPos.x, ballPos.y, ballPos.z, 0.4f, 0.95f, 1.0f, 10)
            }
        }

        ballVel.y -= 26.5f * dt
        if (ballVel.y < -22f) ballVel.y = -22f

        val prevBottomY = ballPos.y - ballRadius
        ballPos.x += ballVel.x * dt
        ballPos.y += ballVel.y * dt
        ballPos.z += ballVel.z * dt

        val curSpd = Math3D.length2D(ballVel.x, ballVel.z)
        if (curSpd > 0.2f) {
            rollPitchDeg = (rollPitchDeg - curSpd * dt * 115f) % 360f
            rollYawDeg = Math3D.lerpAngleDeg(rollYawDeg, Math3D.yawFromDirectionDeg(ballVel.x, ballVel.z), dt * 10f)
        }

        grounded = false
        val newBottom = ballPos.y - ballRadius

        for (d in c.decks) {
            val hw = d.width * 0.5f + 0.25f
            val hd = d.depth * 0.5f + 0.25f
            if (abs(ballPos.x - d.x) <= hw && abs(ballPos.z - d.z) <= hd) {
                if (ballVel.y <= 0f && prevBottomY >= d.topY - 0.35f && newBottom <= d.topY + 0.08f) {
                    ballPos.y = d.topY + ballRadius
                    ballVel.y = 0f
                    grounded = true
                    jumpsRemaining = 2
                }
            }
        }

        for (i in c.movers.indices) {
            val m = c.movers[i]
            val mp = moverPositions[i]
            val prevMp = prevMoverPositions[i]
            val hw = m.width * 0.5f + 0.25f
            val hd = m.depth * 0.5f + 0.25f
            if (abs(ballPos.x - mp.x) <= hw && abs(ballPos.z - mp.z) <= hd) {
                if (ballVel.y <= 0f && prevBottomY >= mp.y - 0.4f && newBottom <= mp.y + 0.12f) {
                    ballPos.y = mp.y + ballRadius
                    ballVel.y = 0f
                    grounded = true
                    jumpsRemaining = 2
                    ballPos.x += (mp.x - prevMp.x)
                    ballPos.z += (mp.z - prevMp.z)
                }
            }
        }

        // Bouncy Pinball Bumpers
        for (b in c.bumpers) {
            val dx = ballPos.x - b.x
            val dz = ballPos.z - b.z
            val dist = sqrt(dx * dx + dz * dz)
            val minD = b.radius + ballRadius
            if (dist < minD && abs(ballPos.y - b.y) < 1.35f) {
                val nx = if (dist > 0.01f) dx / dist else 0f
                val nz = if (dist > 0.01f) dz / dist else 1f
                ballVel.x = nx * 12.5f
                ballVel.z = nz * 12.5f
                ballVel.y = 7.5f
                grounded = false
                onSound(SoundEffect.TRAMPOLINE)
                onHapticBounce()
                emitSparkles(b.x, b.y + 0.4f, b.z, 1.0f, 0.45f, 0.85f, 14)
            }
        }

        // Boost Pads
        for (bp in c.boosts) {
            val dx = ballPos.x - bp.x
            val dz = ballPos.z - bp.z
            if (dx * dx + dz * dz < 1.6f * 1.6f && abs(ballPos.y - ballRadius - bp.y) < 0.7f) {
                if (boostTimer < 0.6f) {
                    boostTimer = 1.5f
                    ballVel.z -= 8.0f
                    onSound(SoundEffect.STAR_SHARD)
                    onHapticLight()
                    emitSparkles(bp.x, bp.y + 0.3f, bp.z, 0.3f, 0.96f, 1.0f, 12)
                    hintMsg = "Süper Turbo!"
                    hintTimer = 1.4f
                }
            }
        }

        // Safe Bubble Respawn
        if (ballPos.y < -10f) {
            ballPos.copyFrom(respawnPos)
            ballPos.y += 0.6f
            ballVel.set(0f, 0f, 0f)
            onSound(SoundEffect.RESPAWN)
            emitSparkles(ballPos.x, ballPos.y, ballPos.z, 0.4f, 0.92f, 1.0f, 14)
            hintMsg = "Güvenli noktaya döndün!"
            hintTimer = 2.0f
        }

        updateDropShadow(c)
    }

    private fun updateDropShadow(c: MarbleCourseSpec) {
        var bestY = -999f
        for (d in c.decks) {
            if (abs(ballPos.x - d.x) <= d.width * 0.5f && abs(ballPos.z - d.z) <= d.depth * 0.5f && d.topY <= ballPos.y && d.topY > bestY) {
                bestY = d.topY
            }
        }
        for (i in c.movers.indices) {
            val m = c.movers[i]
            val mp = moverPositions[i]
            if (abs(ballPos.x - mp.x) <= m.width * 0.5f && abs(ballPos.z - mp.z) <= m.depth * 0.5f && mp.y <= ballPos.y && mp.y > bestY) {
                bestY = mp.y
            }
        }
        if (bestY > -500f) {
            shadowVisible = true
            shadowY = bestY + 0.03f
            shadowScale = Math3D.clamp(1.0f - (ballPos.y - ballRadius - bestY) * 0.1f, 0.35f, 1.0f)
        } else {
            shadowVisible = false
        }
    }

    private fun checkInteractions(c: MarbleCourseSpec) {
        var changed = false
        for (i in c.bigStars.indices) {
            if (!collectedBigStars[i]) {
                val s = c.bigStars[i]
                if (ballPos.distanceSquaredTo(s.x, s.y, s.z) <= 1.85f * 1.85f) {
                    collectedBigStars[i] = true
                    onSound(SoundEffect.BIG_STAR)
                    onHapticBounce()
                    emitSparkles(s.x, s.y, s.z, 1.0f, 0.86f, 0.22f, 16)
                    hintMsg = "Büyük Yıldız (${collectedBigStars.count { it }}/3)!"
                    hintTimer = 2.2f
                    changed = true
                }
            }
        }
        for (i in c.gems.indices) {
            if (!collectedGems[i]) {
                val g = c.gems[i]
                if (ballPos.distanceSquaredTo(g.x, g.y, g.z) <= 1.45f * 1.45f) {
                    collectedGems[i] = true
                    onSound(SoundEffect.STAR_SHARD)
                    onHapticLight()
                    emitSparkles(g.x, g.y, g.z, 0.4f, 0.95f, 1.0f, 8)
                    changed = true
                }
            }
        }
        for (idx in c.checkpoints.indices) {
            if (activeCheckpointIdx <= idx) {
                val cp = c.checkpoints[idx]
                if (ballPos.distanceSquaredTo(cp.x, cp.y, cp.z) <= 2.4f * 2.4f) {
                    activeCheckpointIdx = idx + 1
                    respawnPos.set(cp.x, cp.y + ballRadius, cp.z)
                    onSound(SoundEffect.CHECKPOINT)
                    emitSparkles(cp.x, cp.y + 1f, cp.z, 0.3f, 0.95f, 0.45f, 14)
                    hintMsg = "Kayıt bayrağı açıldı!"
                    hintTimer = 2.0f
                    changed = true
                }
            }
        }
        if (ballPos.distanceSquaredTo(c.goalPos.x, c.goalPos.y + 0.8f, c.goalPos.z) <= 2.5f * 2.5f) {
            isCompleted = true
            earnedStars = collectedBigStars.count { it }.coerceAtLeast(1)
            hintMsg = "Parkur ${c.id} Tamamlandı!"
            onSound(SoundEffect.VICTORY)
            onHapticVictory()
            emitSparkles(c.goalPos.x, c.goalPos.y + 1.5f, c.goalPos.z, 1.0f, 0.88f, 0.25f, 28)
            publishHud()
            return
        }
        if (changed) publishHud()
    }

    private fun stepCamera(dt: Float) {
        val camYawRad = cameraOrbitYawDeg * Math3D.DEG_TO_RAD
        val desiredX = ballPos.x + sin(camYawRad) * 9.0f
        val desiredY = ballPos.y + 4.8f
        val desiredZ = ballPos.z + cos(camYawRad) * 9.0f
        val smooth = Math3D.clamp(7.0f * dt, 0f, 1f)
        camPos.set(
            Math3D.lerp(camPos.x, desiredX, smooth),
            Math3D.lerp(camPos.y, desiredY, smooth),
            Math3D.lerp(camPos.z, desiredZ, smooth)
        )
        camTarget.set(
            Math3D.lerp(camTarget.x, ballPos.x, smooth * 1.4f),
            Math3D.lerp(camTarget.y, ballPos.y + 0.6f, smooth * 1.4f),
            Math3D.lerp(camTarget.z, ballPos.z - 1.5f, smooth * 1.4f)
        )
    }

    private fun emitSparkles(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int) {
        val actual = if (lowGraphics) (count / 2).coerceAtLeast(3) else count
        for (i in 0 until actual) {
            val ang = (i.toFloat() / actual) * 6.283f
            val spd = 2.4f + (i % 3) * 0.9f
            spawnParticle(x, y, z, cos(ang) * spd, 2.5f + (i % 2), sin(ang) * spd, 0.55f, 0.22f, r, g, b)
        }
    }

    private fun spawnParticle(x: Float, y: Float, z: Float, vx: Float, vy: Float, vz: Float, life: Float, size: Float, r: Float, g: Float, b: Float) {
        for (p in particles) {
            if (!p.active) {
                p.active = true
                p.x = x; p.y = y; p.z = z
                p.vx = vx; p.vy = vy; p.vz = vz
                p.life = life; p.maxLife = life
                p.size = size
                p.r = r; p.g = g; p.b = b
                return
            }
        }
    }

    private fun updateParticles(dt: Float) {
        for (p in particles) {
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) {
                p.active = false
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            p.vy -= 4f * dt
        }
    }

    private fun publishHud() {
        val c = activeCourse
        val frac = (-ballPos.z / abs(c.goalPos.z)).coerceIn(0f, 1f)
        val stars = collectedBigStars.count { it }
        onHudChanged(
            MarbleHudState(
                levelIndex = currentLevelIndex,
                levelTitle = c.title,
                starsCollected = stars,
                gemsCollected = collectedGems.count { it },
                totalGems = c.gems.size,
                progressFraction = frac,
                isCompleted = isCompleted,
                starsEarned = if (isCompleted) earnedStars else stars,
                hintText = hintMsg
            )
        )
    }
}
