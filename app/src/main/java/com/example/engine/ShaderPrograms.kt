package com.example.engine

import android.opengl.GLES20
import android.util.Log

object GlUtils {
    private const val TAG = "StressResetGL"

    fun createProgram(vertexSrc: String, fragmentSrc: String, name: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc, "$name.vs")
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc, "$name.fs")
        if (vs == 0 || fs == 0) return 0

        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)

        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            Log.e(TAG, "Program link error ($name): ${GLES20.glGetProgramInfoLog(program)}")
            GLES20.glDeleteProgram(program)
            return 0
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        return program
    }

    private fun compileShader(type: Int, src: String, label: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(TAG, "Shader compile error ($label): ${GLES20.glGetShaderInfoLog(shader)}")
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }
}

class SkyProgram {
    val handle = GlUtils.createProgram(VS, FS, "Sky")
    val aPos = GLES20.glGetAttribLocation(handle, "aPos")
    val uMVP = GLES20.glGetUniformLocation(handle, "uMVP")
    val uZenith = GLES20.glGetUniformLocation(handle, "uZenith")
    val uMid = GLES20.glGetUniformLocation(handle, "uMid")
    val uHorizon = GLES20.glGetUniformLocation(handle, "uHorizon")
    val uSunDir = GLES20.glGetUniformLocation(handle, "uSunDir")
    val uSunColor = GLES20.glGetUniformLocation(handle, "uSunColor")
    val uSunSize = GLES20.glGetUniformLocation(handle, "uSunSize")
    val uTime = GLES20.glGetUniformLocation(handle, "uTime")
    val uGlowBoost = GLES20.glGetUniformLocation(handle, "uGlowBoost")

    companion object {
        private const val VS = """
            attribute vec3 aPos;
            uniform mat4 uMVP;
            varying vec3 vDir;
            void main() {
                vDir = normalize(aPos);
                gl_Position = uMVP * vec4(aPos, 1.0);
            }
        """

        private const val FS = """
            precision mediump float;
            varying vec3 vDir;
            uniform vec3 uZenith;
            uniform vec3 uMid;
            uniform vec3 uHorizon;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform float uSunSize;
            uniform float uTime;
            uniform float uGlowBoost;

            void main() {
                vec3 dir = normalize(vDir);
                float h = clamp(dir.y, 0.0, 1.0);
                vec3 col = mix(uHorizon, uMid, smoothstep(0.0, 0.28, h));
                col = mix(col, uZenith, smoothstep(0.22, 0.85, h));

                // Horizon mist band
                float haze = pow(max(1.0 - h, 0.0001), 5.0);
                col = mix(col, uHorizon * (1.06 + uGlowBoost * 0.12), haze * 0.45);

                // Sun / Moon disc & soft atmospheric halo
                float sunDot = max(dot(dir, normalize(uSunDir)), 0.0001);
                float haloWide = pow(sunDot, 10.0) * (0.28 + uGlowBoost * 0.12);
                float haloInner = pow(sunDot, 48.0) * 0.42;
                float discEdge = cos(uSunSize);
                float disc = smoothstep(discEdge - 0.008, discEdge + 0.004, sunDot);

                col += uSunColor * (haloWide + haloInner);
                col = mix(col, mix(uSunColor, vec3(1.0), 0.55), disc);

                // Subtle horizon glow opposite sun for depth
                float subHorizon = clamp(-dir.y * 3.0, 0.0, 1.0);
                col = mix(col, uHorizon * 0.45, subHorizon);

                gl_FragColor = vec4(col, 1.0);
            }
        """
    }
}

class WorldProgram {
    val handle = GlUtils.createProgram(VS, FS, "World")
    val aPos = GLES20.glGetAttribLocation(handle, "aPos")
    val aNormal = GLES20.glGetAttribLocation(handle, "aNormal")
    val aColor = GLES20.glGetAttribLocation(handle, "aColor")
    val aSway = GLES20.glGetAttribLocation(handle, "aSway")

    val uMVP = GLES20.glGetUniformLocation(handle, "uMVP")
    val uCamPos = GLES20.glGetUniformLocation(handle, "uCamPos")
    val uLightDir = GLES20.glGetUniformLocation(handle, "uLightDir")
    val uLightColor = GLES20.glGetUniformLocation(handle, "uLightColor")
    val uAmbient = GLES20.glGetUniformLocation(handle, "uAmbient")
    val uFogColor = GLES20.glGetUniformLocation(handle, "uFogColor")
    val uFogDensity = GLES20.glGetUniformLocation(handle, "uFogDensity")
    val uTime = GLES20.glGetUniformLocation(handle, "uTime")
    val uWindAmp = GLES20.glGetUniformLocation(handle, "uWindAmp")
    val uLanternEnabled = GLES20.glGetUniformLocation(handle, "uLanternEnabled")
    val uLanternPos = GLES20.glGetUniformLocation(handle, "uLanternPos")

    companion object {
        private const val VS = """
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec3 aColor;
            attribute float aSway;

            uniform mat4 uMVP;
            uniform mediump float uTime;
            uniform float uWindAmp;

            varying vec3 vNormal;
            varying vec3 vColor;
            varying vec3 vWorldPos;

            void main() {
                vec3 p = aPos;
                if (aSway > 0.001) {
                    float wave = sin(uTime * 1.35 + p.x * 0.35 + p.z * 0.28);
                    float flutter = cos(uTime * 2.1 + p.z * 0.42);
                    p.x += wave * aSway * uWindAmp;
                    p.z += flutter * aSway * uWindAmp * 0.65;
                }
                vWorldPos = p;
                vNormal = normalize(aNormal);
                vColor = aColor;
                gl_Position = uMVP * vec4(p, 1.0);
            }
        """

        private const val FS = """
            precision mediump float;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying vec3 vWorldPos;

            uniform vec3 uCamPos;
            uniform vec3 uLightDir;
            uniform vec3 uLightColor;
            uniform vec3 uAmbient;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uTime;
            uniform float uLanternEnabled;
            uniform vec3 uLanternPos;

            void main() {
                vec3 N = normalize(vNormal);
                vec3 L = normalize(uLightDir);
                vec3 V = normalize(uCamPos - vWorldPos);
                float ndotl = max(dot(N, L), 0.0);
                float wrap = clamp(dot(N, L) * 0.5 + 0.5, 0.0, 1.0);
                float rim = pow(max(1.0 - max(dot(N, V), 0.0), 0.0001), 3.0) * 0.35;

                // Hemisphere sky/ground soft fill + wrapped sunlight for rich 3D form
                float hemi = N.y * 0.5 + 0.5;
                vec3 ambient = uAmbient * (0.78 + 0.55 * hemi);
                vec3 lit = vColor * (ambient + uLightColor * (ndotl * 0.80 + wrap * 0.38))
                         + uLightColor * rim * 0.42;

                // Optional glowing stone lantern point light (Zen Garden)
                if (uLanternEnabled > 0.5) {
                    vec3 toLantern = uLanternPos - vWorldPos;
                    float d = length(toLantern);
                    float flicker = 0.92 + 0.08 * sin(uTime * 4.3 + sin(uTime * 1.7));
                    float atten = 1.0 / (1.0 + d * d * 0.032);
                    float lDot = max(dot(N, toLantern / max(d, 0.001)), 0.25);
                    lit += vec3(1.0, 0.70, 0.36) * atten * lDot * 1.95 * flicker;
                }

                // Exponential height-tinted atmospheric fog
                float dist = length(vWorldPos - uCamPos);
                float fogFactor = 1.0 - exp(-pow(max(dist * uFogDensity, 0.0001), 1.55));
                float heightFade = clamp(1.0 - vWorldPos.y * 0.025, 0.45, 1.15);
                fogFactor = clamp(fogFactor * heightFade, 0.0, 1.0);

                vec3 finalCol = mix(lit, uFogColor, fogFactor);
                gl_FragColor = vec4(finalCol, 1.0);
            }
        """
    }
}

class WaterProgram {
    val handle = GlUtils.createProgram(VS, FS, "Water")
    val aPos = GLES20.glGetAttribLocation(handle, "aPos")

    val uMVP = GLES20.glGetUniformLocation(handle, "uMVP")
    val uCamPos = GLES20.glGetUniformLocation(handle, "uCamPos")
    val uTime = GLES20.glGetUniformLocation(handle, "uTime")
    val uWaveHeight = GLES20.glGetUniformLocation(handle, "uWaveHeight")
    val uWaveSpeed = GLES20.glGetUniformLocation(handle, "uWaveSpeed")
    val uWaterLevel = GLES20.glGetUniformLocation(handle, "uWaterLevel")
    val uDeepColor = GLES20.glGetUniformLocation(handle, "uDeepColor")
    val uShallowColor = GLES20.glGetUniformLocation(handle, "uShallowColor")
    val uSpecColor = GLES20.glGetUniformLocation(handle, "uSpecColor")
    val uSunDir = GLES20.glGetUniformLocation(handle, "uSunDir")
    val uFogColor = GLES20.glGetUniformLocation(handle, "uFogColor")
    val uFogDensity = GLES20.glGetUniformLocation(handle, "uFogDensity")
    val uWaterAlpha = GLES20.glGetUniformLocation(handle, "uWaterAlpha")
    val uAuroraReflect = GLES20.glGetUniformLocation(handle, "uAuroraReflect")
    val uRainRipples = GLES20.glGetUniformLocation(handle, "uRainRipples")
    val uBiolum = GLES20.glGetUniformLocation(handle, "uBiolum")
    val uLanternPos = GLES20.glGetUniformLocation(handle, "uLanternPos")

    companion object {
        private const val VS = """
            attribute vec2 aPos;
            uniform mat4 uMVP;
            uniform mediump float uTime;
            uniform float uWaveHeight;
            uniform mediump float uWaveSpeed;
            uniform float uWaterLevel;

            varying vec3 vWorldPos;
            varying float vCrest;

            void main() {
                float t = uTime * uWaveSpeed;
                float w1 = sin(aPos.x * 0.28 + aPos.y * 0.21 + t * 1.15);
                float w2 = cos(aPos.x * 0.14 - aPos.y * 0.34 + t * 0.85);
                float w3 = sin(aPos.y * 0.55 + t * 1.65) * 0.4;
                float h = (w1 * 0.45 + w2 * 0.35 + w3 * 0.20) * uWaveHeight;
                vec3 p = vec3(aPos.x, uWaterLevel + h, aPos.y);
                vWorldPos = p;
                vCrest = clamp((h / max(uWaveHeight, 0.01)) * 0.5 + 0.5, 0.0, 1.0);
                gl_Position = uMVP * vec4(p, 1.0);
            }
        """

        private const val FS = """
            precision mediump float;
            varying vec3 vWorldPos;
            varying float vCrest;

            uniform vec3 uCamPos;
            uniform float uTime;
            uniform float uWaveSpeed;
            uniform vec3 uDeepColor;
            uniform vec3 uShallowColor;
            uniform vec3 uSpecColor;
            uniform vec3 uSunDir;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uWaterAlpha;
            uniform float uAuroraReflect;
            uniform float uRainRipples;
            uniform float uBiolum;
            uniform vec3 uLanternPos;

            void main() {
                float t = uTime * uWaveSpeed;
                // Procedural micro-normal from overlapping ripples
                float nx = cos(vWorldPos.x * 0.65 + t * 1.3) * 0.12
                         + sin(vWorldPos.z * 0.9 - t * 1.1) * 0.09;
                float nz = sin(vWorldPos.z * 0.72 + t * 1.4) * 0.12
                         + cos(vWorldPos.x * 0.85 + t * 0.9) * 0.08;
                vec3 N = normalize(vec3(nx, 1.0, nz));
                vec3 V = normalize(uCamPos - vWorldPos);
                vec3 L = normalize(uSunDir);

                float fresnel = pow(max(1.0 - max(dot(N, V), 0.0), 0.0001), 3.0);
                vec3 col = mix(uDeepColor, uShallowColor, clamp(vCrest * 0.65 + fresnel * 0.5, 0.0, 1.0));

                // Specular sun/moon glitter path
                vec3 H = normalize(L + V);
                float ndoth = max(dot(N, H), 0.0001);
                float specBroad = pow(ndoth, 22.0) * 0.35;
                float specSharp = pow(ndoth, 96.0) * 0.95;
                col += uSpecColor * (specBroad + specSharp);

                // Aurora Borealis mirror reflection for Aurora Fjord
                if (uAuroraReflect > 0.5) {
                    float band1 = sin(vWorldPos.x * 0.09 + uTime * 0.32 + sin(vWorldPos.z * 0.05) * 1.5);
                    float band2 = cos(vWorldPos.x * 0.06 - uTime * 0.24 + vWorldPos.z * 0.04);
                    float rMask = smoothstep(0.15, 0.95, band1 * 0.6 + band2 * 0.4) * (0.25 + fresnel * 0.75);
                    vec3 aCol = mix(vec3(0.12, 0.92, 0.62), vec3(0.46, 0.36, 0.98), clamp(band2 * 0.5 + 0.5, 0.0, 1.0));
                    col += aCol * rMask * 0.48;
                }

                // Concentric Zen Rain ripples & warm lantern reflection
                if (uRainRipples > 0.5) {
                    float rippleSum = 0.0;
                    for (int i = 0; i < 4; i++) {
                        float fi = float(i);
                        vec2 center = vec2(
                            sin(fi * 4.7 + floor((uTime + fi * 0.8) * 0.38) * 3.1) * 7.5,
                            -6.5 - cos(fi * 3.3 + floor((uTime + fi * 0.8) * 0.38) * 2.4) * 5.5
                        );
                        float phase = fract((uTime + fi * 0.8) * 0.38);
                        float d = length(vWorldPos.xz - center);
                        float ring = abs(d - phase * 4.2);
                        rippleSum += (1.0 - smoothstep(0.0, 0.22, ring)) * (1.0 - phase);
                    }
                    col += vec3(0.88, 0.84, 0.98) * rippleSum * 0.42;

                    float lDist = length(vWorldPos.xz - uLanternPos.xz);
                    col += vec3(1.0, 0.64, 0.30) * exp(-lDist * 0.32) * (0.45 + 0.08 * sin(uTime * 3.8));
                }

                // Bioluminescent turquoise crests for Starlight Ocean
                if (uBiolum > 0.5) {
                    float sparkle = sin(vWorldPos.x * 1.9 + uTime * 1.8) * cos(vWorldPos.z * 2.1 - uTime * 1.4);
                    float bio = smoothstep(0.58, 0.95, vCrest) * (0.35 + 0.65 * smoothstep(0.2, 0.9, sparkle));
                    col += vec3(0.14, 0.95, 0.98) * bio * 0.55;
                }

                float dist = length(vWorldPos - uCamPos);
                float fogFactor = clamp(1.0 - exp(-pow(max(dist * uFogDensity, 0.0001), 1.55)), 0.0, 1.0);
                col = mix(col, uFogColor, fogFactor);

                gl_FragColor = vec4(col, uWaterAlpha);
            }
        """
    }
}

class RibbonProgram {
    val handle = GlUtils.createProgram(VS, FS, "Ribbon")
    val aPos = GLES20.glGetAttribLocation(handle, "aPos")
    val aUv = GLES20.glGetAttribLocation(handle, "aUv")
    val uMVP = GLES20.glGetUniformLocation(handle, "uMVP")
    val uTime = GLES20.glGetUniformLocation(handle, "uTime")
    val uMode = GLES20.glGetUniformLocation(handle, "uMode") // 0 = aurora, 1 = sunbeam

    companion object {
        private const val VS = """
            attribute vec3 aPos;
            attribute vec2 aUv;
            uniform mat4 uMVP;
            uniform mediump float uTime;
            uniform mediump float uMode;
            varying vec2 vUv;
            void main() {
                vec3 p = aPos;
                if (uMode < 0.5) {
                    // Flowing wave curtain for Aurora Borealis
                    p.z += sin(aUv.x * 7.5 + uTime * 0.42 + p.y * 0.04) * 5.2;
                    p.x += cos(aUv.x * 5.0 - uTime * 0.28) * 2.6;
                } else if (uMode < 1.5) {
                    // Gentle sway for Pine Forest sunbeams
                    p.x += sin(uTime * 0.35 + aUv.x * 4.0) * 0.8;
                } else {
                    // Slow undulating Cosmic Nebula bands
                    p.z += sin(aUv.x * 5.5 + uTime * 0.25 + p.y * 0.03) * 6.5;
                    p.y += cos(aUv.x * 4.0 + uTime * 0.18) * 1.8;
                }
                vUv = aUv;
                gl_Position = uMVP * vec4(p, 1.0);
            }
        """

        private const val FS = """
            precision mediump float;
            varying vec2 vUv;
            uniform float uTime;
            uniform float uMode;
            void main() {
                if (uMode < 0.5) {
                    float streak1 = sin(vUv.x * 28.0 + uTime * 0.65) * 0.5 + 0.5;
                    float streak2 = sin(vUv.x * 13.0 - uTime * 0.45) * 0.5 + 0.5;
                    float vertical = smoothstep(0.0, 0.22, vUv.y) * (1.0 - smoothstep(0.28, 1.0, vUv.y));
                    float edges = smoothstep(0.0, 0.14, vUv.x) * (1.0 - smoothstep(0.86, 1.0, vUv.x));
                    float alpha = vertical * edges * (0.28 + 0.72 * streak1 * streak2) * 0.58;
                    vec3 lowCol = vec3(0.18, 0.96, 0.64);
                    vec3 midCol = vec3(0.16, 0.76, 0.92);
                    vec3 highCol = vec3(0.58, 0.32, 0.96);
                    vec3 col = mix(lowCol, midCol, smoothstep(0.05, 0.45, vUv.y));
                    col = mix(col, highCol, smoothstep(0.42, 0.92, vUv.y));
                    gl_FragColor = vec4(col, alpha);
                } else if (uMode < 1.5) {
                    // Soft golden volumetric sunbeams
                    float fadeY = smoothstep(0.0, 0.35, vUv.y) * (1.0 - smoothstep(0.65, 1.0, vUv.y));
                    float fadeX = sin(vUv.x * 3.14159);
                    float pulse = 0.8 + 0.2 * sin(uTime * 0.6 + vUv.x * 6.0);
                    gl_FragColor = vec4(1.0, 0.92, 0.68, fadeY * fadeX * fadeX * 0.11 * pulse);
                } else {
                    // Cosmic Nebula luminous rose-violet-cyan veil
                    float swirl1 = sin(vUv.x * 16.0 + uTime * 0.30 + vUv.y * 5.0) * 0.5 + 0.5;
                    float swirl2 = cos(vUv.x * 9.0 - uTime * 0.22 + vUv.y * 3.5) * 0.5 + 0.5;
                    float vertical = smoothstep(0.0, 0.30, vUv.y) * (1.0 - smoothstep(0.32, 1.0, vUv.y));
                    float edges = smoothstep(0.0, 0.15, vUv.x) * (1.0 - smoothstep(0.85, 1.0, vUv.x));
                    float alpha = vertical * edges * (0.28 + 0.72 * swirl1 * swirl2) * 0.65;
                    vec3 lowCol = vec3(0.95, 0.42, 0.78);
                    vec3 midCol = vec3(0.56, 0.34, 0.98);
                    vec3 highCol = vec3(0.24, 0.72, 1.0);
                    vec3 col = mix(lowCol, midCol, smoothstep(0.08, 0.50, vUv.y));
                    col = mix(col, highCol, smoothstep(0.45, 0.95, vUv.y));
                    gl_FragColor = vec4(col, alpha);
                }
            }
        """
    }
}

class ParticleProgram {
    val handle = GlUtils.createProgram(VS, FS, "Particle")
    val aPos = GLES20.glGetAttribLocation(handle, "aPos")
    val aSeed = GLES20.glGetAttribLocation(handle, "aSeed")
    val uMVP = GLES20.glGetUniformLocation(handle, "uMVP")
    val uTime = GLES20.glGetUniformLocation(handle, "uTime")
    val uColor = GLES20.glGetUniformLocation(handle, "uColor")
    val uAlpha = GLES20.glGetUniformLocation(handle, "uAlpha")
    val uPointSize = GLES20.glGetUniformLocation(handle, "uPointSize")
    val uSpeed = GLES20.glGetUniformLocation(handle, "uSpeed")
    val uDriftMode = GLES20.glGetUniformLocation(handle, "uDriftMode") // 0 = float, 1 = stars, 2 = petals

    companion object {
        private const val VS = """
            attribute vec3 aPos;
            attribute float aSeed;
            uniform mat4 uMVP;
            uniform float uTime;
            uniform float uPointSize;
            uniform float uSpeed;
            uniform float uDriftMode;
            varying float vTwinkle;

            void main() {
                vec3 p = aPos;
                if (uDriftMode < 0.5) {
                    // Ambient mist / dust / fireflies / biolum sparkles
                    p.x += sin(uTime * 0.45 * uSpeed + aSeed * 12.0) * 1.4;
                    p.y += sin(uTime * 0.35 * uSpeed + aSeed * 19.0) * 0.7;
                    p.z += cos(uTime * 0.40 * uSpeed + aSeed * 15.0) * 1.4;
                    vTwinkle = 0.55 + 0.45 * sin(uTime * 2.0 + aSeed * 25.0);
                } else if (uDriftMode < 1.5) {
                    // Static twinkling stars on sky sphere
                    vTwinkle = 0.45 + 0.55 * sin(uTime * (1.2 + aSeed * 2.0) + aSeed * 40.0);
                } else if (uDriftMode < 2.5) {
                    // Falling cherry blossom petals in Zen Garden
                    float fall = fract(aSeed + uTime * 0.09 * uSpeed);
                    p.y = 14.0 - fall * 15.0;
                    p.x += sin(uTime * 0.9 + aSeed * 21.0) * 2.2;
                    p.z += cos(uTime * 0.7 + aSeed * 17.0) * 1.4;
                    vTwinkle = 0.65 + 0.35 * sin(uTime * 2.5 + aSeed * 30.0);
                } else {
                    // Soft swaying snowfall in Snowy Cabin
                    float fall = fract(aSeed + uTime * 0.075 * uSpeed);
                    p.y = 16.0 - fall * 16.5;
                    p.x += sin(uTime * 0.55 + aSeed * 18.0) * 1.8;
                    p.z += cos(uTime * 0.48 + aSeed * 14.0) * 1.2;
                    vTwinkle = 0.72 + 0.28 * sin(uTime * 1.8 + aSeed * 22.0);
                }
                vec4 clip = uMVP * vec4(p, 1.0);
                gl_Position = clip;
                float distScale = uDriftMode > 0.5 && uDriftMode < 1.5 ? 1.0 : clamp(22.0 / max(clip.w, 2.0), 0.45, 2.4);
                gl_PointSize = uPointSize * distScale;
            }
        """

        private const val FS = """
            precision mediump float;
            uniform vec3 uColor;
            uniform float uAlpha;
            varying float vTwinkle;
            void main() {
                vec2 c = gl_PointCoord - vec2(0.5);
                float d = length(c) * 2.0;
                if (d > 1.0) discard;
                float t = 1.0 - d;
                float glow = t * t;
                gl_FragColor = vec4(uColor, glow * uAlpha * vTwinkle);
            }
        """
    }
}

class RainProgram {
    val handle = GlUtils.createProgram(VS, FS, "Rain")
    val aPos = GLES20.glGetAttribLocation(handle, "aPos")
    val aSeed = GLES20.glGetAttribLocation(handle, "aSeed")
    val uMVP = GLES20.glGetUniformLocation(handle, "uMVP")
    val uTime = GLES20.glGetUniformLocation(handle, "uTime")
    val uSpeed = GLES20.glGetUniformLocation(handle, "uSpeed")
    val uAlpha = GLES20.glGetUniformLocation(handle, "uAlpha")

    companion object {
        private const val VS = """
            attribute vec3 aPos;
            attribute vec2 aSeed; // x = phase, y = end offset (0 bottom, 1 top)
            uniform mat4 uMVP;
            uniform float uTime;
            uniform float uSpeed;
            void main() {
                float cycle = fract(aSeed.x + uTime * 1.15 * uSpeed);
                vec3 p = aPos;
                p.y = 18.0 - cycle * 21.0 + aSeed.y * 1.15;
                p.x += aSeed.y * 0.14;
                gl_Position = uMVP * vec4(p, 1.0);
            }
        """

        private const val FS = """
            precision mediump float;
            uniform float uAlpha;
            void main() {
                gl_FragColor = vec4(0.80, 0.86, 0.96, uAlpha);
            }
        """
    }
}
