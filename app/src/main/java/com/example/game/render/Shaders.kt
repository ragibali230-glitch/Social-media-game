package com.example.game.render

import android.opengl.GLES20
import android.util.Log

object Shaders {
    private const val TAG = "AppSmashShaders"

    // 1. Studio Cyclorama Gradient Backdrop (dark slate to warm studio glow)
    const val CYCLORAMA_VERT = """
        attribute vec3 aPos;
        varying vec2 vUv;
        void main() {
            vUv = aPos.xy * 0.5 + 0.5;
            gl_Position = vec4(aPos.xy, 0.999, 1.0);
        }
    """

    const val CYCLORAMA_FRAG = """
        precision mediump float;
        varying vec2 vUv;
        uniform vec3 uAccentColor;
        uniform float uTime;
        void main() {
            vec2 center = vec2(0.50, 0.58);
            float d = length((vUv - center) * vec2(1.0, 1.28));
            vec3 topCol = vec3(0.055, 0.082, 0.145);
            vec3 midCol = vec3(0.115, 0.145, 0.215);
            vec3 botCol = vec3(0.042, 0.058, 0.105);
            vec3 warmSpot = vec3(0.24, 0.20, 0.22);

            vec3 base = mix(botCol, midCol, smoothstep(0.0, 0.48, vUv.y));
            base = mix(base, topCol, smoothstep(0.55, 1.0, vUv.y));

            float spot = exp(-d * d * 2.8);
            base += warmSpot * spot * 0.55;
            base += uAccentColor * exp(-d * d * 4.5) * 0.14;

            // Subtle horizon studio bounce line
            float horizon = exp(-pow((vUv.y - 0.36) * 5.2, 2.0));
            base += vec3(0.10, 0.12, 0.16) * horizon * 0.45;

            // Subtle vignette
            float vig = smoothstep(0.45, 1.15, length((vUv - vec2(0.5)) * vec2(1.15, 1.0)));
            base *= mix(1.0, 0.62, vig);

            gl_FragColor = vec4(base, 1.0);
        }
    """

    // 2. PBR-Inspired Glossy Clearcoat Tile & Chrome Orb Shader with Analytical RoomEnvironment Reflections
    const val PBR_VERT = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        attribute vec3 aPos;
        attribute vec3 aNormal;
        attribute vec2 aUv;
        attribute float aFaceMask;
        varying vec3 vWorldPos;
        varying vec3 vWorldNormal;
        varying vec2 vUv;
        varying float vFaceMask;
        void main() {
            vec4 wp = uModel * vec4(aPos, 1.0);
            vWorldPos = wp.xyz;
            vWorldNormal = normalize(mat3(uModel[0].xyz, uModel[1].xyz, uModel[2].xyz) * aNormal);
            vUv = aUv;
            vFaceMask = aFaceMask;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val PBR_FRAG = """
        precision mediump float;
        uniform sampler2D uTex;
        uniform float uUseTex;
        uniform vec3 uSideColor;
        uniform vec3 uEmissive;
        uniform float uEmissiveStrength;
        uniform float uMetallic;
        uniform float uRoughness;
        uniform float uClearcoat;
        uniform vec3 uCamPos;
        uniform vec3 uAccentColor;
        varying vec3 vWorldPos;
        varying vec3 vWorldNormal;
        varying vec2 vUv;
        varying float vFaceMask;

        // Analytical HDR-style RoomEnvironment studio softbox panels
        vec3 sampleRoomEnv(vec3 R) {
            vec3 sky = mix(vec3(0.08, 0.11, 0.17), vec3(0.26, 0.30, 0.38), smoothstep(-0.2, 0.9, R.y));
            // Top warm main softbox
            float topBox = smoothstep(0.62, 0.92, R.y) * smoothstep(-0.55, 0.0, R.z);
            sky += vec3(1.18, 1.12, 1.04) * topBox;
            // Left cool cyan rim softbox
            float leftBox = smoothstep(0.48, 0.88, -R.x) * smoothstep(-0.3, 0.65, R.y);
            sky += vec3(0.48, 0.86, 1.25) * leftBox * 0.95;
            // Right warm studio fill strip
            float rightBox = smoothstep(0.55, 0.90, R.x) * smoothstep(-0.15, 0.55, R.y);
            sky += vec3(1.15, 0.80, 0.62) * rightBox * 0.72;
            // Front camera studio bounce
            float frontBox = smoothstep(0.58, 0.96, R.z) * smoothstep(-0.2, 0.75, R.y);
            sky += vec3(0.62, 0.66, 0.76) * frontBox * 0.55;
            // Dark reflective studio floor reflection
            float floorBand = smoothstep(0.0, -0.45, R.y);
            sky = mix(sky, vec3(0.05, 0.07, 0.11) + uAccentColor * 0.06, floorBand * 0.78);
            return sky;
        }

        void main() {
            vec3 N = normalize(vWorldNormal);
            vec3 V = normalize(uCamPos - vWorldPos);
            vec3 R = reflect(-V, N);

            vec3 albedo = uSideColor;
            if (uUseTex > 0.5 && vFaceMask > 0.5) {
                albedo = texture2D(uTex, vUv).rgb;
            }

            // Key, fill, and rim directional lights
            vec3 L1 = normalize(vec3(0.55, 0.85, 0.65));
            vec3 L2 = normalize(vec3(-0.75, 0.42, 0.35));
            vec3 L3 = normalize(vec3(0.15, 0.48, -0.86));

            float diff1 = max(dot(N, L1), 0.0);
            float diff2 = max(dot(N, L2), 0.0);
            float diff3 = max(dot(N, L3), 0.0);

            // Soft studio hemisphere ambient
            vec3 hemi = mix(vec3(0.10, 0.12, 0.18), vec3(0.32, 0.34, 0.40), N.y * 0.5 + 0.5);
            vec3 diffuse = albedo * (hemi + vec3(0.95, 0.92, 0.88) * diff1 * 0.65 + vec3(0.45, 0.62, 0.85) * diff2 * 0.25);

            // Base specular lobe
            vec3 H1 = normalize(L1 + V);
            float specPow = mix(96.0, 26.0, uRoughness);
            float specBase = pow(max(dot(N, H1), 0.0), specPow);

            // Sharp Clearcoat specular lobe (roughness 0.08 feel)
            float specCoat = pow(max(dot(N, H1), 0.0), 140.0) * uClearcoat;
            vec3 H2 = normalize(L2 + V);
            float specRim = pow(max(dot(N, H2), 0.0), 90.0) * 0.55 * uClearcoat;

            // Schlick Fresnel
            float ndv = max(dot(N, V), 0.0);
            float fresnel = 0.04 + 0.96 * pow(1.0 - ndv, 4.5);

            vec3 env = sampleRoomEnv(R);
            vec3 dielectric = diffuse * (1.0 - fresnel * 0.35) + env * fresnel * (0.42 + uClearcoat * 0.55);
            vec3 metallicCol = env * mix(vec3(1.0), albedo, 0.45) + albedo * diff1 * 0.15;

            vec3 col = mix(dielectric, metallicCol, uMetallic);
            col += vec3(1.0, 0.98, 0.94) * (specBase * 0.32 + specCoat * 0.95);
            col += vec3(0.60, 0.86, 1.0) * specRim;
            // Subtle back-rim studio outline
            col += vec3(0.45, 0.72, 1.0) * pow(1.0 - ndv, 3.2) * (0.18 + diff3 * 0.35);
            col += uEmissive * uEmissiveStrength;

            // Subtle depth fog toward dark studio slate
            float dist = length(uCamPos - vWorldPos);
            float fog = smoothstep(13.5, 29.0, dist);
            col = mix(col, vec3(0.06, 0.085, 0.14), fog * 0.65);

            // Gentle tone-mapping
            col = col / (col + vec3(0.90)) * 1.15;
            gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
        }
    """

    // 3. Reflective Studio Pedestal Stage Shader
    const val STAGE_VERT = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        attribute vec3 aPos;
        attribute vec3 aNormal;
        attribute vec2 aUv;
        attribute float aFaceMask;
        varying vec3 vWorldPos;
        varying vec3 vWorldNormal;
        varying vec2 vLocalPos;
        varying float vFaceMask;
        void main() {
            vec4 wp = uModel * vec4(aPos, 1.0);
            vWorldPos = wp.xyz;
            vWorldNormal = normalize(mat3(uModel[0].xyz, uModel[1].xyz, uModel[2].xyz) * aNormal);
            vLocalPos = aPos.xz;
            vFaceMask = aFaceMask;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val STAGE_FRAG = """
        precision mediump float;
        uniform vec3 uCamPos;
        uniform vec3 uAccentColor;
        uniform float uIsRotating;
        varying vec3 vWorldPos;
        varying vec3 vWorldNormal;
        varying vec2 vLocalPos;
        varying float vFaceMask;

        void main() {
            vec3 N = normalize(vWorldNormal);
            vec3 V = normalize(uCamPos - vWorldPos);
            vec3 L1 = normalize(vec3(0.45, 0.90, 0.55));
            float diff = max(dot(N, L1), 0.0);

            float r = length(vLocalPos);
            vec3 base = mix(vec3(0.11, 0.14, 0.21), vec3(0.055, 0.075, 0.125), smoothstep(0.0, 1.02, r));

            if (vFaceMask > 0.5) {
                // Sleek concentric studio grooves + glowing outer accent ring
                float ring1 = smoothstep(0.012, 0.0, abs(r - 0.92));
                float ring2 = smoothstep(0.008, 0.0, abs(r - 0.62));
                float ring3 = smoothstep(0.007, 0.0, abs(r - 0.32));
                base += uAccentColor * (ring1 * 0.72 + ring2 * 0.22 + ring3 * 0.12);

                // Subtle rotating radial index ticks for Level 6 Boss stage
                if (uIsRotating > 0.5) {
                    float ang = atan(vLocalPos.y, vLocalPos.x);
                    float tick = smoothstep(0.95, 0.995, cos(ang * 12.0)) * smoothstep(0.76, 0.88, r) * smoothstep(0.94, 0.88, r);
                    base += uAccentColor * tick * 0.55;
                }
            } else {
                // Chamfered side skirt metallic rim
                float rimBand = smoothstep(0.12, 0.0, abs(vWorldPos.y + 0.06));
                base += uAccentColor * rimBand * 0.35;
            }

            vec3 H = normalize(L1 + V);
            float spec = pow(max(dot(N, H), 0.0), 64.0) * 0.42;
            float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.8);
            vec3 envSheen = mix(vec3(0.08, 0.11, 0.18), vec3(0.32, 0.36, 0.46), smoothstep(0.0, 0.8, reflect(-V, N).y));

            vec3 col = base * (0.65 + diff * 0.55) + envSheen * fresnel * 0.45 + vec3(1.0) * spec;
            gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
        }
    """

    // 4. Soft Contact & Projected Shadow Blob Shader
    const val SHADOW_VERT = """
        uniform mat4 uMVP;
        attribute vec3 aPos;
        attribute vec2 aUv;
        varying vec2 vUv;
        void main() {
            vUv = aUv;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val SHADOW_FRAG = """
        precision mediump float;
        uniform float uAlpha;
        varying vec2 vUv;
        void main() {
            float d = length((vUv - vec2(0.5)) * 2.0);
            float a = smoothstep(1.0, 0.18, d) * uAlpha;
            gl_FragColor = vec4(0.01, 0.02, 0.05, a);
        }
    """

    // 5. Luminous Trajectory / Particle / Launch Ring Shader
    const val GLOW_VERT = """
        uniform mat4 uMVP;
        attribute vec3 aPos;
        attribute vec2 aUv;
        varying vec2 vUv;
        void main() {
            vUv = aUv;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val GLOW_FRAG = """
        precision mediump float;
        uniform vec3 uColor;
        uniform float uAlpha;
        uniform float uRingMode;
        varying vec2 vUv;
        void main() {
            if (uRingMode > 0.5) {
                float d = length((vUv - vec2(0.5)) * 2.0);
                float ring = smoothstep(0.16, 0.02, abs(d - 0.78));
                float core = smoothstep(0.55, 0.0, d) * 0.22;
                gl_FragColor = vec4(uColor, (ring + core) * uAlpha);
            } else {
                gl_FragColor = vec4(uColor, uAlpha);
            }
        }
    """

    fun buildProgram(vertSrc: String, fragSrc: String): Int {
        val v = compileShader(GLES20.GL_VERTEX_SHADER, vertSrc)
        val f = compileShader(GLES20.GL_FRAGMENT_SHADER, fragSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, v)
        GLES20.glAttachShader(prog, f)
        GLES20.glLinkProgram(prog)
        val status = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(TAG, "Program link error: ${GLES20.glGetProgramInfoLog(prog)}")
        }
        GLES20.glDeleteShader(v)
        GLES20.glDeleteShader(f)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(TAG, "Shader compile error: ${GLES20.glGetShaderInfoLog(shader)}")
        }
        return shader
    }
}
