package com.example.modes.race

import android.graphics.Bitmap
import com.example.audio.SoundEffect
import com.example.data.ExplorerCharacter
import com.example.data.ExplorerHat
import com.example.data.ExplorerOutfit
import com.example.data.PetCompanion
import com.example.game3d.Math3D
import com.example.game3d.Vec3
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

data class RaceHurdle(
    val z: Float,
    val xCenter: Float,
    val width: Float,
    val height: Float
)

data class RaceMover(
    val z: Float,
    val baseX: Float,
    val rangeX: Float,
    val speed: Float,
    val radius: Float
)

data class RacePad(
    val x: Float,
    val z: Float,
    val isTrampoline: Boolean
)

data class RaceHudState(
    val progressFraction: Float = 0f,
    val elapsedSec: Float = 0f,
    val playerRank: Int = 1,
    val finished: Boolean = false,
    val starsEarned: Int = 0,
    val hintText: String = "Engellerden zıpla, hız bantlarına bas!"
)

class RaceWorldState(
    private val onSound: (SoundEffect) -> Unit,
    private val onHapticLight: () -> Unit,
    private val onHapticBounce: () -> Unit,
    private val onHapticVictory: () -> Unit,
    private val onHudChanged: (RaceHudState) -> Unit
) {
    val trackLength = 95f
    val halfWidth = 4.6f

    val hurdles = listOf(
        RaceHurdle(z = -14f, xCenter = 0f, width = 7.4f, height = 1.05f),
        RaceHurdle(z = -28f, xCenter = -1.6f, width = 4.2f, height = 1.15f),
        RaceHurdle(z = -42f, xCenter = 1.4f, width = 4.5f, height = 1.15f),
        RaceHurdle(z = -58f, xCenter = 0f, width = 7.6f, height = 1.15f),
        RaceHurdle(z = -74f, xCenter = -1.2f, width = 5.0f, height = 1.25f),
        RaceHurdle(z = -84f, xCenter = 1.2f, width = 4.6f, height = 1.15f)
    )

    val movers = listOf(
        RaceMover(z = -21f, baseX = 0f, rangeX = 2.8f, speed = 2.1f, radius = 0.88f),
        RaceMover(z = -49f, baseX = 0f, rangeX = 3.0f, speed = 2.6f, radius = 0.92f),
        RaceMover(z = -66f, baseX = 0f, rangeX = 2.9f, speed = 2.9f, radius = 0.92f),
        RaceMover(z = -80f, baseX = 0f, rangeX = 2.7f, speed = 3.1f, radius = 0.90f)
    )

    val pads = listOf(
        RacePad(x = -1.8f, z = -9f, isTrampoline = false),
        RacePad(x = 1.8f, z = -34f, isTrampoline = true),
        RacePad(x = 0f, z = -53f, isTrampoline = false),
        RacePad(x = -1.6f, z = -70f, isTrampoline = true),
        RacePad(x = 1.5f, z = -88f, isTrampoline = false)
    )

    val moverPositionsX = FloatArray(movers.size)

    val playerPos = Vec3(0f, 0f, -1f)
    val playerVel = Vec3()
    var playerYawDeg = 180f
    var runPhase = 0f
    var scaleX = 1f
    var scaleY = 1f
    var scaleZ = 1f
    private var grounded = true
    private var boostTimer = 0f

    // Rival Bot ("🤖 Yarış Botu")
    val botPos = Vec3(1.8f, 0f, -1f)
    var botYawDeg = 180f
    var botRunPhase = 0f
    private var botVy = 0f

    // Pet companion
    val petPos = Vec3(-1.3f, 0.9f, 0f)
    var petYawDeg = 180f

    // Camera
    val camPos = Vec3(0f, 5.2f, 6.5f)
    val camTarget = Vec3(0f, 1.4f, -6f)

    // Customization
    @Volatile var selectedCharacter = ExplorerCharacter.KAAN
    @Volatile var selectedOutfit = ExplorerOutfit.SKY_BLUE
    @Volatile var selectedHat = ExplorerHat.EXPLORER_CAP
    @Volatile var selectedPet = PetCompanion.ROBOT_CAT
    @Volatile var customFaceBitmap: Bitmap? = null
    @Volatile var customFaceVersion: Long = 0L

    // Inputs
    @Volatile var moveInputX = 0f
    @Volatile var moveInputY = 0f
    @Volatile var dashHeld = false
    @Volatile var paused = false
    @Volatile var lowGraphics = false
    @Volatile private var jumpRequested = false

    var worldTime = 0f
    private var raceElapsed = 0f
    private var finished = false
    private var hudDirtyTimer = 0f
    private var hintMsg = "Engellerden zıpla, hız bantlarına bas!"
    private var hintTimer = 3.5f

    init {
        resetRace()
    }

    fun applyCustomization(
        character: ExplorerCharacter,
        outfit: ExplorerOutfit,
        hat: ExplorerHat,
        pet: PetCompanion,
        faceBitmap: Bitmap?,
        faceVersion: Long
    ) {
        selectedCharacter = character
        selectedOutfit = outfit
        selectedHat = hat
        selectedPet = pet
        customFaceBitmap = faceBitmap
        customFaceVersion = faceVersion
    }

    fun requestJump() {
        jumpRequested = true
    }

    fun resetRace() {
        playerPos.set(-1.3f, 0f, -1.5f)
        playerVel.set(0f, 0f, 0f)
        playerYawDeg = 180f
        grounded = true
        boostTimer = 0f
        scaleX = 1f; scaleY = 1f; scaleZ = 1f

        botPos.set(1.5f, 0f, -1.5f)
        botYawDeg = 180f
        botVy = 0f

        petPos.set(-2.2f, 0.9f, -0.5f)
        worldTime = 0f
        raceElapsed = 0f
        finished = false
        paused = false
        hintMsg = "🤖 Yarış Botu ile kapış! İleri koş ve zıpla!"
        hintTimer = 3.5f
        publishHud()
    }

    fun step(rawDt: Float) {
        val dt = Math3D.clamp(rawDt, 0.001f, 0.04f)
        if (paused) return

        worldTime += dt
        for (i in movers.indices) {
            val m = movers[i]
            moverPositionsX[i] = m.baseX + sin(worldTime * m.speed + i * 1.4f) * m.rangeX
        }

        if (hintTimer > 0f) {
            hintTimer -= dt
            if (hintTimer <= 0f) hintMsg = ""
        }

        if (!finished) {
            raceElapsed += dt
            stepPlayer(dt)
            stepBot(dt)
            stepPet(dt)

            if (playerPos.z <= -trackLength) {
                finished = true
                val botFinishedFirst = botPos.z <= -trackLength && botPos.z < playerPos.z
                val stars = when {
                    !botFinishedFirst && raceElapsed < 22f -> 3
                    !botFinishedFirst || raceElapsed < 28f -> 2
                    else -> 1
                }
                hintMsg = if (!botFinishedFirst) "Tebrikler! Yarışı 1. tamamladın!" else "Harika koşu! Parkur tamamlandı!"
                onSound(SoundEffect.VICTORY)
                onHapticVictory()
                publishHud(starsOverride = stars)
                return
            }
        }

        stepCamera(dt)

        hudDirtyTimer += dt
        if (hudDirtyTimer >= 0.1f) {
            hudDirtyTimer = 0f
            publishHud()
        }
    }

    private fun stepPlayer(dt: Float) {
        if (boostTimer > 0f) boostTimer -= dt

        val inX = Math3D.clamp(moveInputX, -1f, 1f)
        val inY = Math3D.clamp(moveInputY, -1f, 1f)
        val baseSpeed = if (boostTimer > 0f) 14.5f else if (dashHeld) 11.2f else 8.8f
        // Encourage natural forward flow on race track when pushing forward
        val targetVx = inX * 7.8f
        val targetVz = -inY * baseSpeed

        playerVel.x = Math3D.lerp(playerVel.x, targetVx, Math3D.clamp(10f * dt, 0f, 1f))
        playerVel.z = Math3D.lerp(playerVel.z, targetVz, Math3D.clamp(10f * dt, 0f, 1f))

        if (jumpRequested) {
            jumpRequested = false
            if (grounded) {
                playerVel.y = 11.4f
                grounded = false
                scaleX = 0.80f; scaleY = 1.28f; scaleZ = 0.80f
                onSound(SoundEffect.JUMP)
                onHapticLight()
            }
        }

        playerVel.y -= 27f * dt
        playerPos.x += playerVel.x * dt
        playerPos.y += playerVel.y * dt
        playerPos.z += playerVel.z * dt

        // Keep comfortably within sky guardrails
        playerPos.x = Math3D.clamp(playerPos.x, -halfWidth + 0.45f, halfWidth - 0.45f)
        if (playerPos.z > 0.5f) playerPos.z = 0.5f

        // Track floor
        val wasGrounded = grounded
        if (playerPos.y <= 0f) {
            playerPos.y = 0f
            playerVel.y = 0f
            grounded = true
            if (!wasGrounded) {
                scaleX = 1.22f; scaleY = 0.78f; scaleZ = 1.22f
            }
        }

        // Hurdle collision (soft bouncy knockback if not jumped over)
        for (h in hurdles) {
            val halfW = h.width * 0.5f + 0.35f
            if (abs(playerPos.z - h.z) < 0.55f && abs(playerPos.x - h.xCenter) < halfW) {
                if (playerPos.y < h.height - 0.15f) {
                    playerPos.z = h.z + 0.65f
                    playerVel.z = 3.8f
                    playerVel.y = max(playerVel.y, 4.2f)
                    grounded = false
                    hintMsg = "Engelden zıpla!"
                    hintTimer = 1.8f
                    onSound(SoundEffect.PUNCH_FOAM)
                    onHapticLight()
                }
            }
        }

        // Moving bouncy blockers (soft toy cushions)
        for (i in movers.indices) {
            val m = movers[i]
            val mx = moverPositionsX[i]
            val dx = playerPos.x - mx
            val dz = playerPos.z - m.z
            val distSq = dx * dx + dz * dz
            val minD = m.radius + 0.44f
            if (distSq < minD * minD && playerPos.y < 1.25f) {
                val pushX = if (dx >= 0f) 5.5f else -5.5f
                playerVel.x = pushX
                playerVel.z = 4.2f
                onSound(SoundEffect.PUNCH_FOAM)
                onHapticLight()
            }
        }

        // Trampolines & Speed pads
        for (p in pads) {
            val dx = playerPos.x - p.x
            val dz = playerPos.z - p.z
            if (dx * dx + dz * dz < 1.65f * 1.65f && playerPos.y < 0.8f) {
                if (p.isTrampoline && playerVel.y <= 4f) {
                    playerVel.y = 15.2f
                    grounded = false
                    scaleX = 0.78f; scaleY = 1.32f; scaleZ = 0.78f
                    onSound(SoundEffect.TRAMPOLINE)
                    onHapticBounce()
                } else if (!p.isTrampoline && boostTimer < 0.5f) {
                    boostTimer = 1.6f
                    playerVel.z = -14.5f
                    hintMsg = "Süper Hız!"
                    hintTimer = 1.5f
                    onSound(SoundEffect.STAR_SHARD)
                    onHapticLight()
                }
            }
        }

        val horiz = Math3D.length2D(playerVel.x, playerVel.z)
        if (horiz > 0.4f) {
            runPhase += horiz * dt * 1.6f
            val targetYaw = Math3D.yawFromDirectionDeg(playerVel.x, playerVel.z)
            playerYawDeg = Math3D.lerpAngleDeg(playerYawDeg, targetYaw, Math3D.clamp(11f * dt, 0f, 1f))
        }

        scaleX = Math3D.lerp(scaleX, 1f, Math3D.clamp(10f * dt, 0f, 1f))
        scaleY = Math3D.lerp(scaleY, 1f, Math3D.clamp(10f * dt, 0f, 1f))
        scaleZ = Math3D.lerp(scaleZ, 1f, Math3D.clamp(10f * dt, 0f, 1f))
    }

    private fun stepBot(dt: Float) {
        if (botPos.z <= -trackLength) return
        val speed = 5.45f + sin(worldTime * 1.1f) * 0.45f
        botPos.z -= speed * dt

        // Gently weave away from hurdles or hop over them
        val upcomingHurdle = hurdles.firstOrNull { abs(it.z - botPos.z) < 2.2f }
        if (upcomingHurdle != null && botPos.y <= 0.05f) {
            botVy = 10.6f
        }
        botVy -= 26f * dt
        botPos.y += botVy * dt
        if (botPos.y < 0f) {
            botPos.y = 0f
            botVy = 0f
        }
        val targetBotX = 1.5f + sin(worldTime * 0.9f) * 1.4f
        botPos.x = Math3D.lerp(botPos.x, targetBotX, dt * 2.5f)
        botRunPhase += speed * dt * 1.6f
    }

    private fun stepPet(dt: Float) {
        if (selectedPet == PetCompanion.NONE) return
        val tx = playerPos.x - 1.15f
        val ty = playerPos.y + 0.95f + sin(worldTime * 3.8f) * 0.16f
        val tz = playerPos.z + 0.9f
        petPos.set(
            Math3D.lerp(petPos.x, tx, Math3D.clamp(6f * dt, 0f, 1f)),
            Math3D.lerp(petPos.y, ty, Math3D.clamp(6f * dt, 0f, 1f)),
            Math3D.lerp(petPos.z, tz, Math3D.clamp(6f * dt, 0f, 1f))
        )
        petYawDeg = Math3D.lerpAngleDeg(petYawDeg, playerYawDeg, Math3D.clamp(7f * dt, 0f, 1f))
    }

    private fun stepCamera(dt: Float) {
        val smooth = Math3D.clamp(7.5f * dt, 0f, 1f)
        camPos.set(
            Math3D.lerp(camPos.x, playerPos.x * 0.55f, smooth),
            Math3D.lerp(camPos.y, playerPos.y + 4.8f, smooth),
            Math3D.lerp(camPos.z, playerPos.z + 7.6f, smooth)
        )
        camTarget.set(
            Math3D.lerp(camTarget.x, playerPos.x * 0.65f, smooth * 1.3f),
            Math3D.lerp(camTarget.y, playerPos.y + 1.3f, smooth * 1.3f),
            Math3D.lerp(camTarget.z, playerPos.z - 5.5f, smooth * 1.3f)
        )
    }

    private fun publishHud(starsOverride: Int? = null) {
        val frac = (-playerPos.z / trackLength).coerceIn(0f, 1f)
        val rank = if (playerPos.z <= botPos.z) 1 else 2
        onHudChanged(
            RaceHudState(
                progressFraction = frac,
                elapsedSec = raceElapsed,
                playerRank = rank,
                finished = finished,
                starsEarned = starsOverride ?: 0,
                hintText = hintMsg
            )
        )
    }
}
