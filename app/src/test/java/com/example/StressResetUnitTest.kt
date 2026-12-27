package com.example

import com.example.data.BreathingPattern
import com.example.data.SanctuaryScene
import com.example.engine.MixerLayer
import com.example.engine.PranaFrequency
import com.example.engine.PranaResonancePhase
import com.example.engine.ScenePalettes
import com.example.engine.WorldGeometryBuilder
import com.example.engine.classifyPranaResonance
import com.example.engine.computeSleepFadeGain
import com.example.engine.cymaticWaveRadius
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StressResetUnitTest {

    @Test
    fun allTwelveScenesHaveUniqueIdsAndValidPalettes() {
        assertEquals(12, SanctuaryScene.entries.size)
        val ids = SanctuaryScene.entries.map { it.id }.toSet()
        assertEquals(12, ids.size)

        SanctuaryScene.entries.forEach { scene ->
            val p = ScenePalettes.forScene(scene)
            assertTrue("Fog density must be positive for $scene", p.fogDensity > 0f && p.fogDensity.isFinite())
            assertTrue("Wave height must be valid for $scene", p.waveHeight >= 0f && p.waveHeight.isFinite())
            assertTrue("Water alpha must be in 0..1 for $scene", p.waterAlpha in 0f..1f)
            assertTrue("Particle size must be positive for $scene", p.particleSize > 0f)
            assertTrue("Sun size must be positive for $scene", p.sunSize > 0f)
        }
    }

    @Test
    fun skyDomeAndStarsContainFiniteVertices() {
        val sky = WorldGeometryBuilder.buildSkyDome()
        assertTrue("Sky dome should have triangles", sky.vertexCount > 500)
        assertEquals(0, sky.vertexCount % 3)
        assertAllFinite(sky.buffer.duplicate())

        val stars = WorldGeometryBuilder.buildStars(220)
        assertEquals(220, stars.vertexCount)
        assertAllFinite(stars.buffer.duplicate())
    }

    @Test
    fun allTen3DWorldsBuildValidFiniteGeometry() {
        SanctuaryScene.entries.forEach { scene ->
            val meshes = WorldGeometryBuilder.buildScene(scene)
            assertTrue("${scene.id} worldMesh should not be empty", meshes.worldMesh.vertexCount > 1000)
            assertEquals("${scene.id} worldMesh stride", 10, meshes.worldMesh.strideFloats)
            assertEquals("${scene.id} worldMesh multiple of 3", 0, meshes.worldMesh.vertexCount % 3)
            assertAllFinite(meshes.worldMesh.buffer.duplicate())

            assertTrue("${scene.id} waterMesh should not be empty", meshes.waterMesh.vertexCount > 500)
            assertAllFinite(meshes.waterMesh.buffer.duplicate())

            assertTrue("${scene.id} particleMesh should not be empty", meshes.particleMesh.vertexCount >= 100)
            assertAllFinite(meshes.particleMesh.buffer.duplicate())

            when (scene) {
                SanctuaryScene.AURORA_FJORD -> {
                    assertNotNull("Aurora ribbon missing", meshes.ribbonMesh)
                    assertEquals(0, meshes.ribbonMode)
                    assertAllFinite(meshes.ribbonMesh!!.buffer.duplicate())
                }
                SanctuaryScene.PINE_FOREST, SanctuaryScene.DAWN_VILLAGE -> {
                    assertNotNull("Sunbeams ribbon missing for $scene", meshes.ribbonMesh)
                    assertEquals(1, meshes.ribbonMode)
                    assertAllFinite(meshes.ribbonMesh!!.buffer.duplicate())
                }
                SanctuaryScene.COSMIC_NEBULA -> {
                    assertNotNull("Cosmic nebula ribbon missing", meshes.ribbonMesh)
                    assertEquals(2, meshes.ribbonMode)
                    assertAllFinite(meshes.ribbonMesh!!.buffer.duplicate())
                }
                else -> assertNull("Unexpected ribbon on $scene", meshes.ribbonMesh)
            }

            if (scene == SanctuaryScene.ZEN_GARDEN) {
                val rain = meshes.rainMesh
                assertNotNull("Zen garden rain missing", rain)
                assertTrue(rain!!.vertexCount >= 200)
                assertAllFinite(rain.buffer.duplicate())
            } else {
                assertNull("Unexpected rain on $scene", meshes.rainMesh)
            }
        }
    }

    @Test
    fun stressRecommendationsCoverFullScale() {
        val scenes = (1..10).map { SanctuaryScene.recommendedForStress(it) }
        assertEquals(SanctuaryScene.SNOWY_CABIN, SanctuaryScene.recommendedForStress(10))
        assertEquals(SanctuaryScene.SNOWY_CABIN, SanctuaryScene.recommendedForStress(9))
        assertEquals(SanctuaryScene.RIVERSIDE, SanctuaryScene.recommendedForStress(8))
        assertEquals(SanctuaryScene.ZEN_GARDEN, SanctuaryScene.recommendedForStress(7))
        assertEquals(SanctuaryScene.LOTUS_LAGOON, SanctuaryScene.recommendedForStress(6))
        assertEquals(SanctuaryScene.AURORA_FJORD, SanctuaryScene.recommendedForStress(5))
        assertEquals(SanctuaryScene.PINE_FOREST, SanctuaryScene.recommendedForStress(4))
        assertEquals(SanctuaryScene.SUNSET_DESERT, SanctuaryScene.recommendedForStress(3))
        assertEquals(SanctuaryScene.GOLDEN_MOUNTAIN, SanctuaryScene.recommendedForStress(2))
        assertEquals(SanctuaryScene.COSMIC_NEBULA, SanctuaryScene.recommendedForStress(1))
        assertTrue(scenes.toSet().size >= 9)
    }

    @Test
    fun breathingPatternsHaveValidDurations() {
        BreathingPattern.entries.forEach { p ->
            assertTrue(p.inhaleSec > 0)
            assertTrue(p.exhaleSec > 0)
            assertTrue(p.holdAfterInhaleSec >= 0)
            assertTrue(p.holdAfterExhaleSec >= 0)
        }
        assertEquals(16, BreathingPattern.BOX.let { it.inhaleSec + it.holdAfterInhaleSec + it.exhaleSec + it.holdAfterExhaleSec })
        assertEquals(19, BreathingPattern.RELAX_478.let { it.inhaleSec + it.holdAfterInhaleSec + it.exhaleSec + it.holdAfterExhaleSec })
        assertEquals(10, BreathingPattern.COHERENT.let { it.inhaleSec + it.holdAfterInhaleSec + it.exhaleSec + it.holdAfterExhaleSec })
    }

    @Test
    fun sceneFallbackHandlesUnknownId() {
        assertEquals(SanctuaryScene.RIVERSIDE, SanctuaryScene.fromId("unknown_xyz"))
        assertEquals(SanctuaryScene.RIVERSIDE, SanctuaryScene.fromId(null))
        assertFalse(SanctuaryScene.RIVERSIDE.isAddedScene)
        assertTrue(SanctuaryScene.COSMIC_NEBULA.isAddedScene)
        assertTrue(SanctuaryScene.DAWN_VILLAGE.isAddedScene)
        assertTrue(SanctuaryScene.HIMALAYAN_PEAK.isAddedScene)
    }

    @Test
    fun soaringBirdWingMeshesAreFiniteAndValid() {
        val (left, right) = WorldGeometryBuilder.buildBirdWingMesh()
        assertEquals(6, left.vertexCount)
        assertEquals(6, right.vertexCount)
        assertEquals(10, left.strideFloats)
        assertEquals(10, right.strideFloats)
        assertAllFinite(left.buffer.duplicate())
        assertAllFinite(right.buffer.duplicate())
    }

    @Test
    fun pranaResonanceAndCymaticMathStayValid() {
        assertEquals(PranaResonancePhase.READY, classifyPranaResonance(0.05f, false))
        assertEquals(PranaResonancePhase.GENTLE_FLOW, classifyPranaResonance(0.25f, false))
        assertEquals(PranaResonancePhase.DEEP_EXHALE, classifyPranaResonance(0.68f, false))
        assertEquals(PranaResonancePhase.OM_RESONANCE, classifyPranaResonance(0.32f, true))

        var freq = PranaFrequency.HZ_432
        freq = freq.next()
        assertEquals(PranaFrequency.HZ_528, freq)
        freq = freq.next()
        assertEquals(PranaFrequency.OM_136, freq)
        freq = freq.next()
        assertEquals(PranaFrequency.HZ_432, freq)

        val r = cymaticWaveRadius(120f, 0.7f, 1.4f, 8, 0.65f, 0.3f)
        assertTrue("Cymatic radius must be finite and positive", r.isFinite() && r > 40f)
    }

    @Test
    fun dreamMixerSleepFadeAndLayerIndicesAreValid() {
        assertEquals(6, MixerLayer.entries.size)
        assertEquals((0..5).toList(), MixerLayer.entries.map { it.index })
        assertEquals(1f, computeSleepFadeGain(null), 0.001f)
        assertEquals(1f, computeSleepFadeGain(120), 0.001f)
        assertEquals(0.5f, computeSleepFadeGain(15), 0.001f)
        assertEquals(0f, computeSleepFadeGain(0), 0.001f)
    }

    private fun assertAllFinite(buffer: java.nio.FloatBuffer) {
        buffer.rewind()
        var idx = 0
        while (buffer.hasRemaining()) {
            val v = buffer.get()
            assertTrue("Non-finite float at index $idx: $v", v.isFinite())
            idx++
        }
    }
}
