package com.example.game3d

import android.opengl.GLES20

class SkyDomeShader {
    val programId: Int
    val aPosition: Int
    val uMvpMatrix: Int
    val uSunDir: Int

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
            varying vec3 vDir;
            void main() {
                vec3 d = normalize(vDir);
                float h = clamp(d.y * 0.85 + 0.15, 0.0, 1.0);
                vec3 horizonCol = vec3(0.76, 0.93, 1.00);
                vec3 midSkyCol  = vec3(0.32, 0.72, 0.98);
                vec3 zenithCol  = vec3(0.14, 0.44, 0.88);
                vec3 col = mix(horizonCol, midSkyCol, smoothstep(0.0, 0.42, h));
                col = mix(col, zenithCol, smoothstep(0.38, 1.0, h));

                // Glowing sun disc + warm halo
                float sunDot = max(dot(d, normalize(uSunDir)), 0.0);
                float halo = pow(sunDot, 10.0) * 0.45;
                float disc = smoothstep(0.994, 0.998, sunDot);
                col += vec3(1.0, 0.93, 0.68) * halo;
                col = mix(col, vec3(1.0, 0.98, 0.86), disc);
                gl_FragColor = vec4(col, 1.0);
            }
        """.trimIndent()

        programId = ShaderCompiler.link(vs, fs)
        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        uMvpMatrix = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uSunDir = GLES20.glGetUniformLocation(programId, "uSunDir")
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
                float bias = max(0.0035 * (1.0 - ndotl), 0.0014);
                float texel = 1.0 / 1024.0;
                float lit = 0.0;
                for (int ox = -1; ox <= 1; ox += 2) {
                    for (int oy = -1; oy <= 1; oy += 2) {
                        vec2 uv = coords.xy + vec2(float(ox), float(oy)) * texel * 1.1;
                        float d = unpackDepth(texture2D(uShadowMap, uv).rg);
                        lit += (coords.z - bias <= d) ? 1.0 : 0.35;
                    }
                }
                return lit * 0.25;
            }

            void main() {
                vec3 n = normalize(vWorldNormal);
                vec3 l = normalize(uLightDir);
                vec3 v = normalize(uCameraPos - vWorldPos);
                float ndotl = dot(n, l);

                // Smooth stylized cartoon diffuse + sky-ground hemisphere bounce
                float shadow = computeShadow(vLightSpacePos, max(ndotl, 0.0));
                float diffuse = smoothstep(-0.12, 0.65, ndotl);
                float skyAmbient = 0.5 + 0.5 * n.y;
                vec3 base = texture2D(uDiffuseTex, vUv).rgb * vColor * uTint.rgb;

                vec3 ambientCol = mix(vec3(0.42, 0.52, 0.72), vec3(0.84, 0.93, 1.0), skyAmbient) * 0.52;
                vec3 sunCol = vec3(1.0, 0.97, 0.88) * (diffuse * 0.68 * shadow);

                // Soft glossy specular highlight + Fresnel rim glow
                vec3 h = normalize(l + v);
                float spec = pow(max(dot(n, h), 0.0), 26.0) * uSpecularStrength * shadow;
                float rim = pow(clamp(1.0 - max(dot(n, v), 0.0), 0.0, 1.0), 3.0) * 0.22;

                vec3 lit = base * (ambientCol + sunCol) + vec3(1.0, 0.98, 0.90) * spec + vec3(0.65, 0.88, 1.0) * rim;

                float dist = length(uCameraPos - vWorldPos);
                float fog = clamp((dist - 55.0) * uFogDensity, 0.0, 0.78);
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
