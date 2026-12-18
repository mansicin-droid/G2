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

data class AdventureLevelSpec(
    val id: Int,
    val title: String,
    val subtitle: String,
    val skyHorizon: FloatArray,
    val skyMid: FloatArray,
    val skyZenith: FloatArray,
    val starIntensity: Float,
    val fogColor: FloatArray,
    val islandGrassTint: FloatArray,
    val islandRockTint: FloatArray,
    val treeLeafTint: FloatArray,
    val startPos: Vec3,
    val islands: List<IslandPlatform>,
    val movingPlatforms: List<MovingPlatformDef>,
    val trampolines: List<TrampolineDef>,
    val windTunnels: List<WindTunnelDef>,
    val slides: List<SlideRampDef>,
    val checkpoints: List<CheckpointDef>,
    val bigStars: List<StarDef>,
    val starShards: List<StarDef>,
    val waterPonds: List<WaterPondDef>,
    val trees: List<TreePropDef>,
    val grassTufts: List<GrassTuftDef>,
    val clouds: List<CloudPropDef>,
    val goalGatePos: Vec3,
    val hiddenRelics: List<StarDef>
)

object AdventureLevels {

    val level1 = AdventureLevelSpec(
        id = 1,
        title = "Zümrüt Çayır",
        subtitle = "Güneşli gökyüzü adaları ve gökkuşağı kaydırağı",
        skyHorizon = floatArrayOf(0.84f, 0.96f, 1.00f),
        skyMid = floatArrayOf(0.30f, 0.74f, 0.99f),
        skyZenith = floatArrayOf(0.11f, 0.40f, 0.86f),
        starIntensity = 0f,
        fogColor = floatArrayOf(0.72f, 0.90f, 1.0f),
        islandGrassTint = floatArrayOf(1.0f, 1.0f, 1.0f),
        islandRockTint = floatArrayOf(1.0f, 1.0f, 1.0f),
        treeLeafTint = floatArrayOf(0.22f, 0.84f, 0.36f),
        startPos = Vec3(0f, 0.5f, 3.6f),
        islands = listOf(
            IslandPlatform(0f, 0f, 0f, width = 11.5f, thickness = 2.4f, depth = 11.5f),
            IslandPlatform(3.6f, 3.2f, -4.4f, width = 3.4f, thickness = 1.3f, depth = 3.4f),
            IslandPlatform(0f, 0.2f, -19.5f, width = 9.5f, thickness = 2.2f, depth = 8.5f),
            IslandPlatform(0f, 6.0f, -30.0f, width = 9.0f, thickness = 2.0f, depth = 8.8f),
            IslandPlatform(0f, 1.0f, -47.5f, width = 9.8f, thickness = 2.2f, depth = 8.8f),
            IslandPlatform(0f, 2.0f, -62.0f, width = 10.0f, thickness = 2.6f, depth = 9.2f)
        ),
        movingPlatforms = listOf(
            MovingPlatformDef(
                startX = 0f, startY = 0.15f, startZ = -7.8f,
                endX = 0f, endY = 0.15f, endZ = -13.4f,
                width = 3.8f, thickness = 0.9f, depth = 3.8f,
                speedRadPerSec = 1.15f
            )
        ),
        trampolines = listOf(
            TrampolineDef(x = 3.5f, y = 0.0f, z = -1.3f, radius = 1.05f, bounceVel = 16.5f),
            TrampolineDef(x = 0f, y = 1.0f, z = -50.3f, radius = 1.15f, bounceVel = 18.2f)
        ),
        windTunnels = listOf(
            WindTunnelDef(x = 0f, baseY = 0.2f, z = -22.5f, radius = 2.0f, height = 8.8f)
        ),
        slides = listOf(
            SlideRampDef(x = 0f, width = 3.8f, startY = 6.0f, startZ = -34.2f, endY = 1.0f, endZ = -43.3f)
        ),
        checkpoints = listOf(
            CheckpointDef(id = 1, x = -2.6f, y = 0.2f, z = -17.4f),
            CheckpointDef(id = 2, x = 2.8f, y = 1.0f, z = -45.2f)
        ),
        bigStars = listOf(
            StarDef(id = 1, x = 3.6f, y = 4.4f, z = -4.4f),
            StarDef(id = 2, x = 0f, y = 7.3f, z = -29.8f),
            StarDef(id = 3, x = 0f, y = 5.9f, z = -54.7f)
        ),
        starShards = listOf(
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
        ),
        waterPonds = listOf(
            WaterPondDef(x = -2.6f, y = 0.03f, z = -0.3f, width = 3.8f, depth = 3.2f)
        ),
        trees = listOf(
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
        ),
        grassTufts = buildList {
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
        },
        clouds = listOf(
            CloudPropDef(-15f, 3.5f, -8f, 3.2f),
            CloudPropDef(16f, 5.0f, -18f, 3.6f),
            CloudPropDef(-17f, 8.5f, -32f, 4.0f),
            CloudPropDef(15f, 2.5f, -42f, 3.4f),
            CloudPropDef(-14f, 4.0f, -56f, 3.5f),
            CloudPropDef(16f, 7.5f, -65f, 3.8f),
            CloudPropDef(0f, 9.0f, -78f, 4.8f)
        ),
        goalGatePos = Vec3(0f, 2.0f, -63.6f),
        hiddenRelics = listOf(
            StarDef(id = 1, x = -4.0f, y = 0.85f, z = -3.8f),
            StarDef(id = 2, x = -3.2f, y = 6.85f, z = -31.8f),
            StarDef(id = 3, x = 3.4f, y = 2.85f, z = -60.5f)
        )
    )

    val level2 = AdventureLevelSpec(
        id = 2,
        title = "Kristal Buzul",
        subtitle = "Kuzey ışıkları altında buz köprüleri ve dev trambolin",
        skyHorizon = floatArrayOf(0.76f, 0.94f, 1.00f),
        skyMid = floatArrayOf(0.22f, 0.62f, 0.94f),
        skyZenith = floatArrayOf(0.08f, 0.22f, 0.54f),
        starIntensity = 0.35f,
        fogColor = floatArrayOf(0.76f, 0.93f, 1.0f),
        islandGrassTint = floatArrayOf(0.68f, 0.96f, 1.00f),
        islandRockTint = floatArrayOf(0.72f, 0.86f, 1.00f),
        treeLeafTint = floatArrayOf(0.45f, 0.92f, 0.96f),
        startPos = Vec3(0f, 0.5f, 3.6f),
        islands = listOf(
            IslandPlatform(0f, 0f, 0f, width = 10.8f, thickness = 2.4f, depth = 10.8f),
            IslandPlatform(-4.2f, 2.8f, -4.0f, width = 3.6f, thickness = 1.3f, depth = 3.6f),
            IslandPlatform(-2.0f, 1.2f, -20.5f, width = 8.4f, thickness = 2.2f, depth = 8.2f),
            IslandPlatform(2.4f, 6.8f, -33.5f, width = 8.6f, thickness = 2.0f, depth = 8.4f),
            IslandPlatform(0f, 1.8f, -51.5f, width = 9.2f, thickness = 2.2f, depth = 8.4f),
            IslandPlatform(0f, 4.2f, -66.5f, width = 10.2f, thickness = 2.6f, depth = 9.4f)
        ),
        movingPlatforms = listOf(
            MovingPlatformDef(
                startX = -2.2f, startY = 0.5f, startZ = -8.2f,
                endX = 1.8f, endY = 0.9f, endZ = -13.8f,
                width = 3.8f, thickness = 0.9f, depth = 3.8f,
                speedRadPerSec = 1.35f
            ),
            MovingPlatformDef(
                startX = 2.0f, startY = 1.8f, startZ = -57.2f,
                endX = -2.0f, endY = 3.4f, endZ = -60.5f,
                width = 3.8f, thickness = 0.9f, depth = 3.8f,
                speedRadPerSec = 1.45f
            )
        ),
        trampolines = listOf(
            TrampolineDef(x = -3.8f, y = 0.0f, z = -1.2f, radius = 1.05f, bounceVel = 16.5f),
            TrampolineDef(x = -2.2f, y = 1.2f, z = -23.0f, radius = 1.15f, bounceVel = 19.2f),
            TrampolineDef(x = 0f, y = 1.8f, z = -54.0f, radius = 1.1f, bounceVel = 17.5f)
        ),
        windTunnels = listOf(
            WindTunnelDef(x = 0.2f, baseY = 1.2f, z = -26.5f, radius = 2.1f, height = 9.4f)
        ),
        slides = listOf(
            SlideRampDef(x = 1.2f, width = 4.0f, startY = 6.8f, startZ = -37.5f, endY = 1.8f, endZ = -47.2f)
        ),
        checkpoints = listOf(
            CheckpointDef(id = 1, x = -2.0f, y = 1.2f, z = -18.5f),
            CheckpointDef(id = 2, x = 2.2f, y = 1.8f, z = -50.2f)
        ),
        bigStars = listOf(
            StarDef(id = 1, x = -4.2f, y = 4.1f, z = -4.0f),
            StarDef(id = 2, x = 2.4f, y = 8.1f, z = -33.2f),
            StarDef(id = 3, x = 0f, y = 7.4f, z = -59.0f)
        ),
        starShards = listOf(
            StarDef(1, 0f, 0.9f, 1.5f),
            StarDef(2, -1.2f, 1.1f, -2.5f),
            StarDef(3, 0f, 1.5f, -11.0f),
            StarDef(4, -2.0f, 2.2f, -20.2f),
            StarDef(5, 0.2f, 5.2f, -26.5f),
            StarDef(6, 2.4f, 7.8f, -31.0f),
            StarDef(7, 1.2f, 5.6f, -40.5f),
            StarDef(8, 1.2f, 3.6f, -44.2f),
            StarDef(9, 0f, 2.8f, -51.5f),
            StarDef(10, 0f, 5.2f, -64.5f)
        ),
        waterPonds = listOf(
            WaterPondDef(x = 2.6f, y = 0.03f, z = 0.4f, width = 3.6f, depth = 3.2f)
        ),
        trees = listOf(
            TreePropDef(-4.0f, 0f, 3.4f, 1.0f),
            TreePropDef(4.0f, 0f, 3.2f, 1.1f),
            TreePropDef(-4.6f, 1.2f, -18.5f, 1.0f),
            TreePropDef(4.6f, 6.8f, -31.5f, 1.05f),
            TreePropDef(-3.2f, 1.8f, -50.2f, 0.95f),
            TreePropDef(-3.8f, 4.2f, -68.2f, 1.15f),
            TreePropDef(3.8f, 4.2f, -68.2f, 1.15f)
        ),
        grassTufts = emptyList(),
        clouds = listOf(
            CloudPropDef(-15f, 4.5f, -10f, 3.4f),
            CloudPropDef(16f, 7.0f, -22f, 3.8f),
            CloudPropDef(-17f, 9.5f, -36f, 4.2f),
            CloudPropDef(15f, 4.5f, -48f, 3.5f),
            CloudPropDef(-14f, 6.5f, -62f, 3.7f)
        ),
        goalGatePos = Vec3(0f, 4.2f, -68.2f),
        hiddenRelics = listOf(
            StarDef(id = 1, x = 3.8f, y = 0.85f, z = -3.4f),
            StarDef(id = 2, x = -0.8f, y = 7.65f, z = -34.5f),
            StarDef(id = 3, x = -3.4f, y = 5.05f, z = -65.2f)
        )
    )

    val level3 = AdventureLevelSpec(
        id = 3,
        title = "Yıldız Kalesi",
        subtitle = "Mor galaksi gökyüzünde çift rüzgâr tüneli ve şato kapısı",
        skyHorizon = floatArrayOf(0.58f, 0.34f, 0.86f),
        skyMid = floatArrayOf(0.26f, 0.14f, 0.56f),
        skyZenith = floatArrayOf(0.06f, 0.05f, 0.22f),
        starIntensity = 0.92f,
        fogColor = floatArrayOf(0.36f, 0.22f, 0.64f),
        islandGrassTint = floatArrayOf(0.76f, 0.58f, 1.00f),
        islandRockTint = floatArrayOf(0.66f, 0.62f, 0.94f),
        treeLeafTint = floatArrayOf(0.98f, 0.72f, 0.26f),
        startPos = Vec3(0f, 0.5f, 3.6f),
        islands = listOf(
            IslandPlatform(0f, 0f, 0f, width = 10.6f, thickness = 2.4f, depth = 10.6f),
            IslandPlatform(3.8f, 3.5f, -3.8f, width = 3.6f, thickness = 1.4f, depth = 3.6f),
            IslandPlatform(0f, 1.5f, -21.0f, width = 8.4f, thickness = 2.2f, depth = 8.4f),
            IslandPlatform(-2.2f, 7.6f, -34.5f, width = 8.4f, thickness = 2.0f, depth = 8.2f),
            IslandPlatform(1.8f, 12.2f, -49.0f, width = 8.4f, thickness = 2.2f, depth = 8.2f),
            IslandPlatform(0f, 6.2f, -68.5f, width = 11.2f, thickness = 2.8f, depth = 10.2f)
        ),
        movingPlatforms = listOf(
            MovingPlatformDef(
                startX = -2.4f, startY = 0.6f, startZ = -8.0f,
                endX = 2.4f, endY = 1.2f, endZ = -14.2f,
                width = 3.6f, thickness = 0.9f, depth = 3.6f,
                speedRadPerSec = 1.55f
            ),
            MovingPlatformDef(
                startX = 0f, startY = 7.6f, startZ = -39.5f,
                endX = 1.6f, endY = 11.8f, endZ = -44.2f,
                width = 3.8f, thickness = 0.9f, depth = 3.8f,
                speedRadPerSec = 1.35f
            )
        ),
        trampolines = listOf(
            TrampolineDef(x = 3.6f, y = 0.0f, z = -1.0f, radius = 1.05f, bounceVel = 17.5f),
            TrampolineDef(x = 1.8f, y = 12.2f, z = -51.5f, radius = 1.15f, bounceVel = 17.8f)
        ),
        windTunnels = listOf(
            WindTunnelDef(x = -0.4f, baseY = 1.5f, z = -25.2f, radius = 2.1f, height = 9.6f),
            WindTunnelDef(x = 0.5f, baseY = 5.5f, z = -61.5f, radius = 2.2f, height = 8.5f)
        ),
        slides = listOf(
            SlideRampDef(x = 1.0f, width = 4.0f, startY = 12.2f, startZ = -53.0f, endY = 6.2f, endZ = -63.0f)
        ),
        checkpoints = listOf(
            CheckpointDef(id = 1, x = 0f, y = 1.5f, z = -19.0f),
            CheckpointDef(id = 2, x = 1.8f, y = 12.2f, z = -47.2f)
        ),
        bigStars = listOf(
            StarDef(id = 1, x = 3.8f, y = 4.8f, z = -3.8f),
            StarDef(id = 2, x = -2.2f, y = 9.0f, z = -34.5f),
            StarDef(id = 3, x = 0.5f, y = 11.4f, z = -61.5f)
        ),
        starShards = listOf(
            StarDef(1, 0f, 0.9f, 1.6f),
            StarDef(2, 0f, 1.6f, -11.0f),
            StarDef(3, 0f, 2.5f, -19.5f),
            StarDef(4, -0.4f, 5.5f, -25.2f),
            StarDef(5, -2.2f, 8.6f, -33.0f),
            StarDef(6, 0.8f, 10.6f, -42.0f),
            StarDef(7, 1.8f, 13.2f, -49.0f),
            StarDef(8, 1.0f, 10.5f, -56.0f),
            StarDef(9, 1.0f, 8.2f, -60.0f),
            StarDef(10, 0f, 7.2f, -66.5f)
        ),
        waterPonds = listOf(
            WaterPondDef(x = -2.8f, y = 0.03f, z = 0.0f, width = 3.5f, depth = 3.0f)
        ),
        trees = listOf(
            TreePropDef(-3.8f, 0f, 3.4f, 1.05f),
            TreePropDef(-3.8f, 0f, -3.2f, 0.95f),
            TreePropDef(3.1f, 1.5f, -20.5f, 1.0f),
            TreePropDef(-5.0f, 7.6f, -33.0f, 1.0f),
            TreePropDef(4.6f, 12.2f, -49.2f, 1.0f),
            TreePropDef(-4.2f, 6.2f, -70.5f, 1.2f),
            TreePropDef(4.2f, 6.2f, -70.5f, 1.2f)
        ),
        grassTufts = emptyList(),
        clouds = listOf(
            CloudPropDef(-15f, 4.5f, -12f, 3.4f),
            CloudPropDef(16f, 8.5f, -26f, 3.9f),
            CloudPropDef(-17f, 12.5f, -42f, 4.2f),
            CloudPropDef(16f, 10.5f, -58f, 3.8f)
        ),
        goalGatePos = Vec3(0f, 6.2f, -70.6f),
        hiddenRelics = listOf(
            StarDef(id = 1, x = -3.8f, y = 0.85f, z = -3.2f),
            StarDef(id = 2, x = -4.2f, y = 8.45f, z = -36.5f),
            StarDef(id = 3, x = 3.8f, y = 7.05f, z = -66.8f)
        )
    )

    val all: List<AdventureLevelSpec> = listOf(level1, level2, level3)

    fun forIndex(index: Int): AdventureLevelSpec =
        all.firstOrNull { it.id == index } ?: level1
}

/**
 * Backward-compatible alias for tests or callers referencing LevelOneData.
 */
object LevelOneData {
    val startPos get() = AdventureLevels.level1.startPos
    val islands get() = AdventureLevels.level1.islands
    val movingPlatforms get() = AdventureLevels.level1.movingPlatforms
    val trampolines get() = AdventureLevels.level1.trampolines
    val windTunnels get() = AdventureLevels.level1.windTunnels
    val slides get() = AdventureLevels.level1.slides
    val checkpoints get() = AdventureLevels.level1.checkpoints
    val bigStars get() = AdventureLevels.level1.bigStars
    val starShards get() = AdventureLevels.level1.starShards
    val waterPonds get() = AdventureLevels.level1.waterPonds
    val trees get() = AdventureLevels.level1.trees
    val grassTufts get() = AdventureLevels.level1.grassTufts
    val clouds get() = AdventureLevels.level1.clouds
    val goalGatePos get() = AdventureLevels.level1.goalGatePos
    val hiddenRelics get() = AdventureLevels.level1.hiddenRelics
}
