package com.example.game3d

data class IslandPlatform(
    val x: Float,
    val topY: Float,
    val z: Float,
    val width: Float,
    val thickness: Float,
    val depth: Float
)

data class MovingPlatformDef(
    val startX: Float,
    val startY: Float,
    val startZ: Float,
    val endX: Float,
    val endY: Float,
    val endZ: Float,
    val width: Float,
    val thickness: Float,
    val depth: Float,
    val speedRadPerSec: Float
)

data class TrampolineDef(
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float = 1.05f,
    val bounceVel: Float = 17.5f
)

data class WindTunnelDef(
    val x: Float,
    val baseY: Float,
    val z: Float,
    val radius: Float = 1.9f,
    val height: Float = 8.6f
)

data class SlideRampDef(
    val x: Float,
    val width: Float,
    val startY: Float,
    val startZ: Float,
    val endY: Float,
    val endZ: Float
)

data class CheckpointDef(
    val id: Int,
    val x: Float,
    val y: Float,
    val z: Float
)

data class StarDef(
    val id: Int,
    val x: Float,
    val y: Float,
    val z: Float
)

data class WaterPondDef(
    val x: Float,
    val y: Float,
    val z: Float,
    val width: Float,
    val depth: Float
)

data class TreePropDef(
    val x: Float,
    val y: Float,
    val z: Float,
    val scale: Float = 1f
)

data class GrassTuftDef(
    val x: Float,
    val y: Float,
    val z: Float,
    val scale: Float = 1f
)

data class CloudPropDef(
    val x: Float,
    val y: Float,
    val z: Float,
    val scale: Float
)

object LevelOneData {
    val startPos = Vec3(0f, 0.5f, 3.6f)

    val islands = listOf(
        // Ada 1: Başlangıç Adası
        IslandPlatform(0f, 0f, 0f, width = 11.5f, thickness = 2.4f, depth = 11.5f),
        // Ada 1 yüksek teras (1. Büyük Yıldız)
        IslandPlatform(3.6f, 3.2f, -4.4f, width = 3.4f, thickness = 1.3f, depth = 3.4f),
        // Ada 2: Rüzgâr Adası
        IslandPlatform(0f, 0.2f, -19.5f, width = 9.5f, thickness = 2.2f, depth = 8.5f),
        // Ada 3: Bulut Tepesi
        IslandPlatform(0f, 6.0f, -30.0f, width = 9.0f, thickness = 2.0f, depth = 8.8f),
        // Ada 4: Trambolin Bahçesi
        IslandPlatform(0f, 1.0f, -47.5f, width = 9.8f, thickness = 2.2f, depth = 8.8f),
        // Ada 5: Zafer Tepesi
        IslandPlatform(0f, 2.0f, -62.0f, width = 10.0f, thickness = 2.6f, depth = 9.2f)
    )

    val movingPlatforms = listOf(
        MovingPlatformDef(
            startX = 0f, startY = 0.15f, startZ = -7.8f,
            endX = 0f, endY = 0.15f, endZ = -13.4f,
            width = 3.8f, thickness = 0.9f, depth = 3.8f,
            speedRadPerSec = 1.15f
        )
    )

    val trampolines = listOf(
        TrampolineDef(x = 3.5f, y = 0.0f, z = -1.3f, radius = 1.05f, bounceVel = 16.5f),
        TrampolineDef(x = 0f, y = 1.0f, z = -50.3f, radius = 1.15f, bounceVel = 18.2f)
    )

    val windTunnels = listOf(
        WindTunnelDef(x = 0f, baseY = 0.2f, z = -22.5f, radius = 2.0f, height = 8.8f)
    )

    val slides = listOf(
        SlideRampDef(
            x = 0f,
            width = 3.8f,
            startY = 6.0f,
            startZ = -34.2f,
            endY = 1.0f,
            endZ = -43.3f
        )
    )

    val checkpoints = listOf(
        CheckpointDef(id = 1, x = -2.6f, y = 0.2f, z = -17.4f),
        CheckpointDef(id = 2, x = 2.8f, y = 1.0f, z = -45.2f)
    )

    val bigStars = listOf(
        StarDef(id = 1, x = 3.6f, y = 4.4f, z = -4.4f),
        StarDef(id = 2, x = 0f, y = 7.3f, z = -29.8f),
        StarDef(id = 3, x = 0f, y = 5.9f, z = -54.7f)
    )

    val starShards = listOf(
        StarDef(1, 0f, 0.9f, 1.4f),
        StarDef(2, 0f, 0.9f, -1.3f),
        StarDef(3, 0f, 0.9f, -4.0f),
        StarDef(4, 0f, 1.2f, -10.5f),
        StarDef(5, 0f, 1.1f, -17.5f),
        StarDef(6, 0f, 4.4f, -22.5f),
        StarDef(7, 0f, 5.1f, -36.5f),
        StarDef(8, 0f, 3.6f, -39.5f),
        StarDef(9, 0f, 1.9f, -46.5f),
        StarDef(10, 0f, 3.0f, -60.0f)
    )

    val waterPonds = listOf(
        WaterPondDef(x = -2.6f, y = 0.03f, z = -0.3f, width = 3.8f, depth = 3.2f)
    )

    val trees = listOf(
        TreePropDef(-4.2f, 0f, 3.8f, 1.1f),
        TreePropDef(-4.4f, 0f, -3.6f, 0.95f),
        TreePropDef(4.3f, 0f, 3.4f, 1.05f),
        TreePropDef(3.3f, 0.2f, -17.0f, 1.0f),
        TreePropDef(-3.3f, 0.2f, -21.5f, 0.9f),
        TreePropDef(-3.2f, 6.0f, -28.0f, 1.05f),
        TreePropDef(3.1f, 6.0f, -31.8f, 0.95f),
        TreePropDef(-3.5f, 1.0f, -46.0f, 1.0f),
        TreePropDef(3.5f, 1.0f, -49.6f, 0.92f),
        TreePropDef(-3.6f, 2.0f, -63.8f, 1.15f),
        TreePropDef(3.6f, 2.0f, -63.8f, 1.15f)
    )

    val grassTufts = buildList {
        val baseCoords = listOf(
            -1.4f to 2.2f, 1.6f to 2.5f, 1.5f to -0.5f, 2.2f to 1.2f,
            -3.8f to 2.0f, -0.8f to -4.2f, 1.4f to -4.3f,
            -1.8f to -16.8f, 1.9f to -18.5f, -2.1f to -20.5f,
            -2.0f to -27.5f, 2.1f to -28.2f, -1.8f to -32.0f,
            -2.2f to -44.8f, 1.6f to -47.8f, -2.5f to -49.5f,
            -2.4f to -59.5f, 2.4f to -59.5f, -1.8f to -64.5f, 1.8f to -64.5f
        )
        for ((x, z) in baseCoords) {
            val y = when {
                z > -6f -> 0f
                z > -25f -> 0.2f
                z > -36f -> 6.0f
                z > -53f -> 1.0f
                else -> 2.0f
            }
            add(GrassTuftDef(x, y, z, scale = 1.0f))
        }
    }

    val clouds = listOf(
        CloudPropDef(-15f, 3.5f, -8f, 3.2f),
        CloudPropDef(16f, 5.0f, -18f, 3.6f),
        CloudPropDef(-17f, 8.5f, -32f, 4.0f),
        CloudPropDef(15f, 2.5f, -42f, 3.4f),
        CloudPropDef(-14f, 4.0f, -56f, 3.5f),
        CloudPropDef(16f, 7.5f, -65f, 3.8f),
        CloudPropDef(0f, 9.0f, -78f, 4.8f)
    )

    val goalGatePos = Vec3(0f, 2.0f, -63.6f)

    // 3 Gizli Gökada Hazinesi (Evcil dostlar tarafından radarla gösterilir!)
    val hiddenRelics = listOf(
        StarDef(id = 1, x = -4.0f, y = 0.85f, z = -3.8f),
        StarDef(id = 2, x = -3.2f, y = 6.85f, z = -31.8f),
        StarDef(id = 3, x = 3.4f, y = 2.85f, z = -60.5f)
    )
}
