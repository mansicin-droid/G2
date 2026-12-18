package com.example.modes.flight

import com.example.audio.SoundEffect
import com.example.data.ExplorerOutfit
import com.example.data.PetCompanion
import com.example.game3d.Math3D
import com.example.game3d.Particle
import com.example.game3d.Vec3
import kotlin.math.cos
import kotlin.math.sin

data class SpaceRing(
    val id: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float = 2.4f,
    val isTurboGate: Boolean = false
)

data class SpaceAsteroid(
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float,
    val driftAmpX: Float = 0f,
    val driftSpeed: Float = 1.2f
)

data class SpacePlanetProp(
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float,
    val r: Float,
    val g: Float,
    val b: Float,
    val hasRing: Boolean = false
)

data class FlightSectorSpec(
    val id: Int,
    val title: String,
    val subtitle: String,
    val length: Float,
    val baseSpeed: Float,
    val skyHorizon: FloatArray,
    val skyMid: FloatArray,
    val skyZenith: FloatArray,
    val starIntensity: Float,
    val fogColor: FloatArray,
    val rings: List<SpaceRing>,
    val asteroids: List<SpaceAsteroid>,
    val planets: List<SpacePlanetProp>
)

object FlightSectors {
    val sector1 = FlightSectorSpec(
        id = 1,
        title = "Ay Yörüngesi",
        subtitle = "Altın halkalardan geç, Ay'ın yanından süzül",
        length = 175f,
        baseSpeed = 16.5f,
        skyHorizon = floatArrayOf(0.16f, 0.28f, 0.58f),
        skyMid = floatArrayOf(0.06f, 0.12f, 0.34f),
        skyZenith = floatArrayOf(0.02f, 0.03f, 0.12f),
        starIntensity = 0.95f,
        fogColor = floatArrayOf(0.08f, 0.14f, 0.34f),
        rings = List(12) { idx ->
            val z = -16f - idx * 12.5f
            val x = sin(idx * 0.7f) * 3.8f
            val y = 4.5f + cos(idx * 0.6f) * 2.0f
            SpaceRing(idx + 1, x, y, z, radius = 2.5f, isTurboGate = idx % 4 == 3)
        },
        asteroids = listOf(
            SpaceAsteroid(2.8f, 5.2f, -34f, 1.3f),
            SpaceAsteroid(-3.2f, 3.6f, -56f, 1.4f),
            SpaceAsteroid(0.5f, 6.2f, -78f, 1.45f, driftAmpX = 2.2f, driftSpeed = 1.4f),
            SpaceAsteroid(-2.4f, 4.4f, -104f, 1.5f),
            SpaceAsteroid(3.1f, 3.8f, -126f, 1.4f, driftAmpX = 2.4f, driftSpeed = 1.6f),
            SpaceAsteroid(-0.8f, 5.6f, -148f, 1.5f)
        ),
        planets = listOf(
            SpacePlanetProp(-24f, 16f, -90f, radius = 11f, r = 0.88f, g = 0.90f, b = 0.96f, hasRing = false),
            SpacePlanetProp(28f, -8f, -145f, radius = 7.5f, r = 0.28f, g = 0.68f, b = 1.0f, hasRing = false)
        )
    )

    val sector2 = FlightSectorSpec(
        id = 2,
        title = "Satürn Halkaları",
        subtitle = "Halkalı dev gezegen çevresinde turbo uçuş",
        length = 215f,
        baseSpeed = 18.8f,
        skyHorizon = floatArrayOf(0.38f, 0.24f, 0.56f),
        skyMid = floatArrayOf(0.14f, 0.12f, 0.36f),
        skyZenith = floatArrayOf(0.03f, 0.04f, 0.14f),
        starIntensity = 1.0f,
        fogColor = floatArrayOf(0.16f, 0.12f, 0.34f),
        rings = List(15) { idx ->
            val z = -15f - idx * 12.6f
            val x = cos(idx * 0.8f) * 4.4f
            val y = 4.6f + sin(idx * 0.9f) * 2.3f
            SpaceRing(idx + 1, x, y, z, radius = 2.35f, isTurboGate = idx % 3 == 2)
        },
        asteroids = listOf(
            SpaceAsteroid(-2.6f, 4.8f, -32f, 1.4f, driftAmpX = 2.2f, driftSpeed = 1.6f),
            SpaceAsteroid(2.5f, 5.5f, -52f, 1.5f),
            SpaceAsteroid(0f, 3.2f, -74f, 1.5f, driftAmpX = 3.0f, driftSpeed = 1.8f),
            SpaceAsteroid(-3.5f, 6.0f, -96f, 1.55f),
            SpaceAsteroid(3.2f, 4.0f, -118f, 1.5f, driftAmpX = 2.6f, driftSpeed = 2.0f),
            SpaceAsteroid(-1.5f, 3.5f, -142f, 1.6f),
            SpaceAsteroid(1.8f, 6.4f, -165f, 1.55f, driftAmpX = 2.8f, driftSpeed = 2.1f),
            SpaceAsteroid(0f, 4.6f, -190f, 1.55f)
        ),
        planets = listOf(
            SpacePlanetProp(26f, 12f, -120f, radius = 12f, r = 0.98f, g = 0.78f, b = 0.42f, hasRing = true),
            SpacePlanetProp(-28f, -6f, -175f, radius = 8f, r = 0.45f, g = 0.86f, b = 0.98f, hasRing = false)
        )
    )

    val sector3 = FlightSectorSpec(
        id = 3,
        title = "Nebula Kapısı",
        subtitle = "Mor galaksi fırtınasında şok dalgalı final uçuşu",
        length = 250f,
        baseSpeed = 21.0f,
        skyHorizon = floatArrayOf(0.56f, 0.22f, 0.68f),
        skyMid = floatArrayOf(0.22f, 0.08f, 0.42f),
        skyZenith = floatArrayOf(0.04f, 0.02f, 0.14f),
        starIntensity = 1.15f,
        fogColor = floatArrayOf(0.22f, 0.09f, 0.40f),
        rings = List(18) { idx ->
            val z = -15f - idx * 12.4f
            val x = sin(idx * 0.95f) * 4.8f
            val y = 4.6f + cos(idx * 0.85f) * 2.5f
            SpaceRing(idx + 1, x, y, z, radius = 2.25f, isTurboGate = idx % 3 == 1)
        },
        asteroids = listOf(
            SpaceAsteroid(1.5f, 4.8f, -28f, 1.45f, driftAmpX = 2.6f, driftSpeed = 1.9f),
            SpaceAsteroid(-2.4f, 5.6f, -48f, 1.55f, driftAmpX = 2.4f, driftSpeed = 2.0f),
            SpaceAsteroid(2.8f, 3.2f, -68f, 1.6f),
            SpaceAsteroid(-1.2f, 6.2f, -88f, 1.55f, driftAmpX = 3.2f, driftSpeed = 2.2f),
            SpaceAsteroid(0.5f, 3.8f, -112f, 1.6f),
            SpaceAsteroid(-3.1f, 4.6f, -134f, 1.65f, driftAmpX = 3.0f, driftSpeed = 2.3f),
            SpaceAsteroid(2.6f, 5.8f, -158f, 1.6f),
            SpaceAsteroid(-0.6f, 3.4f, -182f, 1.65f, driftAmpX = 3.2f, driftSpeed = 2.4f),
            SpaceAsteroid(2.0f, 5.2f, -206f, 1.6f),
            SpaceAsteroid(-2.2f, 4.4f, -228f, 1.55f, driftAmpX = 2.8f, driftSpeed = 2.5f)
        ),
        planets = listOf(
            SpacePlanetProp(-28f, 14f, -135f, radius = 13f, r = 0.82f, g = 0.42f, b = 1.0f, hasRing = true),
            SpacePlanetProp(30f, 10f, -210f, radius = 11f, r = 0.25f, g = 0.92f, b = 0.88f, hasRing = true)
        )
    )

    val all: List<FlightSectorSpec> = listOf(sector1, sector2, sector3)

    fun forIndex(index: Int): FlightSectorSpec =
        all.firstOrNull { it.id == index } ?: sector1
}

data class FlightHudState(
    val levelIndex: Int = 1,
    val levelTitle: String = FlightSectors.sector1.title,
    val progressFraction: Float = 0f,
    val ringsPassed: Int = 0,
    val totalRings: Int = FlightSectors.sector1.rings.size,
    val shields: Int = 3,
    val pulseReady: Boolean = true,
    val speedKmh: Int = 0,
    val isCompleted: Boolean = false,
    val starsEarned: Int = 0,
    val hintText: String = "Altın halkalardan geç ve galaksi kapısına uç!"
)

class FlightWorldState(
    private val onSound: (SoundEffect) -> Unit,
    private val onHapticLight: () -> Unit,
    private val onHapticBounce: () -> Unit,
    private val onHapticVictory: () -> Unit,
    private val onHudChanged: (FlightHudState) -> Unit
) {
    @Volatile
    var currentLevelIndex: Int = 1
        private set

    @Volatile
    var activeSector: FlightSectorSpec = FlightSectors.sector1
        private set

    val shipPos = Vec3(0f, 4.5f, 0f)
    var shipVx = 0f
    var shipVy = 0f
    var shipVz = -16f
    var shipRollDeg = 0f
    var shipPitchDeg = 0f

    val camPos = Vec3(0f, 6.2f, 8.5f)
    val camTarget = Vec3(0f, 4.5f, -12f)

    @Volatile var selectedOutfit = ExplorerOutfit.SKY_BLUE
    @Volatile var selectedPet = PetCompanion.ROBOT_CAT
    @Volatile var moveInputX = 0f
    @Volatile var moveInputY = 0f
    @Volatile var dashHeld = false
    @Volatile var paused = false
    @Volatile var lowGraphics = false
    @Volatile private var pulseRequested = false

    val passedRings = BooleanArray(24)
    val clearedAsteroids = BooleanArray(24)
    val asteroidWorldX = FloatArray(24)

    val particles = Array(110) { Particle() }

    var worldTime = 0f
    var pulseWaveTimer = 0f
    var pulseWaveRadius = 0f
    private var pulseCooldown = 0f
    private var boostTimer = 0f
    private var hitInvulnTimer = 0f
    private var shields = 3
    private var ringsPassed = 0
    private var isCompleted = false
    private var earnedStars = 0
    private var hudTimer = 0f
    private var exhaustTimer = 0f
    private var hintMsg = "Altın halkalardan geç ve meteorlara şok dalgası at!"
    private var hintTimer = 3.5f

    init {
        resetFlight(1)
    }

    fun applyCustomization(outfit: ExplorerOutfit, pet: PetCompanion) {
        selectedOutfit = outfit
        selectedPet = pet
    }

    fun triggerPulse() {
        pulseRequested = true
    }

    fun resetFlight(levelIndex: Int = currentLevelIndex) {
        val sec = FlightSectors.forIndex(levelIndex)
        currentLevelIndex = sec.id
        activeSector = sec
        shipPos.set(0f, 4.6f, 0f)
        shipVx = 0f
        shipVy = 0f
        shipVz = -sec.baseSpeed
        shipRollDeg = 0f
        shipPitchDeg = 0f
        passedRings.fill(false)
        clearedAsteroids.fill(false)
        for (i in sec.asteroids.indices) {
            asteroidWorldX[i] = sec.asteroids[i].x
        }
        for (p in particles) p.active = false
        worldTime = 0f
        pulseWaveTimer = 0f
        pulseWaveRadius = 0f
        pulseCooldown = 0f
        boostTimer = 0f
        hitInvulnTimer = 0f
        shields = 3
        ringsPassed = 0
        isCompleted = false
        earnedStars = 0
        paused = false
        hintMsg = "Bölüm ${sec.id}: ${sec.title} — Kalkış!"
        hintTimer = 3.2f
        publishHud()
    }

    fun step(rawDt: Float) {
        val dt = Math3D.clamp(rawDt, 0.001f, 0.04f)
        if (paused) return

        worldTime += dt
        val sec = activeSector

        if (pulseCooldown > 0f) pulseCooldown = (pulseCooldown - dt).coerceAtLeast(0f)
        if (boostTimer > 0f) boostTimer = (boostTimer - dt).coerceAtLeast(0f)
        if (hitInvulnTimer > 0f) hitInvulnTimer = (hitInvulnTimer - dt).coerceAtLeast(0f)
        if (hintTimer > 0f) {
            hintTimer -= dt
            if (hintTimer <= 0f) hintMsg = ""
        }

        if (pulseWaveTimer > 0f) {
            pulseWaveTimer -= dt
            pulseWaveRadius += 34f * dt
        }

        for (i in sec.asteroids.indices) {
            val a = sec.asteroids[i]
            asteroidWorldX[i] = a.x + sin(worldTime * a.driftSpeed + i * 1.3f) * a.driftAmpX
        }

        updateParticles(dt)

        if (!isCompleted) {
            stepRocket(dt, sec)
            checkCollisions(sec)
        }

        stepCamera(dt)

        hudTimer += dt
        if (hudTimer >= 0.1f) {
            hudTimer = 0f
            publishHud()
        }
    }

    private fun stepRocket(dt: Float, sec: FlightSectorSpec) {
        if (pulseRequested) {
            pulseRequested = false
            if (pulseCooldown <= 0f) {
                pulseCooldown = 2.6f
                pulseWaveTimer = 0.55f
                pulseWaveRadius = 1.5f
                onSound(SoundEffect.WIND)
                onHapticBounce()
                emitSparkles(shipPos.x, shipPos.y, shipPos.z - 2f, 0.35f, 0.92f, 1.0f, 18)
                for (i in sec.asteroids.indices) {
                    if (!clearedAsteroids[i]) {
                        val a = sec.asteroids[i]
                        val ax = asteroidWorldX[i]
                        if (shipPos.distanceSquaredTo(ax, a.y, a.z) <= 15f * 15f) {
                            clearedAsteroids[i] = true
                            emitSparkles(ax, a.y, a.z, 1.0f, 0.85f, 0.25f, 14)
                        }
                    }
                }
                hintMsg = "Şok Dalgası! Yol açıldı!"
                hintTimer = 1.6f
            }
        }

        val inX = Math3D.clamp(moveInputX, -1f, 1f)
        val inY = Math3D.clamp(moveInputY, -1f, 1f)

        shipVx = Math3D.lerp(shipVx, inX * 11.5f, Math3D.clamp(7.5f * dt, 0f, 1f))
        shipVy = Math3D.lerp(shipVy, inY * 9.5f, Math3D.clamp(7.5f * dt, 0f, 1f))

        val targetSpeed = when {
            boostTimer > 0f -> sec.baseSpeed * 1.55f
            dashHeld -> sec.baseSpeed * 1.38f
            else -> sec.baseSpeed
        }
        shipVz = Math3D.lerp(shipVz, -targetSpeed, Math3D.clamp(4.5f * dt, 0f, 1f))

        shipPos.x = Math3D.clamp(shipPos.x + shipVx * dt, -6.2f, 6.2f)
        shipPos.y = Math3D.clamp(shipPos.y + shipVy * dt, 1.2f, 8.8f)
        shipPos.z += shipVz * dt

        shipRollDeg = Math3D.lerp(shipRollDeg, -inX * 32f, Math3D.clamp(8f * dt, 0f, 1f))
        shipPitchDeg = Math3D.lerp(shipPitchDeg, inY * 22f, Math3D.clamp(8f * dt, 0f, 1f))

        exhaustTimer += dt
        val emitInt = if (lowGraphics) 0.08f else 0.03f
        if (exhaustTimer >= emitInt) {
            exhaustTimer = 0f
            val isTurbo = dashHeld || boostTimer > 0f
            spawnParticle(
                shipPos.x + (Math.random().toFloat() - 0.5f) * 0.2f,
                shipPos.y + (Math.random().toFloat() - 0.5f) * 0.2f,
                shipPos.z + 1.2f,
                0f, 0f, 8f,
                life = 0.35f,
                size = if (isTurbo) 0.36f else 0.24f,
                r = if (isTurbo) 0.30f else 1.0f,
                g = if (isTurbo) 0.92f else 0.68f,
                b = if (isTurbo) 1.0f else 0.18f
            )
        }
    }

    private fun checkCollisions(sec: FlightSectorSpec) {
        // 1. Space Rings
        for (i in sec.rings.indices) {
            if (!passedRings[i]) {
                val ring = sec.rings[i]
                if (shipPos.distanceSquaredTo(ring.x, ring.y, ring.z) <= (ring.radius + 0.9f) * (ring.radius + 0.9f)) {
                    passedRings[i] = true
                    ringsPassed++
                    onSound(if (ring.isTurboGate) SoundEffect.BIG_STAR else SoundEffect.STAR_SHARD)
                    onHapticLight()
                    emitSparkles(ring.x, ring.y, ring.z, 1.0f, 0.88f, 0.25f, 14)
                    if (ring.isTurboGate) {
                        boostTimer = 1.8f
                        hintMsg = "Turbo Halka! Süper Hız!"
                        hintTimer = 1.6f
                    }
                    publishHud()
                }
            }
        }

        // 2. Asteroids (soft shield bounce)
        if (hitInvulnTimer <= 0f) {
            for (i in sec.asteroids.indices) {
                if (!clearedAsteroids[i]) {
                    val a = sec.asteroids[i]
                    val ax = asteroidWorldX[i]
                    val minD = a.radius + 0.85f
                    if (shipPos.distanceSquaredTo(ax, a.y, a.z) <= minD * minD) {
                        clearedAsteroids[i] = true
                        hitInvulnTimer = 1.2f
                        if (shields > 1) shields--
                        shipVx = if (shipPos.x >= ax) 6f else -6f
                        onSound(SoundEffect.PUNCH_FOAM)
                        onHapticBounce()
                        emitSparkles(ax, a.y, a.z, 1.0f, 0.45f, 0.28f, 14)
                        hintMsg = "Meteor çarptı! Kalkan: $shields/3"
                        hintTimer = 1.8f
                        publishHud()
                        break
                    }
                }
            }
        }

        // 3. Warp Portal Finish
        if (shipPos.z <= -sec.length) {
            isCompleted = true
            val ringRatio = ringsPassed.toFloat() / sec.rings.size.coerceAtLeast(1)
            earnedStars = when {
                ringRatio >= 0.65f && shields >= 2 -> 3
                ringRatio >= 0.35f -> 2
                else -> 1
            }
            hintMsg = "Bölüm ${sec.id} Uzay Kapısı Geçildi!"
            onSound(SoundEffect.VICTORY)
            onHapticVictory()
            emitSparkles(shipPos.x, shipPos.y, shipPos.z, 0.4f, 0.95f, 1.0f, 26)
            publishHud()
        }
    }

    private fun stepCamera(dt: Float) {
        val smooth = Math3D.clamp(8f * dt, 0f, 1f)
        camPos.set(
            Math3D.lerp(camPos.x, shipPos.x * 0.68f, smooth),
            Math3D.lerp(camPos.y, shipPos.y + 2.0f, smooth),
            shipPos.z + 8.6f
        )
        camTarget.set(
            Math3D.lerp(camTarget.x, shipPos.x * 0.85f, smooth * 1.2f),
            Math3D.lerp(camTarget.y, shipPos.y + 0.3f, smooth * 1.2f),
            shipPos.z - 14f
        )
    }

    private fun emitSparkles(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int) {
        val actual = if (lowGraphics) (count / 2).coerceAtLeast(3) else count
        for (i in 0 until actual) {
            val ang = (i.toFloat() / actual) * 6.283f
            val spd = 3.2f + (i % 3) * 1.3f
            spawnParticle(x, y, z, cos(ang) * spd, sin(ang) * spd, 2.0f, 0.55f, 0.25f, r, g, b)
        }
    }

    private fun spawnParticle(
        x: Float, y: Float, z: Float,
        vx: Float, vy: Float, vz: Float,
        life: Float, size: Float,
        r: Float, g: Float, b: Float
    ) {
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
        }
    }

    private fun publishHud() {
        val sec = activeSector
        val frac = (-shipPos.z / sec.length).coerceIn(0f, 1f)
        onHudChanged(
            FlightHudState(
                levelIndex = currentLevelIndex,
                levelTitle = sec.title,
                progressFraction = frac,
                ringsPassed = ringsPassed,
                totalRings = sec.rings.size,
                shields = shields,
                pulseReady = pulseCooldown <= 0f,
                speedKmh = (-shipVz * 18f).toInt().coerceAtLeast(0),
                isCompleted = isCompleted,
                starsEarned = if (isCompleted) earnedStars else 0,
                hintText = hintMsg
            )
        )
    }
}
