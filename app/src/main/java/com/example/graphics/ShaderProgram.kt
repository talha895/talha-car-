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
        attribute vec3 aRoadCoord;
        varying vec3 vWorldPos;
        varying vec3 vWorldNormal;
        varying vec3 vRoadCoord;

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
        varying vec3 vRoadCoord;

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

            float u = vRoadCoord.x;      // -1.0 .. +1.0 across asphalt
            float v = vRoadCoord.y;      // distance along street in meters
            float zoneKind = vRoadCoord.z; // 0=City, 1=Highway, 2=Bridge, 3=Mountain/Tunnel, 4=Airport/Military, 5=Desert/Beach, 6=RacingTrack

            // Multi-scale procedural asphalt aggregate grain
            float grain1 = hash21(floor(vWorldPos.xz * 8.0));
            float grain2 = hash21(floor(vWorldPos.xz * 24.0));
            float grain = (grain1 * 0.6 + grain2 * 0.4) - 0.5;

            vec3 baseTint = vec3(0.105, 0.112, 0.128);
            if (zoneKind > 1.5 && zoneKind < 2.5) {
                // Bridge concrete-steel deck
                baseTint = vec3(0.145, 0.155, 0.175);
                float joint = 1.0 - smoothstep(0.0, 0.18, abs(fract(v / 18.0) - 0.5));
                baseTint -= vec3(0.035) * joint;
            } else if (zoneKind > 2.5 && zoneKind < 3.5) {
                // Mountain granite asphalt
                baseTint = vec3(0.122, 0.125, 0.136);
            } else if (zoneKind > 3.5 && zoneKind < 4.5) {
                // Airport / Military concrete runway tarmac
                baseTint = vec3(0.175, 0.185, 0.200);
            } else if (zoneKind > 4.5 && zoneKind < 5.5) {
                // Warm desert / coastal asphalt with sun-baked edge
                baseTint = vec3(0.135, 0.128, 0.120);
            } else if (zoneKind >= 5.5) {
                // Dark high-grip Motorsport Circuit asphalt
                baseTint = vec3(0.088, 0.094, 0.108);
            }
            vec3 asphalt = baseTint + vec3(grain * 0.036);

            // Darker worn tire tracks in lanes
            float trackLeft = exp(-pow((u + 0.52) * 4.8, 2.0));
            float trackRight = exp(-pow((u - 0.46) * 4.8, 2.0));
            asphalt *= (1.0 - (trackLeft + trackRight) * 0.14);

            // Dedicated Racing Lane (Left side u < 0) with crisp Yellow racing stripes matching Map Legend!
            if (u < -0.04 && u > -0.92) {
                asphalt = mix(asphalt, vec3(0.082, 0.095, 0.120), 0.28);
                if (zoneKind > 0.5 && zoneKind < 1.5) {
                    // Highway Racing Shoulder Chevron
                    float raceEdge = smoothstep(0.84, 0.87, -u) * (1.0 - smoothstep(0.90, 0.92, -u));
                    float chev = step(0.5, fract(v * 0.28));
                    vec3 chevCol = mix(vec3(0.96, 0.72, 0.14), vec3(0.94, 0.95, 0.97), chev);
                    asphalt = mix(asphalt, chevCol, raceEdge * 0.88);
                }
            }

            // Left outer edge = Yellow Racing Lane boundary; Right outer edge = White Normal Lane boundary
            float leftEdge = smoothstep(0.91, 0.93, -u) * (1.0 - smoothstep(0.96, 0.98, -u));
            float rightEdge = smoothstep(0.91, 0.93, u) * (1.0 - smoothstep(0.96, 0.98, u));
            asphalt = mix(asphalt, vec3(0.98, 0.80, 0.16), leftEdge * 0.94);
            asphalt = mix(asphalt, vec3(0.92, 0.94, 0.96), rightEdge * 0.94);

            // Double center divider separating Yellow Racing Lane (left) vs White Normal Traffic Lane (right)
            float centerLeftYellow = (1.0 - smoothstep(0.012, 0.022, abs(u + 0.028)));
            float centerRightWhite = (1.0 - smoothstep(0.012, 0.022, abs(u - 0.028)));
            asphalt = mix(asphalt, vec3(0.98, 0.80, 0.16), centerLeftYellow * 0.94);
            asphalt = mix(asphalt, vec3(0.92, 0.94, 0.96), centerRightWhite * 0.88);

            // Dashed sub-lane dividers: Yellow dashes in Racing Lane (-0.48), White dashes in Normal Lane (+0.48)
            float dashMask = step(0.45, fract(v * 0.085));
            float racingSubDash = (1.0 - smoothstep(0.014, 0.024, abs(u + 0.48))) * dashMask;
            float normalSubDash = (1.0 - smoothstep(0.014, 0.024, abs(u - 0.48))) * dashMask;
            asphalt = mix(asphalt, vec3(0.96, 0.78, 0.20), racingSubDash * 0.82);
            asphalt = mix(asphalt, vec3(0.90, 0.92, 0.95), normalSubDash * 0.82);

            // Airport Runway bold centerline blocks
            if (zoneKind > 3.5 && zoneKind < 4.5) {
                float rwDash = step(0.40, fract(v * 0.045));
                float rwCenter = (1.0 - smoothstep(0.04, 0.07, abs(u))) * rwDash;
                asphalt = mix(asphalt, vec3(0.95, 0.96, 0.98), rwCenter * 0.85);
            }

            // Urban Zebra Pedestrian Crosswalks in City every 145m
            if (zoneKind < 0.5) {
                float crossPhase = mod(v + 35.0, 145.0);
                if (crossPhase < 4.2 && abs(u) < 0.88) {
                    float stripe = step(0.46, fract((u + 1.0) * 6.0));
                    asphalt = mix(asphalt, vec3(0.90, 0.91, 0.93), stripe * 0.85);
                }
            }

            // Start/Finish checkered line near v = 0..3.6m
            if (v >= 0.0 && v < 3.6 && abs(u) < 0.90) {
                float cx = floor((u + 1.0) * 8.0);
                float cz = floor(v * 1.4);
                float checker = mod(cx + cz, 2.0);
                asphalt = mix(vec3(0.08), vec3(0.95), checker);
            }

            // Wet asphalt puddles & specular sheen
            float puddleNoise = hash21(floor(vWorldPos.xz * 0.16));
            float puddle = smoothstep(0.50, 0.88, puddleNoise) * uWetness;
            asphalt *= mix(1.0, 0.68, uWetness * 0.85 + puddle * 0.25);

            float hemi = N.y * 0.5 + 0.5;
            vec3 ambient = mix(uAmbientGround, uAmbientSky, hemi) * asphalt;
            float ndotl = max(dot(N, L), 0.0);
            vec3 diffuse = asphalt * uSunColor * ndotl * 0.95;

            if (uLightningFlash > 0.01) {
                diffuse += asphalt * vec3(0.70, 0.85, 1.0) * uLightningFlash * (0.65 + puddle * 0.85);
            }

            float ndoth = max(dot(N, H), 0.0);
            float wetSheen = 0.28 + (1.0 - abs(u)) * 0.14 + uWetness * 0.65 + puddle * 1.45;
            float specPow = mix(40.0, 110.0, clamp(uWetness * 0.6 + puddle * 0.5, 0.0, 1.0));
            vec3 specular = (uSunColor + vec3(0.65, 0.82, 1.0) * uLightningFlash * 1.3) * pow(ndoth, specPow) * wetSheen;

            if (puddle > 0.05) {
                float viewAngle = pow(1.0 - max(dot(N, V), 0.0), 2.2);
                ambient += uAmbientSky * puddle * (0.28 + viewAngle * 0.75);
            }

            vec3 toRoad = vWorldPos - uCarPos;
            float roadDist = length(toRoad);
            if (roadDist < 48.0 && uHeadlightIntensity > 0.05) {
                vec3 dirToRoad = toRoad / max(roadDist, 0.001);
                float cone = smoothstep(0.75, 0.96, dot(dirToRoad, normalize(uCarForward)));
                float atten = (1.0 - smoothstep(4.0, 48.0, roadDist));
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

    val WATER_VERTEX = """
        uniform mat4 uMvpMatrix;
        uniform mat4 uModelMatrix;
        attribute vec3 aPosition;
        attribute vec3 aWaterCoord;
        varying vec3 vWorldPos;
        varying vec3 vWaterCoord;

        void main() {
            vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
            vWorldPos = worldPos.xyz;
            vWaterCoord = aWaterCoord;
            gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
        }
    """.trimIndent()

    val WATER_FRAGMENT = """
        precision highp float;
        uniform vec3 uCameraPos;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uAmbientSky;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform float uTimeSec;
        uniform float uLightningFlash;

        varying vec3 vWorldPos;
        varying vec3 vWaterCoord;

        void main() {
            vec3 V = normalize(uCameraPos - vWorldPos);
            vec3 L = normalize(uSunDir);

            float isWaterfall = vWaterCoord.z;

            if (isWaterfall > 0.5) {
                // Cascading animated 3D alpine waterfall with sunlit aerated white foam
                float fallV = vWaterCoord.y - uTimeSec * 2.4;
                float strand1 = sin(vWaterCoord.x * 16.0 + fallV * 9.0) * 0.5 + 0.5;
                float strand2 = sin(vWaterCoord.x * 29.0 - fallV * 14.0) * 0.5 + 0.5;
                float foam = smoothstep(0.35, 0.92, strand1 * 0.55 + strand2 * 0.45);
                float baseSpray = 1.0 - smoothstep(0.0, 0.18, vWaterCoord.y);
                float topLip = smoothstep(0.86, 1.0, vWaterCoord.y);

                vec3 aquaBody = mix(vec3(0.14, 0.52, 0.72), vec3(0.88, 0.96, 1.0), clamp(foam * 0.85 + baseSpray + topLip * 0.6, 0.0, 1.0));
                vec3 lit = aquaBody * (uAmbientSky * 0.85 + uSunColor * 0.65 + vec3(0.45) * uLightningFlash);
                float camDist = length(uCameraPos - vWorldPos);
                float fogFactor = clamp(exp(-pow(camDist * uFogDensity, 1.50)), 0.0, 1.0);
                gl_FragColor = vec4(mix(uFogColor, lit, fogFactor), 0.90);
                return;
            }

            // Shimmering open-world bay, ocean & canyon river water
            vec2 p = vWorldPos.xz;
            float w1 = sin(p.x * 0.19 + uTimeSec * 1.45) * cos(p.y * 0.16 - uTimeSec * 1.15);
            float w2 = sin((p.x + p.y) * 0.34 - uTimeSec * 2.10);
            vec3 N = normalize(vec3((w1 + w2) * 0.08, 1.0, (w1 - w2) * 0.08));

            float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.0);
            vec3 deepWater = vec3(0.03, 0.16, 0.28) * (0.65 + uAmbientSky.b * 0.65);
            vec3 shallowReflect = mix(uFogColor * 0.85, uAmbientSky * 1.35 + uSunColor * 0.25, 0.55);
            vec3 waterColor = mix(deepWater, shallowReflect, clamp(0.18 + fresnel * 0.85, 0.0, 0.94));

            vec3 H = normalize(L + V);
            float sparkle = pow(max(dot(N, H), 0.0), 110.0) * 1.65;
            waterColor += uSunColor * sparkle;
            waterColor += vec3(0.65, 0.82, 1.0) * uLightningFlash * (0.35 + sparkle * 0.4);

            float camDist = length(uCameraPos - vWorldPos);
            float fogFactor = clamp(exp(-pow(camDist * uFogDensity, 1.50)), 0.0, 1.0);
            vec3 finalColor = mix(uFogColor, waterColor, fogFactor);

            gl_FragColor = vec4(finalColor, 0.86);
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
        precision highp float;
        uniform vec3 uSkyZenith;
        uniform vec3 uSkyHorizon;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform float uTimeSec;
        uniform float uCloudStrength;
        uniform float uStarStrength;
        varying vec3 vDir;

        float hash21(vec2 p) {
            p = fract(p * vec2(123.34, 456.21));
            p += dot(p, p + 45.32);
            return fract(p.x * p.y);
        }

        float valueNoise(vec2 p) {
            vec2 i = floor(p);
            vec2 f = fract(p);
            f = f * f * (3.0 - 2.0 * f);
            float a = hash21(i);
            float b = hash21(i + vec2(1.0, 0.0));
            float c = hash21(i + vec2(0.0, 1.0));
            float d = hash21(i + vec2(1.0, 1.0));
            return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
        }

        float fbm(vec2 p) {
            float v = 0.0;
            float amp = 0.5;
            for (int i = 0; i < 4; i++) {
                v += amp * valueNoise(p);
                p *= 2.08;
                amp *= 0.5;
            }
            return v;
        }

        void main() {
            vec3 d = normalize(vDir);
            float h = clamp(d.y, 0.0, 1.0);
            vec3 sky = mix(uSkyHorizon, uSkyZenith, pow(h, 0.55));

            // Twinkling stars at dusk / night
            if (uStarStrength > 0.02 && d.y > 0.06) {
                vec2 starUv = d.xz / (d.y + 0.35) * 95.0;
                float sHash = hash21(floor(starUv));
                float star = smoothstep(0.992, 0.999, sHash) * smoothstep(0.06, 0.35, d.y);
                sky += vec3(0.85, 0.92, 1.0) * star * uStarStrength * 1.1;
            }

            // Drifting volumetric-look layered clouds across the sky dome
            if (d.y > 0.025 && uCloudStrength > 0.02) {
                vec2 cloudUv = d.xz / (d.y + 0.16) * 0.85 + vec2(uTimeSec * 0.012, uTimeSec * 0.005);
                float c1 = fbm(cloudUv * 2.2);
                float c2 = fbm(cloudUv * 4.5 + vec2(3.1, 1.7));
                float density = smoothstep(0.47, 0.78, c1 * 0.72 + c2 * 0.28);
                float horizonFade = smoothstep(0.025, 0.22, d.y);
                float sunScatter = pow(max(dot(d, normalize(uSunDir)), 0.0), 4.0) * 0.42;
                vec3 cloudDark = mix(uSkyHorizon * 0.65, uSkyZenith * 0.85, 0.4);
                vec3 cloudLit = mix(vec3(0.96, 0.97, 1.0), uSunColor * 1.12, 0.38 + sunScatter);
                vec3 cloudCol = mix(cloudDark, cloudLit, clamp(c1 + sunScatter, 0.15, 1.0));
                sky = mix(sky, cloudCol, density * horizonFade * uCloudStrength * 0.82);
            }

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
