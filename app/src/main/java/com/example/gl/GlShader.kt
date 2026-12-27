package com.example.gl

import android.opengl.GLES20

class GlShader {
  val program: Int

  val uMvp: Int
  val uModel: Int
  val uNormalMat: Int
  val uCameraPos: Int
  val uColorTint: Int
  val uAlpha: Int
  val uUseTexture: Int
  val uTexture: Int
  val uShininess: Int
  val uSpecStrength: Int
  val uEmissive: Int
  val uPointLightPos: Int
  val uPointLightColor: Int
  val uPointLightStrength: Int
  val uAmbientBoost: Int
  val uLightGain: Int
  val uLightWarmth: Int

  val aPos: Int
  val aNormal: Int
  val aTexCoord: Int

  init {
    val vs = compile(GLES20.GL_VERTEX_SHADER, VERTEX_SRC)
    val fs = compile(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SRC)
    program = GLES20.glCreateProgram()
    GLES20.glAttachShader(program, vs)
    GLES20.glAttachShader(program, fs)
    GLES20.glLinkProgram(program)

    val linked = IntArray(1)
    GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linked, 0)
    if (linked[0] == 0) {
      val log = GLES20.glGetProgramInfoLog(program)
      GLES20.glDeleteProgram(program)
      throw RuntimeException("Shader link failed: $log")
    }

    uMvp = GLES20.glGetUniformLocation(program, "uMvp")
    uModel = GLES20.glGetUniformLocation(program, "uModel")
    uNormalMat = GLES20.glGetUniformLocation(program, "uNormalMat")
    uCameraPos = GLES20.glGetUniformLocation(program, "uCameraPos")
    uColorTint = GLES20.glGetUniformLocation(program, "uColorTint")
    uAlpha = GLES20.glGetUniformLocation(program, "uAlpha")
    uUseTexture = GLES20.glGetUniformLocation(program, "uUseTexture")
    uTexture = GLES20.glGetUniformLocation(program, "uTexture")
    uShininess = GLES20.glGetUniformLocation(program, "uShininess")
    uSpecStrength = GLES20.glGetUniformLocation(program, "uSpecStrength")
    uEmissive = GLES20.glGetUniformLocation(program, "uEmissive")
    uPointLightPos = GLES20.glGetUniformLocation(program, "uPointLightPos")
    uPointLightColor = GLES20.glGetUniformLocation(program, "uPointLightColor")
    uPointLightStrength = GLES20.glGetUniformLocation(program, "uPointLightStrength")
    uAmbientBoost = GLES20.glGetUniformLocation(program, "uAmbientBoost")
    uLightGain = GLES20.glGetUniformLocation(program, "uLightGain")
    uLightWarmth = GLES20.glGetUniformLocation(program, "uLightWarmth")

    aPos = GLES20.glGetAttribLocation(program, "aPos")
    aNormal = GLES20.glGetAttribLocation(program, "aNormal")
    aTexCoord = GLES20.glGetAttribLocation(program, "aTexCoord")
  }

  private fun compile(type: Int, src: String): Int {
    val shader = GLES20.glCreateShader(type)
    GLES20.glShaderSource(shader, src)
    GLES20.glCompileShader(shader)
    val compiled = IntArray(1)
    GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
    if (compiled[0] == 0) {
      val log = GLES20.glGetShaderInfoLog(shader)
      GLES20.glDeleteShader(shader)
      throw RuntimeException("Shader compile failed: $log")
    }
    return shader
  }

  companion object {
    private const val VERTEX_SRC = """
      uniform mat4 uMvp;
      uniform mat4 uModel;
      uniform mat3 uNormalMat;

      attribute vec3 aPos;
      attribute vec3 aNormal;
      attribute vec2 aTexCoord;

      varying vec3 vWorldPos;
      varying vec3 vNormal;
      varying vec2 vUv;

      void main() {
        vec4 world = uModel * vec4(aPos, 1.0);
        vWorldPos = world.xyz;
        vNormal = normalize(uNormalMat * aNormal);
        vUv = aTexCoord;
        gl_Position = uMvp * vec4(aPos, 1.0);
      }
    """

    private const val FRAGMENT_SRC = """
      precision mediump float;

      uniform sampler2D uTexture;
      uniform float uUseTexture;
      uniform vec3 uColorTint;
      uniform float uAlpha;
      uniform vec3 uCameraPos;
      uniform float uShininess;
      uniform float uSpecStrength;
      uniform float uEmissive;
      uniform vec3 uPointLightPos;
      uniform vec3 uPointLightColor;
      uniform float uPointLightStrength;
      uniform float uAmbientBoost;
      uniform float uLightGain;
      uniform float uLightWarmth;

      varying vec3 vWorldPos;
      varying vec3 vNormal;
      varying vec2 vUv;

      void main() {
        vec3 baseColor = uColorTint;
        if (uUseTexture > 0.5) {
          baseColor *= texture2D(uTexture, vUv).rgb;
        }

        if (uEmissive > 0.5) {
          gl_FragColor = vec4(baseColor, uAlpha);
          return;
        }

        vec3 N = normalize(vNormal);
        if (!gl_FrontFacing) {
          N = -N;
        }
        vec3 V = normalize(uCameraPos - vWorldPos);

        // Warm overhead key light
        vec3 L1 = normalize(vec3(0.55, 0.92, 0.65));
        float diff1 = max(dot(N, L1), 0.0);
        vec3 H1 = normalize(L1 + V);
        float spec1 = pow(max(dot(N, H1), 0.0), uShininess) * uSpecStrength;

        // Soft cool fill light from opposite side
        vec3 L2 = normalize(vec3(-0.7, 0.45, -0.5));
        float diff2 = max(dot(N, L2), 0.0);

        // Rim light for rich silhouette on carved wooden pieces
        float rim = pow(1.0 - max(dot(N, V), 0.0), 3.0) * 0.28;

        // Dynamic battle point light (flash, lightning, cannon fire!)
        vec3 pVec = uPointLightPos - vWorldPos;
        float pDist = length(pVec);
        vec3 Lp = pVec / max(pDist, 0.001);
        float atten = uPointLightStrength / (1.0 + 0.35 * pDist + 0.18 * pDist * pDist);
        float pDiff = max(dot(N, Lp), 0.0) * atten;
        vec3 Hp = normalize(Lp + V);
        float pSpec = pow(max(dot(N, Hp), 0.0), max(uShininess * 0.7, 8.0)) * uSpecStrength * atten * 0.8;

        // Smooth cool (-1.0) <-> warm (+1.0) lighting tint
        vec3 warmTint = mix(vec3(0.84, 0.93, 1.10), vec3(1.12, 0.96, 0.76), clamp(uLightWarmth * 0.5 + 0.5, 0.0, 1.0));
        vec3 keyColor = vec3(1.0, 0.96, 0.90) * warmTint;
        vec3 rimColor = mix(vec3(0.76, 0.88, 1.0), vec3(1.0, 0.86, 0.58), clamp(uLightWarmth * 0.5 + 0.5, 0.0, 1.0));

        vec3 ambient = baseColor * (0.36 + uAmbientBoost) * mix(vec3(1.0), warmTint, 0.45);
        vec3 lit = (ambient
          + baseColor * diff1 * keyColor * 0.80
          + baseColor * diff2 * vec3(0.76, 0.84, 0.96) * 0.34
          + baseColor * rim * rimColor
          + keyColor * spec1) * uLightGain
          + baseColor * pDiff * uPointLightColor
          + uPointLightColor * pSpec;

        // Subtle warm distance fade pushed well past zoomed-out camera distances
        float distCam = length(uCameraPos - vWorldPos);
        float fog = clamp((distCam - 28.0) / 22.0, 0.0, 0.24);
        vec3 fogColor = vec3(0.085, 0.055, 0.032);
        lit = mix(lit, fogColor, fog);

        gl_FragColor = vec4(clamp(lit, 0.0, 1.0), uAlpha);
      }
    """
  }
}
