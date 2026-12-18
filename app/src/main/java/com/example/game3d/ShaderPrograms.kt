package com.example.game3d

import android.opengl.GLES20

class SkyDomeShader {
    val programId: Int
    val aPosition: Int
    val uMvpMatrix: Int
    val uSunDir: Int
    val uTime: Int
    val uHorizonColor: Int
    val uMidColor: Int
    val uZenithColor: Int
    val uStarIntensity: Int

    init {
        val vs = """
            uniform mat4 uMvpMatrix;
            attribute vec3 aPosition;
            varying vec3 vDir;
            void main() {
                vDir = normalize(aPosition);
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """.trimIndent()

        val fs = """
            precision mediump float;
            uniform vec3 uSunDir;
            uniform float uTime;
            uniform vec3 uHorizonColor;
            uniform vec3 uMidColor;
            uniform vec3 uZenithColor;
            uniform float uStarIntensity;
            varying vec3 vDir;
            void main() {
                vec3 d = normalize(vDir);
                float h = clamp(d.y * 0.88 + 0.12, 0.0, 1.0);
                vec3 col = mix(uHorizonColor, uMidColor, smoothstep(0.0, 0.36, h));
                col = mix(col, uZenithColor, smoothstep(0.34, 1.0, h));

                // Layered stylized fluffy cumulonimbus clouds along lower sky
                float cloudWave1 = sin(d.x * 6.5 + uTime * 0.05) * cos(d.z * 5.8 - uTime * 0.04);
                float cloudWave2 = sin((d.x - d.z) * 10.5 - uTime * 0.08) * cos(d.y * 9.0 + 0.8);
                float cloudWave3 = cos(d.x * 16.0 + d.z * 14.0 + uTime * 0.11) * 0.35;
                float cloudShape = cloudWave1 * 0.52 + cloudWave2 * 0.34 + cloudWave3 * 0.28;
                float cloudMask = smoothstep(0.14, 0.68, cloudShape);
                float bandMask = smoothstep(-0.02, 0.20, d.y) * (1.0 - smoothstep(0.32, 0.82, d.y));
                vec3 dayCloud = mix(vec3(0.95, 0.98, 1.00), vec3(1.00, 0.96, 0.92), smoothstep(0.2, 0.8, sunDot));
                vec3 spaceNebula = vec3(0.58, 0.44, 0.98);
                vec3 wispCol = mix(dayCloud, spaceNebula, uStarIntensity * 0.72);
                col = mix(col, wispCol, cloudMask * bandMask * 0.56);

                // Horizon atmospheric glow band
                float horizonGlow = exp(-abs(d.y) * 7.0) * 0.22;
                col += uHorizonColor * horizonGlow;

                // Twinkling procedural stars for twilight & space worlds
                if (uStarIntensity > 0.02) {
                    float s1 = sin(d.x * 92.0 + 1.3) * sin(d.y * 88.0 + 2.1) * sin(d.z * 96.0);
                    float s2 = sin(d.x * 138.0 - 0.7) * cos(d.y * 124.0 + d.z * 110.0);
                    float twinkle = 0.6 + 0.4 * sin(uTime * 3.2 + d.x * 18.0);
                    float starDot = (smoothstep(0.76, 0.93, s1) + smoothstep(0.82, 0.96, s2)) * twinkle;
                    col += vec3(0.96, 0.98, 1.00) * starDot * uStarIntensity * 1.25;
                }

                // Warm sun / nebula core glow
                float sunDot = max(dot(d, normalize(uSunDir)), 0.0);
                float wideHalo = pow(sunDot, 4.5) * 0.30;
                float tightHalo = pow(sunDot, 22.0) * 0.58;
                float disc = smoothstep(0.992, 0.997, sunDot);
                col += vec3(1.0, 0.92, 0.66) * (wideHalo + tightHalo);
                col = mix(col, vec3(1.0, 0.99, 0.88), disc);
                gl_FragColor = vec4(col, 1.0);
            }
        """.trimIndent()

        programId = ShaderCompiler.link(vs, fs)
        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        uMvpMatrix = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uSunDir = GLES20.glGetUniformLocation(programId, "uSunDir")
        uTime = GLES20.glGetUniformLocation(programId, "uTime")
        uHorizonColor = GLES20.glGetUniformLocation(programId, "uHorizonColor")
        uMidColor = GLES20.glGetUniformLocation(programId, "uMidColor")
        uZenithColor = GLES20.glGetUniformLocation(programId, "uZenithColor")
        uStarIntensity = GLES20.glGetUniformLocation(programId, "uStarIntensity")
    }

    fun applySkyPalette(
        horizonR: Float = 0.84f, horizonG: Float = 0.96f, horizonB: Float = 1.00f,
        midR: Float = 0.30f, midG: Float = 0.74f, midB: Float = 0.99f,
        zenithR: Float = 0.11f, zenithG: Float = 0.40f, zenithB: Float = 0.86f,
        starIntensity: Float = 0f
    ) {
        GLES20.glUniform3f(uHorizonColor, horizonR, horizonG, horizonB)
        GLES20.glUniform3f(uMidColor, midR, midG, midB)
        GLES20.glUniform3f(uZenithColor, zenithR, zenithG, zenithB)
        GLES20.glUniform1f(uStarIntensity, starIntensity)
    }
}

class ShadowDepthShader {
    val programId: Int
    val aPosition: Int
    val uLightMvp: Int

    init {
        val vs = """
            uniform mat4 uLightMvp;
            attribute vec3 aPosition;
            varying float vDepth;
            void main() {
                vec4 pos = uLightMvp * vec4(aPosition, 1.0);
                vDepth = pos.z * 0.5 + 0.5;
                gl_Position = pos;
            }
        """.trimIndent()

        val fs = """
            #ifdef GL_FRAGMENT_PRECISION_HIGH
            precision highp float;
            #else
            precision mediump float;
            #endif
            varying float vDepth;
            void main() {
                float d = clamp(vDepth, 0.0, 1.0);
                float v = d * 255.0;
                float hi = floor(v) / 255.0;
                float lo = fract(v);
                gl_FragColor = vec4(hi, lo, 0.0, 1.0);
            }
        """.trimIndent()

        programId = ShaderCompiler.link(vs, fs)
        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        uLightMvp = GLES20.glGetUniformLocation(programId, "uLightMvp")
    }
}

class StylizedWorldShader {
    val programId: Int
    val aPosition: Int
    val aNormal: Int
    val aUv: Int
    val aColor: Int
    val uMvpMatrix: Int
    val uModelMatrix: Int
    val uLightVpMatrix: Int
    val uDiffuseTex: Int
    val uShadowMap: Int
    val uUseShadows: Int
    val uTint: Int
    val uLightDir: Int
    val uCameraPos: Int
    val uSpecularStrength: Int
    val uFogColor: Int
    val uFogDensity: Int

    init {
        val vs = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            uniform mat4 uLightVpMatrix;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec2 aUv;
            attribute vec3 aColor;
            varying vec3 vWorldNormal;
            varying vec2 vUv;
            varying vec3 vColor;
            varying vec3 vWorldPos;
            varying vec4 vLightSpacePos;
            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vWorldNormal = normalize(mat3(uModelMatrix) * aNormal);
                vUv = aUv;
                vColor = aColor;
                vLightSpacePos = uLightVpMatrix * worldPos;
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """.trimIndent()

        val fs = """
            #ifdef GL_FRAGMENT_PRECISION_HIGH
            precision highp float;
            #else
            precision mediump float;
            #endif
            uniform sampler2D uDiffuseTex;
            uniform sampler2D uShadowMap;
            uniform float uUseShadows;
            uniform vec4 uTint;
            uniform vec3 uLightDir;
            uniform vec3 uCameraPos;
            uniform float uSpecularStrength;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            varying vec3 vWorldNormal;
            varying vec2 vUv;
            varying vec3 vColor;
            varying vec3 vWorldPos;
            varying vec4 vLightSpacePos;

            float unpackDepth(vec2 rg) {
                return rg.x + rg.y / 255.0;
            }

            float computeShadow(vec4 lightPos, float ndotl) {
                if (uUseShadows < 0.5) return 1.0;
                vec3 proj = lightPos.xyz / max(lightPos.w, 0.0001);
                vec3 coords = proj * 0.5 + 0.5;
                if (coords.x < 0.02 || coords.x > 0.98 || coords.y < 0.02 || coords.y > 0.98 || coords.z > 1.0) {
                    return 1.0;
                }
                float bias = max(0.0032 * (1.0 - ndotl), 0.0012);
                float texel = 1.0 / 1024.0;
                float lit = 0.0;
                for (int ox = -1; ox <= 1; ox++) {
                    for (int oy = -1; oy <= 1; oy++) {
                        vec2 uv = coords.xy + vec2(float(ox), float(oy)) * texel * 1.15;
                        float d = unpackDepth(texture2D(uShadowMap, uv).rg);
                        lit += (coords.z - bias <= d) ? 1.0 : 0.42;
                    }
                }
                return lit / 9.0;
            }

            void main() {
                vec3 n = normalize(vWorldNormal);
                vec3 l = normalize(uLightDir);
                vec3 v = normalize(uCameraPos - vWorldPos);
                float ndotl = dot(n, l);

                // Pixar / Nintendo 3-point soft wrap lighting + stylized cel highlight
                float shadow = computeShadow(vLightSpacePos, max(ndotl, 0.0));
                float wrapDiffuse = clamp(ndotl * 0.55 + 0.45, 0.0, 1.0);
                float celBand = smoothstep(-0.10, 0.14, ndotl) * 0.55 + smoothstep(0.38, 0.58, ndotl) * 0.45;
                float diffuse = mix(wrapDiffuse, celBand, 0.35);

                float skyAmbient = 0.5 + 0.5 * n.y;
                vec3 base = texture2D(uDiffuseTex, vUv).rgb * vColor * uTint.rgb;

                // Warm pastel ground bounce + airy sky fill so kids & props stay vibrant
                vec3 groundBounce = vec3(0.60, 0.58, 0.72);
                vec3 skyFill = vec3(0.92, 0.96, 1.00);
                vec3 ambientCol = mix(groundBounce, skyFill, skyAmbient) * 0.54;
                vec3 sunCol = vec3(1.06, 0.99, 0.88) * (diffuse * 0.72 * shadow);

                // Back-side cool fill light for sculpted 3D volume
                vec3 fillDir = normalize(vec3(-l.x, 0.35, -l.z));
                float fillTerm = max(dot(n, fillDir), 0.0) * 0.16;
                vec3 fillCol = vec3(0.62, 0.84, 1.00) * fillTerm;

                // Glossy toy clearcoat specular + crisp Fresnel rim glow
                vec3 h = normalize(l + v);
                float rawSpec = pow(max(dot(n, h), 0.0), 34.0);
                float spec = mix(rawSpec, smoothstep(0.30, 0.56, rawSpec), 0.35) * uSpecularStrength * shadow;
                float rimAngle = clamp(1.0 - max(dot(n, v), 0.0), 0.0, 1.0);
                float rim = pow(rimAngle, 2.8) * (0.26 + 0.22 * skyAmbient);

                vec3 lit = base * (ambientCol + sunCol + fillCol) + vec3(1.0, 0.98, 0.92) * spec + vec3(0.72, 0.92, 1.0) * rim;

                float dist = length(uCameraPos - vWorldPos);
                float fog = clamp((dist - 64.0) * uFogDensity, 0.0, 0.76);
                vec3 finalCol = mix(lit, uFogColor, fog);
                gl_FragColor = vec4(finalCol, uTint.a);
            }
        """.trimIndent()

        programId = ShaderCompiler.link(vs, fs)
        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
        aUv = GLES20.glGetAttribLocation(programId, "aUv")
        aColor = GLES20.glGetAttribLocation(programId, "aColor")
        uMvpMatrix = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uModelMatrix = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uLightVpMatrix = GLES20.glGetUniformLocation(programId, "uLightVpMatrix")
        uDiffuseTex = GLES20.glGetUniformLocation(programId, "uDiffuseTex")
        uShadowMap = GLES20.glGetUniformLocation(programId, "uShadowMap")
        uUseShadows = GLES20.glGetUniformLocation(programId, "uUseShadows")
        uTint = GLES20.glGetUniformLocation(programId, "uTint")
        uLightDir = GLES20.glGetUniformLocation(programId, "uLightDir")
        uCameraPos = GLES20.glGetUniformLocation(programId, "uCameraPos")
        uSpecularStrength = GLES20.glGetUniformLocation(programId, "uSpecularStrength")
        uFogColor = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(programId, "uFogDensity")
    }
}

class OutlineShader {
    val programId: Int
    val aPosition: Int
    val aNormal: Int
    val uMvpMatrix: Int
    val uOutlineWidth: Int
    val uOutlineColor: Int

    init {
        val vs = """
            uniform mat4 uMvpMatrix;
            uniform float uOutlineWidth;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            void main() {
                vec3 extruded = aPosition + normalize(aNormal) * uOutlineWidth;
                gl_Position = uMvpMatrix * vec4(extruded, 1.0);
            }
        """.trimIndent()

        val fs = """
            precision mediump float;
            uniform vec4 uOutlineColor;
            void main() {
                gl_FragColor = uOutlineColor;
            }
        """.trimIndent()

        programId = ShaderCompiler.link(vs, fs)
        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
        uMvpMatrix = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uOutlineWidth = GLES20.glGetUniformLocation(programId, "uOutlineWidth")
        uOutlineColor = GLES20.glGetUniformLocation(programId, "uOutlineColor")
    }
}

class WaveShader {
    val programId: Int
    val aPosition: Int
    val aNormal: Int
    val aUv: Int
    val aColor: Int
    val uMvpMatrix: Int
    val uWaterTex: Int
    val uTime: Int
    val uWaveAmp: Int
    val uTint: Int

    init {
        val vs = """
            uniform mat4 uMvpMatrix;
            uniform float uTime;
            uniform float uWaveAmp;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec2 aUv;
            attribute vec3 aColor;
            varying vec2 vUv1;
            varying vec2 vUv2;
            varying float vWave;
            void main() {
                vec3 pos = aPosition;
                float w = sin(pos.x * 16.0 + uTime * 3.1) * cos(pos.z * 14.0 - uTime * 2.5);
                pos.y += w * uWaveAmp;
                vWave = w;
                vUv1 = aUv * 2.0 + vec2(uTime * 0.08, uTime * 0.05);
                vUv2 = aUv * 2.4 - vec2(uTime * 0.06, uTime * 0.09);
                gl_Position = uMvpMatrix * vec4(pos, 1.0);
            }
        """.trimIndent()

        val fs = """
            precision mediump float;
            uniform sampler2D uWaterTex;
            uniform vec4 uTint;
            varying vec2 vUv1;
            varying vec2 vUv2;
            varying float vWave;
            void main() {
                vec3 t1 = texture2D(uWaterTex, vUv1).rgb;
                vec3 t2 = texture2D(uWaterTex, vUv2).rgb;
                vec3 col = mix(t1, t2, 0.5) * uTint.rgb;
                float shimmer = smoothstep(0.30, 0.92, vWave) * 0.35;
                col += vec3(0.80, 0.96, 1.0) * shimmer;
                gl_FragColor = vec4(col, uTint.a);
            }
        """.trimIndent()

        programId = ShaderCompiler.link(vs, fs)
        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
        aUv = GLES20.glGetAttribLocation(programId, "aUv")
        aColor = GLES20.glGetAttribLocation(programId, "aColor")
        uMvpMatrix = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uWaterTex = GLES20.glGetUniformLocation(programId, "uWaterTex")
        uTime = GLES20.glGetUniformLocation(programId, "uTime")
        uWaveAmp = GLES20.glGetUniformLocation(programId, "uWaveAmp")
        uTint = GLES20.glGetUniformLocation(programId, "uTint")
    }
}

class GrassShader {
    val programId: Int
    val aPosition: Int
    val aNormal: Int
    val aColor: Int
    val uMvpMatrix: Int
    val uTime: Int
    val uWorldOffset: Int

    init {
        val vs = """
            uniform mat4 uMvpMatrix;
            uniform float uTime;
            uniform vec3 uWorldOffset;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec3 aColor;
            varying vec3 vColor;
            void main() {
                vec3 pos = aPosition;
                float sway = sin(uTime * 2.8 + uWorldOffset.x * 0.9 + uWorldOffset.z * 1.1);
                pos.x += sway * 0.14 * max(pos.y, 0.0);
                pos.z += cos(uTime * 2.1 + uWorldOffset.z) * 0.08 * max(pos.y, 0.0);
                vColor = aColor;
                gl_Position = uMvpMatrix * vec4(pos, 1.0);
            }
        """.trimIndent()

        val fs = """
            precision mediump float;
            varying vec3 vColor;
            void main() {
                gl_FragColor = vec4(vColor, 1.0);
            }
        """.trimIndent()

        programId = ShaderCompiler.link(vs, fs)
        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
        aColor = GLES20.glGetAttribLocation(programId, "aColor")
        uMvpMatrix = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uTime = GLES20.glGetUniformLocation(programId, "uTime")
        uWorldOffset = GLES20.glGetUniformLocation(programId, "uWorldOffset")
    }
}

class UnlitTintShader {
    val programId: Int
    val aPosition: Int
    val uMvpMatrix: Int
    val uColor: Int

    init {
        val vs = """
            uniform mat4 uMvpMatrix;
            attribute vec3 aPosition;
            void main() {
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """.trimIndent()

        val fs = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
                gl_FragColor = uColor;
            }
        """.trimIndent()

        programId = ShaderCompiler.link(vs, fs)
        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        uMvpMatrix = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uColor = GLES20.glGetUniformLocation(programId, "uColor")
    }
}

private object ShaderCompiler {
    fun link(vertexSrc: String, fragmentSrc: String): Int {
        val vs = compile(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fs = compile(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        return prog
    }

    private fun compile(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }
}
