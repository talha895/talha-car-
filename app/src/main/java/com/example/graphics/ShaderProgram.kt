package com.example.graphics

import android.opengl.GLES20
import android.util.Log

class GlShader(vertexSource: String, fragmentSource: String) {
    val programId: Int

    init {
        val vert = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val frag = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vert)
        GLES20.glAttachShader(prog, frag)
        GLES20.glLinkProgram(prog)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            val info = GLES20.glGetProgramInfoLog(prog)
            Log.e("GlShader", "Link error: $info")
            GLES20.glDeleteProgram(prog)
            throw RuntimeException("Shader link failed: $info")
        }
        GLES20.glDeleteShader(vert)
        GLES20.glDeleteShader(frag)
        programId = prog
    }

    fun use() = GLES20.glUseProgram(programId)

    fun attr(name: String): Int = GLES20.glGetAttribLocation(programId, name)

    fun uniform(name: String): Int = GLES20.glGetUniformLocation(programId, name)

    fun release() {
        GLES20.glDeleteProgram(programId)
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            val info = GLES20.glGetShaderInfoLog(shader)
            Log.e("GlShader", "Compile error ($type): $info")
            GLES20.glDeleteShader(shader)
            throw RuntimeException("Shader compile failed: $info")
        }
        return shader
    }
}

object ShaderSources {
    val SURFACE_VERTEX = """
        uniform mat4 uMvpMatrix;
        uniform mat4 uModelMatrix;
        attribute vec3 aPosition;
        attribute vec3 aNormal;
        attribute vec3 aColor;
        attribute vec2 aMaterial;
        varying vec3 vWorldPos;
        varying vec3 vWorldNormal;
        varying vec3 vColor;
        varying vec2 vMaterial;

        void main() {
            vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
            vWorldPos = worldPos.xyz;
            vWorldNormal = normalize(mat3(uModelMatrix) * aNormal);
            vColor = aColor;
            vMaterial = aMaterial;
            gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
        }
    """.trimIndent()

    val SURFACE_FRAGMENT = """
        precision highp float;
        uniform vec3 uCameraPos;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uAmbientSky;
        uniform vec3 uAmbientGround;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform vec3 uPaintColor;
        uniform float uHeadlightIntensity;
        uniform float uBrakeGlow;
        uniform float uShowroomFloor;

        varying vec3 vWorldPos;
        varying vec3 vWorldNormal;
        varying vec3 vColor;
        varying vec2 vMaterial;

        float hash21(vec2 p) {
            p = fract(p * vec2(127.1, 311.7));
            p += dot(p, p + 41.23);
            return fract(p.x * p.y);
        }

        void main() {
            vec3 N = normalize(vWorldNormal);
            vec3 V = normalize(uCameraPos - vWorldPos);
            vec3 L = normalize(uSunDir);
            vec3 H = normalize(L + V);
            vec3 R = reflect(-V, N);

            float matType = vMaterial.y;
            float shininess = vMaterial.x;

            vec3 albedo = vColor;
            float specStrength = 0.25;
            float fresnelStrength = 0.08;
            float clearcoatStrength = 0.0;
            vec3 emissive = vec3(0.0);

            if (matType > 0.5 && matType < 1.5) {
                // Realistic dual-layer metallic automotive clearcoat paint
                float flake = hash21(floor(vWorldPos.xz * 120.0 + vWorldPos.y * 80.0)) * 0.06;
                albedo = uPaintColor * vColor * (0.96 + flake);
                specStrength = 0.82;
                clearcoatStrength = 1.72;
                fresnelStrength = 0.68;
            } else if (matType >= 1.5 && matType < 2.5) {
                // Automotive laminated tinted glass
                albedo = vec3(0.025, 0.038, 0.055);
                specStrength = 1.55;
                clearcoatStrength = 1.1;
                fresnelStrength = 0.85;
            } else if (matType >= 2.5 && matType < 3.5) {
                // Crisp LED Headlight / DRL
                emissive = vec3(1.0, 0.97, 0.90) * (0.85 + uHeadlightIntensity * 1.55);
                specStrength = 1.0;
            } else if (matType >= 3.5 && matType < 4.5) {
                // LED Brake / Tail light bar
                emissive = vec3(1.0, 0.06, 0.10) * (0.55 + uBrakeGlow * 1.85);
                specStrength = 0.85;
            } else if (matType >= 4.5 && matType < 5.5) {
                // Streetlamps, Neon Billboards & Bridge Lights
                emissive = vColor * (0.65 + uHeadlightIntensity * 1.15);
            } else if (matType >= 5.5 && matType < 6.5) {
                // Architectural City Building Facades & Lit Windows
                if (abs(N.y) < 0.45) {
                    float wallCoord = (abs(N.x) > abs(N.z)) ? vWorldPos.z : vWorldPos.x;
                    float floorH = 3.5;
                    float winW = 2.3;
                    float fy = fract(vWorldPos.y / floorH);
                    float fx = fract(wallCoord / winW);

                    float isWindow = step(0.20, fx) * step(fx, 0.82) * step(0.22, fy) * step(fy, 0.86);
                    // Ground floor retail lobby glazing
                    if (vWorldPos.y < 4.2) {
                        isWindow = step(0.10, fx) * step(fx, 0.90) * step(0.12, fy) * step(fy, 0.90);
                    }

                    vec2 cellId = vec2(floor(wallCoord / winW) + floor(vWorldPos.x * 0.05), floor(vWorldPos.y / floorH));
                    float rnd = hash21(cellId);
                    float litProb = mix(0.28, 0.72, uHeadlightIntensity);
                    float isLit = step(1.0 - litProb, rnd);

                    vec3 glassBase = vec3(0.08, 0.12, 0.18);
                    vec3 warmGlow = mix(vec3(1.0, 0.84, 0.56), vec3(0.75, 0.90, 1.0), step(0.72, fract(rnd * 7.3)));
                    float glowStrength = (vWorldPos.y < 4.2) ? (0.55 + uHeadlightIntensity * 0.85) : (0.35 + uHeadlightIntensity * 1.05);

                    albedo = mix(vColor, glassBase, isWindow);
                    specStrength = mix(0.18, 1.15, isWindow);
                    fresnelStrength = mix(0.06, 0.55, isWindow);
                    emissive = warmGlow * isWindow * isLit * glowStrength;
                } else {
                    // Rooftop concrete / gravel cap
                    albedo = vColor * 0.75;
                    specStrength = 0.10;
                }
            } else if (matType >= 6.5) {
                // Machined Chrome / Brushed Alloy / Exhausts / Brake Discs
                albedo = vColor;
                specStrength = 1.45;
                clearcoatStrength = 0.85;
                fresnelStrength = 0.65;
            }

            // Hemisphere ambient
            float hemi = N.y * 0.5 + 0.5;
            vec3 ambient = mix(uAmbientGround, uAmbientSky, hemi) * albedo;

            // Sun diffuse
            float ndotl = max(dot(N, L), 0.0);
            vec3 diffuse = albedo * uSunColor * ndotl * 0.92;

            // Primary specular + crisp automotive clearcoat specular
            float ndoth = max(dot(N, H), 0.0);
            float specPow = max(shininess, 8.0);
            vec3 specular = uSunColor * pow(ndoth, specPow) * specStrength;
            if (clearcoatStrength > 0.01) {
                specular += uSunColor * pow(ndoth, 160.0) * clearcoatStrength;
            }

            // Realistic Horizon Environment Reflection (sky above horizon, dark urban ground below)
            float fresnel = pow(1.0 - max(dot(N, V), 0.0), 2.8) * fresnelStrength;
            float horizonBand = smoothstep(-0.10, 0.18, R.y);
            vec3 darkGroundRefl = uAmbientGround * 0.35;
            vec3 brightSkyRefl = mix(uFogColor * 1.15, uAmbientSky * 1.55 + uSunColor * 0.35, clamp(R.y * 1.6, 0.0, 1.0));
            vec3 envReflect = mix(darkGroundRefl, brightSkyRefl, horizonBand);

            vec3 lit = ambient + diffuse + specular + envReflect * fresnel + emissive;

            // Industrial Garage overhead spotlight pool & turntable glow
            if (uShowroomFloor > 0.5) {
                float distFromCenter = length(vWorldPos.xz);
                if (vWorldPos.y < 0.05) {
                    float spot = exp(-distFromCenter * distFromCenter * 0.045);
                    lit *= (0.42 + spot * 0.95);
                    float ring1 = smoothstep(2.95, 3.08, distFromCenter) - smoothstep(3.08, 3.22, distFromCenter);
                    float ring2 = smoothstep(4.25, 4.38, distFromCenter) - smoothstep(4.38, 4.52, distFromCenter);
                    lit += vec3(0.08, 0.82, 1.0) * ring1 * 0.42 + vec3(1.0, 0.22, 0.34) * ring2 * 0.48;
                }
                float fade = 1.0 - smoothstep(11.0, 22.0, distFromCenter);
                lit = mix(vec3(0.05, 0.06, 0.09), lit, fade);
            }

            // Exponential atmospheric distance fog
            float camDist = length(uCameraPos - vWorldPos);
            float fogFactor = clamp(exp(-pow(camDist * uFogDensity, 1.50)), 0.0, 1.0);
            vec3 finalColor = mix(uFogColor, lit, fogFactor);

            gl_FragColor = vec4(finalColor, 1.0);
        }
    """.trimIndent()

    val ROAD_VERTEX = """
        uniform mat4 uMvpMatrix;
        uniform mat4 uModelMatrix;
        attribute vec3 aPosition;
        attribute vec3 aNormal;
        attribute vec2 aRoadCoord;
        varying vec3 vWorldPos;
        varying vec3 vWorldNormal;
        varying vec2 vRoadCoord;

        void main() {
            vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
            vWorldPos = worldPos.xyz;
            vWorldNormal = normalize(mat3(uModelMatrix) * aNormal);
            vRoadCoord = aRoadCoord;
            gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
        }
    """.trimIndent()

    val ROAD_FRAGMENT = """
        precision highp float;
        uniform vec3 uCameraPos;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uAmbientSky;
        uniform vec3 uAmbientGround;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform vec3 uCarPos;
        uniform vec3 uCarForward;
        uniform float uHeadlightIntensity;
        uniform float uWetness;
        uniform float uLightningFlash;

        varying vec3 vWorldPos;
        varying vec3 vWorldNormal;
        varying vec2 vRoadCoord;

        float hash21(vec2 p) {
            p = fract(p * vec2(234.34, 435.345));
            p += dot(p, p + 34.23);
            return fract(p.x * p.y);
        }

        void main() {
            vec3 N = normalize(vWorldNormal);
            vec3 V = normalize(uCameraPos - vWorldPos);
            vec3 L = normalize(uSunDir);
            vec3 H = normalize(L + V);

            float u = vRoadCoord.x; // -1.0 .. +1.0 across asphalt
            float v = vRoadCoord.y; // distance along street in meters

            // Multi-scale procedural urban asphalt aggregate grain
            float grain1 = hash21(floor(vWorldPos.xz * 8.0));
            float grain2 = hash21(floor(vWorldPos.xz * 24.0));
            float grain = (grain1 * 0.6 + grain2 * 0.4) - 0.5;

            vec3 asphalt = vec3(0.105, 0.112, 0.128) + vec3(grain * 0.036);

            // Darker worn rubber tire tracks in both city lanes
            float trackLeft = exp(-pow((u + 0.46) * 5.2, 2.0));
            float trackRight = exp(-pow((u - 0.46) * 5.2, 2.0));
            asphalt *= (1.0 - (trackLeft + trackRight) * 0.15);

            // Crisp white outer lane edge lines
            float edgeLine = smoothstep(0.90, 0.92, abs(u)) * (1.0 - smoothstep(0.955, 0.975, abs(u)));
            asphalt = mix(asphalt, vec3(0.88, 0.90, 0.92), edgeLine);

            // Urban double-amber center divider + side lane dashes
            float doubleYellow = (1.0 - smoothstep(0.012, 0.022, abs(abs(u) - 0.026)));
            asphalt = mix(asphalt, vec3(0.94, 0.76, 0.22), doubleYellow * 0.88);

            float dashMask = step(0.45, fract(v * 0.08));
            float subLaneDash = (1.0 - smoothstep(0.014, 0.024, abs(abs(u) - 0.48))) * dashMask;
            asphalt = mix(asphalt, vec3(0.86, 0.88, 0.90), subLaneDash * 0.72);

            // Urban Zebra Pedestrian Crosswalks every 135m
            float crossPhase = mod(v + 35.0, 135.0);
            if (crossPhase < 4.2 && abs(u) < 0.88) {
                float stripe = step(0.46, fract((u + 1.0) * 6.0));
                asphalt = mix(asphalt, vec3(0.90, 0.91, 0.93), stripe * 0.85);
            }

            // Start/Finish checkered line near v = 0..3.6m
            if (v < 3.6 && abs(u) < 0.89) {
                float cx = floor((u + 1.0) * 8.0);
                float cz = floor(v * 1.4);
                float checker = mod(cx + cz, 2.0);
                asphalt = mix(vec3(0.08), vec3(0.95), checker);
            }

            // Lighting + urban wet-asphalt puddles & specular sheen
            float puddleNoise = hash21(floor(vWorldPos.xz * 0.16));
            float puddle = smoothstep(0.50, 0.88, puddleNoise) * uWetness;
            asphalt *= mix(1.0, 0.68, uWetness * 0.85 + puddle * 0.25);

            float hemi = N.y * 0.5 + 0.5;
            vec3 ambient = mix(uAmbientGround, uAmbientSky, hemi) * asphalt;
            float ndotl = max(dot(N, L), 0.0);
            vec3 diffuse = asphalt * uSunColor * ndotl * 0.95;

            // Lightning sky flash reflection on wet road
            if (uLightningFlash > 0.01) {
                diffuse += asphalt * vec3(0.70, 0.85, 1.0) * uLightningFlash * (0.65 + puddle * 0.85);
            }

            float ndoth = max(dot(N, H), 0.0);
            float wetSheen = 0.28 + (1.0 - abs(u)) * 0.14 + uWetness * 0.65 + puddle * 1.45;
            float specPow = mix(40.0, 110.0, clamp(uWetness * 0.6 + puddle * 0.5, 0.0, 1.0));
            vec3 specular = (uSunColor + vec3(0.65, 0.82, 1.0) * uLightningFlash * 1.3) * pow(ndoth, specPow) * wetSheen;

            // Wet mirror-like sky tint inside puddles
            if (puddle > 0.05) {
                float viewAngle = pow(1.0 - max(dot(N, V), 0.0), 2.2);
                ambient += uAmbientSky * puddle * (0.28 + viewAngle * 0.75);
            }

            // Player car dynamic headlight cone illumination on city road
            vec3 toRoad = vWorldPos - uCarPos;
            float roadDist = length(toRoad);
            if (roadDist < 46.0 && uHeadlightIntensity > 0.05) {
                vec3 dirToRoad = toRoad / max(roadDist, 0.001);
                float cone = smoothstep(0.75, 0.96, dot(dirToRoad, normalize(uCarForward)));
                float atten = (1.0 - smoothstep(4.0, 46.0, roadDist));
                float wetBoost = 1.0 + uWetness * 0.45;
                diffuse += vec3(1.0, 0.95, 0.82) * cone * atten * uHeadlightIntensity * 1.05 * wetBoost;
            }

            vec3 lit = ambient + diffuse + specular;

            float camDist = length(uCameraPos - vWorldPos);
            float fogFactor = clamp(exp(-pow(camDist * uFogDensity, 1.50)), 0.0, 1.0);
            vec3 finalColor = mix(uFogColor, lit, fogFactor);

            gl_FragColor = vec4(finalColor, 1.0);
        }
    """.trimIndent()

    val SKY_VERTEX = """
        uniform mat4 uMvpMatrix;
        attribute vec3 aPosition;
        varying vec3 vDir;

        void main() {
            vDir = normalize(aPosition);
            gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
        }
    """.trimIndent()

    val SKY_FRAGMENT = """
        precision mediump float;
        uniform vec3 uSkyZenith;
        uniform vec3 uSkyHorizon;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        varying vec3 vDir;

        void main() {
            vec3 d = normalize(vDir);
            float h = clamp(d.y, 0.0, 1.0);
            vec3 sky = mix(uSkyHorizon, uSkyZenith, pow(h, 0.55));

            // Solar atmospheric glow & crisp disc
            float sunDot = max(dot(d, normalize(uSunDir)), 0.0);
            float halo = pow(sunDot, 10.0) * 0.45;
            float disc = smoothstep(0.9965, 0.9988, sunDot);
            sky += uSunColor * (halo + disc * 1.6);

            gl_FragColor = vec4(sky, 1.0);
        }
    """.trimIndent()

    val PARTICLE_VERTEX = """
        uniform mat4 uMvpMatrix;
        attribute vec3 aPosition;
        attribute vec2 aTexCoord;
        attribute vec4 aColor;
        varying vec2 vTexCoord;
        varying vec4 vColor;

        void main() {
            vTexCoord = aTexCoord;
            vColor = aColor;
            gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
        }
    """.trimIndent()

    val PARTICLE_FRAGMENT = """
        precision mediump float;
        varying vec2 vTexCoord;
        varying vec4 vColor;

        void main() {
            vec2 centered = vTexCoord * 2.0 - 1.0;
            float r2 = dot(centered, centered);
            if (r2 > 1.0) discard;
            float alpha = pow(1.0 - r2, 1.8) * vColor.a;
            gl_FragColor = vec4(vColor.rgb, alpha);
        }
    """.trimIndent()

    val WEATHER_VERTEX = """
        uniform mat4 uMvpMatrix;
        attribute vec3 aPosition;
        attribute vec4 aColor;
        varying vec4 vColor;

        void main() {
            vColor = aColor;
            gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
        }
    """.trimIndent()

    val WEATHER_FRAGMENT = """
        precision mediump float;
        varying vec4 vColor;

        void main() {
            gl_FragColor = vColor;
        }
    """.trimIndent()
}
