package com.example.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.SanctuaryScene
import java.util.EnumMap
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

class NatureGLRenderer : GLSurfaceView.Renderer {

    private lateinit var skyProgram: SkyProgram
    private lateinit var worldProgram: WorldProgram
    private lateinit var waterProgram: WaterProgram
    private lateinit var ribbonProgram: RibbonProgram
    private lateinit var particleProgram: ParticleProgram
    private lateinit var rainProgram: RainProgram

    private lateinit var skyMesh: FloatMesh
    private lateinit var starMesh: FloatMesh
    private lateinit var birdLeftWing: FloatMesh
    private lateinit var birdRightWing: FloatMesh
    private val sceneMeshes = EnumMap<SanctuaryScene, SceneMeshes>(SanctuaryScene::class.java)

    // Reusable matrices & uniform scratch arrays (zero GC inside onDrawFrame!)
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val birdModelMatrix = FloatArray(16)
    private val birdMvpMatrix = FloatArray(16)
    private val tmp3 = FloatArray(3)

    // Thread-safe state controlled by UI / ViewModel / Sensors
    @Volatile var targetScene: SanctuaryScene = SanctuaryScene.RIVERSIDE
    @Volatile var stressLevel: Int = 7
    @Volatile var vrSplitEnabled: Boolean = false
    @Volatile var motionActive: Boolean = false
    @Volatile var breathPulse: Float = 0f // 0..1 gentle inhale-to-exhale glow/FOV pulse

    // Camera state
    @Volatile private var targetDragYaw: Float = 0f
    @Volatile private var targetDragPitch: Float = -0.05f
    @Volatile private var gyroYaw: Float = 0f
    @Volatile private var gyroPitch: Float = 0f

    private var smoothYaw: Float = 0f
    private var smoothPitch: Float = -0.05f
    private var smoothStress: Float = 7f
    private var autoDriftPhase: Float = 0f
    private var lastTouchTimeSec: Float = -10f

    private var currentScene: SanctuaryScene = SanctuaryScene.RIVERSIDE
    private var fadeAlpha: Float = 0f // 0 = clear, 1 = brief transition veil
    private var simTime: Float = 0f
    private var lastFrameNanos: Long = 0L

    private var viewWidth: Int = 1
    private var viewHeight: Int = 1

    fun addTouchDrag(dxRad: Float, dyRad: Float) {
        targetDragYaw += dxRad
        targetDragPitch = (targetDragPitch + dyRad).coerceIn(-0.42f, 0.72f)
        lastTouchTimeSec = simTime
    }

    fun updateMotionAngles(yawRad: Float, pitchRad: Float) {
        gyroYaw = yawRad
        gyroPitch = pitchRad.coerceIn(-0.52f, 0.78f)
    }

    fun recenterCamera() {
        targetDragYaw = 0f
        targetDragPitch = -0.05f
        lastTouchTimeSec = simTime
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.03f, 0.06f, 0.09f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glDisable(GLES20.GL_CULL_FACE) // Ensures ribbons, cones & terrain never vanish

        skyProgram = SkyProgram()
        worldProgram = WorldProgram()
        waterProgram = WaterProgram()
        ribbonProgram = RibbonProgram()
        particleProgram = ParticleProgram()
        rainProgram = RainProgram()

        android.util.Log.i(
            "StressResetGL",
            "Programs ready -> sky=${skyProgram.handle} world=${worldProgram.handle} " +
                "water=${waterProgram.handle} ribbon=${ribbonProgram.handle} " +
                "particle=${particleProgram.handle} rain=${rainProgram.handle}"
        )

        skyMesh = WorldGeometryBuilder.buildSkyDome()
        starMesh = WorldGeometryBuilder.buildStars(220)
        val (lw, rw) = WorldGeometryBuilder.buildBirdWingMesh()
        birdLeftWing = lw
        birdRightWing = rw

        // Pre-build initial scene immediately for crisp first frame
        currentScene = targetScene
        sceneMeshes[currentScene] = WorldGeometryBuilder.buildScene(currentScene)
        lastFrameNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewWidth = width.coerceAtLeast(1)
        viewHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNanos = now
        simTime += dt

        // Smooth scene transition veil
        if (currentScene != targetScene) {
            fadeAlpha = (fadeAlpha + dt * 2.8f).coerceAtMost(1f)
            if (fadeAlpha >= 0.99f) {
                currentScene = targetScene
                if (!sceneMeshes.containsKey(currentScene)) {
                    sceneMeshes[currentScene] = WorldGeometryBuilder.buildScene(currentScene)
                }
            }
        } else if (fadeAlpha > 0f) {
            fadeAlpha = (fadeAlpha - dt * 2.0f).coerceAtLeast(0f)
        }

        // Smooth stress interpolation
        smoothStress += (stressLevel.toFloat() - smoothStress) * (dt * 3.5f).coerceAtMost(1f)
        val stressNorm = ((smoothStress - 1f) / 9f).coerceIn(0f, 1f)

        // Gentle idle auto-drift when user hasn't dragged recently and motion is off
        if (!motionActive && (simTime - lastTouchTimeSec) > 3.5f) {
            autoDriftPhase += dt * (0.09f + stressNorm * 0.05f)
        }
        val driftYaw = if (!motionActive) sin(autoDriftPhase) * 0.34f else 0f
        val desiredYaw = targetDragYaw + driftYaw + (if (motionActive) gyroYaw else 0f)
        val desiredPitch = (targetDragPitch + (if (motionActive) gyroPitch else 0f))
            .coerceIn(-0.42f, 0.72f)

        val camLerp = (dt * 5.2f).coerceAtMost(1f)
        smoothYaw += (desiredYaw - smoothYaw) * camLerp
        smoothPitch += (desiredPitch - smoothPitch) * camLerp

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val palette = ScenePalettes.forScene(currentScene)
        val meshes = sceneMeshes[currentScene] ?: return

        val eyeY = when (currentScene) {
            SanctuaryScene.STARLIGHT_OCEAN -> 3.6f
            SanctuaryScene.ZEN_GARDEN -> 3.4f
            SanctuaryScene.AURORA_FJORD -> 4.4f
            SanctuaryScene.GOLDEN_MOUNTAIN -> 4.5f
            SanctuaryScene.PINE_FOREST -> 3.8f
            SanctuaryScene.RIVERSIDE -> 3.9f
            SanctuaryScene.SUNSET_DESERT -> 4.1f
            SanctuaryScene.LOTUS_LAGOON -> 3.1f
            SanctuaryScene.SNOWY_CABIN -> 3.6f
            SanctuaryScene.COSMIC_NEBULA -> 3.9f
            SanctuaryScene.DAWN_VILLAGE -> 3.7f
            SanctuaryScene.HIMALAYAN_PEAK -> 4.6f
        }
        val eyeZ = when (currentScene) {
            SanctuaryScene.ZEN_GARDEN -> 3.2f
            SanctuaryScene.LOTUS_LAGOON -> 3.0f
            SanctuaryScene.SNOWY_CABIN -> 2.8f
            SanctuaryScene.DAWN_VILLAGE -> 3.5f
            else -> 5.8f
        }

        if (vrSplitEnabled) {
            val halfW = viewWidth / 2
            val ipdOffset = 0.06f
            // Left eye
            GLES20.glViewport(0, 0, halfW, viewHeight)
            renderEye(halfW, viewHeight, -ipdOffset, eyeY, eyeZ, palette, meshes, stressNorm)
            // Right eye
            GLES20.glViewport(halfW, 0, viewWidth - halfW, viewHeight)
            renderEye(viewWidth - halfW, viewHeight, ipdOffset, eyeY, eyeZ, palette, meshes, stressNorm)
            GLES20.glViewport(0, 0, viewWidth, viewHeight)
        } else {
            GLES20.glViewport(0, 0, viewWidth, viewHeight)
            renderEye(viewWidth, viewHeight, 0f, eyeY, eyeZ, palette, meshes, stressNorm)
        }
    }

    private fun renderEye(
        width: Int,
        height: Int,
        eyeOffsetX: Float,
        eyeY: Float,
        eyeZ: Float,
        palette: NatureScenePalette,
        meshes: SceneMeshes,
        stressNorm: Float,
    ) {
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        val fov = (58f - breathPulse * 2.4f) // gentle calm inhale zoom
        Matrix.perspectiveM(projMatrix, 0, fov, aspect, 0.25f, 180f)

        val cosPitch = cos(smoothPitch)
        val lookDirX = sin(smoothYaw) * cosPitch
        val lookDirY = sin(smoothPitch)
        val lookDirZ = -cos(smoothYaw) * cosPitch

        // Stereo eye offset perpendicular to view direction
        val rightX = cos(smoothYaw)
        val rightZ = sin(smoothYaw)
        val camX = rightX * eyeOffsetX
        val camY = eyeY + sin(simTime * 0.45f) * 0.05f
        val camZ = eyeZ + rightZ * eyeOffsetX

        Matrix.setLookAtM(
            viewMatrix, 0,
            camX, camY, camZ,
            camX + lookDirX, camY + lookDirY, camZ + lookDirZ,
            0f, 1f, 0f,
        )
        Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val fogDensity = palette.fogDensity * (0.85f + stressNorm * 0.42f) * (1f + fadeAlpha * 1.4f)
        val waveSpeed = 0.55f + stressNorm * 1.15f
        val windAmp = 0.14f + stressNorm * 0.48f

        // 1. Sky Dome
        GLES20.glDepthMask(false)
        if (skyProgram.handle != 0) {
            GLES20.glUseProgram(skyProgram.handle)
            GLES20.glUniformMatrix4fv(skyProgram.uMVP, 1, false, mvpMatrix, 0)
            setVec3(skyProgram.uZenith, palette.skyZenith)
            setVec3(skyProgram.uMid, palette.skyMid)
            setVec3(skyProgram.uHorizon, palette.skyHorizon)
            GLES20.glUniform3f(skyProgram.uSunDir, palette.sunDir.x, palette.sunDir.y, palette.sunDir.z)
            setVec3(skyProgram.uSunColor, palette.sunColor)
            GLES20.glUniform1f(skyProgram.uSunSize, palette.sunSize)
            GLES20.glUniform1f(skyProgram.uTime, simTime)
            GLES20.glUniform1f(skyProgram.uGlowBoost, breathPulse)

            skyMesh.buffer.position(0)
            GLES20.glEnableVertexAttribArray(skyProgram.aPos)
            GLES20.glVertexAttribPointer(skyProgram.aPos, 3, GLES20.GL_FLOAT, false, 12, skyMesh.buffer)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, skyMesh.vertexCount)
            GLES20.glDisableVertexAttribArray(skyProgram.aPos)
        }

        // 2. Twinkling Stars
        if (palette.starAlpha > 0.01f && particleProgram.handle != 0) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
            GLES20.glUseProgram(particleProgram.handle)
            GLES20.glUniformMatrix4fv(particleProgram.uMVP, 1, false, mvpMatrix, 0)
            GLES20.glUniform1f(particleProgram.uTime, simTime)
            GLES20.glUniform3f(particleProgram.uColor, 0.92f, 0.96f, 1.0f)
            GLES20.glUniform1f(particleProgram.uAlpha, palette.starAlpha * (1f - fadeAlpha))
            GLES20.glUniform1f(particleProgram.uPointSize, 4.8f)
            GLES20.glUniform1f(particleProgram.uSpeed, 1f)
            GLES20.glUniform1f(particleProgram.uDriftMode, 1f)
            drawParticles(starMesh)
            GLES20.glDisable(GLES20.GL_BLEND)
        }

        // 3. Aurora / Cosmic Nebula Curtains (behind terrain peaks)
        if (meshes.ribbonMesh != null && meshes.ribbonMode != 1 && ribbonProgram.handle != 0) {
            drawRibbons(meshes.ribbonMesh, mode = meshes.ribbonMode)
        }
        GLES20.glDepthMask(true)

        // 4. Opaque 3D Terrain, Trees, Rocks & Lantern
        if (worldProgram.handle != 0) {
            GLES20.glUseProgram(worldProgram.handle)
            GLES20.glUniformMatrix4fv(worldProgram.uMVP, 1, false, mvpMatrix, 0)
            GLES20.glUniform3f(worldProgram.uCamPos, camX, camY, camZ)
            GLES20.glUniform3f(worldProgram.uLightDir, palette.sunDir.x, palette.sunDir.y, palette.sunDir.z)
            setVec3(worldProgram.uLightColor, palette.lightColor)
            setVec3(worldProgram.uAmbient, palette.ambientLight)
            setVec3(worldProgram.uFogColor, palette.fogColor)
            GLES20.glUniform1f(worldProgram.uFogDensity, fogDensity)
            GLES20.glUniform1f(worldProgram.uTime, simTime)
            GLES20.glUniform1f(worldProgram.uWindAmp, windAmp)
            GLES20.glUniform1f(worldProgram.uLanternEnabled, if (palette.hasLantern) 1f else 0f)
            GLES20.glUniform3f(
                worldProgram.uLanternPos,
                meshes.lanternPos.x, meshes.lanternPos.y, meshes.lanternPos.z
            )

            val strideBytes = meshes.worldMesh.strideFloats * 4
            meshes.worldMesh.buffer.position(0)
            GLES20.glEnableVertexAttribArray(worldProgram.aPos)
            GLES20.glVertexAttribPointer(worldProgram.aPos, 3, GLES20.GL_FLOAT, false, strideBytes, meshes.worldMesh.buffer)

            meshes.worldMesh.buffer.position(3)
            GLES20.glEnableVertexAttribArray(worldProgram.aNormal)
            GLES20.glVertexAttribPointer(worldProgram.aNormal, 3, GLES20.GL_FLOAT, false, strideBytes, meshes.worldMesh.buffer)

            meshes.worldMesh.buffer.position(6)
            GLES20.glEnableVertexAttribArray(worldProgram.aColor)
            GLES20.glVertexAttribPointer(worldProgram.aColor, 3, GLES20.GL_FLOAT, false, strideBytes, meshes.worldMesh.buffer)

            meshes.worldMesh.buffer.position(9)
            GLES20.glEnableVertexAttribArray(worldProgram.aSway)
            GLES20.glVertexAttribPointer(worldProgram.aSway, 1, GLES20.GL_FLOAT, false, strideBytes, meshes.worldMesh.buffer)

            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, meshes.worldMesh.vertexCount)

            GLES20.glDisableVertexAttribArray(worldProgram.aPos)
            GLES20.glDisableVertexAttribArray(worldProgram.aNormal)
            GLES20.glDisableVertexAttribArray(worldProgram.aColor)
            GLES20.glDisableVertexAttribArray(worldProgram.aSway)

            // 4b. Animated 3D Soaring Birds in Dawn/Daytime/Mountain Sanctuaries
            val birdCount = when (currentScene) {
                SanctuaryScene.DAWN_VILLAGE -> 9
                SanctuaryScene.HIMALAYAN_PEAK -> 6
                SanctuaryScene.GOLDEN_MOUNTAIN, SanctuaryScene.RIVERSIDE -> 5
                SanctuaryScene.PINE_FOREST -> 4
                else -> 0
            }
            if (birdCount > 0) {
                drawSoaringBirds(birdCount, stressNorm)
            }
        }

        // 5. Animated Reflective Water
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        if (waterProgram.handle != 0) {
            GLES20.glUseProgram(waterProgram.handle)
            GLES20.glUniformMatrix4fv(waterProgram.uMVP, 1, false, mvpMatrix, 0)
            GLES20.glUniform3f(waterProgram.uCamPos, camX, camY, camZ)
            GLES20.glUniform1f(waterProgram.uTime, simTime)
            GLES20.glUniform1f(waterProgram.uWaveHeight, palette.waveHeight * (0.72f + stressNorm * 0.72f))
            GLES20.glUniform1f(waterProgram.uWaveSpeed, waveSpeed)
            GLES20.glUniform1f(waterProgram.uWaterLevel, palette.waterLevel)
            setVec3(waterProgram.uDeepColor, palette.waterDeep)
            setVec3(waterProgram.uShallowColor, palette.waterShallow)
            setVec3(waterProgram.uSpecColor, palette.waterSpecColor)
            GLES20.glUniform3f(waterProgram.uSunDir, palette.sunDir.x, palette.sunDir.y, palette.sunDir.z)
            setVec3(waterProgram.uFogColor, palette.fogColor)
            GLES20.glUniform1f(waterProgram.uFogDensity, fogDensity)
            GLES20.glUniform1f(waterProgram.uWaterAlpha, palette.waterAlpha)
            GLES20.glUniform1f(waterProgram.uAuroraReflect, if (palette.hasAurora) 1f else 0f)
            GLES20.glUniform1f(waterProgram.uRainRipples, if (palette.hasRain) 1f else 0f)
            GLES20.glUniform1f(waterProgram.uBiolum, if (palette.hasBioluminescence) 1f else 0f)
            GLES20.glUniform3f(
                waterProgram.uLanternPos,
                meshes.lanternPos.x, meshes.lanternPos.y, meshes.lanternPos.z
            )

            meshes.waterMesh.buffer.position(0)
            GLES20.glEnableVertexAttribArray(waterProgram.aPos)
            GLES20.glVertexAttribPointer(waterProgram.aPos, 2, GLES20.GL_FLOAT, false, 8, meshes.waterMesh.buffer)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, meshes.waterMesh.vertexCount)
            GLES20.glDisableVertexAttribArray(waterProgram.aPos)
        }

        // 6. Volumetric Sunbeams (Pine Forest)
        if (meshes.ribbonMesh != null && meshes.ribbonMode == 1 && ribbonProgram.handle != 0) {
            drawRibbons(meshes.ribbonMesh, mode = 1)
        }

        // 7. Ambient Particles (mist, fireflies, petals, snowfall, bioluminescent sparkles)
        GLES20.glDepthMask(false)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        if (particleProgram.handle != 0) {
            GLES20.glUseProgram(particleProgram.handle)
            GLES20.glUniformMatrix4fv(particleProgram.uMVP, 1, false, mvpMatrix, 0)
            GLES20.glUniform1f(particleProgram.uTime, simTime)
            setVec3(particleProgram.uColor, palette.particleColor)
            GLES20.glUniform1f(
                particleProgram.uAlpha,
                palette.particleAlpha * (0.75f + breathPulse * 0.25f) * (1f - fadeAlpha)
            )
            GLES20.glUniform1f(particleProgram.uPointSize, palette.particleSize * (0.85f + stressNorm * 0.25f))
            GLES20.glUniform1f(particleProgram.uSpeed, 0.7f + stressNorm * 1.1f)
            GLES20.glUniform1f(
                particleProgram.uDriftMode,
                when {
                    currentScene == SanctuaryScene.ZEN_GARDEN -> 2f
                    palette.hasSnow -> 3f
                    else -> 0f
                }
            )
            drawParticles(meshes.particleMesh)
        }

        // 8. Gentle Rain Streaks (Zen Garden)
        if (meshes.rainMesh != null && rainProgram.handle != 0) {
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glUseProgram(rainProgram.handle)
            GLES20.glUniformMatrix4fv(rainProgram.uMVP, 1, false, mvpMatrix, 0)
            GLES20.glUniform1f(rainProgram.uTime, simTime)
            GLES20.glUniform1f(rainProgram.uSpeed, 0.75f + stressNorm * 0.7f)
            GLES20.glUniform1f(rainProgram.uAlpha, (0.24f + stressNorm * 0.14f) * (1f - fadeAlpha))
            GLES20.glLineWidth(1.5f)
            meshes.rainMesh.buffer.position(0)
            GLES20.glEnableVertexAttribArray(rainProgram.aPos)
            GLES20.glVertexAttribPointer(rainProgram.aPos, 3, GLES20.GL_FLOAT, false, 20, meshes.rainMesh.buffer)
            meshes.rainMesh.buffer.position(3)
            GLES20.glEnableVertexAttribArray(rainProgram.aSeed)
            GLES20.glVertexAttribPointer(rainProgram.aSeed, 2, GLES20.GL_FLOAT, false, 20, meshes.rainMesh.buffer)
            GLES20.glDrawArrays(GLES20.GL_LINES, 0, meshes.rainMesh.vertexCount)
            GLES20.glDisableVertexAttribArray(rainProgram.aPos)
            GLES20.glDisableVertexAttribArray(rainProgram.aSeed)
        }

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawRibbons(mesh: FloatMesh, mode: Int) {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(ribbonProgram.handle)
        GLES20.glUniformMatrix4fv(ribbonProgram.uMVP, 1, false, mvpMatrix, 0)
        GLES20.glUniform1f(ribbonProgram.uTime, simTime)
        GLES20.glUniform1f(ribbonProgram.uMode, mode.toFloat())

        mesh.buffer.position(0)
        GLES20.glEnableVertexAttribArray(ribbonProgram.aPos)
        GLES20.glVertexAttribPointer(ribbonProgram.aPos, 3, GLES20.GL_FLOAT, false, 20, mesh.buffer)
        mesh.buffer.position(3)
        GLES20.glEnableVertexAttribArray(ribbonProgram.aUv)
        GLES20.glVertexAttribPointer(ribbonProgram.aUv, 2, GLES20.GL_FLOAT, false, 20, mesh.buffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
        GLES20.glDisableVertexAttribArray(ribbonProgram.aPos)
        GLES20.glDisableVertexAttribArray(ribbonProgram.aUv)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawParticles(mesh: FloatMesh) {
        mesh.buffer.position(0)
        GLES20.glEnableVertexAttribArray(particleProgram.aPos)
        GLES20.glVertexAttribPointer(particleProgram.aPos, 3, GLES20.GL_FLOAT, false, 16, mesh.buffer)
        mesh.buffer.position(3)
        GLES20.glEnableVertexAttribArray(particleProgram.aSeed)
        GLES20.glVertexAttribPointer(particleProgram.aSeed, 1, GLES20.GL_FLOAT, false, 16, mesh.buffer)
        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, mesh.vertexCount)
        GLES20.glDisableVertexAttribArray(particleProgram.aPos)
        GLES20.glDisableVertexAttribArray(particleProgram.aSeed)
    }

    private fun drawSoaringBirds(count: Int, stressNorm: Float) {
        val strideBytes = birdLeftWing.strideFloats * 4
        val speedScale = 0.22f + stressNorm * 0.08f
        GLES20.glUniform1f(worldProgram.uWindAmp, 0f)
        GLES20.glUniform1f(worldProgram.uLanternEnabled, 0f)

        for (i in 0 until count) {
            val phase = i * 1.18f
            val orbitRadius = 18f + (i % 4) * 7.5f
            val angle = simTime * (speedScale - (i % 3) * 0.03f) + phase
            val bx = cos(angle) * orbitRadius
            val bz = sin(angle) * orbitRadius - 22f
            val by = (if (currentScene == SanctuaryScene.HIMALAYAN_PEAK) 14f else 10.5f) +
                (i % 3) * 2.4f + sin(simTime * 0.7f + phase) * 0.9f
            val headingDeg = Math.toDegrees((-angle + Math.PI * 0.5).toDouble()).toFloat()
            val flapDeg = sin(simTime * (4.6f + (i % 3) * 0.6f) + phase * 2f) * 32f
            val scale = if (currentScene == SanctuaryScene.HIMALAYAN_PEAK) 0.78f + (i % 2) * 0.25f else 0.58f + (i % 3) * 0.14f

            // Left wing
            drawBirdWing(birdLeftWing, strideBytes, bx, by, bz, headingDeg, flapDeg, scale)
            // Right wing (opposite roll angle)
            drawBirdWing(birdRightWing, strideBytes, bx, by, bz, headingDeg, -flapDeg, scale)
        }
    }

    private fun drawBirdWing(
        mesh: FloatMesh,
        strideBytes: Int,
        bx: Float,
        by: Float,
        bz: Float,
        headingDeg: Float,
        flapDeg: Float,
        scale: Float,
    ) {
        Matrix.setIdentityM(birdModelMatrix, 0)
        Matrix.translateM(birdModelMatrix, 0, bx, by, bz)
        Matrix.rotateM(birdModelMatrix, 0, headingDeg, 0f, 1f, 0f)
        Matrix.rotateM(birdModelMatrix, 0, flapDeg, 0f, 0f, 1f)
        Matrix.scaleM(birdModelMatrix, 0, scale, scale, scale)
        Matrix.multiplyMM(birdMvpMatrix, 0, mvpMatrix, 0, birdModelMatrix, 0)
        GLES20.glUniformMatrix4fv(worldProgram.uMVP, 1, false, birdMvpMatrix, 0)

        mesh.buffer.position(0)
        GLES20.glEnableVertexAttribArray(worldProgram.aPos)
        GLES20.glVertexAttribPointer(worldProgram.aPos, 3, GLES20.GL_FLOAT, false, strideBytes, mesh.buffer)
        mesh.buffer.position(3)
        GLES20.glEnableVertexAttribArray(worldProgram.aNormal)
        GLES20.glVertexAttribPointer(worldProgram.aNormal, 3, GLES20.GL_FLOAT, false, strideBytes, mesh.buffer)
        mesh.buffer.position(6)
        GLES20.glEnableVertexAttribArray(worldProgram.aColor)
        GLES20.glVertexAttribPointer(worldProgram.aColor, 3, GLES20.GL_FLOAT, false, strideBytes, mesh.buffer)
        mesh.buffer.position(9)
        GLES20.glEnableVertexAttribArray(worldProgram.aSway)
        GLES20.glVertexAttribPointer(worldProgram.aSway, 1, GLES20.GL_FLOAT, false, strideBytes, mesh.buffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
        GLES20.glDisableVertexAttribArray(worldProgram.aPos)
        GLES20.glDisableVertexAttribArray(worldProgram.aNormal)
        GLES20.glDisableVertexAttribArray(worldProgram.aColor)
        GLES20.glDisableVertexAttribArray(worldProgram.aSway)
    }

    private fun setVec3(loc: Int, color: RGB) {
        color.toArray(tmp3)
        GLES20.glUniform3f(loc, tmp3[0], tmp3[1], tmp3[2])
    }
}
