package com.example.engine

import com.example.data.SanctuaryScene
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class FloatMesh(
    val buffer: FloatBuffer,
    val vertexCount: Int,
    val strideFloats: Int,
)

class SceneMeshes(
    val worldMesh: FloatMesh, // pos(3) + normal(3) + color(3) + sway(1) = 10 floats
    val waterMesh: FloatMesh, // pos(2) = 2 floats
    val ribbonMesh: FloatMesh?, // pos(3) + uv(2) = 5 floats
    val ribbonMode: Int, // 0 = aurora, 1 = sunbeams, 2 = cosmic nebula
    val particleMesh: FloatMesh, // pos(3) + seed(1) = 4 floats
    val rainMesh: FloatMesh?, // pos(3) + seed(2) = 5 floats
    val lanternPos: Vec3,
)

object WorldGeometryBuilder {

    fun buildSkyDome(): FloatMesh {
        val verts = ArrayList<Float>()
        val stacks = 14
        val slices = 24
        val radius = 120f
        for (i in 0 until stacks) {
            val phi1 = (i.toFloat() / stacks) * PI.toFloat()
            val phi2 = ((i + 1).toFloat() / stacks) * PI.toFloat()
            for (j in 0 until slices) {
                val theta1 = (j.toFloat() / slices) * (2f * PI.toFloat())
                val theta2 = ((j + 1).toFloat() / slices) * (2f * PI.toFloat())
                val p1 = spherePt(radius, phi1, theta1)
                val p2 = spherePt(radius, phi2, theta1)
                val p3 = spherePt(radius, phi2, theta2)
                val p4 = spherePt(radius, phi1, theta2)
                push3(verts, p1); push3(verts, p2); push3(verts, p3)
                push3(verts, p1); push3(verts, p3); push3(verts, p4)
            }
        }
        return toMesh(verts, 3)
    }

    fun buildStars(count: Int = 220): FloatMesh {
        val rng = Random(4242)
        val verts = ArrayList<Float>(count * 4)
        repeat(count) {
            val theta = rng.nextFloat() * 2f * PI.toFloat()
            val phi = 0.08f + rng.nextFloat() * 1.15f
            val r = 105f
            verts.add(r * cos(phi) * cos(theta))
            verts.add(r * sin(phi))
            verts.add(r * cos(phi) * sin(theta))
            verts.add(rng.nextFloat())
        }
        return toMesh(verts, 4)
    }

    fun buildScene(scene: SanctuaryScene): SceneMeshes {
        val worldVerts = ArrayList<Float>(60000)
        val rng = Random(scene.ordinal * 1337 + 99)

        buildTerrain(scene, worldVerts)

        val lanternPos = when (scene) {
            SanctuaryScene.RIVERSIDE -> {
                populateRiversideProps(worldVerts, rng)
                Vec3(0f, -10f, 0f)
            }
            SanctuaryScene.PINE_FOREST -> {
                populatePineForestProps(worldVerts, rng)
                Vec3(0f, -10f, 0f)
            }
            SanctuaryScene.GOLDEN_MOUNTAIN -> {
                populateMountainProps(worldVerts, rng)
                Vec3(0f, -10f, 0f)
            }
            SanctuaryScene.AURORA_FJORD -> {
                populateAuroraProps(worldVerts, rng)
                Vec3(0f, -10f, 0f)
            }
            SanctuaryScene.ZEN_GARDEN -> {
                val lp = Vec3(4.2f, 2.2f, -10.5f)
                populateZenGardenProps(worldVerts, rng, lp)
                lp
            }
            SanctuaryScene.STARLIGHT_OCEAN -> {
                populateOceanProps(worldVerts, rng)
                Vec3(0f, -10f, 0f)
            }
            SanctuaryScene.SUNSET_DESERT -> {
                populateDesertProps(worldVerts, rng)
                Vec3(0f, -10f, 0f)
            }
            SanctuaryScene.LOTUS_LAGOON -> {
                val lp = Vec3(-5.5f, 1.4f, -14.0f)
                populateLotusProps(worldVerts, rng, lp)
                lp
            }
            SanctuaryScene.SNOWY_CABIN -> {
                val lp = Vec3(0.0f, 1.8f, -14.2f)
                populateCabinProps(worldVerts, rng, lp)
                lp
            }
            SanctuaryScene.COSMIC_NEBULA -> {
                populateCosmicProps(worldVerts, rng)
                Vec3(0f, -10f, 0f)
            }
            SanctuaryScene.DAWN_VILLAGE -> {
                val lp = Vec3(-6.2f, 1.35f, -15.2f)
                populateDawnVillageProps(worldVerts, rng, lp)
                lp
            }
            SanctuaryScene.HIMALAYAN_PEAK -> {
                populateHimalayanProps(worldVerts, rng)
                Vec3(0f, -10f, 0f)
            }
        }

        val waterSpan = if (scene == SanctuaryScene.STARLIGHT_OCEAN || scene == SanctuaryScene.COSMIC_NEBULA) 130f else 95f
        val waterGrid = if (scene == SanctuaryScene.STARLIGHT_OCEAN) 46 else 36
        val waterMesh = buildWaterPlane(waterSpan, waterGrid)

        val ribbonMesh = when (scene) {
            SanctuaryScene.AURORA_FJORD -> buildAuroraCurtains()
            SanctuaryScene.PINE_FOREST -> buildSunbeams()
            SanctuaryScene.DAWN_VILLAGE -> buildSunbeams()
            SanctuaryScene.COSMIC_NEBULA -> buildAuroraCurtains()
            else -> null
        }

        val ribbonMode = when (scene) {
            SanctuaryScene.PINE_FOREST, SanctuaryScene.DAWN_VILLAGE -> 1
            SanctuaryScene.COSMIC_NEBULA -> 2
            else -> 0
        }

        val particleMesh = buildParticles(scene, rng)
        val rainMesh = if (scene == SanctuaryScene.ZEN_GARDEN) buildRainLines(rng) else null

        return SceneMeshes(
            worldMesh = toMesh(worldVerts, 10),
            waterMesh = waterMesh,
            ribbonMesh = ribbonMesh,
            ribbonMode = ribbonMode,
            particleMesh = particleMesh,
            rainMesh = rainMesh,
            lanternPos = lanternPos,
        )
    }

    private fun terrainHeight(scene: SanctuaryScene, x: Float, z: Float): Float {
        val dist = sqrt(x * x + z * z)
        return when (scene) {
            SanctuaryScene.RIVERSIDE -> {
                val riverCenter = sin(z * 0.065f) * 6.5f
                val riverDist = abs(x - riverCenter)
                val canyon = smoothstep(5.5f, 20f, riverDist) * 7.8f
                val bumps = sin(x * 0.14f) * cos(z * 0.12f) * 1.4f +
                    sin(x * 0.06f - z * 0.08f) * 2.2f
                val backPeak = smoothstep(26f, 68f, dist) * (10.5f + sin(x * 0.09f) * 4.5f)
                canyon + bumps * smoothstep(3.5f, 10f, riverDist) + backPeak - 1.2f
            }
            SanctuaryScene.PINE_FOREST -> {
                val bowl = smoothstep(11f, 55f, dist) * 11.5f
                val rolls = sin(x * 0.12f) * cos(z * 0.11f) * 1.6f +
                    sin(x * 0.25f + z * 0.19f) * 0.5f
                val pondDip = -1.6f * exp(-((x + 2f) * (x + 2f) + (z + 14f) * (z + 14f)) / 58f)
                bowl + rolls + pondDip + 0.35f
            }
            SanctuaryScene.GOLDEN_MOUNTAIN -> {
                val valleyRing = smoothstep(16f, 60f, dist)
                val ridgeNoise = abs(sin(x * 0.075f + cos(z * 0.06f) * 1.2f))
                val tallPeaks = valleyRing * (18f + ridgeNoise * 16f)
                val frontRange = if (z < -22f) {
                    smoothstep(-22f, -58f, z) * (14f + sin(x * 0.11f) * 7.5f)
                } else 0f
                val detail = sin(x * 0.22f) * cos(z * 0.18f) * 1.1f * valleyRing
                tallPeaks + frontRange + detail - 1.4f
            }
            SanctuaryScene.AURORA_FJORD -> {
                val channel = abs(x - sin(z * 0.04f) * 4f)
                val steepWall = smoothstep(7.5f, 24f, channel) * 20.5f
                val ridges = sin(z * 0.09f + x * 0.05f) * 3.8f * smoothstep(9f, 20f, channel)
                val endPeak = if (z < -30f) {
                    smoothstep(-30f, -66f, z) * (17f + cos(x * 0.1f) * 8f)
                } else 0f
                steepWall + ridges + endPeak - 1.5f
            }
            SanctuaryScene.ZEN_GARDEN -> {
                val pondCenterDist = sqrt(x * x + (z + 12f) * (z + 12f))
                val rim = smoothstep(7.5f, 16f, pondCenterDist) * 3.6f
                val hills = smoothstep(20f, 52f, dist) * (7.5f + sin(x * 0.15f) * 2.2f)
                val softRoll = cos(x * 0.22f) * sin(z * 0.2f) * 0.45f
                rim + hills + softRoll - 1.1f
            }
            SanctuaryScene.STARLIGHT_OCEAN -> {
                // Vast open sea with a serene distant rocky island silhouette
                val leftIsle = exp(-((x + 28f) * (x + 28f) + (z + 52f) * (z + 52f)) / 145f) * 9.5f
                val rightIsle = exp(-((x - 32f) * (x - 32f) + (z + 58f) * (z + 58f)) / 180f) * 11.2f
                val backPeak = exp(-((x - 3f) * (x - 3f) + (z + 64f) * (z + 64f)) / 210f) * 7.8f
                leftIsle + rightIsle + backPeak - 2.6f
            }
            SanctuaryScene.SUNSET_DESERT -> {
                // Sweeping amber dunes framing a calm oasis basin
                val oasisDist = sqrt(x * x + (z + 15f) * (z + 15f))
                val oasisRim = smoothstep(8.5f, 22f, oasisDist)
                val dune1 = (1f - abs(sin(x * 0.085f + z * 0.035f))) * 9.5f
                val dune2 = (1f - abs(cos(z * 0.07f - x * 0.04f))) * 6.5f
                oasisRim * (dune1 + dune2) - 1.5f
            }
            SanctuaryScene.LOTUS_LAGOON -> {
                val lagoonDist = sqrt(x * x + (z + 13f) * (z + 13f))
                val rim = smoothstep(14f, 36f, lagoonDist) * 7.5f
                val islet1 = exp(-((x + 9f) * (x + 9f) + (z + 19f) * (z + 19f)) / 20f) * 2.2f
                val islet2 = exp(-((x - 10f) * (x - 10f) + (z + 21f) * (z + 21f)) / 24f) * 2.6f
                rim + islet1 + islet2 - 1.3f
            }
            SanctuaryScene.SNOWY_CABIN -> {
                val cabinFlat = smoothstep(6.5f, 24f, sqrt(x * x + (z + 15f) * (z + 15f)))
                val hills = cabinFlat * (6.5f + abs(sin(x * 0.09f)) * 9.5f)
                val backRidge = if (z < -24f) smoothstep(-24f, -60f, z) * (14f + sin(x * 0.12f) * 6f) else 0f
                val roll = sin(x * 0.18f) * cos(z * 0.15f) * 0.55f * cabinFlat
                hills + backRidge + roll + 0.15f
            }
            SanctuaryScene.COSMIC_NEBULA -> {
                // Mirror sky-sea with distant floating rock silhouette edge
                val edge = smoothstep(38f, 68f, dist) * (4.5f + sin(x * 0.15f) * 3.0f)
                edge - 2.4f
            }
            SanctuaryScene.DAWN_VILLAGE -> {
                // Open gentle village valley curving around a quiet morning pond
                val pondDist = sqrt((x + 1.5f) * (x + 1.5f) + (z + 11.5f) * (z + 11.5f))
                val pondRim = smoothstep(6.2f, 15.5f, pondDist) * 2.8f
                val meadowTerrace = sin(x * 0.08f) * cos(z * 0.09f) * 1.1f * smoothstep(9f, 24f, pondDist)
                val sunriseHills = smoothstep(26f, 60f, dist) * (10.5f + sin(x * 0.075f - 0.5f) * 4.8f)
                pondRim + meadowTerrace + sunriseHills - 1.15f
            }
            SanctuaryScene.HIMALAYAN_PEAK -> {
                // Dramatic soaring snow-capped Himalayan amphitheater around glacial tarn
                val tarnDist = sqrt(x * x + (z + 12f) * (z + 12f))
                val wall = smoothstep(13f, 54f, tarnDist)
                val jagged = (1f - abs(sin(x * 0.068f + cos(z * 0.055f) * 0.9f))) * 16f +
                    (1f - abs(cos(z * 0.072f - x * 0.048f))) * 12f
                val grandPeak = if (z < -18f) {
                    smoothstep(-18f, -56f, z) * (14f + (1f - abs(sin(x * 0.08f))) * 15f)
                } else 0f
                val crag = sin(x * 0.24f) * cos(z * 0.21f) * 1.3f * wall
                wall * (13f + jagged) + grandPeak + crag - 1.35f
            }
        }
    }

    private fun terrainColor(scene: SanctuaryScene, x: Float, y: Float, z: Float): RGB {
        val noise = sin(x * 0.35f) * cos(z * 0.31f) * 0.04f
        return when (scene) {
            SanctuaryScene.RIVERSIDE -> when {
                y < 0.3f -> RGB(0.18f, 0.25f, 0.27f)
                y < 2.8f -> RGB(0.16f + noise, 0.34f + noise, 0.30f)
                y < 8.5f -> RGB(0.15f, 0.29f + noise, 0.28f)
                else -> RGB(0.24f, 0.34f, 0.38f)
            }
            SanctuaryScene.PINE_FOREST -> when {
                y < 0.1f -> RGB(0.17f, 0.23f, 0.18f)
                y < 3.5f -> RGB(0.18f + noise, 0.32f + noise, 0.20f)
                else -> RGB(0.14f, 0.24f, 0.17f)
            }
            SanctuaryScene.GOLDEN_MOUNTAIN -> when {
                y < 0.3f -> RGB(0.32f, 0.27f, 0.25f)
                y < 4.5f -> RGB(0.29f + noise, 0.34f + noise, 0.23f)
                y < 14.0f -> RGB(0.42f + noise, 0.33f, 0.32f)
                y < 21.5f -> RGB(0.56f, 0.45f, 0.44f)
                else -> RGB(0.92f, 0.85f, 0.80f) // warm sunlit snow caps
            }
            SanctuaryScene.AURORA_FJORD -> when {
                y < 0.4f -> RGB(0.12f, 0.19f, 0.23f)
                y < 7.5f -> RGB(0.11f + noise, 0.17f, 0.24f)
                y < 15.0f -> RGB(0.22f, 0.30f, 0.39f)
                else -> RGB(0.68f, 0.84f, 0.88f) // moonlit snow
            }
            SanctuaryScene.ZEN_GARDEN -> when {
                y < 0.25f -> RGB(0.20f, 0.19f, 0.24f)
                y < 2.2f -> RGB(0.19f + noise, 0.28f + noise, 0.22f)
                else -> RGB(0.17f, 0.22f, 0.21f)
            }
            SanctuaryScene.STARLIGHT_OCEAN -> when {
                y < 0.5f -> RGB(0.08f, 0.14f, 0.22f)
                else -> RGB(0.12f, 0.19f, 0.28f)
            }
            SanctuaryScene.SUNSET_DESERT -> when {
                y < 0.3f -> RGB(0.48f, 0.33f, 0.25f)
                y < 4.5f -> RGB(0.76f + noise, 0.46f + noise, 0.32f)
                else -> RGB(0.88f + noise, 0.56f, 0.38f)
            }
            SanctuaryScene.LOTUS_LAGOON -> when {
                y < 0.2f -> RGB(0.14f, 0.23f, 0.26f)
                y < 1.8f -> RGB(0.18f + noise, 0.30f + noise, 0.24f)
                else -> RGB(0.20f, 0.24f, 0.32f)
            }
            SanctuaryScene.SNOWY_CABIN -> when {
                y < 2.0f -> RGB(0.76f + noise, 0.84f + noise, 0.92f)
                y < 10.0f -> RGB(0.68f, 0.78f, 0.89f)
                else -> RGB(0.86f, 0.92f, 0.98f)
            }
            SanctuaryScene.COSMIC_NEBULA -> RGB(0.16f + noise, 0.12f, 0.28f)
            SanctuaryScene.DAWN_VILLAGE -> when {
                y < 0.25f -> RGB(0.42f, 0.36f, 0.24f) // warm morning earth bank
                y < 3.6f -> RGB(0.28f + noise, 0.46f + noise, 0.24f) // fresh green morning meadow
                y < 8.5f -> RGB(0.24f, 0.38f + noise, 0.24f)
                else -> RGB(0.44f, 0.42f, 0.40f) // misty sunrise hills
            }
            SanctuaryScene.HIMALAYAN_PEAK -> when {
                y < 0.35f -> RGB(0.28f, 0.31f, 0.36f)
                y < 5.5f -> RGB(0.24f + noise, 0.35f + noise, 0.26f) // alpine meadow & deodar base
                y < 14.5f -> RGB(0.36f + noise, 0.39f, 0.46f) // dramatic blue-slate granite cliff
                y < 20.5f -> RGB(0.68f, 0.74f, 0.82f) // frost line
                else -> RGB(0.95f, 0.94f, 0.93f) // sunlit pure Himalayan snow
            }
        }
    }

    private fun buildTerrain(scene: SanctuaryScene, out: MutableList<Float>) {
        val grid = 44
        val span = if (scene == SanctuaryScene.STARLIGHT_OCEAN) 150f else 118f
        val half = span / 2f
        val step = span / grid

        val heights = Array(grid + 1) { FloatArray(grid + 1) }
        for (iz in 0..grid) {
            val z = -half + iz * step
            for (ix in 0..grid) {
                val x = -half + ix * step
                heights[iz][ix] = terrainHeight(scene, x, z)
            }
        }

        for (iz in 0 until grid) {
            for (ix in 0 until grid) {
                val x0 = -half + ix * step
                val z0 = -half + iz * step
                val x1 = x0 + step
                val z1 = z0 + step

                val p00 = Vec3(x0, heights[iz][ix], z0)
                val p10 = Vec3(x1, heights[iz][ix + 1], z0)
                val p01 = Vec3(x0, heights[iz + 1][ix], z1)
                val p11 = Vec3(x1, heights[iz + 1][ix + 1], z1)

                addLitTriangle(out, p00, p01, p11, terrainColor(scene, x0, p00.y, z0), 0f)
                addLitTriangle(out, p00, p11, p10, terrainColor(scene, x1, p11.y, z1), 0f)
            }
        }
    }

    private fun populateRiversideProps(out: MutableList<Float>, rng: Random) {
        // Pine trees lining both mossy riverbanks
        for (i in 0 until 46) {
            val z = -42f + rng.nextFloat() * 58f
            val side = if (i % 2 == 0) -1f else 1f
            val riverCenter = sin(z * 0.065f) * 6.5f
            val x = riverCenter + side * (7.2f + rng.nextFloat() * 19f)
            val y = terrainHeight(SanctuaryScene.RIVERSIDE, x, z)
            if (y > 0.35f) {
                val scale = 0.85f + rng.nextFloat() * 0.9f
                val shade = rng.nextFloat() * 0.08f
                addPineTree(out, x, y - 0.15f, z, scale, RGB(0.11f + shade, 0.28f + shade, 0.24f + shade * 0.5f))
            }
        }
        // Smooth mossy boulders along the water edge
        for (i in 0 until 24) {
            val z = -34f + rng.nextFloat() * 44f
            val side = if (i % 2 == 0) -1f else 1f
            val riverCenter = sin(z * 0.065f) * 6.5f
            val x = riverCenter + side * (4.0f + rng.nextFloat() * 4.5f)
            val y = terrainHeight(SanctuaryScene.RIVERSIDE, x, z).coerceAtLeast(-0.1f)
            addBoulder(out, x, y, z, 0.55f + rng.nextFloat() * 0.9f, RGB(0.28f, 0.36f, 0.39f))
        }
    }

    private fun populatePineForestProps(out: MutableList<Float>, rng: Random) {
        // Lush encircling forest clearing
        for (i in 0 until 64) {
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val radius = 8.5f + rng.nextFloat() * 30f
            val x = cos(angle) * radius
            val z = sin(angle) * radius - 4f
            val y = terrainHeight(SanctuaryScene.PINE_FOREST, x, z)
            if (y > 0.0f) {
                val scale = 1.0f + rng.nextFloat() * 1.15f
                val shade = rng.nextFloat() * 0.09f
                addPineTree(out, x, y - 0.15f, z, scale, RGB(0.13f + shade, 0.31f + shade, 0.18f))
            }
        }
        for (i in 0 until 14) {
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val r = 7f + rng.nextFloat() * 12f
            val x = cos(angle) * r
            val z = sin(angle) * r - 5f
            val y = terrainHeight(SanctuaryScene.PINE_FOREST, x, z)
            addBoulder(out, x, y, z, 0.45f + rng.nextFloat() * 0.65f, RGB(0.27f, 0.32f, 0.28f))
        }
    }

    private fun populateMountainProps(out: MutableList<Float>, rng: Random) {
        // Alpine conifers along lower golden valley shore
        for (i in 0 until 38) {
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val radius = 14f + rng.nextFloat() * 20f
            val x = cos(angle) * radius
            val z = sin(angle) * radius - 6f
            val y = terrainHeight(SanctuaryScene.GOLDEN_MOUNTAIN, x, z)
            if (y in 0.4f..7.5f) {
                val scale = 0.8f + rng.nextFloat() * 0.85f
                val shade = rng.nextFloat() * 0.07f
                addPineTree(out, x, y - 0.1f, z, scale, RGB(0.20f + shade, 0.31f + shade, 0.22f))
            }
        }
        for (i in 0 until 16) {
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val r = 10f + rng.nextFloat() * 10f
            val x = cos(angle) * r
            val z = sin(angle) * r - 8f
            val y = terrainHeight(SanctuaryScene.GOLDEN_MOUNTAIN, x, z).coerceAtLeast(-0.15f)
            addBoulder(out, x, y, z, 0.65f + rng.nextFloat() * 1.1f, RGB(0.45f, 0.39f, 0.39f))
        }
    }

    private fun populateAuroraProps(out: MutableList<Float>, rng: Random) {
        // Snow-dusted Nordic spruces along steep fjord banks
        for (i in 0 until 34) {
            val z = -42f + rng.nextFloat() * 52f
            val side = if (i % 2 == 0) -1f else 1f
            val x = sin(z * 0.04f) * 4f + side * (9.5f + rng.nextFloat() * 11f)
            val y = terrainHeight(SanctuaryScene.AURORA_FJORD, x, z)
            if (y in 0.5f..9.5f) {
                val scale = 0.9f + rng.nextFloat() * 0.95f
                addPineTree(out, x, y - 0.1f, z, scale, RGB(0.14f, 0.27f, 0.31f))
            }
        }
        for (i in 0 until 18) {
            val z = -34f + rng.nextFloat() * 40f
            val side = if (i % 2 == 0) -1f else 1f
            val x = sin(z * 0.04f) * 4f + side * (6.8f + rng.nextFloat() * 3.5f)
            val y = terrainHeight(SanctuaryScene.AURORA_FJORD, x, z).coerceAtLeast(-0.1f)
            addBoulder(out, x, y, z, 0.6f + rng.nextFloat() * 1.0f, RGB(0.24f, 0.33f, 0.40f))
        }
    }

    private fun populateZenGardenProps(out: MutableList<Float>, rng: Random, lanternPos: Vec3) {
        // Cherry blossom trees framing the lantern pond
        val blossomSpots = listOf(
            Vec3(-7.8f, terrainHeight(SanctuaryScene.ZEN_GARDEN, -7.8f, -15f), -15f),
            Vec3(8.5f, terrainHeight(SanctuaryScene.ZEN_GARDEN, 8.5f, -17f), -17f),
            Vec3(-11.5f, terrainHeight(SanctuaryScene.ZEN_GARDEN, -11.5f, -7f), -7f),
            Vec3(11.0f, terrainHeight(SanctuaryScene.ZEN_GARDEN, 11.0f, -6f), -6f),
            Vec3(-2.0f, terrainHeight(SanctuaryScene.ZEN_GARDEN, -2.0f, -24f), -24f),
        )
        blossomSpots.forEach { pos ->
            addCherryTree(out, pos.x, pos.y - 0.1f, pos.z, 1.0f + rng.nextFloat() * 0.35f)
        }

        // Tall gentle bamboo clusters around the garden perimeter
        for (i in 0 until 26) {
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val r = 11.5f + rng.nextFloat() * 9f
            val x = cos(angle) * r
            val z = sin(angle) * r - 12f
            val y = terrainHeight(SanctuaryScene.ZEN_GARDEN, x, z)
            addBambooStalk(out, x, y - 0.2f, z, 5.2f + rng.nextFloat() * 3.2f)
        }

        // Smooth zen stones surrounding the pond
        for (i in 0 until 18) {
            val angle = (i.toFloat() / 18f) * 2f * PI.toFloat() + rng.nextFloat() * 0.2f
            val r = 7.4f + rng.nextFloat() * 2.2f
            val x = cos(angle) * r
            val z = sin(angle) * r - 12f
            val y = terrainHeight(SanctuaryScene.ZEN_GARDEN, x, z).coerceAtLeast(-0.1f)
            addBoulder(out, x, y, z, 0.5f + rng.nextFloat() * 0.7f, RGB(0.32f, 0.31f, 0.36f))
        }

        // Glowing Japanese stone lantern (Tōrō)
        val baseY = terrainHeight(SanctuaryScene.ZEN_GARDEN, lanternPos.x, lanternPos.z).coerceAtLeast(0.05f)
        addBox(out, lanternPos.x, baseY + 0.35f, lanternPos.z, 0.9f, 0.7f, 0.9f, RGB(0.34f, 0.33f, 0.36f), 0f)
        addBox(out, lanternPos.x, baseY + 1.15f, lanternPos.z, 0.42f, 1.0f, 0.42f, RGB(0.38f, 0.36f, 0.40f), 0f)
        // Warm glowing firebox
        addBox(out, lanternPos.x, baseY + 1.85f, lanternPos.z, 0.56f, 0.52f, 0.56f, RGB(1.0f, 0.78f, 0.42f), 0f)
        // Pagoda cap
        addCone(out, lanternPos.x, baseY + 2.08f, lanternPos.z, 1.05f, 0.58f, 4, RGB(0.28f, 0.27f, 0.32f), 0f)
    }

    private fun populateOceanProps(out: MutableList<Float>, rng: Random) {
        // Subtle coastal rocks near distant islands
        for (i in 0 until 12) {
            val side = if (i % 2 == 0) -1f else 1f
            val x = side * (22f + rng.nextFloat() * 14f)
            val z = -44f - rng.nextFloat() * 18f
            addBoulder(out, x, 0.1f, z, 1.4f + rng.nextFloat() * 2.2f, RGB(0.14f, 0.22f, 0.32f))
        }
    }

    private fun populateDesertProps(out: MutableList<Float>, rng: Random) {
        // Oasis palm trees swaying around the tranquil desert lagoon
        val palmSpots = listOf(
            -8.2f to -14f, 7.6f to -15f, -6.5f to -22f, 9.2f to -21f,
            -11.5f to -10f, 11.0f to -11f, -3.5f to -24f, 4.0f to -23.5f,
        )
        palmSpots.forEach { (x, z) ->
            val y = terrainHeight(SanctuaryScene.SUNSET_DESERT, x, z).coerceAtLeast(-0.1f)
            addPalmTree(out, x, y, z, 0.9f + rng.nextFloat() * 0.45f)
        }
        // Warm sandstone rocks
        for (i in 0 until 14) {
            val a = rng.nextFloat() * 2f * PI.toFloat()
            val r = 7.5f + rng.nextFloat() * 7.5f
            val x = cos(a) * r
            val z = sin(a) * r - 15f
            val y = terrainHeight(SanctuaryScene.SUNSET_DESERT, x, z).coerceAtLeast(-0.1f)
            addBoulder(out, x, y, z, 0.5f + rng.nextFloat() * 0.9f, RGB(0.62f, 0.38f, 0.28f))
        }
    }

    private fun populateLotusProps(out: MutableList<Float>, rng: Random, lanternPos: Vec3) {
        // Floating lily pads & glowing pink/pearl 3D lotus flowers across the lagoon
        for (i in 0 until 26) {
            val x = (rng.nextFloat() - 0.5f) * 20f
            val z = -5f - rng.nextFloat() * 19f
            val scale = 0.65f + rng.nextFloat() * 0.55f
            // Lily pad disc
            addPuff(out, x, 0.03f, z, 0.85f * scale, 0.06f, RGB(0.16f, 0.44f, 0.30f), 0.08f)
            if (i % 2 == 0) {
                // Blooming luminous lotus petals
                val petalCol = if (i % 4 == 0) RGB(0.98f, 0.62f, 0.82f) else RGB(1.0f, 0.84f, 0.92f)
                addPuff(out, x, 0.22f, z, 0.36f * scale, 0.26f * scale, petalCol, 0.12f)
                addPuff(out, x, 0.34f, z, 0.18f * scale, 0.16f * scale, RGB(1.0f, 0.88f, 0.48f), 0.12f)
            }
        }
        // Soft trees on the two mossy islets
        addCherryTree(out, -9f, 0.8f, -19f, 0.95f)
        addCherryTree(out, 10f, 1.0f, -21f, 1.05f)
        // Floating lantern glow marker on left islet
        addBox(out, lanternPos.x, 0.6f, lanternPos.z, 0.55f, 0.65f, 0.55f, RGB(1.0f, 0.82f, 0.45f), 0f)
        addCone(out, lanternPos.x, 0.95f, lanternPos.z, 0.68f, 0.38f, 4, RGB(0.32f, 0.25f, 0.36f), 0f)
    }

    private fun populateCabinProps(out: MutableList<Float>, rng: Random, lanternPos: Vec3) {
        val cx = 0f
        val cz = -16f
        val cy = terrainHeight(SanctuaryScene.SNOWY_CABIN, cx, cz).coerceAtLeast(0.15f)
        // Warm timber cabin body
        addBox(out, cx, cy + 1.4f, cz, 5.2f, 2.8f, 3.8f, RGB(0.36f, 0.23f, 0.16f), 0f)
        // Snow-blanketed pitched roof
        addCone(out, cx, cy + 2.65f, cz, 4.1f, 2.2f, 4, RGB(0.86f, 0.92f, 0.98f), 0f)
        // Cozy stone chimney
        addBox(out, cx + 1.6f, cy + 3.8f, cz - 0.5f, 0.65f, 2.1f, 0.65f, RGB(0.42f, 0.46f, 0.52f), 0f)
        // Glowing warm amber windows & doorway
        val glowWin = RGB(1.0f, 0.76f, 0.34f)
        addBox(out, cx - 1.35f, cy + 1.45f, cz + 1.94f, 1.05f, 0.95f, 0.12f, glowWin, 0f)
        addBox(out, cx + 1.35f, cy + 1.45f, cz + 1.94f, 1.05f, 0.95f, 0.12f, glowWin, 0f)
        addBox(out, cx, cy + 1.0f, cz + 1.94f, 0.95f, 1.85f, 0.12f, RGB(0.26f, 0.16f, 0.11f), 0f)
        // Porch warm lantern
        addBox(out, lanternPos.x, lanternPos.y, lanternPos.z, 0.35f, 0.42f, 0.35f, glowWin, 0f)

        // Snow-dusted pine forest encircling the cabin clearing
        for (i in 0 until 44) {
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val radius = 8.5f + rng.nextFloat() * 26f
            val x = cos(angle) * radius
            val z = sin(angle) * radius - 14f
            if (abs(x) < 4.5f && z > -13f && z < -4f) continue // keep sightline to cabin wide open!
            val y = terrainHeight(SanctuaryScene.SNOWY_CABIN, x, z)
            val scale = 0.85f + rng.nextFloat() * 0.95f
            addPineTree(out, x, y - 0.1f, z, scale, RGB(0.18f, 0.32f, 0.36f))
            // Soft snow cap puff on tree apex
            addPuff(out, x, y + 5.1f * scale, z, 0.65f * scale, 0.42f * scale, RGB(0.88f, 0.93f, 0.98f), 0.45f)
        }
    }

    private fun populateCosmicProps(out: MutableList<Float>, rng: Random) {
        // Luminous giant ringed planet floating above the cosmic horizon
        addPuff(out, 11f, 16f, -58f, 8.2f, 8.0f, RGB(0.76f, 0.56f, 0.98f), 0f)
        // Subtle flattened ring silhouette around planet
        addPuff(out, 11f, 16f, -58f, 14.5f, 0.55f, RGB(0.95f, 0.72f, 0.92f), 0f)
        // Distant floating crystalline monoliths drifting calmly
        for (i in 0 until 14) {
            val angle = (i.toFloat() / 14f) * 2f * PI.toFloat()
            val r = 20f + rng.nextFloat() * 16f
            val x = cos(angle) * r
            val z = sin(angle) * r - 18f
            val y = 3.5f + rng.nextFloat() * 12f
            val s = 0.8f + rng.nextFloat() * 1.4f
            addPuff(out, x, y, z, 0.7f * s, 1.5f * s, RGB(0.45f, 0.38f, 0.78f), 0.18f)
        }
    }

    private fun populateDawnVillageProps(out: MutableList<Float>, rng: Random, lanternPos: Vec3) {
        // Nostalgic rustic mud/timber village cottage overlooking the morning pond
        val hx = -8.2f
        val hz = -16.8f
        val hy = terrainHeight(SanctuaryScene.DAWN_VILLAGE, hx, hz).coerceAtLeast(0.2f)
        addBox(out, hx, hy + 1.15f, hz, 4.6f, 2.3f, 3.2f, RGB(0.76f, 0.64f, 0.48f), 0f)
        // Terracotta clay pitched roof
        addCone(out, hx, hy + 2.25f, hz, 3.65f, 1.85f, 4, RGB(0.68f, 0.33f, 0.22f), 0f)
        // Warm morning doorway & tiny diya/lantern glow on porch
        addBox(out, hx + 0.1f, hy + 0.85f, hz + 1.64f, 0.85f, 1.55f, 0.1f, RGB(0.30f, 0.18f, 0.12f), 0f)
        addBox(out, hx - 1.2f, hy + 1.25f, hz + 1.64f, 0.8f, 0.75f, 0.1f, RGB(1.0f, 0.82f, 0.42f), 0f)
        addBox(out, lanternPos.x, lanternPos.y, lanternPos.z, 0.34f, 0.4f, 0.34f, RGB(1.0f, 0.84f, 0.44f), 0f)

        // Distant peaceful white-stone hillside temple spire (shikhar) catching dawn sun
        val tx = 13.5f
        val tz = -34f
        val ty = terrainHeight(SanctuaryScene.DAWN_VILLAGE, tx, tz).coerceAtLeast(1.8f)
        addBox(out, tx, ty + 1.4f, tz, 3.2f, 2.8f, 3.2f, RGB(0.92f, 0.84f, 0.72f), 0f)
        addCone(out, tx, ty + 2.7f, tz, 2.1f, 3.8f, 4, RGB(0.96f, 0.88f, 0.76f), 0f)
        addCone(out, tx, ty + 6.4f, tz, 0.42f, 1.1f, 6, RGB(1.0f, 0.80f, 0.28f), 0f) // golden kalash

        // Rounded lush banyan/mango morning trees framing the village pond
        val groveSpots = listOf(
            -13.5f to -13f, -12.0f to -23f, 8.8f to -14f, 11.4f to -21f,
            -3.0f to -26f, 4.5f to -27f, -16.5f to -8f, 15.0f to -9f,
        )
        groveSpots.forEachIndexed { idx, (gx, gz) ->
            val gy = terrainHeight(SanctuaryScene.DAWN_VILLAGE, gx, gz).coerceAtLeast(0.1f)
            val s = 0.95f + (idx % 3) * 0.22f
            addCanopyTree(out, gx, gy - 0.1f, gz, s)
        }

        // Slender swaying bamboo clusters near water bank
        for (i in 0 until 20) {
            val side = if (i % 2 == 0) 1f else -1f
            val bx = side * (6.8f + rng.nextFloat() * 8.5f)
            val bz = -6f - rng.nextFloat() * 20f
            val by = terrainHeight(SanctuaryScene.DAWN_VILLAGE, bx, bz).coerceAtLeast(0.05f)
            addBambooStalk(out, bx, by - 0.15f, bz, 4.5f + rng.nextFloat() * 2.5f)
        }

        // Smooth sunlit stones near the pond edge
        for (i in 0 until 14) {
            val a = rng.nextFloat() * 2f * PI.toFloat()
            val r = 6.2f + rng.nextFloat() * 3.0f
            val rx = -1.5f + cos(a) * r
            val rz = -11.5f + sin(a) * r
            val ry = terrainHeight(SanctuaryScene.DAWN_VILLAGE, rx, rz).coerceAtLeast(-0.1f)
            addBoulder(out, rx, ry, rz, 0.42f + rng.nextFloat() * 0.55f, RGB(0.42f, 0.39f, 0.34f))
        }
    }

    private fun populateHimalayanProps(out: MutableList<Float>, rng: Random) {
        // Towering deodar/pine trees around the glacial alpine tarn banks
        for (i in 0 until 48) {
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val r = 13.5f + rng.nextFloat() * 20f
            val x = cos(angle) * r
            val z = sin(angle) * r - 11f
            if (abs(x) < 6f && z > -16f && z < -2f) continue // clear sightline to massive peaks!
            val y = terrainHeight(SanctuaryScene.HIMALAYAN_PEAK, x, z)
            if (y in 0.35f..7.2f) {
                val scale = 0.9f + rng.nextFloat() * 0.95f
                val shade = rng.nextFloat() * 0.06f
                addPineTree(out, x, y - 0.1f, z, scale, RGB(0.12f + shade, 0.28f + shade, 0.22f))
            }
        }
        // Crisp granite boulders along the turquoise shoreline
        for (i in 0 until 18) {
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val r = 10.5f + rng.nextFloat() * 6f
            val x = cos(angle) * r
            val z = sin(angle) * r - 11f
            val y = terrainHeight(SanctuaryScene.HIMALAYAN_PEAK, x, z).coerceAtLeast(-0.12f)
            addBoulder(out, x, y, z, 0.65f + rng.nextFloat() * 1.15f, RGB(0.44f, 0.48f, 0.54f))
        }
    }

    private fun addCanopyTree(out: MutableList<Float>, x: Float, y: Float, z: Float, scale: Float) {
        addCone(out, x, y, z, 0.34f * scale, 3.1f * scale, 6, RGB(0.28f, 0.19f, 0.13f), 0f)
        val leaf1 = RGB(0.22f, 0.45f, 0.21f)
        val leaf2 = RGB(0.30f, 0.53f, 0.24f)
        val leaf3 = RGB(0.19f, 0.39f, 0.19f)
        addPuff(out, x, y + 3.4f * scale, z, 2.0f * scale, 1.35f * scale, leaf1, 0.28f)
        addPuff(out, x - 1.15f * scale, y + 2.85f * scale, z + 0.45f * scale, 1.35f * scale, 0.95f * scale, leaf3, 0.36f)
        addPuff(out, x + 1.1f * scale, y + 3.05f * scale, z - 0.35f * scale, 1.4f * scale, 1.0f * scale, leaf2, 0.34f)
    }

    /**
     * Lightweight 3D soaring bird wing silhouette mesh (left + right wing pairs)
     * rendered cleanly with WorldProgram + per-bird animated transform matrix.
     */
    fun buildBirdWingMesh(): Pair<FloatMesh, FloatMesh> {
        val leftVerts = ArrayList<Float>()
        val rightVerts = ArrayList<Float>()
        val col = RGB(0.10f, 0.11f, 0.15f)
        val wingCol = RGB(0.16f, 0.17f, 0.22f)

        // Left wing extending toward -X
        addLitTriangle(leftVerts, Vec3(0f, 0f, 0.18f), Vec3(-0.78f, 0.08f, -0.10f), Vec3(0f, 0f, -0.22f), col, 0f)
        addLitTriangle(leftVerts, Vec3(-0.78f, 0.08f, -0.10f), Vec3(-1.35f, 0.0f, -0.26f), Vec3(-0.32f, 0.02f, -0.18f), wingCol, 0f)

        // Right wing extending toward +X
        addLitTriangle(rightVerts, Vec3(0f, 0f, 0.18f), Vec3(0f, 0f, -0.22f), Vec3(0.78f, 0.08f, -0.10f), col, 0f)
        addLitTriangle(rightVerts, Vec3(0.78f, 0.08f, -0.10f), Vec3(0.32f, 0.02f, -0.18f), Vec3(1.35f, 0.0f, -0.26f), wingCol, 0f)

        return toMesh(leftVerts, 10) to toMesh(rightVerts, 10)
    }

    private fun addPalmTree(out: MutableList<Float>, x: Float, y: Float, z: Float, scale: Float) {
        val leanX = 0.8f * scale
        addCone(out, x, y, z, 0.24f * scale, 5.2f * scale, 5, RGB(0.38f, 0.24f, 0.17f), 0.12f)
        val leaf = RGB(0.24f, 0.42f, 0.22f)
        for (i in 0 until 6) {
            val a = (i.toFloat() / 6f) * 2f * PI.toFloat()
            val fx = x + cos(a) * 1.7f * scale + leanX * 0.15f
            val fz = z + sin(a) * 1.7f * scale
            addPuff(out, fx, y + 4.9f * scale, fz, 1.35f * scale, 0.32f * scale, leaf, 0.48f)
        }
    }

    private fun addPineTree(
        out: MutableList<Float>,
        x: Float,
        y: Float,
        z: Float,
        scale: Float,
        leafColor: RGB,
    ) {
        addCone(out, x, y, z, 0.28f * scale, 1.8f * scale, 5, RGB(0.24f, 0.17f, 0.13f), 0f)
        addCone(out, x, y + 1.1f * scale, z, 1.85f * scale, 2.5f * scale, 6, leafColor, 0.18f)
        addCone(out, x, y + 2.5f * scale, z, 1.42f * scale, 2.3f * scale, 6,
            RGB(leafColor.r * 1.12f, leafColor.g * 1.14f, leafColor.b * 1.08f), 0.34f)
        addCone(out, x, y + 3.8f * scale, z, 0.98f * scale, 2.0f * scale, 6,
            RGB(leafColor.r * 1.24f, leafColor.g * 1.25f, leafColor.b * 1.18f), 0.55f)
    }

    private fun addCherryTree(out: MutableList<Float>, x: Float, y: Float, z: Float, scale: Float) {
        addCone(out, x, y, z, 0.32f * scale, 3.0f * scale, 6, RGB(0.22f, 0.16f, 0.16f), 0f)
        val pink1 = RGB(0.95f, 0.64f, 0.74f)
        val pink2 = RGB(0.99f, 0.76f, 0.84f)
        val pink3 = RGB(0.86f, 0.52f, 0.66f)
        addPuff(out, x, y + 3.4f * scale, z, 1.8f * scale, 1.1f * scale, pink1, 0.32f)
        addPuff(out, x - 1.1f * scale, y + 2.9f * scale, z + 0.5f * scale, 1.25f * scale, 0.85f * scale, pink3, 0.42f)
        addPuff(out, x + 1.0f * scale, y + 3.1f * scale, z - 0.4f * scale, 1.3f * scale, 0.9f * scale, pink2, 0.40f)
    }

    private fun addBambooStalk(out: MutableList<Float>, x: Float, y: Float, z: Float, height: Float) {
        addCone(out, x, y, z, 0.14f, height, 5, RGB(0.22f, 0.44f, 0.28f), 0.28f)
        addCone(out, x, y + height * 0.72f, z, 0.55f, 1.6f, 5, RGB(0.26f, 0.50f, 0.32f), 0.55f)
    }

    private fun addBoulder(out: MutableList<Float>, x: Float, y: Float, z: Float, size: Float, color: RGB) {
        addPuff(out, x, y + size * 0.25f, z, size * 1.1f, size * 0.62f, color, 0f)
    }

    private fun addPuff(
        out: MutableList<Float>,
        cx: Float,
        cy: Float,
        cz: Float,
        rx: Float,
        ry: Float,
        color: RGB,
        sway: Float,
    ) {
        val segs = 6
        val top = Vec3(cx, cy + ry, cz)
        val bot = Vec3(cx, cy - ry * 0.6f, cz)
        val ring = Array(segs) { i ->
            val a = (i.toFloat() / segs) * 2f * PI.toFloat()
            Vec3(cx + cos(a) * rx, cy, cz + sin(a) * rx)
        }
        for (i in 0 until segs) {
            val next = (i + 1) % segs
            addLitTriangle(out, top, ring[next], ring[i], color, sway)
            addLitTriangle(out, bot, ring[i], ring[next],
                RGB(color.r * 0.8f, color.g * 0.8f, color.b * 0.8f), sway * 0.5f)
        }
    }

    private fun addCone(
        out: MutableList<Float>,
        cx: Float,
        cy: Float,
        cz: Float,
        radius: Float,
        height: Float,
        segs: Int,
        color: RGB,
        sway: Float,
    ) {
        val apex = Vec3(cx, cy + height, cz)
        val base = Array(segs) { i ->
            val a = (i.toFloat() / segs) * 2f * PI.toFloat()
            Vec3(cx + cos(a) * radius, cy, cz + sin(a) * radius)
        }
        for (i in 0 until segs) {
            val next = (i + 1) % segs
            addLitTriangle(out, apex, base[next], base[i], color, sway)
        }
    }

    private fun addBox(
        out: MutableList<Float>,
        cx: Float,
        cy: Float,
        cz: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        color: RGB,
        sway: Float,
    ) {
        val hx = sx / 2f; val hy = sy / 2f; val hz = sz / 2f
        val p000 = Vec3(cx - hx, cy - hy, cz - hz)
        val p100 = Vec3(cx + hx, cy - hy, cz - hz)
        val p110 = Vec3(cx + hx, cy + hy, cz - hz)
        val p010 = Vec3(cx - hx, cy + hy, cz - hz)
        val p001 = Vec3(cx - hx, cy - hy, cz + hz)
        val p101 = Vec3(cx + hx, cy - hy, cz + hz)
        val p111 = Vec3(cx + hx, cy + hy, cz + hz)
        val p011 = Vec3(cx - hx, cy + hy, cz + hz)

        addLitQuad(out, p001, p101, p111, p011, color, sway) // front
        addLitQuad(out, p100, p000, p010, p110, color, sway) // back
        addLitQuad(out, p000, p001, p011, p010, color, sway) // left
        addLitQuad(out, p101, p100, p110, p111, color, sway) // right
        addLitQuad(out, p011, p111, p110, p010, color, sway) // top
    }

    private fun addLitQuad(
        out: MutableList<Float>,
        a: Vec3, b: Vec3, c: Vec3, d: Vec3,
        color: RGB, sway: Float,
    ) {
        addLitTriangle(out, a, b, c, color, sway)
        addLitTriangle(out, a, c, d, color, sway)
    }

    private fun addLitTriangle(
        out: MutableList<Float>,
        a: Vec3, b: Vec3, c: Vec3,
        color: RGB, sway: Float,
    ) {
        val ux = b.x - a.x; val uy = b.y - a.y; val uz = b.z - a.z
        val vx = c.x - a.x; val vy = c.y - a.y; val vz = c.z - a.z
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len; ny /= len; nz /= len
        pushWorldVert(out, a, nx, ny, nz, color, sway)
        pushWorldVert(out, b, nx, ny, nz, color, sway)
        pushWorldVert(out, c, nx, ny, nz, color, sway)
    }

    private fun pushWorldVert(
        out: MutableList<Float>,
        p: Vec3, nx: Float, ny: Float, nz: Float,
        c: RGB, sway: Float,
    ) {
        out.add(p.x); out.add(p.y); out.add(p.z)
        out.add(nx); out.add(ny); out.add(nz)
        out.add(c.r); out.add(c.g); out.add(c.b)
        out.add(sway)
    }

    private fun buildWaterPlane(span: Float, grid: Int): FloatMesh {
        val verts = ArrayList<Float>(grid * grid * 12)
        val half = span / 2f
        val step = span / grid
        for (iz in 0 until grid) {
            for (ix in 0 until grid) {
                val x0 = -half + ix * step
                val z0 = -half + iz * step
                val x1 = x0 + step
                val z1 = z0 + step
                verts.add(x0); verts.add(z0)
                verts.add(x0); verts.add(z1)
                verts.add(x1); verts.add(z1)
                verts.add(x0); verts.add(z0)
                verts.add(x1); verts.add(z1)
                verts.add(x1); verts.add(z0)
            }
        }
        return toMesh(verts, 2)
    }

    private fun buildAuroraCurtains(): FloatMesh {
        val verts = ArrayList<Float>()
        val ribbons = listOf(
            Triple(-52f, 22f, 88f),
            Triple(-64f, 28f, 102f),
            Triple(-44f, 19f, 70f),
        )
        val segs = 38
        ribbons.forEachIndexed { idx, (zBase, yBase, width) ->
            val height = 24f + idx * 4f
            for (i in 0 until segs) {
                val u0 = i.toFloat() / segs
                val u1 = (i + 1).toFloat() / segs
                val x0 = (u0 - 0.5f) * width
                val x1 = (u1 - 0.5f) * width
                val curve0 = sin(u0 * PI.toFloat() * 1.4f + idx) * 8f
                val curve1 = sin(u1 * PI.toFloat() * 1.4f + idx) * 8f
                val z0 = zBase + curve0
                val z1 = zBase + curve1

                pushUvVert(verts, x0, yBase, z0, u0, 0f)
                pushUvVert(verts, x0, yBase + height, z0, u0, 1f)
                pushUvVert(verts, x1, yBase + height, z1, u1, 1f)
                pushUvVert(verts, x0, yBase, z0, u0, 0f)
                pushUvVert(verts, x1, yBase + height, z1, u1, 1f)
                pushUvVert(verts, x1, yBase, z1, u1, 0f)
            }
        }
        return toMesh(verts, 5)
    }

    private fun buildSunbeams(): FloatMesh {
        val verts = ArrayList<Float>()
        val shafts = listOf(
            Triple(-7f, -18f, 4.2f),
            Triple(2f, -22f, 5.2f),
            Triple(9f, -16f, 3.8f),
            Triple(-14f, -24f, 4.5f),
        )
        shafts.forEach { (cx, cz, w) ->
            val dx = 6.5f
            pushUvVert(verts, cx - w * 0.5f, 0f, cz, 0f, 0f)
            pushUvVert(verts, cx + dx - w * 0.8f, 22f, cz, 0f, 1f)
            pushUvVert(verts, cx + dx + w * 0.8f, 22f, cz, 1f, 1f)
            pushUvVert(verts, cx - w * 0.5f, 0f, cz, 0f, 0f)
            pushUvVert(verts, cx + dx + w * 0.8f, 22f, cz, 1f, 1f)
            pushUvVert(verts, cx + w * 0.5f, 0f, cz, 1f, 0f)
        }
        return toMesh(verts, 5)
    }

    private fun buildParticles(scene: SanctuaryScene, rng: Random): FloatMesh {
        val count = when (scene) {
            SanctuaryScene.ZEN_GARDEN -> 115
            SanctuaryScene.SNOWY_CABIN -> 185
            SanctuaryScene.COSMIC_NEBULA -> 170
            SanctuaryScene.LOTUS_LAGOON -> 125
            SanctuaryScene.STARLIGHT_OCEAN -> 140
            SanctuaryScene.PINE_FOREST -> 125
            SanctuaryScene.DAWN_VILLAGE -> 130
            SanctuaryScene.HIMALAYAN_PEAK -> 120
            else -> 105
        }
        val verts = ArrayList<Float>(count * 4)
        repeat(count) {
            val spreadX = 36f
            val x = (rng.nextFloat() - 0.5f) * spreadX
            val z = -1f - rng.nextFloat() * 34f
            val y = when (scene) {
                SanctuaryScene.STARLIGHT_OCEAN -> 0.6f + rng.nextFloat() * 4.5f
                SanctuaryScene.LOTUS_LAGOON -> 0.5f + rng.nextFloat() * 4.2f
                else -> 0.8f + rng.nextFloat() * 12f
            }
            verts.add(x); verts.add(y); verts.add(z); verts.add(rng.nextFloat())
        }
        return toMesh(verts, 4)
    }

    private fun buildRainLines(rng: Random): FloatMesh {
        val count = 180
        val verts = ArrayList<Float>(count * 10)
        repeat(count) {
            val x = (rng.nextFloat() - 0.5f) * 32f
            val z = 2f - rng.nextFloat() * 30f
            val phase = rng.nextFloat()
            verts.add(x); verts.add(0f); verts.add(z); verts.add(phase); verts.add(0f)
            verts.add(x); verts.add(0f); verts.add(z); verts.add(phase); verts.add(1f)
        }
        return toMesh(verts, 5)
    }

    private fun pushUvVert(out: MutableList<Float>, x: Float, y: Float, z: Float, u: Float, v: Float) {
        out.add(x); out.add(y); out.add(z); out.add(u); out.add(v)
    }

    private fun spherePt(r: Float, phi: Float, theta: Float): Vec3 = Vec3(
        x = r * sin(phi) * cos(theta),
        y = r * cos(phi),
        z = r * sin(phi) * sin(theta),
    )

    private fun push3(out: MutableList<Float>, v: Vec3) {
        out.add(v.x); out.add(v.y); out.add(v.z)
    }

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun toMesh(data: List<Float>, stride: Int): FloatMesh {
        val bb = ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder())
        val fb = bb.asFloatBuffer()
        for (i in data.indices) fb.put(data[i])
        fb.position(0)
        return FloatMesh(fb, data.size / stride, stride)
    }
}
