package com.example.game3d

import android.opengl.GLES20
import android.opengl.Matrix
import com.example.data.ExplorerCharacter
import com.example.data.ExplorerHat
import com.example.data.ExplorerOutfit
import com.example.data.PetCompanion
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared Pixar/Nintendo-style 3D 4-year-old toddler kid explorer & cute pet renderer
 * used across 3D Adventure, 3D Race, and 3D Marble modes.
 */
object KidCharacterRenderer3D {

    fun drawKidExplorer(
        px: Float,
        py: Float,
        pz: Float,
        yawDeg: Float,
        runPhase: Float,
        worldTime: Float,
        scaleX: Float,
        scaleY: Float,
        scaleZ: Float,
        heroScale: Float = 1.0f,
        character: ExplorerCharacter,
        outfit: ExplorerOutfit,
        hat: ExplorerHat,
        customFaceTex: Int,
        shadowPass: Boolean,
        outlinePass: Boolean,
        modelMatrix: FloatArray,
        mvpMatrix: FloatArray,
        vpMatrix: FloatArray,
        outlineShader: OutlineShader,
        textures: TextureBundle,
        smoothSphereMesh: Mesh,
        capsuleMesh: Mesh,
        cylinderMesh: Mesh,
        torusMesh: Mesh,
        starMesh: Mesh,
        unitBoxMesh: Mesh,
        smileArcMesh: Mesh,
        faceDiscMesh: Mesh,
        drawMesh: (mesh: Mesh, texId: Int, r: Float, g: Float, b: Float, spec: Float) -> Unit
    ) {
        val sx = scaleX * heroScale
        val sy = scaleY * heroScale
        val sz = scaleZ * heroScale

        val swing = sin(runPhase) * 32f
        val rad = yawDeg * Math3D.DEG_TO_RAD
        val fwdX = sin(rad)
        val fwdZ = cos(rad)
        val rightX = cos(rad)
        val rightZ = -sin(rad)

        fun emit(mesh: Mesh, texId: Int, r: Float, g: Float, b: Float, spec: Float = 0.24f) {
            if (outlinePass) {
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(outlineShader.uMvpMatrix, 1, false, mvpMatrix, 0)
                mesh.draw(outlineShader.aPosition, outlineShader.aNormal)
            } else {
                drawMesh(mesh, texId, r, g, b, spec)
            }
        }

        // Character skin, hair & iris colors tailored for adorable 4-year-old kids
        val skinR = if (character == ExplorerCharacter.MINA) 0.90f else 1.00f
        val skinG = if (character == ExplorerCharacter.MINA) 0.68f else 0.85f
        val skinB = if (character == ExplorerCharacter.MINA) 0.52f else 0.74f

        val (hairR, hairG, hairB) = when (character) {
            ExplorerCharacter.KAAN -> Triple(0.42f, 0.24f, 0.13f)
            ExplorerCharacter.ELIF -> Triple(0.36f, 0.20f, 0.11f)
            ExplorerCharacter.ATLAS -> Triple(0.16f, 0.19f, 0.28f)
            ExplorerCharacter.MINA -> Triple(0.34f, 0.18f, 0.42f)
        }
        val (irisR, irisG, irisB) = when (character) {
            ExplorerCharacter.KAAN -> Triple(0.32f, 0.18f, 0.08f)
            ExplorerCharacter.ELIF -> Triple(0.44f, 0.30f, 0.10f)
            ExplorerCharacter.ATLAS -> Triple(0.12f, 0.52f, 0.96f)
            ExplorerCharacter.MINA -> Triple(0.36f, 0.20f, 0.12f)
        }

        // 1. Short Cute Toddler Legs + Chunky Sneakers with White Soles
        for (side in -1..1 step 2) {
            val sf = side.toFloat()
            val legSwing = swing * sf
            val footFwd = sin(legSwing * Math3D.DEG_TO_RAD) * 0.13f * heroScale

            // Little denim shorts / trousers leg
            Math3D.setTransform(
                modelMatrix,
                px + rightX * 0.14f * sf * heroScale,
                py + 0.27f * sy,
                pz + rightZ * 0.14f * sf * heroScale,
                rotYDeg = yawDeg, rotXDeg = legSwing,
                sx = 0.36f * sx, sy = 0.32f * sy, sz = 0.36f * sz
            )
            emit(capsuleMesh, textures.fabricTex, 0.18f, 0.38f, 0.78f, 0.14f)

            // White sneaker sole
            Math3D.setTransform(
                modelMatrix,
                px + rightX * 0.14f * sf * heroScale + fwdX * (0.04f * heroScale + footFwd),
                py + 0.06f * sy,
                pz + rightZ * 0.14f * sf * heroScale + fwdZ * (0.04f * heroScale + footFwd),
                rotYDeg = yawDeg,
                sx = 0.24f * sx, sy = 0.10f * sy, sz = 0.32f * sz
            )
            emit(smoothSphereMesh, textures.whiteTex, 0.98f, 0.99f, 1.00f, 0.32f)

            // Bright colorful sneaker upper
            Math3D.setTransform(
                modelMatrix,
                px + rightX * 0.14f * sf * heroScale + fwdX * (0.03f * heroScale + footFwd),
                py + 0.12f * sy,
                pz + rightZ * 0.14f * sf * heroScale + fwdZ * (0.03f * heroScale + footFwd),
                rotYDeg = yawDeg,
                sx = 0.22f * sx, sy = 0.14f * sy, sz = 0.28f * sz
            )
            emit(smoothSphereMesh, textures.fabricTex, outfit.glR, outfit.glG, outfit.glB, 0.28f)
        }

        // 2. Cozy Knit Chubby Toddler Hoodie / Romper Torso (short & cute)
        Math3D.setTransform(
            modelMatrix,
            px, py + 0.56f * sy, pz,
            rotYDeg = yawDeg,
            sx = 0.78f * sx, sy = 0.48f * sy, sz = 0.64f * sz
        )
        emit(capsuleMesh, textures.fabricTex, outfit.glR, outfit.glG, outfit.glB, 0.20f)

        // Hoodie collar rim + Golden Chest Star Badge
        if (!outlinePass && !shadowPass) {
            Math3D.setTransform(
                modelMatrix,
                px, py + 0.76f * sy, pz,
                rotYDeg = yawDeg,
                sx = 0.48f * sx, sy = 0.26f * sy, sz = 0.46f * sz
            )
            emit(torusMesh, textures.fabricTex, 0.98f, 0.98f, 1.0f, 0.22f)

            Math3D.setTransform(
                modelMatrix,
                px + fwdX * 0.23f * heroScale, py + 0.58f * sy, pz + fwdZ * 0.23f * heroScale,
                rotYDeg = yawDeg,
                sx = 0.18f * sx, sy = 0.18f * sy, sz = 0.08f * sz
            )
            emit(starMesh, textures.metalTex, 1.0f, 0.88f, 0.22f, 0.62f)
        }

        // Cute Little Toddler Backpack + Playful Fluttering Cape
        Math3D.setTransform(
            modelMatrix,
            px - fwdX * 0.24f * heroScale, py + 0.59f * sy, pz - fwdZ * 0.24f * heroScale,
            rotYDeg = yawDeg,
            sx = 0.34f * sx, sy = 0.36f * sy, sz = 0.24f * sz
        )
        emit(smoothSphereMesh, textures.fabricTex, 1.0f, 0.52f, 0.28f, 0.24f)

        val capeFlutter = -24f - sin(worldTime * 8.5f + runPhase) * 9f
        Math3D.setTransform(
            modelMatrix,
            px - fwdX * 0.25f * heroScale, py + 0.49f * sy, pz - fwdZ * 0.25f * heroScale,
            rotYDeg = yawDeg, rotXDeg = capeFlutter,
            sx = 0.44f * sx, sy = 0.44f * sy, sz = 0.05f * sz
        )
        emit(
            unitBoxMesh, textures.fabricTex,
            if (character == ExplorerCharacter.ELIF || character == ExplorerCharacter.MINA) 0.98f else 1.0f,
            if (character == ExplorerCharacter.ELIF || character == ExplorerCharacter.MINA) 0.38f else 0.78f,
            if (character == ExplorerCharacter.MINA) 0.88f else 0.22f,
            0.16f
        )

        // 3. Short Chubby Toddler Arms + Little Rounded Hands
        for (side in -1..1 step 2) {
            val sf = side.toFloat()
            val armSwing = -swing * 0.85f * sf
            Math3D.setTransform(
                modelMatrix,
                px + rightX * 0.31f * sf * heroScale,
                py + 0.58f * sy,
                pz + rightZ * 0.31f * sf * heroScale,
                rotYDeg = yawDeg, rotXDeg = armSwing,
                sx = 0.25f * sx, sy = 0.32f * sy, sz = 0.25f * sz
            )
            emit(
                capsuleMesh, textures.fabricTex,
                (outfit.glR + 0.10f).coerceAtMost(1f),
                (outfit.glG + 0.10f).coerceAtMost(1f),
                (outfit.glB + 0.10f).coerceAtMost(1f),
                0.20f
            )
            val handFwd = sin(armSwing * Math3D.DEG_TO_RAD) * 0.13f * heroScale
            Math3D.setTransform(
                modelMatrix,
                px + rightX * 0.33f * sf * heroScale + fwdX * handFwd,
                py + 0.42f * sy,
                pz + rightZ * 0.33f * sf * heroScale + fwdZ * handFwd,
                rotYDeg = yawDeg,
                sx = 0.16f * sx, sy = 0.16f * sy, sz = 0.16f * sz
            )
            emit(smoothSphereMesh, textures.whiteTex, skinR, skinG, skinB, 0.16f)
        }

        // 4. Big Adorable 4-Year-Old Kid Head (~1:2 chibi proportion!)
        val headY = py + 1.14f * sy
        Math3D.setTransform(
            modelMatrix,
            px, headY, pz,
            rotYDeg = yawDeg,
            sx = 0.82f * sx, sy = 0.76f * sy, sz = 0.78f * sz
        )
        emit(smoothSphereMesh, textures.whiteTex, skinR, skinG, skinB, 0.16f)

        // Cute Little Rounded Toddler Ears
        for (side in -1..1 step 2) {
            val sf = side.toFloat()
            Math3D.setTransform(
                modelMatrix,
                px + rightX * 0.40f * sf * heroScale - fwdX * 0.03f * heroScale,
                headY - 0.02f * sy,
                pz + rightZ * 0.40f * sf * heroScale - fwdZ * 0.03f * heroScale,
                rotYDeg = yawDeg,
                sx = 0.14f * sx, sy = 0.17f * sy, sz = 0.11f * sz
            )
            emit(smoothSphereMesh, textures.whiteTex, skinR * 0.96f, skinG * 0.92f, skinB * 0.90f, 0.14f)
        }

        // Hair Back Cap + Cute Fluffy Forehead Bangs
        Math3D.setTransform(
            modelMatrix,
            px - fwdX * 0.06f * heroScale,
            headY + 0.14f * sy,
            pz - fwdZ * 0.06f * heroScale,
            rotYDeg = yawDeg,
            sx = 0.82f * sx, sy = 0.56f * sy, sz = 0.76f * sz
        )
        emit(smoothSphereMesh, textures.fabricTex, hairR, hairG, hairB, 0.18f)

        // Fluffy toddler bangs peeking across the forehead
        for (bangIdx in -1..1) {
            val bOff = bangIdx * 0.14f * heroScale
            val bangY = headY + 0.25f * sy - kotlin.math.abs(bangIdx) * 0.02f * sy
            Math3D.setTransform(
                modelMatrix,
                px + fwdX * 0.29f * heroScale + rightX * bOff,
                bangY,
                pz + fwdZ * 0.29f * heroScale + rightZ * bOff,
                rotYDeg = yawDeg, rotXDeg = 22f,
                sx = 0.22f * sx, sy = 0.16f * sy, sz = 0.20f * sz
            )
            emit(smoothSphereMesh, textures.fabricTex, hairR * 1.06f, hairG * 1.06f, hairB * 1.06f, 0.18f)
        }

        // Signature Hairstyles: Elif twin pigtails / Mina curly afro puffs
        if (character == ExplorerCharacter.ELIF || character == ExplorerCharacter.MINA) {
            val puffScale = if (character == ExplorerCharacter.MINA) 0.34f else 0.28f
            val puffYOff = if (character == ExplorerCharacter.MINA) 0.24f else 0.12f
            for (side in -1..1 step 2) {
                val sf = side.toFloat()
                Math3D.setTransform(
                    modelMatrix,
                    px - fwdX * 0.10f * heroScale + rightX * 0.43f * sf * heroScale,
                    headY + puffYOff * sy,
                    pz - fwdZ * 0.10f * heroScale + rightZ * 0.43f * sf * heroScale,
                    rotYDeg = yawDeg,
                    sx = puffScale * sx, sy = (puffScale + 0.04f) * sy, sz = puffScale * sz
                )
                emit(smoothSphereMesh, textures.fabricTex, hairR, hairG, hairB, 0.16f)

                if (!outlinePass && !shadowPass) {
                    // Colorful hair clip / star bobble
                    Math3D.setTransform(
                        modelMatrix,
                        px - fwdX * 0.02f * heroScale + rightX * 0.34f * sf * heroScale,
                        headY + (puffYOff + 0.08f) * sy,
                        pz - fwdZ * 0.02f * heroScale + rightZ * 0.34f * sf * heroScale,
                        rotYDeg = yawDeg,
                        sx = 0.12f * sx, sy = 0.12f * sy, sz = 0.10f * sz
                    )
                    emit(
                        starMesh, textures.metalTex,
                        if (character == ExplorerCharacter.MINA) 0.40f else 1.0f,
                        if (character == ExplorerCharacter.MINA) 0.92f else 0.86f,
                        if (character == ExplorerCharacter.MINA) 1.0f else 0.22f,
                        0.60f
                    )
                }
            }
        }

        // Atlas signature oversized aviator goggles resting on forehead (keeps his big eyes visible!)
        if (character == ExplorerCharacter.ATLAS && !shadowPass) {
            for (side in -1..1 step 2) {
                val sf = side.toFloat()
                Math3D.setTransform(
                    modelMatrix,
                    px + fwdX * 0.30f * heroScale + rightX * 0.14f * sf * heroScale,
                    headY + 0.27f * sy,
                    pz + fwdZ * 0.30f * heroScale + rightZ * 0.14f * sf * heroScale,
                    rotYDeg = yawDeg, rotXDeg = -18f,
                    sx = 0.19f * sx, sy = 0.16f * sy, sz = 0.10f * sz
                )
                emit(smoothSphereMesh, textures.metalTex, 0.18f, 0.78f, 0.56f, 0.55f)
                if (!outlinePass) {
                    Math3D.setTransform(
                        modelMatrix,
                        px + fwdX * 0.33f * heroScale + rightX * 0.14f * sf * heroScale,
                        headY + 0.27f * sy,
                        pz + fwdZ * 0.33f * heroScale + rightZ * 0.14f * sf * heroScale,
                        rotYDeg = yawDeg, rotXDeg = -18f,
                        sx = 0.13f * sx, sy = 0.11f * sy, sz = 0.08f * sz
                    )
                    emit(smoothSphereMesh, textures.whiteTex, 0.36f, 0.92f, 1.0f, 0.80f)
                }
            }
        }

        // 5. Hat Accessory (shifted slightly up/back so cute toddler bangs still show!)
        when (hat) {
            ExplorerHat.EXPLORER_CAP -> {
                Math3D.setTransform(
                    modelMatrix,
                    px - fwdX * 0.04f * heroScale, headY + 0.30f * sy, pz - fwdZ * 0.04f * heroScale,
                    rotYDeg = yawDeg,
                    sx = 0.78f * sx, sy = 0.36f * sy, sz = 0.78f * sz
                )
                emit(smoothSphereMesh, textures.fabricTex, 0.24f, 0.68f, 0.98f, 0.24f)

                Math3D.setTransform(
                    modelMatrix,
                    px + fwdX * 0.25f * heroScale, headY + 0.25f * sy, pz + fwdZ * 0.25f * heroScale,
                    rotYDeg = yawDeg, rotXDeg = -10f,
                    sx = 0.56f * sx, sy = 0.08f * sy, sz = 0.42f * sz
                )
                emit(smoothSphereMesh, textures.fabricTex, 1.0f, 0.74f, 0.18f, 0.28f)
            }
            ExplorerHat.STAR_CROWN -> {
                Math3D.setTransform(
                    modelMatrix,
                    px, headY + 0.36f * sy, pz,
                    rotYDeg = yawDeg,
                    sx = 0.58f * sx, sy = 0.28f * sy, sz = 0.58f * sz
                )
                emit(torusMesh, textures.metalTex, 1.0f, 0.86f, 0.18f, 0.62f)
                Math3D.setTransform(
                    modelMatrix,
                    px + fwdX * 0.16f * heroScale, headY + 0.48f * sy, pz + fwdZ * 0.16f * heroScale,
                    rotYDeg = yawDeg,
                    sx = 0.28f * sx, sy = 0.28f * sy, sz = 0.16f * sz
                )
                emit(starMesh, textures.metalTex, 1.0f, 0.94f, 0.32f, 0.68f)
            }
            ExplorerHat.AVIATOR -> {
                Math3D.setTransform(
                    modelMatrix,
                    px - fwdX * 0.04f * heroScale, headY + 0.29f * sy, pz - fwdZ * 0.04f * heroScale,
                    rotYDeg = yawDeg,
                    sx = 0.80f * sx, sy = 0.38f * sy, sz = 0.78f * sz
                )
                emit(smoothSphereMesh, textures.fabricTex, 0.24f, 0.62f, 0.98f, 0.35f)
                if (character != ExplorerCharacter.ATLAS && !outlinePass && !shadowPass) {
                    for (side in -1..1 step 2) {
                        val sf = side.toFloat()
                        Math3D.setTransform(
                            modelMatrix,
                            px + fwdX * 0.31f * heroScale + rightX * 0.13f * sf * heroScale,
                            headY + 0.27f * sy,
                            pz + fwdZ * 0.31f * heroScale + rightZ * 0.13f * sf * heroScale,
                            rotYDeg = yawDeg,
                            sx = 0.16f * sx, sy = 0.13f * sy, sz = 0.10f * sz
                        )
                        emit(smoothSphereMesh, textures.whiteTex, 0.34f, 0.92f, 1.0f, 0.75f)
                    }
                }
            }
            ExplorerHat.NONE -> Unit
        }

        // 6. Big Sparkling 4-Year-Old Kid Face OR Custom On-Device Face Portrait
        if (!outlinePass && !shadowPass) {
            if (customFaceTex != 0) {
                Math3D.setTransform(
                    modelMatrix,
                    px + fwdX * 0.405f * heroScale,
                    headY,
                    pz + fwdZ * 0.405f * heroScale,
                    rotYDeg = yawDeg,
                    sx = 0.52f * sx, sy = 0.52f * sy, sz = 1f
                )
                drawMesh(faceDiscMesh, customFaceTex, 1f, 1f, 1f, 0.12f)
            } else {
                // Big sparkling eyes + colored irises + glossy double catchlights + eyebrows + rosy cheeks
                for (side in -1..1 step 2) {
                    val sf = side.toFloat()
                    // White sclera oval
                    Math3D.setTransform(
                        modelMatrix,
                        px + fwdX * 0.345f * heroScale + rightX * 0.135f * sf * heroScale,
                        headY + 0.02f * sy,
                        pz + fwdZ * 0.345f * heroScale + rightZ * 0.135f * sf * heroScale,
                        rotYDeg = yawDeg,
                        sx = 0.165f * sx, sy = 0.185f * sy, sz = 0.09f * sz
                    )
                    emit(smoothSphereMesh, textures.whiteTex, 1f, 1f, 1f, 0.52f)

                    // Colored toddler iris
                    Math3D.setTransform(
                        modelMatrix,
                        px + fwdX * 0.372f * heroScale + rightX * 0.130f * sf * heroScale,
                        headY + 0.018f * sy,
                        pz + fwdZ * 0.372f * heroScale + rightZ * 0.130f * sf * heroScale,
                        rotYDeg = yawDeg,
                        sx = 0.125f * sx, sy = 0.140f * sy, sz = 0.07f * sz
                    )
                    emit(smoothSphereMesh, textures.whiteTex, irisR, irisG, irisB, 0.62f)

                    // Glossy dark pupil
                    Math3D.setTransform(
                        modelMatrix,
                        px + fwdX * 0.388f * heroScale + rightX * 0.128f * sf * heroScale,
                        headY + 0.018f * sy,
                        pz + fwdZ * 0.388f * heroScale + rightZ * 0.128f * sf * heroScale,
                        rotYDeg = yawDeg,
                        sx = 0.078f * sx, sy = 0.090f * sy, sz = 0.055f * sz
                    )
                    emit(smoothSphereMesh, textures.whiteTex, 0.06f, 0.08f, 0.14f, 0.78f)

                    // Bright white Pixar eye sparkle catchlight!
                    Math3D.setTransform(
                        modelMatrix,
                        px + fwdX * 0.402f * heroScale + rightX * (0.128f * sf - 0.022f) * heroScale,
                        headY + 0.050f * sy,
                        pz + fwdZ * 0.402f * heroScale + rightZ * (0.128f * sf - 0.022f) * heroScale,
                        rotYDeg = yawDeg,
                        sx = 0.036f * sx, sy = 0.036f * sy, sz = 0.036f * sz
                    )
                    emit(smoothSphereMesh, textures.whiteTex, 1f, 1f, 1f, 0.90f)

                    // Soft friendly toddler eyebrow
                    Math3D.setTransform(
                        modelMatrix,
                        px + fwdX * 0.355f * heroScale + rightX * 0.135f * sf * heroScale,
                        headY + 0.135f * sy,
                        pz + fwdZ * 0.355f * heroScale + rightZ * 0.135f * sf * heroScale,
                        rotYDeg = yawDeg, rotZDeg = -sf * 8f,
                        sx = 0.11f * sx, sy = 0.032f * sy, sz = 0.04f * sz
                    )
                    emit(capsuleMesh, textures.whiteTex, hairR * 0.85f, hairG * 0.85f, hairB * 0.85f, 0.12f)

                    // Plump rosy blushed cheek
                    Math3D.setTransform(
                        modelMatrix,
                        px + fwdX * 0.325f * heroScale + rightX * 0.215f * sf * heroScale,
                        headY - 0.075f * sy,
                        pz + fwdZ * 0.325f * heroScale + rightZ * 0.215f * sf * heroScale,
                        rotYDeg = yawDeg,
                        sx = 0.13f * sx, sy = 0.085f * sy, sz = 0.07f * sz
                    )
                    emit(smoothSphereMesh, textures.whiteTex, 1.0f, 0.50f, 0.56f, 0.08f)
                }

                // Cute little button nose
                Math3D.setTransform(
                    modelMatrix,
                    px + fwdX * 0.398f * heroScale,
                    headY - 0.048f * sy,
                    pz + fwdZ * 0.398f * heroScale,
                    rotYDeg = yawDeg,
                    sx = 0.095f * sx, sy = 0.075f * sy, sz = 0.085f * sz
                )
                emit(smoothSphereMesh, textures.whiteTex, skinR * 0.98f, skinG * 0.78f, skinB * 0.72f, 0.26f)

                // Cheerful 3D curved toddler smile!
                Math3D.setTransform(
                    modelMatrix,
                    px + fwdX * 0.382f * heroScale,
                    headY - 0.115f * sy,
                    pz + fwdZ * 0.382f * heroScale,
                    rotYDeg = yawDeg,
                    sx = 0.24f * sx, sy = 0.18f * sy, sz = 0.14f * sz
                )
                emit(smileArcMesh, textures.whiteTex, 0.78f, 0.22f, 0.26f, 0.35f)
            }
        }
    }

    fun drawPetCompanion3D(
        px: Float,
        py: Float,
        pz: Float,
        yawDeg: Float,
        worldTime: Float,
        pet: PetCompanion,
        shadowPass: Boolean,
        outlinePass: Boolean,
        modelMatrix: FloatArray,
        mvpMatrix: FloatArray,
        vpMatrix: FloatArray,
        outlineShader: OutlineShader,
        textures: TextureBundle,
        smoothSphereMesh: Mesh,
        capsuleMesh: Mesh,
        coneMesh: Mesh,
        drawMesh: (mesh: Mesh, texId: Int, r: Float, g: Float, b: Float, spec: Float) -> Unit
    ) {
        if (pet == PetCompanion.NONE) return
        val rad = yawDeg * Math3D.DEG_TO_RAD
        val fwdX = sin(rad)
        val fwdZ = cos(rad)
        val rightX = cos(rad)
        val rightZ = -sin(rad)

        fun emit(mesh: Mesh, r: Float, g: Float, b: Float, spec: Float = 0.38f) {
            if (outlinePass) {
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(outlineShader.uMvpMatrix, 1, false, mvpMatrix, 0)
                mesh.draw(outlineShader.aPosition, outlineShader.aNormal)
            } else {
                drawMesh(mesh, textures.whiteTex, r, g, b, spec)
            }
        }

        if (pet == PetCompanion.ROBOT_CAT) {
            // Chubby white-azure Robot Kitty
            Math3D.setTransform(modelMatrix, px, py, pz, rotYDeg = yawDeg, sx = 0.42f, sy = 0.34f, sz = 0.52f)
            emit(smoothSphereMesh, 0.92f, 0.96f, 1.0f, 0.55f)
            Math3D.setTransform(modelMatrix, px + fwdX * 0.22f, py + 0.25f, pz + fwdZ * 0.22f, rotYDeg = yawDeg, sx = 0.44f, sy = 0.40f, sz = 0.42f)
            emit(smoothSphereMesh, 0.96f, 0.98f, 1.0f, 0.55f)
            for (side in -1..1 step 2) {
                val sf = side.toFloat()
                Math3D.setTransform(modelMatrix, px + fwdX * 0.18f + rightX * 0.14f * sf, py + 0.47f, pz + fwdZ * 0.18f + rightZ * 0.14f * sf, rotYDeg = yawDeg, sx = 0.15f, sy = 0.19f, sz = 0.15f)
                emit(coneMesh, 0.22f, 0.84f, 1.0f, 0.6f)
            }
            if (!outlinePass && !shadowPass) {
                Math3D.setTransform(modelMatrix, px + fwdX * 0.39f, py + 0.26f, pz + fwdZ * 0.39f, rotYDeg = yawDeg, sx = 0.30f, sy = 0.14f, sz = 0.12f)
                emit(smoothSphereMesh, 0.10f, 0.18f, 0.32f, 0.75f)
                for (side in -1..1 step 2) {
                    val sf = side.toFloat()
                    Math3D.setTransform(modelMatrix, px + fwdX * 0.43f + rightX * 0.08f * sf, py + 0.26f, pz + fwdZ * 0.43f + rightZ * 0.08f * sf, rotYDeg = yawDeg, sx = 0.07f, sy = 0.07f, sz = 0.05f)
                    emit(smoothSphereMesh, 0.22f, 0.96f, 1.0f, 0.85f)
                }
            }
            val tailWag = sin(worldTime * 7f) * 28f
            Math3D.setTransform(modelMatrix, px - fwdX * 0.28f, py + 0.18f, pz - fwdZ * 0.28f, rotYDeg = yawDeg + tailWag, rotXDeg = -35f, sx = 0.10f, sy = 0.34f, sz = 0.10f)
            emit(capsuleMesh, 0.22f, 0.84f, 1.0f, 0.5f)
        } else {
            // Cute Emerald Baby Dragon with Flapping Golden Wings & Big Eyes
            Math3D.setTransform(modelMatrix, px, py, pz, rotYDeg = yawDeg, sx = 0.44f, sy = 0.36f, sz = 0.56f)
            emit(smoothSphereMesh, 0.22f, 0.86f, 0.44f, 0.42f)
            Math3D.setTransform(modelMatrix, px + fwdX * 0.24f, py + 0.24f, pz + fwdZ * 0.24f, rotYDeg = yawDeg, sx = 0.42f, sy = 0.36f, sz = 0.44f)
            emit(smoothSphereMesh, 0.26f, 0.90f, 0.48f, 0.42f)
            val flap = sin(worldTime * 11f) * 26f
            for (side in -1..1 step 2) {
                val sf = side.toFloat()
                Math3D.setTransform(modelMatrix, px + rightX * 0.26f * sf, py + 0.16f, pz + rightZ * 0.26f * sf, rotYDeg = yawDeg, rotZDeg = flap * sf, sx = 0.42f, sy = 0.06f, sz = 0.26f)
                emit(smoothSphereMesh, 1.0f, 0.78f, 0.18f, 0.48f)
                if (!outlinePass && !shadowPass) {
                    Math3D.setTransform(modelMatrix, px + fwdX * 0.39f + rightX * 0.10f * sf, py + 0.28f, pz + fwdZ * 0.39f + rightZ * 0.10f * sf, rotYDeg = yawDeg, sx = 0.09f, sy = 0.10f, sz = 0.06f)
                    emit(smoothSphereMesh, 1f, 1f, 1f, 0.65f)
                    Math3D.setTransform(modelMatrix, px + fwdX * 0.42f + rightX * 0.10f * sf, py + 0.28f, pz + fwdZ * 0.42f + rightZ * 0.10f * sf, rotYDeg = yawDeg, sx = 0.05f, sy = 0.06f, sz = 0.04f)
                    emit(smoothSphereMesh, 0.08f, 0.12f, 0.22f, 0.75f)
                }
            }
            Math3D.setTransform(modelMatrix, px - fwdX * 0.30f, py + 0.06f, pz - fwdZ * 0.30f, rotYDeg = yawDeg, rotXDeg = 55f, sx = 0.14f, sy = 0.38f, sz = 0.14f)
            emit(coneMesh, 1.0f, 0.76f, 0.18f, 0.42f)
        }
    }
}
