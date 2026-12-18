package com.example.game3d

import android.graphics.Bitmap
import com.example.audio.SoundEffect
import com.example.data.ExplorerCharacter
import com.example.data.ExplorerHat
import com.example.data.ExplorerOutfit
import com.example.data.PetCompanion
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

data class AdventureHudState(
    val levelIndex: Int = 1,
    val levelTitle: String = AdventureLevels.level1.title,
    val starsCollected: Int = 0,
    val shardsCollected: Int = 0,
    val totalShards: Int = AdventureLevels.level1.starShards.size,
    val hiddenRelicsCollected: Int = 0,
    val totalHiddenRelics: Int = AdventureLevels.level1.hiddenRelics.size,
    val petRadarActive: Boolean = false,
    val activeCheckpoint: Int = 0,
    val isTourActive: Boolean = true,
    val isCompleted: Boolean = false,
    val isPaused: Boolean = false,
    val hintBanner: String? = "Yıldızları topla ve gökyüzü kapısına ulaş!"
)

class Particle {
    var active = false
    var x = 0f
    var y = 0f
    var z = 0f
    var vx = 0f
    var vy = 0f
    var vz = 0f
    var life = 0f
    var maxLife = 1f
    var size = 0.25f
    var r = 1f
    var g = 1f
    var b = 1f
}

class AdventureWorldState(
    private val onSound: (SoundEffect) -> Unit,
    private val onHapticLight: () -> Unit,
    private val onHapticBounce: () -> Unit,
    private val onHapticVictory: () -> Unit,
    private val onHudChanged: (AdventureHudState) -> Unit
) {
    @Volatile
    var currentLevelIndex: Int = 1
        private set

    @Volatile
    var activeLevel: AdventureLevelSpec = AdventureLevels.level1
        private set

    val playerPos = Vec3().apply { copyFrom(activeLevel.startPos) }
    val playerVel = Vec3()
    var playerYawDeg = 180f // Facing -Z (north)

    // Squash & stretch for joyful cartoon jump/land feel
    var scaleX = 1f
    var scaleY = 1f
    var scaleZ = 1f
    var runPhase = 0f

    // Shadow projection directly below player
    var shadowY = 0f
    var shadowVisible = true
    var shadowScale = 1f

    // Camera state
    val camPos = Vec3(0f, 6f, 11f)
    val camTarget = Vec3(0f, 1.5f, 0f)
    var cameraOrbitYawDeg = 0f

    // Player Customization & Pet Companion
    @Volatile var selectedCharacter: ExplorerCharacter = ExplorerCharacter.KAAN
    @Volatile var selectedOutfit: ExplorerOutfit = ExplorerOutfit.SKY_BLUE
    @Volatile var selectedHat: ExplorerHat = ExplorerHat.EXPLORER_CAP
    @Volatile var selectedPet: PetCompanion = PetCompanion.ROBOT_CAT
    @Volatile var customFaceBitmap: Bitmap? = null
    @Volatile var customFaceVersion: Long = 0L

    val petPos = Vec3(-1.1f, 0.8f, 3.8f)
    var petYawDeg = 180f
    var petPointingRelicIdx = -1

    // Online Co-op / Bot companion visual state
    @Volatile var partnerActive = false
    @Volatile var partnerIsBot = false
    @Volatile var partnerName = ""
    @Volatile var partnerTargetX = 1.5f
    @Volatile var partnerTargetY = 0.2f
    @Volatile var partnerTargetZ = 3.0f
    @Volatile var partnerTargetYaw = 180f
    val partnerPos = Vec3(1.5f, 0.2f, 3.0f)
    var partnerYawDeg = 180f
    var partnerRunPhase = 0f

    // Input state written from UI thread
    @Volatile var moveInputX = 0f
    @Volatile var moveInputY = 0f
    @Volatile var dashHeld = false
    @Volatile var paused = false
    @Volatile var lowGraphics = false

    @Volatile private var jumpRequested = false
    @Volatile private var cameraTurnDelta = 0f

    // Level state
    var worldTime = 0f
    private var grounded = false
    private var coyoteTimer = 0f
    private var jumpBufferTimer = 0f
    private var jumpsRemaining = 2
    private var wasGrounded = false
    private var onSlide = false

    private val respawnPos = Vec3().apply { copyFrom(activeLevel.startPos) }
    @Volatile
    var activeCheckpointId = 0
        private set

    // Fixed capacity arrays to stay GC-free and thread-safe across chapter switches
    val collectedBigStars = BooleanArray(8)
    val collectedShards = BooleanArray(24)
    val collectedHiddenRelics = BooleanArray(8)
    val movingPositions = Array(8) { Vec3() }
    private val prevMovingPositions = Array(8) { Vec3() }
    val trampolineCompress = FloatArray(8)

    // Pre-allocated particle pool (zero GC in render loop)
    val particles = Array(120) { Particle() }
    private var windParticleTimer = 0f
    private var windSoundCooldown = 0f

    // Intro flyover camera tour
    private var tourElapsed = 0f
    private val tourDuration = 5.0f
    var isTourActive = true
        private set
    var isCompleted = false
        private set

    private var hintMessage: String? = "Gökyüzü adalarına hoş geldin! Tur başlıyor..."
    private var hintTimer = 4.0f
    private var hudDirtyTimer = 0f

    init {
        updateMovingPlatforms(0f)
        for (i in movingPositions.indices) {
            prevMovingPositions[i].copyFrom(movingPositions[i])
        }
        publishHud()
    }

    fun requestJump() {
        jumpRequested = true
    }

    fun addCameraTurn(deltaDeg: Float) {
        cameraTurnDelta += deltaDeg
    }

    fun skipTour() {
        if (isTourActive) {
            isTourActive = false
            hintMessage = "Sol çubukla yürü, ZIPLA ile zıpla!"
            hintTimer = 4.0f
            publishHud()
        }
    }

    fun resetLevel(levelIndex: Int = currentLevelIndex) {
        val level = AdventureLevels.forIndex(levelIndex)
        currentLevelIndex = level.id
        activeLevel = level
        playerPos.copyFrom(level.startPos)
        playerVel.set(0f, 0f, 0f)
        playerYawDeg = 180f
        cameraOrbitYawDeg = 0f
        respawnPos.copyFrom(level.startPos)
        activeCheckpointId = 0
        collectedBigStars.fill(false)
        collectedShards.fill(false)
        collectedHiddenRelics.fill(false)
        trampolineCompress.fill(0f)
        for (p in particles) p.active = false
        worldTime = 0f
        updateMovingPlatforms(0f)
        for (i in movingPositions.indices) {
            prevMovingPositions[i].copyFrom(movingPositions[i])
        }
        isCompleted = false
        isTourActive = true
        tourElapsed = 0f
        paused = false
        grounded = false
        coyoteTimer = 0f
        jumpsRemaining = 2
        petPos.set(playerPos.x - 1.1f, playerPos.y + 0.6f, playerPos.z + 0.8f)
        petPointingRelicIdx = -1
        hintMessage = "Bölüm ${level.id}: ${level.title} başlıyor!"
        hintTimer = 3.5f
        partnerPos.set(playerPos.x + 1.4f, playerPos.y, playerPos.z + 1.0f)
        partnerTargetX = partnerPos.x
        partnerTargetY = partnerPos.y
        partnerTargetZ = partnerPos.z
        publishHud()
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

    fun configureCoopPartner(active: Boolean, isBot: Boolean, name: String) {
        partnerActive = active
        partnerIsBot = isBot
        partnerName = name
        if (active) {
            partnerPos.set(playerPos.x + 1.4f, playerPos.y + 0.2f, playerPos.z + 0.8f)
            partnerTargetX = partnerPos.x
            partnerTargetY = partnerPos.y
            partnerTargetZ = partnerPos.z
        }
    }

    fun updateRemotePartner(x: Float, y: Float, z: Float, yawDeg: Float) {
        if (!partnerIsBot) {
            partnerTargetX = x
            partnerTargetY = y
            partnerTargetZ = z
            partnerTargetYaw = yawDeg
        }
    }

    fun step(rawDt: Float) {
        val dt = Math3D.clamp(rawDt, 0.001f, 0.04f)
        if (paused) return

        worldTime += dt
        updateMovingPlatforms(worldTime)
        updateParticles(dt)

        for (i in trampolineCompress.indices) {
            trampolineCompress[i] = Math3D.lerp(trampolineCompress[i], 0f, dt * 10f)
        }

        if (hintTimer > 0f) {
            hintTimer -= dt
            if (hintTimer <= 0f) {
                hintMessage = null
                publishHud()
            }
        }

        if (windSoundCooldown > 0f) windSoundCooldown -= dt

        // Ambient wind tunnel particles
        windParticleTimer += dt
        val windEmitInterval = if (lowGraphics) 0.18f else 0.07f
        if (windParticleTimer >= windEmitInterval) {
            windParticleTimer = 0f
            for (wt in activeLevel.windTunnels) {
                val angle = worldTime * 4.5f
                val px = wt.x + cos(angle) * (wt.radius * 0.55f)
                val pz = wt.z + sin(angle) * (wt.radius * 0.55f)
                spawnParticle(
                    px, wt.baseY + 0.3f, pz,
                    0f, 5.2f, 0f,
                    life = 1.35f, size = 0.22f,
                    r = 0.72f, g = 0.96f, b = 1.0f
                )
            }
        }

        if (isTourActive) {
            stepCameraTour(dt)
            return
        }

        if (!isCompleted) {
            stepPlayer(dt)
            checkCollectiblesAndGoals()
        }

        stepPartner(dt)
        stepPet(dt)
        stepFollowCamera(dt)

        hudDirtyTimer += dt
        if (hudDirtyTimer >= 0.2f) {
            hudDirtyTimer = 0f
        }
    }

    private fun stepPet(dt: Float) {
        if (selectedPet == PetCompanion.NONE) {
            if (petPointingRelicIdx != -1) {
                petPointingRelicIdx = -1
                publishHud()
            }
            return
        }
        // Check nearest uncollected hidden relic within 15m
        var nearestIdx = -1
        var bestDistSq = 15f * 15f
        for (i in activeLevel.hiddenRelics.indices) {
            if (!collectedHiddenRelics[i]) {
                val r = activeLevel.hiddenRelics[i]
                val dSq = playerPos.distanceSquaredTo(r.x, r.y, r.z)
                if (dSq < bestDistSq) {
                    bestDistSq = dSq
                    nearestIdx = i
                }
            }
        }
        if (nearestIdx != petPointingRelicIdx) {
            petPointingRelicIdx = nearestIdx
            if (nearestIdx >= 0) {
                hintMessage = "${selectedPet.displayName} yakında gizli bir hazine buldu!"
                hintTimer = 2.8f
            }
            publishHud()
        }

        val rad = playerYawDeg * Math3D.DEG_TO_RAD
        var desiredX = playerPos.x - cos(rad) * 1.15f - sin(rad) * 0.85f
        var desiredZ = playerPos.z + sin(rad) * 1.15f - cos(rad) * 0.85f
        var desiredY = playerPos.y + 0.85f + sin(worldTime * 4.2f) * 0.16f

        if (nearestIdx >= 0) {
            val relic = activeLevel.hiddenRelics[nearestIdx]
            desiredX = Math3D.lerp(playerPos.x, relic.x, 0.42f)
            desiredY = Math3D.lerp(playerPos.y + 0.9f, relic.y + 0.7f, 0.45f) + sin(worldTime * 5.2f) * 0.14f
            desiredZ = Math3D.lerp(playerPos.z, relic.z, 0.42f)
        }

        val dx = desiredX - petPos.x
        val dz = desiredZ - petPos.z
        petPos.x = Math3D.lerp(petPos.x, desiredX, Math3D.clamp(dt * 4.8f, 0f, 1f))
        petPos.y = Math3D.lerp(petPos.y, desiredY, Math3D.clamp(dt * 5.5f, 0f, 1f))
        petPos.z = Math3D.lerp(petPos.z, desiredZ, Math3D.clamp(dt * 4.8f, 0f, 1f))
        if (Math3D.length2D(dx, dz) > 0.08f) {
            petYawDeg = Math3D.lerpAngleDeg(petYawDeg, Math3D.yawFromDirectionDeg(dx, dz), Math3D.clamp(dt * 9f, 0f, 1f))
        }
    }

    private fun stepPartner(dt: Float) {
        if (!partnerActive) return
        if (partnerIsBot) {
            // Friendly autonomous Bot Robo-Kâşif follows behind & beside player cleanly
            val rad = playerYawDeg * Math3D.DEG_TO_RAD
            val targetX = playerPos.x + cos(rad) * 1.45f - sin(rad) * 1.15f
            val targetZ = playerPos.z - sin(rad) * 1.45f - cos(rad) * 1.15f
            val targetY = playerPos.y + abs(sin(worldTime * 3.4f)) * 0.22f
            val dx = targetX - partnerPos.x
            val dz = targetZ - partnerPos.z
            val dist = Math3D.length2D(dx, dz)
            partnerPos.x = Math3D.lerp(partnerPos.x, targetX, Math3D.clamp(dt * 4.5f, 0f, 1f))
            partnerPos.y = Math3D.lerp(partnerPos.y, targetY, Math3D.clamp(dt * 6.0f, 0f, 1f))
            partnerPos.z = Math3D.lerp(partnerPos.z, targetZ, Math3D.clamp(dt * 4.5f, 0f, 1f))
            if (dist > 0.12f) {
                partnerYawDeg = Math3D.lerpAngleDeg(partnerYawDeg, Math3D.yawFromDirectionDeg(dx, dz), dt * 8f)
                partnerRunPhase += dt * 11f
            }
        } else {
            val dx = partnerTargetX - partnerPos.x
            val dz = partnerTargetZ - partnerPos.z
            val dist = Math3D.length2D(dx, dz)
            partnerPos.x = Math3D.lerp(partnerPos.x, partnerTargetX, Math3D.clamp(dt * 10f, 0f, 1f))
            partnerPos.y = Math3D.lerp(partnerPos.y, partnerTargetY, Math3D.clamp(dt * 10f, 0f, 1f))
            partnerPos.z = Math3D.lerp(partnerPos.z, partnerTargetZ, Math3D.clamp(dt * 10f, 0f, 1f))
            partnerYawDeg = Math3D.lerpAngleDeg(partnerYawDeg, partnerTargetYaw, Math3D.clamp(dt * 10f, 0f, 1f))
            if (dist > 0.05f) {
                partnerRunPhase += dt * 10f
            }
        }
    }

    private fun updateMovingPlatforms(t: Float) {
        for (i in activeLevel.movingPlatforms.indices) {
            prevMovingPositions[i].copyFrom(movingPositions[i])
            val mp = activeLevel.movingPlatforms[i]
            val f = 0.5f - 0.5f * Math3D.cosF(t * mp.speedRadPerSec)
            movingPositions[i].set(
                Math3D.lerp(mp.startX, mp.endX, f),
                Math3D.lerp(mp.startY, mp.endY, f),
                Math3D.lerp(mp.startZ, mp.endZ, f)
            )
        }
    }

    private fun stepCameraTour(dt: Float) {
        tourElapsed += dt
        val u = Math3D.clamp(tourElapsed / tourDuration, 0f, 1f)
        val s = Math3D.smoothstep(u)
        // Sweep from Goal Gate back to Start Island
        val g = activeLevel.goalGatePos
        val startCam = Vec3(g.x + 9f, g.y + 9f, g.z - 3f)
        val midCam = Vec3(-12f, g.y + 10f, g.z * 0.5f)
        val endCam = Vec3(0f, 5.5f, 11.2f)

        val oneMinusS = 1f - s
        camPos.set(
            oneMinusS * oneMinusS * startCam.x + 2f * oneMinusS * s * midCam.x + s * s * endCam.x,
            oneMinusS * oneMinusS * startCam.y + 2f * oneMinusS * s * midCam.y + s * s * endCam.y,
            oneMinusS * oneMinusS * startCam.z + 2f * oneMinusS * s * midCam.z + s * s * endCam.z
        )
        camTarget.set(
            Math3D.lerp(g.x, playerPos.x, s),
            Math3D.lerp(g.y + 1.5f, playerPos.y + 1.2f, s),
            Math3D.lerp(g.z + 5f, playerPos.z, s)
        )

        if (u >= 1f) {
            isTourActive = false
            hintMessage = "3 Büyük Yıldızı bul ve kapıya ulaş!"
            hintTimer = 4.0f
            publishHud()
        }
    }

    private fun stepPlayer(dt: Float) {
        if (cameraTurnDelta != 0f) {
            cameraOrbitYawDeg = (cameraOrbitYawDeg + cameraTurnDelta) % 360f
            cameraTurnDelta = 0f
        }

        if (jumpRequested) {
            jumpBufferTimer = 0.14f
            jumpRequested = false
        } else if (jumpBufferTimer > 0f) {
            jumpBufferTimer -= dt
        }

        // Camera-relative horizontal movement
        val camYawRad = cameraOrbitYawDeg * Math3D.DEG_TO_RAD
        val forwardX = -sin(camYawRad)
        val forwardZ = -cos(camYawRad)
        val rightX = cos(camYawRad)
        val rightZ = -sin(camYawRad)

        val rawX = moveInputX
        val rawY = moveInputY // +up on stick = forward
        val moveMag = Math3D.clamp(sqrt(rawX * rawX + rawY * rawY), 0f, 1f)

        val wishX = rightX * rawX + forwardX * rawY
        val wishZ = rightZ * rawX + forwardZ * rawY
        val wishLen = Math3D.length2D(wishX, wishZ)

        val skillSpeedBoost = if (selectedCharacter == ExplorerCharacter.ATLAS) 1.15f else 1.0f
        val maxSpeed = (if (dashHeld) 10.2f else 7.2f) * skillSpeedBoost
        val accel = if (grounded) 32f else 18f

        if (wishLen > 0.05f) {
            val nx = wishX / wishLen
            val nz = wishZ / wishLen
            val targetVx = nx * maxSpeed * moveMag
            val targetVz = nz * maxSpeed * moveMag
            playerVel.x = Math3D.lerp(playerVel.x, targetVx, Math3D.clamp(accel * dt, 0f, 1f))
            playerVel.z = Math3D.lerp(playerVel.z, targetVz, Math3D.clamp(accel * dt, 0f, 1f))
            val targetYaw = Math3D.yawFromDirectionDeg(nx, nz)
            playerYawDeg = Math3D.lerpAngleDeg(playerYawDeg, targetYaw, Math3D.clamp(14f * dt, 0f, 1f))
            if (grounded) {
                runPhase += dt * (if (dashHeld) 14f else 10f) * moveMag
            }
        } else {
            val friction = if (grounded) 14f else 4f
            playerVel.x = Math3D.lerp(playerVel.x, 0f, Math3D.clamp(friction * dt, 0f, 1f))
            playerVel.z = Math3D.lerp(playerVel.z, 0f, Math3D.clamp(friction * dt, 0f, 1f))
        }

        // Rainbow slide automatic joyful speed boost
        if (onSlide) {
            playerVel.z = Math3D.lerp(playerVel.z, -10.8f, dt * 6f)
            playerYawDeg = Math3D.lerpAngleDeg(playerYawDeg, 180f, dt * 10f)
        }

        // Wind tunnel upward lift
        var inWind = false
        for (wt in activeLevel.windTunnels) {
            val dx = playerPos.x - wt.x
            val dz = playerPos.z - wt.z
            if (dx * dx + dz * dz <= wt.radius * wt.radius &&
                playerPos.y >= wt.baseY - 0.5f &&
                playerPos.y <= wt.baseY + wt.height
            ) {
                inWind = true
                playerVel.y = Math3D.lerp(playerVel.y, 6.8f, dt * 7f)
                // Gentle forward assist toward Ada 3
                if (moveMag < 0.2f) {
                    playerVel.z = Math3D.lerp(playerVel.z, -3.5f, dt * 3f)
                }
                if (windSoundCooldown <= 0f) {
                    onSound(SoundEffect.WIND)
                    windSoundCooldown = 0.7f
                }
                jumpsRemaining = 1
            }
        }

        // Jump execution (coyote + double jump + Kaan extra jump / Mina glide)
        if (jumpBufferTimer > 0f) {
            val jumpPower = if (selectedCharacter == ExplorerCharacter.KAAN) 13.8f else 12.8f
            if (grounded || coyoteTimer > 0f) {
                playerVel.y = jumpPower
                grounded = false
                coyoteTimer = 0f
                jumpsRemaining = 1
                jumpBufferTimer = 0f
                // Stretch on jump
                scaleX = 0.76f; scaleY = 1.32f; scaleZ = 0.76f
                onSound(SoundEffect.JUMP)
                emitDust(playerPos.x, playerPos.y, playerPos.z, count = if (lowGraphics) 4 else 8)
            } else if (jumpsRemaining > 0) {
                playerVel.y = if (selectedCharacter == ExplorerCharacter.MINA) 12.4f else 11.2f
                jumpsRemaining = 0
                jumpBufferTimer = 0f
                scaleX = 0.80f; scaleY = 1.25f; scaleZ = 0.80f
                onSound(SoundEffect.JUMP)
                emitSparkles(playerPos.x, playerPos.y + 0.3f, playerPos.z, 0.7f, 0.9f, 1.0f, 6)
            }
        }

        // Gravity (Mina's Rainbow Shield softens fall slightly)
        if (!inWind) {
            val gravity = if (selectedCharacter == ExplorerCharacter.MINA && playerVel.y < 0f) 21.5f else 28.0f
            playerVel.y -= gravity * dt
            if (playerVel.y < -22f) playerVel.y = -22f
        }

        // Integrate position
        val prevY = playerPos.y
        playerPos.x += playerVel.x * dt
        playerPos.y += playerVel.y * dt
        playerPos.z += playerVel.z * dt

        // Resolve platform collisions & moving platform carry
        wasGrounded = grounded
        grounded = false
        onSlide = false
        val playerRadius = 0.42f

        // 1. Static islands
        for (isl in activeLevel.islands) {
            val halfW = isl.width * 0.5f + playerRadius
            val halfD = isl.depth * 0.5f + playerRadius
            if (abs(playerPos.x - isl.x) <= halfW && abs(playerPos.z - isl.z) <= halfD) {
                if (playerVel.y <= 0f && prevY >= isl.topY - 0.35f && playerPos.y <= isl.topY + 0.08f) {
                    playerPos.y = isl.topY
                    playerVel.y = 0f
                    grounded = true
                }
            }
        }

        // 2. Moving platforms
        for (i in activeLevel.movingPlatforms.indices) {
            val mp = activeLevel.movingPlatforms[i]
            val pos = movingPositions[i]
            val prevPos = prevMovingPositions[i]
            val halfW = mp.width * 0.5f + playerRadius
            val halfD = mp.depth * 0.5f + playerRadius
            if (abs(playerPos.x - pos.x) <= halfW && abs(playerPos.z - pos.z) <= halfD) {
                if (playerVel.y <= 0f && prevY >= pos.y - 0.4f && playerPos.y <= pos.y + 0.12f) {
                    playerPos.y = pos.y
                    playerVel.y = 0f
                    grounded = true
                    playerPos.x += (pos.x - prevPos.x)
                    playerPos.z += (pos.z - prevPos.z)
                }
            }
        }

        // 3. Rainbow slide ramp
        for (sl in activeLevel.slides) {
            val halfW = sl.width * 0.5f + playerRadius
            if (abs(playerPos.x - sl.x) <= halfW &&
                playerPos.z <= sl.startZ + 0.3f &&
                playerPos.z >= sl.endZ - 0.3f
            ) {
                val frac = Math3D.clamp((sl.startZ - playerPos.z) / (sl.startZ - sl.endZ), 0f, 1f)
                val slideY = Math3D.lerp(sl.startY, sl.endY, frac)
                if (playerVel.y <= 1.5f && prevY >= slideY - 0.6f && playerPos.y <= slideY + 0.35f) {
                    playerPos.y = slideY
                    playerVel.y = 0f
                    grounded = true
                    onSlide = true
                }
            }
        }

        // Landing squash + dust puffs
        if (grounded) {
            coyoteTimer = 0.14f
            jumpsRemaining = 2
            if (!wasGrounded) {
                scaleX = 1.28f; scaleY = 0.72f; scaleZ = 1.28f
                emitDust(playerPos.x, playerPos.y + 0.05f, playerPos.z, count = if (lowGraphics) 5 else 10)
            }
        } else if (coyoteTimer > 0f) {
            coyoteTimer -= dt
        }

        // Trampoline pads
        for (i in activeLevel.trampolines.indices) {
            val tr = activeLevel.trampolines[i]
            val dx = playerPos.x - tr.x
            val dz = playerPos.z - tr.z
            if (dx * dx + dz * dz <= (tr.radius + 0.35f) * (tr.radius + 0.35f) &&
                abs(playerPos.y - tr.y) <= 0.75f &&
                playerVel.y <= 2.5f
            ) {
                playerPos.y = tr.y + 0.35f
                playerVel.y = tr.bounceVel
                grounded = false
                jumpsRemaining = 1
                trampolineCompress[i] = 1f
                scaleX = 0.70f; scaleY = 1.38f; scaleZ = 0.70f
                onSound(SoundEffect.TRAMPOLINE)
                onHapticBounce()
                emitSparkles(tr.x, tr.y + 0.4f, tr.z, 1.0f, 0.45f, 0.35f, 10)
            }
        }

        // Recover squash & stretch smoothly
        scaleX = Math3D.lerp(scaleX, 1f, dt * 11f)
        scaleY = Math3D.lerp(scaleY, 1f, dt * 11f)
        scaleZ = Math3D.lerp(scaleZ, 1f, dt * 11f)

        // Safe bubble respawn from checkpoint if fallen below clouds (zero death/blood)
        if (playerPos.y < -11.5f) {
            playerPos.copyFrom(respawnPos)
            playerPos.y += 0.8f
            playerVel.set(0f, 0f, 0f)
            scaleX = 0.85f; scaleY = 1.15f; scaleZ = 0.85f
            onSound(SoundEffect.RESPAWN)
            emitSparkles(playerPos.x, playerPos.y + 0.5f, playerPos.z, 0.4f, 0.85f, 1.0f, 12)
            hintMessage = "Baloncukla bayrağa geri döndün!"
            hintTimer = 2.6f
            publishHud()
        }

        updateDropShadow()
    }

    private fun updateDropShadow() {
        var bestY = -999f
        for (isl in activeLevel.islands) {
            if (abs(playerPos.x - isl.x) <= isl.width * 0.5f &&
                abs(playerPos.z - isl.z) <= isl.depth * 0.5f &&
                isl.topY <= playerPos.y + 0.25f &&
                isl.topY > bestY
            ) {
                bestY = isl.topY
            }
        }
        for (i in activeLevel.movingPlatforms.indices) {
            val mp = activeLevel.movingPlatforms[i]
            val pos = movingPositions[i]
            if (abs(playerPos.x - pos.x) <= mp.width * 0.5f &&
                abs(playerPos.z - pos.z) <= mp.depth * 0.5f &&
                pos.y <= playerPos.y + 0.25f &&
                pos.y > bestY
            ) {
                bestY = pos.y
            }
        }
        for (sl in activeLevel.slides) {
            if (abs(playerPos.x - sl.x) <= sl.width * 0.5f &&
                playerPos.z <= sl.startZ &&
                playerPos.z >= sl.endZ
            ) {
                val frac = (sl.startZ - playerPos.z) / (sl.startZ - sl.endZ)
                val sy = Math3D.lerp(sl.startY, sl.endY, frac)
                if (sy <= playerPos.y + 0.25f && sy > bestY) bestY = sy
            }
        }
        if (bestY > -500f) {
            shadowVisible = true
            shadowY = bestY + 0.03f
            val h = max(0f, playerPos.y - bestY)
            shadowScale = Math3D.clamp(1.0f - h * 0.08f, 0.32f, 1.0f)
        } else {
            shadowVisible = false
        }
    }

    private fun checkCollectiblesAndGoals() {
        var hudChanged = false

        // Big stars
        for (i in activeLevel.bigStars.indices) {
            if (!collectedBigStars[i]) {
                val st = activeLevel.bigStars[i]
                if (playerPos.distanceSquaredTo(st.x, st.y - 0.6f, st.z) <= 1.7f * 1.7f) {
                    collectedBigStars[i] = true
                    onSound(SoundEffect.BIG_STAR)
                    onHapticBounce()
                    emitSparkles(st.x, st.y, st.z, 1.0f, 0.85f, 0.2f, 18)
                    hintMessage = "Harika! Büyük Yıldız (${collectedBigStars.count { it }}/3) toplandı!"
                    hintTimer = 3.0f
                    hudChanged = true
                }
            }
        }

        // Star shards (Elif has wider Star Magnet pickup radius!)
        val shardRadius = if (selectedCharacter == ExplorerCharacter.ELIF) 2.75f else 1.35f
        for (i in activeLevel.starShards.indices) {
            if (!collectedShards[i]) {
                val sh = activeLevel.starShards[i]
                if (playerPos.distanceSquaredTo(sh.x, sh.y - 0.5f, sh.z) <= shardRadius * shardRadius) {
                    collectedShards[i] = true
                    onSound(SoundEffect.STAR_SHARD)
                    onHapticLight()
                    emitSparkles(sh.x, sh.y, sh.z, 1.0f, 0.92f, 0.35f, 10)
                    hudChanged = true
                }
            }
        }

        // Hidden Galaxy Relics (revealed by Robot Cat / Mini Dragon pets)
        for (i in activeLevel.hiddenRelics.indices) {
            if (!collectedHiddenRelics[i]) {
                val rel = activeLevel.hiddenRelics[i]
                if (playerPos.distanceSquaredTo(rel.x, rel.y - 0.4f, rel.z) <= 1.55f * 1.55f) {
                    collectedHiddenRelics[i] = true
                    onSound(SoundEffect.BIG_STAR)
                    onHapticBounce()
                    emitSparkles(rel.x, rel.y, rel.z, 0.35f, 0.95f, 1.0f, 20)
                    hintMessage = "Gizli Gökada Hazinesi (${collectedHiddenRelics.count { it }}/3) bulundu!"
                    hintTimer = 3.2f
                    hudChanged = true
                }
            }
        }

        // Checkpoint flags
        for (cp in activeLevel.checkpoints) {
            if (activeCheckpointId < cp.id &&
                playerPos.distanceSquaredTo(cp.x, cp.y, cp.z) <= 2.2f * 2.2f
            ) {
                activeCheckpointId = cp.id
                respawnPos.set(cp.x, cp.y + 0.4f, cp.z)
                onSound(SoundEffect.CHECKPOINT)
                onHapticLight()
                emitSparkles(cp.x, cp.y + 1.5f, cp.z, 0.3f, 0.95f, 0.45f, 16)
                hintMessage = "Bayrak açıldı! Buradan devam edeceksin."
                hintTimer = 3.0f
                hudChanged = true
            }
        }

        // Goal gate
        val g = activeLevel.goalGatePos
        if (!isCompleted && playerPos.distanceSquaredTo(g.x, g.y, g.z) <= 2.4f * 2.4f) {
            isCompleted = true
            onSound(SoundEffect.VICTORY)
            onHapticVictory()
            emitSparkles(g.x, g.y + 2.0f, g.z, 1.0f, 0.8f, 0.2f, 32)
            hudChanged = true
        }

        if (hudChanged) publishHud()
    }

    private fun stepFollowCamera(dt: Float) {
        val camYawRad = cameraOrbitYawDeg * Math3D.DEG_TO_RAD
        val dist = 9.2f
        val height = 4.6f
        val desiredX = playerPos.x + sin(camYawRad) * dist
        val desiredY = playerPos.y + height
        val desiredZ = playerPos.z + cos(camYawRad) * dist

        val smooth = Math3D.clamp(6.5f * dt, 0f, 1f)
        camPos.set(
            Math3D.lerp(camPos.x, desiredX, smooth),
            Math3D.lerp(camPos.y, desiredY, smooth),
            Math3D.lerp(camPos.z, desiredZ, smooth)
        )
        camTarget.set(
            Math3D.lerp(camTarget.x, playerPos.x, smooth * 1.4f),
            Math3D.lerp(camTarget.y, playerPos.y + 1.25f, smooth * 1.4f),
            Math3D.lerp(camTarget.z, playerPos.z - 1.2f, smooth * 1.4f)
        )
    }

    private fun emitDust(x: Float, y: Float, z: Float, count: Int) {
        for (i in 0 until count) {
            val angle = (i.toFloat() / count) * 6.283f
            spawnParticle(
                x, y + 0.08f, z,
                cos(angle) * 2.2f, 1.4f + (i % 3) * 0.4f, sin(angle) * 2.2f,
                life = 0.45f, size = 0.24f,
                r = 0.96f, g = 0.95f, b = 0.90f
            )
        }
    }

    private fun emitSparkles(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int) {
        val actual = if (lowGraphics) (count / 2).coerceAtLeast(3) else count
        for (i in 0 until actual) {
            val angle = (i.toFloat() / actual) * 6.283f
            val speed = 2.0f + (i % 4) * 0.7f
            spawnParticle(
                x, y, z,
                cos(angle) * speed, 2.5f + (i % 3) * 1.1f, sin(angle) * speed,
                life = 0.65f, size = 0.22f,
                r = r, g = g, b = b
            )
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
            p.vy -= 3.5f * dt
        }
    }

    private fun publishHud() {
        onHudChanged(
            AdventureHudState(
                levelIndex = currentLevelIndex,
                levelTitle = activeLevel.title,
                starsCollected = collectedBigStars.count { it },
                shardsCollected = collectedShards.count { it },
                totalShards = activeLevel.starShards.size,
                hiddenRelicsCollected = collectedHiddenRelics.count { it },
                totalHiddenRelics = activeLevel.hiddenRelics.size,
                petRadarActive = petPointingRelicIdx >= 0 && selectedPet != PetCompanion.NONE,
                activeCheckpoint = activeCheckpointId,
                isTourActive = isTourActive,
                isCompleted = isCompleted,
                isPaused = paused,
                hintBanner = hintMessage
            )
        )
    }
}
