package com.example.gl

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.chess.BoardTheme
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.chess.TabletopArena
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class ChessRenderer(
  private val onBattleImpact: (PieceType, Int) -> Unit,
  private val onBattleFinished: (ActiveBattle) -> Unit,
) : GLSurfaceView.Renderer {

  private lateinit var shader: GlShader
  private lateinit var textures: WoodTextures
  private lateinit var meshes: ChessPieceMeshes
  private lateinit var arenaEnv: ArenaEnvironment
  private val arenaLightBuf = FloatArray(7)

  // EGL context epoch & per-frame GL state cache to avoid redundant driver calls
  private var glContextEpoch = 0
  private var boundVboId = -1
  private var boundTexId = -1
  private var boundUseTexture = -1f
  private var boundEmissive = -1f

  @Volatile
  var snapshot: BoardRenderSnapshot = BoardRenderSnapshot()

  @Volatile
  private var userYawDelta: Float = 0f

  @Volatile
  private var userPitchDelta: Float = 0f

  @Volatile
  private var userZoomScale: Float = 1.0f

  private var cachedWhiteCapSource: List<com.example.chess.ChessPiece> = emptyList()
  private var cachedWhiteCapSorted: List<com.example.chess.ChessPiece> = emptyList()
  private var cachedBlackCapSource: List<com.example.chess.ChessPiece> = emptyList()
  private var cachedBlackCapSorted: List<com.example.chess.ChessPiece> = emptyList()

  private var viewWidth = 1
  private var viewHeight = 1
  private var currentFovYDeg = 42f

  private val projMat = FloatArray(16)
  private val viewMat = FloatArray(16)
  private val vpMat = FloatArray(16)
  private val invVpMat = FloatArray(16)
  private val modelMat = FloatArray(16)
  private val mvpMat = FloatArray(16)
  private val normalMat = FloatArray(9)

  // Smooth camera state
  private var camPosX = 0f; private var camPosY = 9f; private var camPosZ = 9f
  private var camLookX = 0f; private var camLookY = 0.2f; private var camLookZ = 0f
  private var camInitialized = false

  // Battle runtime state (includes micro hitstop freeze-frame!)
  private var currentBattleId: Long = -1L
  private var battleImpactFired = false
  private var battleFinishFired = false
  private var splinters: List<SplinterParticle> = emptyList()
  private var lastFrameNanos = System.nanoTime()

  // Floating ambient sunlight dust motes
  private val dustMotes: List<DustMote> = List(26) { i ->
    DustMote(
      baseX = (Random.nextFloat() - 0.5f) * 9.5f,
      baseY = 0.6f + Random.nextFloat() * 3.8f,
      baseZ = (Random.nextFloat() - 0.5f) * 9.5f,
      phase = i * 0.7f,
      speed = 0.28f + Random.nextFloat() * 0.34f,
      radius = 0.025f + Random.nextFloat() * 0.030f,
    )
  }

  // Dynamic point light updated each frame by active battle / promotion
  private var ptLightX = 0f
  private var ptLightY = 2f
  private var ptLightZ = 0f
  private var ptLightR = 1f
  private var ptLightG = 0.85f
  private var ptLightB = 0.55f
  private var ptLightStrength = 0f
  private var ambientBoost = 0f

  fun adjustOrbit(dxDeg: Float, dyDeg: Float) {
    userYawDelta += dxDeg
    userPitchDelta = (userPitchDelta + dyDeg).coerceIn(-18f, 22f)
  }

  fun resetOrbit() {
    userYawDelta = 0f
    userPitchDelta = 0f
  }

  fun resetCameraAndZoom() {
    userYawDelta = 0f
    userPitchDelta = 0f
    userZoomScale = 1.0f
  }

  /**
   * Pinch gesture helper: current view (1.0f) is all the way in; pinching closer zooms out up to 1.82x.
   */
  fun adjustZoom(scaleFactor: Float) {
    if (scaleFactor > 0.01f) {
      userZoomScale = (userZoomScale / scaleFactor).coerceIn(1.0f, 1.82f)
    }
  }

  fun screenToBoardPlane(x: Float, y: Float): Pair<Float, Float>? {
    if (viewWidth <= 1 || viewHeight <= 1) return null
    val inv = FloatArray(16)
    synchronized(invVpMat) {
      System.arraycopy(invVpMat, 0, inv, 0, 16)
    }
    val ndcX = (2f * x) / viewWidth - 1f
    val ndcY = 1f - (2f * y) / viewHeight

    val near = FloatArray(4)
    val far = FloatArray(4)
    Matrix.multiplyMV(near, 0, inv, 0, floatArrayOf(ndcX, ndcY, -1f, 1f), 0)
    Matrix.multiplyMV(far, 0, inv, 0, floatArrayOf(ndcX, ndcY, 1f, 1f), 0)
    if (abs(near[3]) < 1e-6f || abs(far[3]) < 1e-6f) return null

    val nx = near[0] / near[3]; val ny = near[1] / near[3]; val nz = near[2] / near[3]
    val fx = far[0] / far[3]; val fy = far[1] / far[3]; val fz = far[2] / far[3]

    val dy = fy - ny
    if (abs(dy) < 1e-6f) return null
    val t = (0.04f - ny) / dy
    if (t < 0f) return null
    val hitX = nx + t * (fx - nx)
    val hitZ = nz + t * (fz - nz)
    return hitX to hitZ
  }

  fun screenToBoardSquare(x: Float, y: Float): Square? {
    val (hitX, hitZ) = screenToBoardPlane(x, y) ?: return null
    val col = kotlin.math.floor(hitX + 4f).toInt()
    val row = kotlin.math.floor(hitZ + 4f).toInt()
    val sq = Square(row, col)
    return if (sq.isValid) sq else null
  }

  override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
    GLES20.glClearColor(0.086f, 0.058f, 0.035f, 1.0f)
    GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    GLES20.glDepthFunc(GLES20.GL_LEQUAL)
    GLES20.glDisable(GLES20.GL_CULL_FACE)
    GLES20.glEnable(GLES20.GL_BLEND)
    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

    glContextEpoch++
    shader = GlShader()
    textures = WoodTextures()
    meshes = ChessPieceMeshes()
    arenaEnv = ArenaEnvironment()
    lastFrameNanos = System.nanoTime()
  }

  override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
    viewWidth = width.coerceAtLeast(1)
    viewHeight = height.coerceAtLeast(1)
    GLES20.glViewport(0, 0, viewWidth, viewHeight)
    val aspect = viewWidth.toFloat() / viewHeight.toFloat()
    val fovY = if (aspect < 0.7f) 46f else if (aspect < 1.0f) 42f else 38f
    currentFovYDeg = fovY
    Matrix.perspectiveM(projMat, 0, fovY, aspect, 0.5f, 95f)
  }

  override fun onDrawFrame(gl: GL10?) {
    val now = System.nanoTime()
    val dt = ((now - lastFrameNanos) / 1e9f).coerceIn(0.001f, 0.05f)
    lastFrameNanos = now

    val snap = snapshot
    textures.ensureTheme(snap.boardTheme, snap.arena)

    // Matching sky / room backdrop tone per arena
    when (snap.arena) {
      TabletopArena.COURTYARD -> GLES20.glClearColor(0.145f, 0.190f, 0.275f, 1.0f)
      TabletopArena.LIBRARY -> GLES20.glClearColor(0.095f, 0.058f, 0.036f, 1.0f)
      TabletopArena.TAVERN -> GLES20.glClearColor(0.105f, 0.064f, 0.038f, 1.0f)
    }

    val battle = snap.activeBattle
    var battleProgress = 0f
    if (battle != null) {
      if (currentBattleId != battle.startTimeNanos) {
        currentBattleId = battle.startTimeNanos
        battleImpactFired = false
        battleFinishFired = false
        splinters = buildSplinters(
          worldX(battle.defenderSquare),
          worldZ(battle.defenderSquare),
          battle.attacker.type,
          battle.isGiantSlayer,
        )
      }
      val elapsedSec = ((now - battle.startTimeNanos) / 1e9f).coerceAtLeast(0f)
      // Dramatic micro hitstop freeze-frame (~58ms pause right at impact!)
      val rawP = elapsedSec / battle.durationSec
      val hitStart = 0.58f
      val hitLen = (0.058f / battle.durationSec).coerceIn(0.02f, 0.05f)
      battleProgress = when {
        rawP < hitStart -> rawP
        rawP < hitStart + hitLen -> hitStart
        else -> (rawP - hitLen) / (1f - hitLen)
      }.coerceIn(0f, 1.05f)

      if (!battleImpactFired && rawP >= hitStart) {
        battleImpactFired = true
        onBattleImpact(battle.attacker.type, battle.variant)
      }
      if (!battleFinishFired && battleProgress >= 1.0f) {
        battleFinishFired = true
        onBattleFinished(battle)
      }
    } else {
      currentBattleId = -1L
      battleImpactFired = false
      battleFinishFired = false
    }

    updateCameraAndLights(snap, battle, battleProgress, now, dt)

    GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
    GLES20.glUseProgram(shader.program)
    boundVboId = -1
    boundTexId = -1
    boundUseTexture = -1f
    boundEmissive = -1f
    GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
    GLES20.glUniform1i(shader.uTexture, 0)
    GLES20.glEnableVertexAttribArray(shader.aPos)
    GLES20.glEnableVertexAttribArray(shader.aNormal)
    GLES20.glEnableVertexAttribArray(shader.aTexCoord)
    GLES20.glUniform3f(shader.uCameraPos, camPosX, camPosY, camPosZ)
    GLES20.glUniform3f(shader.uPointLightPos, ptLightX, ptLightY, ptLightZ)
    GLES20.glUniform3f(shader.uPointLightColor, ptLightR, ptLightG, ptLightB)
    GLES20.glUniform1f(shader.uPointLightStrength, ptLightStrength)
    GLES20.glUniform1f(shader.uAmbientBoost, ambientBoost)
    GLES20.glUniform1f(shader.uLightGain, snap.brightness.coerceIn(0.55f, 1.85f))
    GLES20.glUniform1f(shader.uLightWarmth, snap.lightWarmth.coerceIn(-1f, 1f))

    // Tabletop, frame, engraved coordinates, and 64 tiles
    drawTabletopAndBoard(snap, now)

    // Physical wooden side trays holding captured 3D pieces!
    drawCapturedSideTrays(snap)

    // Persistent battle decals (scorch marks & radial wood cracks fading over 6 half-moves!)
    drawBattleDecals(snap)

    // Highlights & hints (subtle/hidden during battle)
    if (battle == null) {
      drawBoardHighlights(snap, now)
    }

    // Normal wooden pieces (with smooth simultaneous castling slide!)
    val slide = snap.activeSlide
    val slideT = if (slide != null) {
      ((now - slide.startTimeNanos) / 1e9f / slide.durationSec).coerceIn(0f, 1f)
    } else {
      1f
    }

    for (piece in snap.pieces) {
      if (battle != null && !battle.isPreview) {
        if (piece.id == battle.attacker.id || piece.id == battle.defender.id) continue
      }
      if (battle != null && battle.isPreview) {
        if (piece.square == battle.from || piece.square == battle.to || piece.square == battle.defenderSquare) continue
      }

      var wx = worldX(piece.square)
      var wz = worldZ(piece.square)
      var wy = 0f

      if (slide != null && slideT < 1f) {
        val eased = smoothStep(slideT)
        if (piece.id == slide.pieceId) {
          wx = lerp(worldX(slide.from), worldX(slide.to), eased)
          wz = lerp(worldZ(slide.from), worldZ(slide.to), eased)
          wy = if (piece.type == PieceType.KNIGHT) sin(slideT * PI.toFloat()) * 0.85f else sin(slideT * PI.toFloat()) * 0.14f
        } else if (piece.id == slide.secondaryPieceId && slide.secondaryFrom != null && slide.secondaryTo != null) {
          wx = lerp(worldX(slide.secondaryFrom), worldX(slide.secondaryTo), eased)
          wz = lerp(worldZ(slide.secondaryFrom), worldZ(slide.secondaryTo), eased)
          wy = sin(slideT * PI.toFloat()) * 0.22f
        }
      }

      drawShadow(wx, wz, if (wy > 0.05f) 0.82f else 1f, (0.42f - wy * 0.18f).coerceAtLeast(0.18f))
      val yaw = if (piece.color == PieceColor.WHITE) 0f else 180f
      drawWoodenPiece(piece.type, piece.color, wx, wy, wz, yawDeg = yaw)
    }

    // Pawn Promotion golden crown-forge VFX!
    snap.activePromotion?.let { promo ->
      val pt = ((now - promo.startTimeNanos) / 1e9f / promo.durationSec).coerceIn(0f, 1f)
      if (pt < 1f) {
        val px = worldX(promo.square); val pz = worldZ(promo.square)
        val fade = (1f - pt).coerceIn(0f, 1f)
        drawShockRing(px, pz, 0.35f + pt * 1.45f, 1.0f, 0.86f, 0.34f, fade * 0.92f)
        drawGlowSphere(px, 0.75f + pt * 0.55f, pz, 0.22f + sin(pt * PI.toFloat()) * 0.26f, 1.0f, 0.90f, 0.48f, fade * 0.52f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, px, 1.48f + pt * 0.45f, pz)
        Matrix.rotateM(modelMat, 0, pt * 360f, 0f, 1f, 0f)
        val cs = 0.85f + sin(pt * PI.toFloat()) * 0.38f
        Matrix.scaleM(modelMat, 0, cs, cs, cs)
        drawMesh(meshes.promoCrown, textures.burnishedBrass, 1.0f, 0.92f, 0.56f, 70f, 0.95f, fade)
      }
    }

    // Epic 3D capture battle
    if (battle != null && battleProgress <= 1.0f) {
      drawEpicBattle(battle, snap.boardTheme, battleProgress.coerceIn(0f, 1f), now)
    }

    // Ambient sunlit floating dust motes
    drawDustMotes(now, snap.boardTheme, snap.arena)

    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
  }

  private fun updateCameraAndLights(
    snap: BoardRenderSnapshot,
    battle: ActiveBattle?,
    bp: Float,
    nowNanos: Long,
    dt: Float,
  ) {
    val preset = snap.cameraPreset
    val baseYaw = (if (snap.boardFlipped) 180f else 0f) + preset.yawOffsetDeg + userYawDelta
    val idleDrift = if (snap.introIdleSpin && battle == null) sin(nowNanos / 2.2e9f) * 16f else 0f
    val yawRad = Math.toRadians((baseYaw + idleDrift).toDouble())
    val pitchRad = Math.toRadians((preset.pitchDeg + userPitchDelta).coerceIn(22f, 78f).toDouble())

    val aspect = viewWidth.toFloat() / viewHeight.toFloat()
    val portraitScale = if (aspect < 0.7f) 1.24f else if (aspect < 1.0f) 1.1f else 0.94f
    val dist = preset.distance * portraitScale * userZoomScale

    var targetX = (sin(yawRad) * cos(pitchRad) * dist).toFloat()
    var targetY = (sin(pitchRad) * dist).toFloat()
    var targetZ = (cos(yawRad) * cos(pitchRad) * dist).toFloat()
    var lookX = 0f
    var lookY = 0.05f
    var lookZ = 0f

    arenaEnv.computeAmbientLight(snap.arena, nowNanos / 1e9f, arenaLightBuf)
    ptLightX = arenaLightBuf[0]
    ptLightY = arenaLightBuf[1]
    ptLightZ = arenaLightBuf[2]
    ptLightR = arenaLightBuf[3]
    ptLightG = arenaLightBuf[4]
    ptLightB = arenaLightBuf[5]
    ptLightStrength = arenaLightBuf[6]
    ambientBoost = 0f

    // Promotion radiant warm glow
    snap.activePromotion?.let { promo ->
      val pt = ((nowNanos - promo.startTimeNanos) / 1e9f / promo.durationSec).coerceIn(0f, 1f)
      if (pt < 1f) {
        ptLightX = worldX(promo.square); ptLightY = 1.6f; ptLightZ = worldZ(promo.square)
        ptLightR = 1.0f; ptLightG = 0.88f; ptLightB = 0.36f
        ptLightStrength = (1f - pt) * 3.8f
      }
    }

    if (battle != null && bp <= 1f) {
      val ax = worldX(battle.from); val az = worldZ(battle.from)
      val dx = worldX(battle.defenderSquare); val dz = worldZ(battle.defenderSquare)
      val midX = (ax + dx) * 0.5f
      val midZ = (az + dz) * 0.5f

      var dirX = dx - ax
      var dirZ = dz - az
      val dLen = sqrt(dirX * dirX + dirZ * dirZ).coerceAtLeast(0.001f)
      dirX /= dLen; dirZ /= dLen
      var perpX = -dirZ
      var perpZ = dirX
      if (perpX * targetX + perpZ * targetZ < 0f) {
        perpX = -perpX; perpZ = -perpZ
      }

      val camW = when {
        bp < 0.22f -> smoothStep(bp / 0.22f)
        bp < 0.80f -> 1f
        else -> 1f - smoothStep((bp - 0.80f) / 0.20f)
      }

      // FOV-aware auto-framing so long-range & edge attacks stay completely inside the frame!
      val tanHalfV = kotlin.math.tan(Math.toRadians((currentFovYDeg * 0.5f).toDouble())).toFloat().coerceAtLeast(0.2f)
      val tanHalfH = (tanHalfV * aspect).coerceAtLeast(0.18f)
      val spanHalf = dLen * 0.5f + 2.15f
      val baseMin = if (aspect < 0.7f) 5.2f else 4.35f
      val distForWidth = spanHalf / (tanHalfH * 0.80f)
      val distForHeight = 2.55f / (tanHalfV * 0.74f)
      val battleDist = maxOf(baseMin, distForWidth, distForHeight).coerceIn(baseMin, 16.5f)
      val extraZoom = ((battleDist - baseMin) / 10.5f).coerceIn(0f, 1f)
      val bx = midX + perpX * battleDist - dirX * (0.28f * (1f - extraZoom * 0.6f))
      val by = lerp(2.2f, 5.5f, extraZoom)
      val bz = midZ + perpZ * battleDist - dirZ * (0.28f * (1f - extraZoom * 0.6f))

      targetX = lerp(targetX, bx, camW)
      targetY = lerp(targetY, by, camW)
      targetZ = lerp(targetZ, bz, camW)
      lookX = lerp(lookX, midX + dirX * (0.10f * (1f - extraZoom)), camW)
      lookY = lerp(lookY, lerp(0.54f, 0.42f, extraZoom), camW)
      lookZ = lerp(lookZ, midZ + dirZ * (0.10f * (1f - extraZoom)), camW)

      if (bp in 0.57f..0.77f) {
        val shakeT = 1f - (bp - 0.57f) / 0.20f
        val shakeAmp = when {
          battle.isGiantSlayer -> 0.34f
          battle.attacker.type == PieceType.PAWN -> 0.24f
          battle.attacker.type == PieceType.ROOK -> 0.28f
          battle.attacker.type == PieceType.BISHOP -> 0.20f
          battle.attacker.type == PieceType.KING -> 0.22f
          else -> 0.16f
        } * shakeT * shakeT
        val tSec = nowNanos / 1e9f
        targetX += sin(tSec * 68f) * shakeAmp
        targetY += cos(tSec * 82f) * shakeAmp * 0.85f
        lookY += sin(tSec * 55f) * shakeAmp * 0.5f
      }

      ptLightX = dx; ptLightY = 1.15f; ptLightZ = dz
      when (battle.attacker.type) {
        PieceType.PAWN -> {
          ptLightR = 1.0f; ptLightG = 0.72f; ptLightB = 0.28f
          ptLightStrength = if (bp in 0.56f..0.78f) (1f - (bp - 0.56f) / 0.22f) * (if (battle.isGiantSlayer) 5.2f else 3.8f) else 0.7f * camW
        }
        PieceType.ROOK -> {
          ptLightR = 1.0f; ptLightG = 0.45f; ptLightB = 0.12f
          ptLightStrength = if (bp in 0.52f..0.78f) (1f - (bp - 0.52f) / 0.26f) * 5.2f else 0.6f * camW
        }
        PieceType.BISHOP -> {
          ambientBoost = if (bp in 0.25f..0.58f) -0.14f else 0f
          ptLightR = 0.58f; ptLightG = 0.82f; ptLightB = 1.0f
          ptLightStrength = if (bp in 0.55f..0.75f) 6.5f * abs(sin((bp - 0.55f) * 42f)).coerceAtLeast(0.25f) else 1.2f * camW
        }
        PieceType.QUEEN -> {
          ptLightR = 1.0f; ptLightG = 0.88f; ptLightB = 0.55f
          ptLightStrength = if (bp in 0.44f..0.80f) 3.4f else 0.9f * camW
        }
        PieceType.KING -> {
          ptLightR = 1.0f; ptLightG = 0.84f; ptLightB = 0.32f
          ptLightStrength = if (bp in 0.50f..0.85f) 4.4f else 1.1f * camW
        }
        PieceType.KNIGHT -> {
          ptLightR = 1.0f; ptLightG = 0.75f; ptLightB = 0.38f
          ptLightStrength = if (bp in 0.56f..0.74f) 3.2f else 0.6f * camW
        }
      }
    }

    // Keep camera safely inside the expanded room walls (±21.5) even at max zoom-out & low tilt
    if (battle == null) {
      val maxRoomXZ = 19.2f
      targetX = targetX.coerceIn(-maxRoomXZ, maxRoomXZ)
      targetZ = targetZ.coerceIn(-maxRoomXZ, maxRoomXZ)
    }

    if (!camInitialized) {
      camPosX = targetX; camPosY = targetY; camPosZ = targetZ
      camLookX = lookX; camLookY = lookY; camLookZ = lookZ
      camInitialized = true
    } else {
      val rate = if (battle != null) (dt * 12.0f).coerceIn(0f, 1f) else (dt * 6.5f).coerceIn(0f, 1f)
      camPosX = lerp(camPosX, targetX, rate)
      camPosY = lerp(camPosY, targetY, rate)
      camPosZ = lerp(camPosZ, targetZ, rate)
      camLookX = lerp(camLookX, lookX, rate)
      camLookY = lerp(camLookY, lookY, rate)
      camLookZ = lerp(camLookZ, lookZ, rate)
    }

    Matrix.setLookAtM(viewMat, 0, camPosX, camPosY, camPosZ, camLookX, camLookY, camLookZ, 0f, 1f, 0f)
    Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)
    synchronized(invVpMat) {
      Matrix.invertM(invVpMat, 0, vpMat, 0)
    }
  }

  private fun drawTabletopAndBoard(snap: BoardRenderSnapshot, nowNanos: Long) {
    arenaEnv.drawArena(
      arena = snap.arena,
      textures = textures,
      timeSec = nowNanos / 1e9f,
      modelMat = modelMat,
      drawMesh = { mesh, texId, r, g, b, shininess, specStrength, alpha ->
        drawMesh(mesh, texId, r, g, b, shininess, specStrength, alpha)
      },
      drawEmissive = { mesh, r, g, b, alpha ->
        drawSolidEmissive(mesh, r, g, b, alpha)
      },
      unitSphere = meshes.unitSphere,
    )

    Matrix.setIdentityM(modelMat, 0)
    drawMesh(meshes.boardSubBase, textures.mahoganyFrame, 0.72f, 0.66f, 0.62f, 22f, 0.2f)

    drawTranslated(meshes.boardFrameBarH, 0f, 0f, -4.29f, textures.mahoganyFrame, 0.94f, 0.88f, 0.84f, 28f, 0.28f)
    drawTranslated(meshes.boardFrameBarH, 0f, 0f, 4.29f, textures.mahoganyFrame, 0.94f, 0.88f, 0.84f, 28f, 0.28f)
    drawTranslated(meshes.boardFrameBarV, -4.29f, 0f, 0f, textures.mahoganyFrame, 0.94f, 0.88f, 0.84f, 28f, 0.28f)
    drawTranslated(meshes.boardFrameBarV, 4.29f, 0f, 0f, textures.mahoganyFrame, 0.94f, 0.88f, 0.84f, 28f, 0.28f)

    drawTranslated(meshes.brassInlayH, 0f, 0f, -4.03f, textures.burnishedBrass, 1f, 0.96f, 0.90f, 48f, 0.65f)
    drawTranslated(meshes.brassInlayH, 0f, 0f, 4.03f, textures.burnishedBrass, 1f, 0.96f, 0.90f, 48f, 0.65f)
    drawTranslated(meshes.brassInlayV, -4.03f, 0f, 0f, textures.burnishedBrass, 1f, 0.96f, 0.90f, 48f, 0.65f)
    drawTranslated(meshes.brassInlayV, 4.03f, 0f, 0f, textures.burnishedBrass, 1f, 0.96f, 0.90f, 48f, 0.65f)

    for (sx in CORNER_OFFSETS) {
      for (sz in CORNER_OFFSETS) {
        drawTranslated(meshes.brassCornerStud, sx, 0f, sz, textures.burnishedBrass, 1f, 0.95f, 0.88f, 52f, 0.75f)
      }
    }

    // Engraved metal A-H / 1-8 coordinates on the frame rim (oriented cleanly for current viewer side!)
    val fileTex = if (snap.boardFlipped) textures.filesStripFlippedTex else textures.filesStripTex
    val rankTex = if (snap.boardFlipped) textures.ranksStripFlippedTex else textures.ranksStripTex
    val flipRot = if (snap.boardFlipped) 180f else 0f

    // Front (+Z) & Back (-Z) file labels
    drawCoordStrip(meshes.coordStripH, 0f, if (snap.boardFlipped) -4.29f else 4.29f, flipRot, fileTex)
    drawCoordStrip(meshes.coordStripH, 0f, if (snap.boardFlipped) 4.29f else -4.29f, flipRot, fileTex)
    // Left (-X) & Right (+X) rank labels
    drawCoordStrip(meshes.coordStripV, if (snap.boardFlipped) 4.29f else -4.29f, 0f, flipRot, rankTex)
    drawCoordStrip(meshes.coordStripV, if (snap.boardFlipped) -4.29f else 4.29f, 0f, flipRot, rankTex)

    // 64 wooden/marble tiles batched into 2 static GPU meshes (light + dark)
    val (tileShininess, tileSpec) = when (snap.boardTheme) {
      BoardTheme.OBSIDIAN -> 58f to 0.45f
      BoardTheme.CRIMSON_BONE -> 34f to 0.28f
      BoardTheme.JADE_STEEL -> 54f to 0.44f
      BoardTheme.ROYAL_LAPIS -> 66f to 0.56f
      else -> 28f to 0.24f
    }
    Matrix.setIdentityM(modelMat, 0)
    drawMesh(
      mesh = meshes.lightBoardTiles,
      texId = textures.mapleSquare,
      r = 1.0f, g = 1.0f, b = 1.0f,
      shininess = tileShininess,
      specStrength = tileSpec,
    )
    drawMesh(
      mesh = meshes.darkBoardTiles,
      texId = textures.walnutSquare,
      r = 1.0f, g = 1.0f, b = 1.0f,
      shininess = tileShininess,
      specStrength = tileSpec,
    )

    // Draw warm last-move highlight overlay only for the 1-2 affected squares
    snap.lastMoveFrom?.let { drawLastMoveTile(it, tileShininess, tileSpec) }
    snap.lastMoveTo?.let { to ->
      if (to != snap.lastMoveFrom) {
        drawLastMoveTile(to, tileShininess, tileSpec)
      }
    }
  }

  private fun drawLastMoveTile(sq: Square, shininess: Float, specStrength: Float) {
    val isLight = (sq.row + sq.col) % 2 == 0
    Matrix.setIdentityM(modelMat, 0)
    Matrix.translateM(modelMat, 0, sq.col - 3.5f, 0.0025f, sq.row - 3.5f)
    drawMesh(
      mesh = meshes.squareTile,
      texId = if (isLight) textures.mapleSquare else textures.walnutSquare,
      r = if (isLight) 1.0f else 1.18f,
      g = if (isLight) 0.92f else 1.08f,
      b = 0.68f,
      shininess = shininess,
      specStrength = specStrength,
    )
  }

  private fun drawCoordStrip(mesh: GlMesh, tx: Float, tz: Float, rotY: Float, texId: Int) {
    Matrix.setIdentityM(modelMat, 0)
    Matrix.translateM(modelMat, 0, tx, 0f, tz)
    if (abs(rotY) > 0.1f) Matrix.rotateM(modelMat, 0, rotY, 0f, 1f, 0f)
    drawMesh(mesh, texId, 1f, 1f, 1f, 36f, 0.35f, 0.95f)
  }

  private fun drawCapturedSideTrays(snap: BoardRenderSnapshot) {
    // Left tray & Right tray flanking the wooden board on the felt table
    val leftX = -5.68f
    val rightX = 5.68f
    drawTranslated(meshes.capturedTrayBase, leftX, 0f, 0f, textures.mahoganyFrame, 0.78f, 0.72f, 0.68f, 22f, 0.22f)
    drawTranslated(meshes.capturedTrayTrim, leftX, 0f, 0f, textures.burnishedBrass, 1f, 0.94f, 0.86f, 48f, 0.68f)
    drawTranslated(meshes.capturedTrayBase, rightX, 0f, 0f, textures.mahoganyFrame, 0.78f, 0.72f, 0.68f, 22f, 0.22f)
    drawTranslated(meshes.capturedTrayTrim, rightX, 0f, 0f, textures.burnishedBrass, 1f, 0.94f, 0.86f, 48f, 0.68f)

    if (snap.whiteCaptured !== cachedWhiteCapSource) {
      cachedWhiteCapSource = snap.whiteCaptured
      cachedWhiteCapSorted = if (snap.whiteCaptured.size <= 1) snap.whiteCaptured else snap.whiteCaptured.sortedByDescending { it.type.value }
    }
    if (snap.blackCaptured !== cachedBlackCapSource) {
      cachedBlackCapSource = snap.blackCaptured
      cachedBlackCapSorted = if (snap.blackCaptured.size <= 1) snap.blackCaptured else snap.blackCaptured.sortedByDescending { it.type.value }
    }

    val leftPieces = if (snap.boardFlipped) cachedBlackCapSorted else cachedWhiteCapSorted
    val rightPieces = if (snap.boardFlipped) cachedWhiteCapSorted else cachedBlackCapSorted
    drawTrayPieces(leftPieces, leftX, if (snap.boardFlipped) 180f else 0f)
    drawTrayPieces(rightPieces, rightX, if (snap.boardFlipped) 0f else 180f)
  }

  private fun drawTrayPieces(pieces: List<com.example.chess.ChessPiece>, trayCenterX: Float, yawDeg: Float) {
    val maxShow = pieces.size.coerceAtMost(16)
    for (i in 0 until maxShow) {
      val piece = pieces[i]
      val col = i % 2
      val row = i / 2
      val px = trayCenterX + (if (col == 0) -0.36f else 0.36f)
      val pz = -2.42f + row * 0.69f
      val py = -0.17f
      drawWoodenPiece(
        type = piece.type,
        color = piece.color,
        x = px, y = py, z = pz,
        yawDeg = yawDeg,
        scaleXZ = 0.66f,
        scaleY = 0.66f,
      )
    }
  }

  private fun drawBattleDecals(snap: BoardRenderSnapshot) {
    for (decal in snap.decals) {
      val age = (snap.currentHalfMove - decal.createdAtHalfMove).coerceAtLeast(0)
      if (age >= 6) continue
      val alpha = (1f - age / 6f).coerceIn(0f, 1f) * 0.88f
      val isScorch = decal.type == PieceType.ROOK || decal.type == PieceType.BISHOP
      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, worldX(decal.square), 0f, worldZ(decal.square))
      drawMesh(
        mesh = meshes.decalQuad,
        texId = if (isScorch) textures.scorchDecalTex else textures.crackDecalTex,
        r = 1f, g = 1f, b = 1f,
        shininess = 4f, specStrength = 0.02f, alpha = alpha,
      )
    }
  }

  private fun drawBoardHighlights(snap: BoardRenderSnapshot, nowNanos: Long) {
    val pulse = 0.78f + 0.22f * sin(nowNanos / 2.2e8f)
    snap.selectedSquare?.let { sq ->
      drawFlatMarker(meshes.selectRing, worldX(sq), worldZ(sq), 0.98f, 0.80f, 0.34f, 0.95f)
    }
    for (sq in snap.validTargets) {
      drawFlatMarker(meshes.validDot, worldX(sq), worldZ(sq), 0.44f, 0.86f, 0.54f, 0.82f)
    }
    for (sq in snap.captureTargets) {
      drawFlatMarker(meshes.captureRing, worldX(sq), worldZ(sq), 0.95f, 0.32f, 0.20f, 0.82f + 0.16f * pulse)
    }
    snap.checkSquare?.let { sq ->
      drawFlatMarker(meshes.captureRing, worldX(sq), worldZ(sq), 1.0f, 0.18f, 0.16f, 0.55f + 0.45f * pulse)
    }
    // Hint aqua glowing suggestion rings!
    snap.hintFrom?.let { sq ->
      drawFlatMarker(meshes.selectRing, worldX(sq), worldZ(sq), 0.34f, 0.92f, 0.98f, 0.55f + 0.42f * pulse)
    }
    snap.hintTo?.let { sq ->
      drawFlatMarker(meshes.captureRing, worldX(sq), worldZ(sq), 0.34f, 0.92f, 0.98f, 0.55f + 0.42f * pulse)
    }
  }

  private fun drawDustMotes(nowNanos: Long, theme: BoardTheme, arena: TabletopArena) {
    val t = nowNanos / 1e9f
    val (r, g, b) = when (arena) {
      TabletopArena.COURTYARD -> Triple(0.82f, 0.90f, 1.0f)
      TabletopArena.LIBRARY -> Triple(1.0f, 0.88f, 0.56f)
      TabletopArena.TAVERN -> when (theme) {
        BoardTheme.CLASSIC -> Triple(1.0f, 0.90f, 0.65f)
        BoardTheme.NORDIC -> Triple(0.86f, 0.94f, 1.0f)
        BoardTheme.OBSIDIAN -> Triple(1.0f, 0.84f, 0.78f)
        BoardTheme.CRIMSON_BONE -> Triple(1.0f, 0.76f, 0.52f)
        BoardTheme.JADE_STEEL -> Triple(0.76f, 0.96f, 0.88f)
        BoardTheme.ROYAL_LAPIS -> Triple(1.0f, 0.90f, 0.48f)
      }
    }
    for (m in dustMotes) {
      val x = m.baseX + sin(t * m.speed + m.phase) * 0.45f
      val y = m.baseY + cos(t * m.speed * 0.7f + m.phase) * 0.28f
      val z = m.baseZ + cos(t * m.speed * 0.85f + m.phase) * 0.42f
      val alpha = (0.18f + 0.18f * sin(t * 1.4f + m.phase)).coerceIn(0.06f, 0.38f)
      drawGlowSphere(x, y, z, m.radius, r, g, b, alpha)
    }
  }

  private fun drawDefenderPanicShield(
    dx: Float, dz: Float, oppYaw: Float, p: Float, defenderColor: PieceColor,
  ) {
    if (p !in 0.26f..0.58f) return
    val shieldAlpha = if (p < 0.32f) smoothStep((p - 0.26f) / 0.06f) else 1f
    val tremble = sin(p * 130f) * 0.05f
    beginPieceTransform(dx + tremble, 0.44f, dz, oppYaw, 0f)
    Matrix.translateM(modelMat, 0, 0f, 0f, -0.32f)
    Matrix.rotateM(modelMat, 0, 90f, 1f, 0f, 0f)
    Matrix.scaleM(modelMat, 0, shieldAlpha, shieldAlpha, shieldAlpha)
    drawMesh(
      meshes.bucklerShieldWood,
      if (defenderColor == PieceColor.WHITE) textures.darkOak else textures.mahoganyFrame,
      0.92f, 0.78f, 0.62f, 16f, 0.16f, shieldAlpha,
    )
    drawMesh(meshes.bucklerShieldIron, textures.forgedIron, 0.88f, 0.90f, 0.94f, 48f, 0.78f, shieldAlpha)
  }

  private fun battleAccentRgb(theme: BoardTheme): Triple<Float, Float, Float> = when (theme) {
    BoardTheme.CLASSIC -> Triple(1.0f, 0.80f, 0.32f)
    BoardTheme.NORDIC -> Triple(0.54f, 0.88f, 1.0f)
    BoardTheme.OBSIDIAN -> Triple(0.96f, 0.56f, 0.72f)
    BoardTheme.CRIMSON_BONE -> Triple(1.0f, 0.42f, 0.34f)
    BoardTheme.JADE_STEEL -> Triple(0.42f, 0.92f, 0.74f)
    BoardTheme.ROYAL_LAPIS -> Triple(1.0f, 0.86f, 0.32f)
  }

  private fun drawEpicBattle(battle: ActiveBattle, theme: BoardTheme, p: Float, nowNanos: Long) {
    val ax = worldX(battle.from); val az = worldZ(battle.from)
    val dx = worldX(battle.defenderSquare); val dz = worldZ(battle.defenderSquare)
    val tx = worldX(battle.to); val tz = worldZ(battle.to)

    val vx = dx - ax; val vz = dz - az
    val faceYaw = Math.toDegrees(atan2(-vx.toDouble(), -vz.toDouble())).toFloat()
    val oppYaw = faceYaw + 180f

    val dist = sqrt(vx * vx + vz * vz).coerceAtLeast(0.01f)
    val dirX = vx / dist; val dirZ = vz / dist

    val duelStartX = dx - dirX * 1.12f
    val duelStartZ = dz - dirZ * 1.12f
    val approachT = smoothStep((p / 0.22f).coerceIn(0f, 1f))
    val baseAttX = lerp(ax, duelStartX, approachT)
    val baseAttZ = lerp(az, duelStartZ, approachT)

    val isAlt = battle.variant % 2 == 1 && !battle.isGiantSlayer
    val (acR, acG, acB) = battleAccentRgb(theme)

    when (battle.attacker.type) {
      PieceType.PAWN -> if (isAlt) {
        drawPawnShieldBashBattle(battle, p, baseAttX, baseAttZ, dx, dz, tx, tz, dirX, dirZ, faceYaw, oppYaw, acR, acG, acB)
      } else {
        drawBarbarianHammerBattle(battle, p, baseAttX, baseAttZ, dx, dz, tx, tz, dirX, dirZ, faceYaw, oppYaw)
      }
      PieceType.KNIGHT -> if (isAlt) {
        drawKnightSlamBattle(battle, p, baseAttX, baseAttZ, dx, dz, tx, tz, dirX, dirZ, faceYaw, oppYaw, acR, acG, acB)
      } else {
        drawKnightJoustBattle(battle, p, baseAttX, baseAttZ, dx, dz, tx, tz, dirX, dirZ, faceYaw, oppYaw)
      }
      PieceType.ROOK -> if (isAlt) {
        drawRookRamBattle(battle, p, baseAttX, baseAttZ, dx, dz, tx, tz, dirX, dirZ, faceYaw, oppYaw, acR, acG, acB)
      } else {
        drawRookCannonBattle(battle, p, baseAttX, baseAttZ, dx, dz, tx, tz, dirX, dirZ, faceYaw, oppYaw)
      }
      PieceType.BISHOP -> if (isAlt) {
        drawBishopSunburstBattle(battle, p, baseAttX, baseAttZ, dx, dz, tx, tz, faceYaw, oppYaw, acR, acG, acB)
      } else {
        drawBishopLightningBattle(battle, p, baseAttX, baseAttZ, dx, dz, tx, tz, faceYaw, oppYaw, nowNanos)
      }
      PieceType.QUEEN -> if (isAlt) {
        drawQueenCrescentBattle(battle, p, baseAttX, baseAttZ, dx, dz, tx, tz, dirX, dirZ, faceYaw, oppYaw, acR, acG, acB)
      } else {
        drawQueenWhirlwindBattle(battle, p, baseAttX, baseAttZ, dx, dz, tx, tz, dirX, dirZ, faceYaw, oppYaw)
      }
      PieceType.KING -> if (isAlt) {
        drawKingShockwaveBattle(battle, p, baseAttX, baseAttZ, dx, dz, tx, tz, dirX, dirZ, faceYaw, oppYaw, acR, acG, acB)
      } else {
        drawKingExecutionBattle(battle, p, baseAttX, baseAttZ, dx, dz, tx, tz, dirX, dirZ, faceYaw, oppYaw)
      }
    }

    if (p in 0.57f..0.98f) {
      drawSplinterBurst(p, battle.attacker.type)
    }
  }

  private fun drawPawnShieldBashBattle(
    battle: ActiveBattle, p: Float,
    attX: Float, attZ: Float, dx: Float, dz: Float, tx: Float, tz: Float,
    dirX: Float, dirZ: Float, faceYaw: Float, oppYaw: Float,
    acR: Float, acG: Float, acB: Float,
  ) {
    val gearAlpha = when {
      p < 0.16f -> smoothStep(p / 0.16f)
      p > 0.85f -> 1f - smoothStep((p - 0.85f) / 0.15f)
      else -> 1f
    }
    val charge = when {
      p < 0.34f -> -0.28f * smoothStep(p / 0.34f)
      p < 0.58f -> lerp(-0.28f, 0.96f, fastIn((p - 0.34f) / 0.24f))
      else -> lerp(0.96f, 1.12f, smoothStep(((p - 0.58f) / 0.28f).coerceIn(0f, 1f)))
    }
    val curX = if (p >= 0.82f) lerp(attX + dirX * 1.12f, tx, smoothStep((p - 0.82f) / 0.18f)) else attX + dirX * charge
    val curZ = if (p >= 0.82f) lerp(attZ + dirZ * 1.12f, tz, smoothStep((p - 0.82f) / 0.18f)) else attZ + dirZ * charge
    val lean = if (p in 0.34f..0.62f) 18f else 0f
    drawShadow(curX, curZ, 1f, 0.42f)
    drawWoodenPiece(battle.attacker.type, battle.attacker.color, curX, 0f, curZ, faceYaw, lean, 1f, 1f, 1f)
    if (gearAlpha > 0.02f) {
      beginPieceTransform(curX, 0.46f, curZ, faceYaw, lean)
      Matrix.translateM(modelMat, 0, 0f, 0f, -0.36f)
      Matrix.rotateM(modelMat, 0, 90f, 1f, 0f, 0f)
      Matrix.scaleM(modelMat, 0, 1.32f * gearAlpha, 1.32f * gearAlpha, 1.32f * gearAlpha)
      drawMesh(meshes.bucklerShieldWood, textures.darkOak, 0.96f, 0.80f, 0.62f, 16f, 0.18f, gearAlpha)
      drawMesh(meshes.bucklerShieldIron, textures.forgedIron, 0.92f, 0.94f, 0.98f, 54f, 0.84f, gearAlpha)
    }
    if (p < 0.94f) {
      val launch = if (p < 0.56f) 0f else ((p - 0.56f) / 0.38f).coerceIn(0f, 1f)
      val defX = dx + dirX * launch * 2.4f
      val defZ = dz + dirZ * launch * 2.4f
      val defY = sin(launch * PI.toFloat()) * 2.65f
      val alpha = (1f - (p - 0.72f).coerceAtLeast(0f) / 0.22f).coerceIn(0f, 1f)
      drawShadow(defX, defZ, 1f - launch * 0.45f, 0.38f * alpha)
      drawWoodenPiece(battle.defender.type, battle.defender.color, defX, defY, defZ, oppYaw + launch * 320f, launch * 540f, 1f, 1f, alpha)
      if (p >= 0.56f) drawShockRing(dx, dz, 0.4f + launch * 2.4f, acR, acG, acB, (1f - launch) * 0.9f)
    }
  }

  private fun drawKnightSlamBattle(
    battle: ActiveBattle, p: Float,
    attX: Float, attZ: Float, dx: Float, dz: Float, tx: Float, tz: Float,
    dirX: Float, dirZ: Float, faceYaw: Float, oppYaw: Float,
    acR: Float, acG: Float, acB: Float,
  ) {
    val jumpT = ((p - 0.26f) / 0.34f).coerceIn(0f, 1f)
    val curX = if (p < 0.26f) attX else lerp(attX, tx, smoothStep(jumpT))
    val curZ = if (p < 0.26f) attZ else lerp(attZ, tz, smoothStep(jumpT))
    val hopY = if (p in 0.26f..0.60f) sin(jumpT * PI.toFloat()) * 2.15f else 0f
    val pitch = if (p in 0.26f..0.60f) lerp(-28f, 30f, jumpT) else 0f
    drawShadow(curX, curZ, 1.05f - hopY * 0.14f, (0.44f - hopY * 0.08f).coerceAtLeast(0.20f))
    drawWoodenPiece(battle.attacker.type, battle.attacker.color, curX, hopY, curZ, faceYaw, pitch, 1.08f, 1.08f, 1f)
    beginPieceTransform(curX, hopY, curZ, faceYaw, pitch)
    Matrix.translateM(modelMat, 0, 0f, 1.02f, -0.02f)
    drawMesh(meshes.knightPlume, textures.burnishedBrass, acR, acG, acB, 34f, 0.45f, 1f)
    if (p < 0.86f) {
      val hitT = if (p < 0.56f) 0f else ((p - 0.56f) / 0.30f).coerceIn(0f, 1f)
      val alpha = (1f - hitT * 1.25f).coerceIn(0f, 1f)
      if (alpha > 0.02f) {
        drawWoodenPiece(battle.defender.type, battle.defender.color, dx, 0f, dz, oppYaw, 0f, 1f + hitT * 0.9f, lerp(1f, 0.10f, hitT), alpha)
      }
      if (p >= 0.56f) {
        drawShockRing(dx, dz, 0.45f + hitT * 3.1f, acR, acG, acB, (1f - hitT) * 0.92f)
        drawShockRing(dx, dz, 0.25f + hitT * 1.9f, 1f, 0.95f, 0.78f, (1f - hitT) * 0.85f)
      }
    }
  }

  private fun drawRookRamBattle(
    battle: ActiveBattle, p: Float,
    attX: Float, attZ: Float, dx: Float, dz: Float, tx: Float, tz: Float,
    dirX: Float, dirZ: Float, faceYaw: Float, oppYaw: Float,
    acR: Float, acG: Float, acB: Float,
  ) {
    val gearAlpha = when {
      p < 0.16f -> smoothStep(p / 0.16f)
      p > 0.84f -> 1f - smoothStep((p - 0.84f) / 0.16f)
      else -> 1f
    }
    val surge = when {
      p < 0.32f -> -0.32f * smoothStep(p / 0.32f)
      p < 0.60f -> lerp(-0.32f, 1.12f, fastIn((p - 0.32f) / 0.28f))
      else -> 1.12f
    }
    val curX = if (p >= 0.60f) lerp(attX + dirX * 1.12f, tx, smoothStep((p - 0.60f) / 0.26f)) else attX + dirX * surge
    val curZ = if (p >= 0.60f) lerp(attZ + dirZ * 1.12f, tz, smoothStep((p - 0.60f) / 0.26f)) else attZ + dirZ * surge
    drawShadow(curX, curZ, 1.08f, 0.46f)
    drawWoodenPiece(battle.attacker.type, battle.attacker.color, curX, 0f, curZ, faceYaw, 0f, 1f, 1f, 1f)
    if (gearAlpha > 0.02f) {
      beginPieceTransform(curX + dirX * 0.46f, 0.34f, curZ + dirZ * 0.46f, faceYaw, 0f)
      Matrix.scaleM(modelMat, 0, 1.18f * gearAlpha, 1.18f * gearAlpha, 1.18f * gearAlpha)
      drawMesh(meshes.siegeCannonBarrel, textures.forgedIron, 0.86f, 0.88f, 0.92f, 58f, 0.86f, gearAlpha)
    }
    if (p < 0.90f) {
      val hitT = if (p < 0.56f) 0f else ((p - 0.56f) / 0.34f).coerceIn(0f, 1f)
      val alpha = (1f - hitT * 1.18f).coerceIn(0f, 1f)
      if (alpha > 0.02f) {
        drawWoodenPiece(battle.defender.type, battle.defender.color, dx + dirX * hitT * 2.5f, sin(hitT * PI.toFloat()) * 0.95f, dz + dirZ * hitT * 2.5f, oppYaw, -hitT * 260f, 1f, 1f, alpha)
      }
      if (p >= 0.56f) drawShockRing(dx, dz, 0.4f + hitT * 2.9f, acR, acG, acB, (1f - hitT) * 0.92f)
    }
  }

  private fun drawBishopSunburstBattle(
    battle: ActiveBattle, p: Float,
    attX: Float, attZ: Float, dx: Float, dz: Float, tx: Float, tz: Float,
    faceYaw: Float, oppYaw: Float,
    acR: Float, acG: Float, acB: Float,
  ) {
    val glideT = if (p > 0.78f) smoothStep((p - 0.78f) / 0.22f) else 0f
    val curX = lerp(attX, tx, glideT)
    val curZ = lerp(attZ, tz, glideT)
    val levY = if (p in 0.22f..0.72f) sin(((p - 0.22f) / 0.50f) * PI.toFloat()) * 0.55f else 0f
    drawShadow(curX, curZ, 0.92f, 0.38f)
    drawWoodenPiece(battle.attacker.type, battle.attacker.color, curX, levY, curZ, faceYaw, 0f, 1f, 1f, 1f)
    if (p in 0.40f..0.76f) {
      val bt = (p - 0.40f) / 0.36f
      val alpha = sin(bt * PI.toFloat()) * 0.85f
      for (h in SUNBURST_HEIGHTS) {
        drawGlowSphere(dx, h, dz, 0.36f - bt * 0.08f, acR, acG, acB, alpha * 0.72f)
      }
      drawShockRing(dx, dz, 0.35f + bt * 2.6f, acR, acG, acB, alpha)
    }
    if (p < 0.80f) {
      val zapT = if (p < 0.56f) 0f else ((p - 0.56f) / 0.24f).coerceIn(0f, 1f)
      val alpha = (1f - zapT * 1.15f).coerceIn(0f, 1f)
      if (alpha > 0.02f) {
        drawWoodenPiece(battle.defender.type, battle.defender.color, dx, zapT * 0.8f, dz, oppYaw + zapT * 240f, 0f, 1f - zapT * 0.35f, 1f + zapT * 0.35f, alpha)
      }
    }
  }

  private fun drawQueenCrescentBattle(
    battle: ActiveBattle, p: Float,
    attX: Float, attZ: Float, dx: Float, dz: Float, tx: Float, tz: Float,
    dirX: Float, dirZ: Float, faceYaw: Float, oppYaw: Float,
    acR: Float, acG: Float, acB: Float,
  ) {
    val dashT = ((p - 0.28f) / 0.42f).coerceIn(0f, 1f)
    val arcOff = sin(dashT * PI.toFloat()) * 0.68f
    val perpX = -dirZ; val perpZ = dirX
    val curX = lerp(attX, tx, smoothStep(dashT)) + perpX * arcOff
    val curZ = lerp(attZ, tz, smoothStep(dashT)) + perpZ * arcOff
    val spinDeg = dashT * 720f
    drawShadow(curX, curZ, 1f, 0.42f)
    drawWoodenPiece(battle.attacker.type, battle.attacker.color, curX, sin(dashT * PI.toFloat()) * 0.42f, curZ, faceYaw + spinDeg, 0f, 1f, 1f, 1f)
    if (p in 0.36f..0.78f) {
      val arcA = sin(((p - 0.36f) / 0.42f) * PI.toFloat()) * 0.92f
      for (h in CRESCENT_HEIGHTS) {
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, dx, h, dz)
        Matrix.rotateM(modelMat, 0, spinDeg + h * 180f, 0f, 1f, 0f)
        drawSolidEmissive(meshes.slashArc, acR, acG, acB, arcA)
      }
    }
    if (p < 0.84f) {
      val hitT = if (p < 0.56f) 0f else ((p - 0.56f) / 0.28f).coerceIn(0f, 1f)
      val alpha = (1f - hitT * 1.2f).coerceIn(0f, 1f)
      if (alpha > 0.02f) {
        drawWoodenPiece(battle.defender.type, battle.defender.color, dx, hitT * 0.55f, dz, oppYaw + hitT * 360f, hitT * 70f, 1f, (1f - hitT * 0.45f).coerceAtLeast(0.2f), alpha)
      }
    }
  }

  private fun drawKingShockwaveBattle(
    battle: ActiveBattle, p: Float,
    attX: Float, attZ: Float, dx: Float, dz: Float, tx: Float, tz: Float,
    dirX: Float, dirZ: Float, faceYaw: Float, oppYaw: Float,
    acR: Float, acG: Float, acB: Float,
  ) {
    val riseT = when {
      p < 0.45f -> smoothStep((p - 0.16f).coerceAtLeast(0f) / 0.29f)
      p < 0.58f -> 1f - fastIn((p - 0.45f) / 0.13f)
      else -> 0f
    }
    val curX = if (p > 0.78f) lerp(attX, tx, smoothStep((p - 0.78f) / 0.22f)) else attX
    val curZ = if (p > 0.78f) lerp(attZ, tz, smoothStep((p - 0.78f) / 0.22f)) else attZ
    drawShadow(curX, curZ, 1.05f, 0.44f)
    drawWoodenPiece(battle.attacker.type, battle.attacker.color, curX, riseT * 1.15f, curZ, faceYaw, 0f, 1.05f, 1.05f, 1f)
    if (p in 0.22f..0.75f) {
      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, curX, riseT * 1.15f + 1.52f, curZ)
      Matrix.rotateM(modelMat, 0, p * 360f, 0f, 1f, 0f)
      drawMesh(meshes.promoCrown, textures.burnishedBrass, acR, acG, acB, 72f, 0.92f, 0.95f)
    }
    if (p < 0.88f) {
      val hitT = if (p < 0.56f) 0f else ((p - 0.56f) / 0.32f).coerceIn(0f, 1f)
      val alpha = (1f - hitT * 1.25f).coerceIn(0f, 1f)
      if (alpha > 0.02f) {
        drawWoodenPiece(battle.defender.type, battle.defender.color, dx, 0f, dz, oppYaw, 0f, 1f + hitT * 0.75f, lerp(1f, 0.12f, hitT), alpha)
      }
      if (p >= 0.56f) {
        drawShockRing(dx, dz, 0.35f + hitT * 3.8f, acR, acG, acB, (1f - hitT) * 0.92f)
        drawShockRing(dx, dz, 0.22f + hitT * 2.5f, 1f, 0.95f, 0.70f, (1f - hitT) * 0.82f)
        drawShockRing(dx, dz, 0.12f + hitT * 1.4f, acR, acG, acB, (1f - hitT) * 0.75f)
      }
    }
  }

  private fun drawBarbarianHammerBattle(
    battle: ActiveBattle,
    p: Float,
    attX: Float, attZ: Float,
    dx: Float, dz: Float,
    tx: Float, tz: Float,
    dirX: Float, dirZ: Float,
    faceYaw: Float, oppYaw: Float,
  ) {
    val gearAlpha = when {
      p < 0.18f -> smoothStep(p / 0.18f)
      p > 0.84f -> 1f - smoothStep((p - 0.84f) / 0.16f)
      else -> 1f
    }

    val attLunge = when {
      p < 0.44f -> 0f
      p < 0.58f -> smoothStep((p - 0.44f) / 0.14f) * 0.42f
      p < 0.82f -> 0.42f
      else -> lerp(0.42f, 1.12f, smoothStep((p - 0.82f) / 0.18f))
    }
    val curX = if (p >= 0.82f) lerp(attX + dirX * 0.42f, tx, smoothStep((p - 0.82f) / 0.18f)) else attX + dirX * attLunge
    val curZ = if (p >= 0.82f) lerp(attZ + dirZ * 0.42f, tz, smoothStep((p - 0.82f) / 0.18f)) else attZ + dirZ * attLunge
    val hopY = when {
      p in 0.28f..0.58f -> sin(((p - 0.28f) / 0.30f) * PI.toFloat()) * (if (battle.isGiantSlayer) 0.65f else 0.48f)
      p > 0.82f -> sin(((p - 0.82f) / 0.18f) * PI.toFloat()) * 0.16f
      else -> 0f
    }
    val tiltFwd = when {
      p < 0.28f -> 0f
      p < 0.48f -> lerp(0f, -18f, smoothStep((p - 0.28f) / 0.20f))
      p < 0.58f -> lerp(-18f, 22f, smoothStep((p - 0.48f) / 0.10f))
      p < 0.78f -> lerp(22f, 8f, (p - 0.58f) / 0.20f)
      else -> lerp(8f, 0f, (p - 0.78f) / 0.22f)
    }

    drawShadow(curX, curZ, 1f, 0.44f)
    drawWoodenPiece(battle.attacker.type, battle.attacker.color, curX, hopY, curZ, faceYaw, tiltFwd, 1f, 1f, 1f)

    if (gearAlpha > 0.02f) {
      beginPieceTransform(curX, hopY, curZ, faceYaw, tiltFwd)
      Matrix.translateM(modelMat, 0, 0f, 0.83f, 0f)
      Matrix.scaleM(modelMat, 0, gearAlpha, gearAlpha, gearAlpha)
      drawMesh(meshes.vikingHelmet, textures.forgedIron, 0.86f, 0.88f, 0.92f, 50f, 0.78f, gearAlpha)
      drawMesh(meshes.vikingHorns, textures.whiteWoodPiece, 1.0f, 0.96f, 0.86f, 26f, 0.35f, gearAlpha)

      beginPieceTransform(curX, hopY, curZ, faceYaw, tiltFwd)
      Matrix.translateM(modelMat, 0, 0f, 0.48f, 0f)
      Matrix.scaleM(modelMat, 0, gearAlpha, gearAlpha, gearAlpha)
      drawMesh(meshes.barbarianShoulders, textures.darkOak, 0.86f, 0.62f, 0.44f, 14f, 0.16f, gearAlpha)

      val hammerAngle = when {
        p < 0.24f -> lerp(-20f, 68f, smoothStep(p / 0.24f))
        p < 0.48f -> lerp(68f, 92f, smoothStep((p - 0.24f) / 0.24f))
        p < 0.58f -> lerp(92f, -92f, fastIn((p - 0.48f) / 0.10f))
        p < 0.78f -> -92f + sin((p - 0.58f) * 35f) * 6f * (1f - (p - 0.58f) / 0.20f)
        else -> lerp(-92f, -12f, smoothStep((p - 0.78f) / 0.22f))
      }
      // Heavy forged warhammer — heftier for Giant Slayer without cartoon proportions
      val baseSize = if (battle.isGiantSlayer) 1.42f else 1.20f
      val hammerScale = baseSize * gearAlpha
      beginPieceTransform(curX, hopY, curZ, faceYaw, tiltFwd)
      Matrix.translateM(modelMat, 0, 0.28f, 0.48f, -0.08f)
      Matrix.rotateM(modelMat, 0, hammerAngle, 1f, 0f, 0f)
      Matrix.scaleM(modelMat, 0, hammerScale, hammerScale, hammerScale)
      drawMesh(meshes.warhammerShaft, textures.darkOak, 0.94f, 0.80f, 0.66f, 18f, 0.18f, gearAlpha)
      drawMesh(meshes.warhammerHead, textures.forgedIron, 0.90f, 0.92f, 0.96f, 62f, 0.88f, gearAlpha)
      drawMesh(meshes.warhammerTrim, textures.polishedSteel, 0.94f, 0.96f, 1.0f, 68f, 0.90f, gearAlpha)
    }

    if (p < 0.90f) {
      val squishT = if (p < 0.56f) 0f else smoothStep(((p - 0.56f) / 0.08f).coerceIn(0f, 1f))
      val sy = lerp(1f, if (battle.isGiantSlayer) 0.055f else 0.09f, squishT)
      val sxz = lerp(1f, if (battle.isGiantSlayer) 2.25f else 1.92f, squishT)
      val defAlpha = if (p < 0.76f) 1f else (1f - (p - 0.76f) / 0.14f).coerceIn(0f, 1f)
      val tremble = if (p in 0.28f..0.56f) sin(p * 135f) * 0.055f else 0f

      drawShadow(dx, dz, sxz * 0.92f, 0.46f * defAlpha)
      drawWoodenPiece(battle.defender.type, battle.defender.color, dx + tremble, 0f, dz, oppYaw, if (p in 0.28f..0.56f) -8f else 0f, sxz, sy, defAlpha)
      drawDefenderPanicShield(dx, dz, oppYaw, p, battle.defender.color)

      if (squishT > 0.7f) {
        drawShockRing(dx, dz, 0.55f + (p - 0.56f) * 3.8f, 1.0f, 0.78f, 0.36f, defAlpha * 0.75f)
        if (battle.isGiantSlayer) {
          drawShockRing(dx, dz, 0.25f + (p - 0.56f) * 5.2f, 1.0f, 0.46f, 0.22f, defAlpha * 0.85f)
        }
      }
    }
  }

  private fun drawKnightJoustBattle(
    battle: ActiveBattle,
    p: Float,
    attX: Float, attZ: Float,
    dx: Float, dz: Float,
    tx: Float, tz: Float,
    dirX: Float, dirZ: Float,
    faceYaw: Float, oppYaw: Float,
  ) {
    val gearAlpha = when {
      p < 0.16f -> smoothStep(p / 0.16f)
      p > 0.85f -> 1f - smoothStep((p - 0.85f) / 0.15f)
      else -> 1f
    }

    val pullBack = when {
      p < 0.38f -> -0.35f * smoothStep(p / 0.38f)
      p < 0.59f -> lerp(-0.35f, 1.12f, fastIn((p - 0.38f) / 0.21f))
      else -> 1.12f
    }
    val curX = if (p >= 0.59f) lerp(attX + dirX * 1.12f, tx, smoothStep((p - 0.59f) / 0.24f)) else attX + dirX * pullBack
    val curZ = if (p >= 0.59f) lerp(attZ + dirZ * 1.12f, tz, smoothStep((p - 0.59f) / 0.24f)) else attZ + dirZ * pullBack
    val rearPitch = when {
      p < 0.38f -> -24f * sin((p / 0.38f) * PI.toFloat())
      p in 0.38f..0.59f -> 14f
      else -> lerp(14f, 0f, ((p - 0.59f) / 0.25f).coerceIn(0f, 1f))
    }
    val hopY = if (p in 0.38f..0.59f) sin(((p - 0.38f) / 0.21f) * PI.toFloat()) * 0.28f else 0f

    drawShadow(curX, curZ, 1f, 0.42f)
    drawWoodenPiece(battle.attacker.type, battle.attacker.color, curX, hopY, curZ, faceYaw, rearPitch, 1f, 1f, 1f)

    if (gearAlpha > 0.02f) {
      beginPieceTransform(curX, hopY, curZ, faceYaw, rearPitch)
      Matrix.translateM(modelMat, 0, 0f, 1.02f, -0.02f)
      drawMesh(meshes.knightPlume, textures.burnishedBrass, 0.92f, 0.24f, 0.16f, 20f, 0.2f, gearAlpha)

      beginPieceTransform(curX, hopY, curZ, faceYaw, rearPitch)
      Matrix.translateM(modelMat, 0, 0.26f, 0.56f, 0.04f)
      drawMesh(meshes.joustLanceWood, textures.darkOak, 0.96f, 0.82f, 0.68f, 18f, 0.18f, gearAlpha)
      drawMesh(meshes.joustLanceMetal, textures.polishedSteel, 0.96f, 0.98f, 1.0f, 72f, 0.92f, gearAlpha)

      beginPieceTransform(curX, hopY, curZ, faceYaw, rearPitch)
      Matrix.translateM(modelMat, 0, -0.24f, 0.52f, -0.10f)
      drawMesh(meshes.knightShieldWood, textures.darkOak, 0.94f, 0.78f, 0.62f, 16f, 0.18f, gearAlpha)
      drawMesh(meshes.knightShieldIron, textures.forgedIron, 0.90f, 0.92f, 0.96f, 56f, 0.86f, gearAlpha)
    }

    if (p < 0.94f) {
      val launchT = if (p < 0.57f) 0f else ((p - 0.57f) / 0.37f).coerceIn(0f, 1f)
      val defX = dx + dirX * launchT * 3.1f
      val defZ = dz + dirZ * launchT * 3.1f
      val defY = sin(launchT * PI.toFloat()) * 2.4f + launchT * 0.2f
      val tumble = launchT * 520f
      val defAlpha = if (p < 0.76f) 1f else (1f - (p - 0.76f) / 0.18f).coerceIn(0f, 1f)
      drawShadow(defX, defZ, (1f - launchT * 0.5f).coerceAtLeast(0.3f), 0.36f * defAlpha)
      drawWoodenPiece(battle.defender.type, battle.defender.color, defX, defY, defZ, oppYaw, tumble, 1f, 1f, defAlpha)
      drawDefenderPanicShield(dx, dz, oppYaw, p, battle.defender.color)
      if (p in 0.57f..0.75f) {
        drawShockRing(dx, dz, 0.4f + launchT * 2.8f, 1.0f, 0.82f, 0.44f, (1f - launchT) * 0.85f)
      }
    }
  }

  private fun drawRookCannonBattle(
    battle: ActiveBattle,
    p: Float,
    attX: Float, attZ: Float,
    dx: Float, dz: Float,
    tx: Float, tz: Float,
    dirX: Float, dirZ: Float,
    faceYaw: Float, oppYaw: Float,
  ) {
    val gearAlpha = when {
      p < 0.18f -> smoothStep(p / 0.18f)
      p > 0.82f -> 1f - smoothStep((p - 0.82f) / 0.18f)
      else -> 1f
    }
    val recoil = if (p in 0.52f..0.74f) -0.26f * sin(((p - 0.52f) / 0.22f) * PI.toFloat()) else 0f
    val slideToTarget = if (p > 0.78f) smoothStep((p - 0.78f) / 0.22f) else 0f
    val curX = lerp(attX + dirX * recoil, tx, slideToTarget)
    val curZ = lerp(attZ + dirZ * recoil, tz, slideToTarget)

    drawShadow(curX, curZ, 1f, 0.44f)
    drawWoodenPiece(battle.attacker.type, battle.attacker.color, curX, 0f, curZ, faceYaw, 0f, 1f, 1f, 1f)

    if (gearAlpha > 0.02f) {
      val cannonX = curX + dirX * 0.46f
      val cannonZ = curZ + dirZ * 0.46f
      beginPieceTransform(cannonX, 0.30f, cannonZ, faceYaw, if (p in 0.52f..0.66f) -10f else 0f)
      Matrix.scaleM(modelMat, 0, gearAlpha, gearAlpha, gearAlpha)
      drawMesh(meshes.siegeCannonBarrel, textures.forgedIron, 0.86f, 0.88f, 0.92f, 58f, 0.88f, gearAlpha)
      drawMesh(meshes.siegeCannonCarriage, textures.darkOak, 0.94f, 0.76f, 0.58f, 16f, 0.18f, gearAlpha)
      drawMesh(meshes.siegeCannonIron, textures.forgedIron, 0.92f, 0.94f, 0.98f, 54f, 0.85f, gearAlpha)
    }

    if (p in 0.50f..0.62f) {
      val ft = (p - 0.50f) / 0.12f
      val flashR = 0.28f + sin(ft * PI.toFloat()) * 0.36f
      drawGlowSphere(attX + dirX * 1.0f, 0.34f, attZ + dirZ * 1.0f, flashR, 1.0f, 0.65f, 0.18f, 1f - ft)
    }

    if (p in 0.50f..0.60f) {
      val bt = (p - 0.50f) / 0.10f
      val bx = lerp(attX + dirX * 0.82f, dx, bt)
      val bz = lerp(attZ + dirZ * 0.82f, dz, bt)
      drawGlowSphere(bx, 0.36f, bz, 0.18f, 1.0f, 0.55f, 0.12f, 1f)
    }

    if (p < 0.80f) {
      val hitT = if (p < 0.57f) 0f else ((p - 0.57f) / 0.23f).coerceIn(0f, 1f)
      val defAlpha = (1f - hitT * 1.3f).coerceIn(0f, 1f)
      if (defAlpha > 0.02f) {
        val tremble = if (p in 0.28f..0.56f) sin(p * 140f) * 0.05f else 0f
        drawShadow(dx, dz, 1f + hitT * 0.5f, 0.40f * defAlpha)
        drawWoodenPiece(
          battle.defender.type, battle.defender.color,
          dx + dirX * hitT * 0.8f + tremble, hitT * 0.65f, dz + dirZ * hitT * 0.8f,
          oppYaw, -hitT * 110f, 1f + hitT * 0.3f, 1f - hitT * 0.4f, defAlpha,
        )
        drawDefenderPanicShield(dx, dz, oppYaw, p, battle.defender.color)
      }
      if (p >= 0.57f) {
        drawShockRing(dx, dz, 0.3f + hitT * 2.2f, 1.0f, 0.48f, 0.16f, (1f - hitT) * 0.9f)
        drawGlowSphere(dx, 0.45f, dz, 0.25f + hitT * 0.72f, 1.0f, 0.58f, 0.18f, (1f - hitT) * 0.75f)
      }
    }
  }

  private fun drawBishopLightningBattle(
    battle: ActiveBattle,
    p: Float,
    attX: Float, attZ: Float,
    dx: Float, dz: Float,
    tx: Float, tz: Float,
    faceYaw: Float, oppYaw: Float,
    nowNanos: Long,
  ) {
    val gearAlpha = when {
      p < 0.18f -> smoothStep(p / 0.18f)
      p > 0.84f -> 1f - smoothStep((p - 0.84f) / 0.16f)
      else -> 1f
    }
    val glideT = if (p > 0.78f) smoothStep((p - 0.78f) / 0.22f) else 0f
    val curX = lerp(attX, tx, glideT)
    val curZ = lerp(attZ, tz, glideT)
    val levY = when {
      p < 0.25f -> 0f
      p < 0.68f -> 0.42f * sin(((p - 0.25f) / 0.43f) * PI.toFloat()).coerceAtLeast(0.15f)
      else -> 0f
    }

    drawShadow(curX, curZ, 0.9f, 0.36f)
    drawWoodenPiece(battle.attacker.type, battle.attacker.color, curX, levY, curZ, faceYaw, 0f, 1f, 1f, 1f)

    if (gearAlpha > 0.02f) {
      beginPieceTransform(curX, levY, curZ, faceYaw, -12f)
      Matrix.translateM(modelMat, 0, 0.28f, 0.18f, -0.10f)
      Matrix.scaleM(modelMat, 0, gearAlpha, gearAlpha, gearAlpha)
      drawMesh(meshes.bishopCrozier, textures.burnishedBrass, 1.0f, 0.92f, 0.56f, 64f, 0.9f, gearAlpha)
      if (p in 0.24f..0.72f) {
        drawGlowSphere(curX + 0.25f, levY + 1.48f, curZ, 0.18f + sin(p * 30f) * 0.04f, 0.62f, 0.88f, 1.0f, 0.88f)
      }
    }

    if (p in 0.52f..0.74f) {
      val flicker = if (sin(nowNanos / 2.2e7f) > -0.3f) 1f else 0.35f
      val ltAlpha = (1f - (p - 0.52f) / 0.22f) * flicker
      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, dx, 0f, dz)
      Matrix.rotateM(modelMat, 0, (p * 380f) % 360f, 0f, 1f, 0f)
      drawSolidEmissive(meshes.lightningBolt, 0.72f, 0.90f, 1.0f, ltAlpha.coerceIn(0f, 1f))
      drawShockRing(dx, dz, 0.4f + (p - 0.52f) * 5.2f, 0.60f, 0.88f, 1.0f, ltAlpha)
    }

    if (p < 0.78f) {
      val zapT = if (p < 0.56f) 0f else ((p - 0.56f) / 0.22f).coerceIn(0f, 1f)
      val shake = if (p in 0.30f..0.70f) sin(p * 180f) * 0.055f else 0f
      val defAlpha = (1f - zapT * 1.2f).coerceIn(0f, 1f)
      drawShadow(dx, dz, 1f, 0.40f * defAlpha)
      drawWoodenPiece(battle.defender.type, battle.defender.color, dx + shake, 0f, dz, oppYaw, 0f, 1f, 1f - zapT * 0.35f, defAlpha)
    }
  }

  private fun drawQueenWhirlwindBattle(
    battle: ActiveBattle,
    p: Float,
    attX: Float, attZ: Float,
    dx: Float, dz: Float,
    tx: Float, tz: Float,
    dirX: Float, dirZ: Float,
    faceYaw: Float, oppYaw: Float,
  ) {
    val gearAlpha = when {
      p < 0.16f -> smoothStep(p / 0.16f)
      p > 0.85f -> 1f - smoothStep((p - 0.85f) / 0.15f)
      else -> 1f
    }
    val dashT = when {
      p < 0.32f -> 0f
      p < 0.68f -> smoothStep((p - 0.32f) / 0.36f)
      else -> 1f
    }
    val curX = lerp(attX, tx, dashT)
    val curZ = lerp(attZ, tz, dashT)
    val spinDeg = if (p in 0.30f..0.76f) ((p - 0.30f) / 0.46f) * 1080f else 0f
    val leapY = if (p in 0.30f..0.72f) sin(((p - 0.30f) / 0.42f) * PI.toFloat()) * 0.56f else 0f

    drawShadow(curX, curZ, 1f, 0.42f)
    drawWoodenPiece(battle.attacker.type, battle.attacker.color, curX, leapY, curZ, faceYaw + spinDeg, 0f, 1f, 1f, 1f)

    if (gearAlpha > 0.02f) {
      for (side in BLADE_SIDES) {
        beginPieceTransform(curX, leapY, curZ, faceYaw + spinDeg, 0f)
        Matrix.translateM(modelMat, 0, side * 0.28f, 0.72f, 0f)
        Matrix.rotateM(modelMat, 0, side * 78f, 0f, 0f, 1f)
        Matrix.scaleM(modelMat, 0, gearAlpha, gearAlpha, gearAlpha)
        drawMesh(meshes.swordBlade, textures.polishedSteel, 0.96f, 0.98f, 1.0f, 80f, 0.94f, gearAlpha)
        drawMesh(meshes.swordGrip, textures.darkOak, 0.92f, 0.74f, 0.56f, 14f, 0.16f, gearAlpha)
        drawMesh(meshes.swordGuard, textures.forgedIron, 0.90f, 0.92f, 0.96f, 60f, 0.88f, gearAlpha)
      }
      if (p in 0.38f..0.74f) {
        val arcAlpha = sin(((p - 0.38f) / 0.36f) * PI.toFloat()) * 0.9f
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, curX, leapY + 0.68f, curZ)
        Matrix.rotateM(modelMat, 0, spinDeg * 1.4f, 0f, 1f, 0f)
        drawSolidEmissive(meshes.slashArc, 1.0f, 0.86f, 0.42f, arcAlpha)
      }
    }

    if (p < 0.82f) {
      val sliceT = if (p < 0.56f) 0f else ((p - 0.56f) / 0.26f).coerceIn(0f, 1f)
      val defAlpha = (1f - sliceT * 1.15f).coerceIn(0f, 1f)
      if (defAlpha > 0.02f) {
        drawShadow(dx, dz, 1f, 0.40f * defAlpha)
        drawWoodenPiece(
          battle.defender.type, battle.defender.color,
          dx + dirX * sliceT * 0.6f, sliceT * 0.5f, dz + dirZ * sliceT * 0.6f,
          oppYaw + sliceT * 260f, sliceT * 90f, 1f, (1f - sliceT * 0.5f).coerceAtLeast(0.2f), defAlpha,
        )
      }
      if (p >= 0.56f) {
        drawShockRing(dx, dz, 0.4f + sliceT * 2.5f, 1.0f, 0.88f, 0.48f, (1f - sliceT) * 0.85f)
      }
    }
  }

  private fun drawKingExecutionBattle(
    battle: ActiveBattle,
    p: Float,
    attX: Float, attZ: Float,
    dx: Float, dz: Float,
    tx: Float, tz: Float,
    dirX: Float, dirZ: Float,
    faceYaw: Float, oppYaw: Float,
  ) {
    val gearAlpha = when {
      p < 0.18f -> smoothStep(p / 0.18f)
      p > 0.84f -> 1f - smoothStep((p - 0.84f) / 0.16f)
      else -> 1f
    }
    val stepT = if (p > 0.78f) smoothStep((p - 0.78f) / 0.22f) else 0f
    val lunge = if (p in 0.48f..0.78f) 0.35f * smoothStep(((p - 0.48f) / 0.12f).coerceIn(0f, 1f)) else 0f
    val curX = lerp(attX + dirX * lunge, tx, stepT)
    val curZ = lerp(attZ + dirZ * lunge, tz, stepT)
    val tilt = when {
      p < 0.46f -> -12f * smoothStep(p / 0.46f)
      p < 0.58f -> lerp(-12f, 18f, fastIn((p - 0.46f) / 0.12f))
      else -> lerp(18f, 0f, ((p - 0.58f) / 0.26f).coerceIn(0f, 1f))
    }

    drawShadow(curX, curZ, 1.05f, 0.44f)
    drawWoodenPiece(battle.attacker.type, battle.attacker.color, curX, 0f, curZ, faceYaw, tilt, 1f, 1f, 1f)

    if (gearAlpha > 0.02f) {
      val bladeAngle = when {
        p < 0.46f -> lerp(-18f, 74f, smoothStep(p / 0.46f))
        p < 0.58f -> lerp(74f, -86f, fastIn((p - 0.46f) / 0.12f))
        else -> lerp(-86f, -15f, smoothStep((p - 0.58f) / 0.42f))
      }
      beginPieceTransform(curX, 0f, curZ, faceYaw, tilt)
      Matrix.translateM(modelMat, 0, 0.25f, 0.75f, -0.05f)
      Matrix.rotateM(modelMat, 0, bladeAngle, 1f, 0f, 0f)
      Matrix.scaleM(modelMat, 0, gearAlpha, gearAlpha, gearAlpha)
      drawMesh(meshes.royalSwordBlade, textures.polishedSteel, 0.98f, 0.99f, 1.0f, 84f, 0.96f, gearAlpha)
      drawMesh(meshes.royalSwordGrip, textures.darkOak, 0.92f, 0.74f, 0.56f, 14f, 0.16f, gearAlpha)
      drawMesh(meshes.royalSwordGuard, textures.burnishedBrass, 1.0f, 0.90f, 0.52f, 72f, 0.92f, gearAlpha)
    }

    if (p < 0.85f) {
      val hitT = if (p < 0.56f) 0f else ((p - 0.56f) / 0.29f).coerceIn(0f, 1f)
      val defAlpha = (1f - hitT * 1.2f).coerceIn(0f, 1f)
      if (defAlpha > 0.02f) {
        drawShadow(dx, dz, 1f + hitT * 0.5f, 0.42f * defAlpha)
        drawWoodenPiece(battle.defender.type, battle.defender.color, dx, 0f, dz, oppYaw, 0f, 1f + hitT * 0.55f, lerp(1f, 0.14f, hitT), defAlpha)
        drawDefenderPanicShield(dx, dz, oppYaw, p, battle.defender.color)
      }
      if (p >= 0.56f) {
        drawShockRing(dx, dz, 0.4f + hitT * 3.1f, 1.0f, 0.86f, 0.34f, (1f - hitT) * 0.95f)
        drawShockRing(dx, dz, 0.2f + hitT * 2.0f, 1.0f, 0.96f, 0.72f, (1f - hitT) * 0.80f)
      }
    }
  }

  private fun drawSplinterBurst(p: Float, type: PieceType) {
    val t = ((p - 0.57f) / 0.41f).coerceIn(0f, 1f)
    val alpha = (1f - t).coerceIn(0f, 1f)
    for (s in splinters) {
      when (s.kind) {
        ParticleKind.DUST -> {
          val px = s.x + s.vx * t * 1.15f
          val py = (0.12f + s.vy * t * 0.45f).coerceAtLeast(0.08f)
          val pz = s.z + s.vz * t * 1.15f
          val r = s.scale * (0.6f + t * 1.65f)
          drawGlowSphere(px, py, pz, r, 0.86f, 0.78f, 0.66f, alpha * 0.38f)
        }
        ParticleKind.GLOW -> {
          val px = s.x + s.vx * t * 1.45f
          val py = (s.y + s.vy * t * 1.45f - 2.6f * t * t).coerceAtLeast(0.05f)
          val pz = s.z + s.vz * t * 1.45f
          val (r, g, b) = when (type) {
            PieceType.BISHOP -> Triple(0.60f, 0.88f, 1.0f)
            PieceType.ROOK -> Triple(1.0f, 0.48f, 0.14f)
            else -> Triple(1.0f, 0.86f, 0.38f)
          }
          drawGlowSphere(px, py, pz, s.scale * (1f - t * 0.5f), r, g, b, alpha)
        }
        ParticleKind.SPLINTER -> {
          val px = s.x + s.vx * t * 1.45f
          val py = (s.y + s.vy * t * 1.45f - 2.6f * t * t).coerceAtLeast(0.05f)
          val pz = s.z + s.vz * t * 1.45f
          Matrix.setIdentityM(modelMat, 0)
          Matrix.translateM(modelMat, 0, px, py, pz)
          Matrix.rotateM(modelMat, 0, s.rx + t * 380f, 1f, 0f, 0f)
          Matrix.rotateM(modelMat, 0, s.ry + t * 240f, 0f, 1f, 0f)
          Matrix.scaleM(modelMat, 0, s.scale, s.scale, s.scale)
          drawMesh(meshes.splinterBox, textures.mapleSquare, 0.92f, 0.76f, 0.52f, 12f, 0.12f, alpha)
        }
      }
    }
  }

  private fun buildSplinters(cx: Float, cz: Float, type: PieceType, isGiantSlayer: Boolean): List<SplinterParticle> {
    val count = when {
      isGiantSlayer -> 30
      type == PieceType.ROOK -> 26
      else -> 20
    }
    return List(count) { i ->
      val a = (i.toFloat() / count) * 2f * PI.toFloat() + Random.nextFloat() * 0.4f
      val kind = when {
        i % 4 == 0 -> ParticleKind.DUST
        i % 3 == 0 -> ParticleKind.GLOW
        else -> ParticleKind.SPLINTER
      }
      val spd = when (kind) {
        ParticleKind.DUST -> 0.55f + Random.nextFloat() * 0.95f
        else -> 0.8f + Random.nextFloat() * 1.45f
      }
      SplinterParticle(
        x = cx,
        y = 0.35f + Random.nextFloat() * 0.3f,
        z = cz,
        vx = cos(a) * spd,
        vy = 1.15f + Random.nextFloat() * 1.95f,
        vz = sin(a) * spd,
        rx = Random.nextFloat() * 180f,
        ry = Random.nextFloat() * 180f,
        rz = Random.nextFloat() * 180f,
        scale = when (kind) {
          ParticleKind.DUST -> 0.19f + Random.nextFloat() * 0.14f
          ParticleKind.GLOW -> 0.11f
          ParticleKind.SPLINTER -> 0.75f + Random.nextFloat() * 0.6f
        },
        kind = kind,
      )
    }
  }

  private fun beginPieceTransform(x: Float, y: Float, z: Float, yawDeg: Float, tiltDeg: Float) {
    Matrix.setIdentityM(modelMat, 0)
    Matrix.translateM(modelMat, 0, x, y, z)
    Matrix.rotateM(modelMat, 0, yawDeg, 0f, 1f, 0f)
    if (abs(tiltDeg) > 0.01f) {
      Matrix.rotateM(modelMat, 0, -tiltDeg, 1f, 0f, 0f)
    }
  }

  private fun drawWoodenPiece(
    type: PieceType,
    color: PieceColor,
    x: Float, y: Float, z: Float,
    yawDeg: Float = 0f,
    tiltDeg: Float = 0f,
    scaleXZ: Float = 1f,
    scaleY: Float = 1f,
    alpha: Float = 1f,
  ) {
    val mesh = meshes.pieceMeshes[type] ?: return
    beginPieceTransform(x, y, z, yawDeg, tiltDeg)
    Matrix.scaleM(modelMat, 0, scaleXZ, scaleY, scaleXZ)
    val isWhite = color == PieceColor.WHITE
    drawMesh(
      mesh = mesh,
      texId = if (isWhite) textures.whiteWoodPiece else textures.blackWoodPiece,
      r = if (isWhite) 1.0f else 0.92f,
      g = if (isWhite) 0.97f else 0.88f,
      b = if (isWhite) 0.92f else 0.84f,
      shininess = if (isWhite) 34f else 48f,
      specStrength = if (isWhite) 0.28f else 0.42f,
      alpha = alpha,
    )
  }

  private fun drawShadow(x: Float, z: Float, scale: Float, alpha: Float) {
    if (alpha <= 0.01f) return
    Matrix.setIdentityM(modelMat, 0)
    Matrix.translateM(modelMat, 0, x + 0.04f, 0.004f, z + 0.05f)
    Matrix.scaleM(modelMat, 0, scale, 1f, scale)
    drawSolidEmissive(meshes.shadowDisc, 0.03f, 0.02f, 0.01f, alpha)
  }

  private fun drawFlatMarker(mesh: GlMesh, x: Float, z: Float, r: Float, g: Float, b: Float, alpha: Float) {
    Matrix.setIdentityM(modelMat, 0)
    Matrix.translateM(modelMat, 0, x, 0.006f, z)
    drawSolidEmissive(mesh, r, g, b, alpha)
  }

  private fun drawShockRing(x: Float, z: Float, radius: Float, r: Float, g: Float, b: Float, alpha: Float) {
    if (alpha <= 0.02f) return
    Matrix.setIdentityM(modelMat, 0)
    Matrix.translateM(modelMat, 0, x, 0.02f, z)
    Matrix.scaleM(modelMat, 0, radius, 1f, radius)
    drawSolidEmissive(meshes.shockRing, r, g, b, alpha)
  }

  private fun drawGlowSphere(x: Float, y: Float, z: Float, radius: Float, r: Float, g: Float, b: Float, alpha: Float) {
    if (alpha <= 0.02f) return
    Matrix.setIdentityM(modelMat, 0)
    Matrix.translateM(modelMat, 0, x, y, z)
    Matrix.scaleM(modelMat, 0, radius, radius, radius)
    drawSolidEmissive(meshes.unitSphere, r, g, b, alpha)
  }

  private fun drawTranslated(
    mesh: GlMesh,
    tx: Float, ty: Float, tz: Float,
    texId: Int,
    r: Float, g: Float, b: Float,
    shininess: Float, specStrength: Float,
  ) {
    Matrix.setIdentityM(modelMat, 0)
    Matrix.translateM(modelMat, 0, tx, ty, tz)
    drawMesh(mesh, texId, r, g, b, shininess, specStrength)
  }

  private fun drawMesh(
    mesh: GlMesh,
    texId: Int,
    r: Float, g: Float, b: Float,
    shininess: Float,
    specStrength: Float,
    alpha: Float = 1f,
  ) {
    uploadMatrices()
    if (boundUseTexture != 1f) {
      GLES20.glUniform1f(shader.uUseTexture, 1f)
      boundUseTexture = 1f
    }
    if (boundEmissive != 0f) {
      GLES20.glUniform1f(shader.uEmissive, 0f)
      boundEmissive = 0f
    }
    if (boundTexId != texId) {
      GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
      boundTexId = texId
    }
    GLES20.glUniform3f(shader.uColorTint, r, g, b)
    GLES20.glUniform1f(shader.uAlpha, alpha)
    GLES20.glUniform1f(shader.uShininess, shininess)
    GLES20.glUniform1f(shader.uSpecStrength, specStrength)
    emitMesh(mesh)
  }

  private fun drawSolidEmissive(mesh: GlMesh, r: Float, g: Float, b: Float, alpha: Float) {
    uploadMatrices()
    if (boundUseTexture != 0f) {
      GLES20.glUniform1f(shader.uUseTexture, 0f)
      boundUseTexture = 0f
    }
    if (boundEmissive != 1f) {
      GLES20.glUniform1f(shader.uEmissive, 1f)
      boundEmissive = 1f
    }
    GLES20.glUniform3f(shader.uColorTint, r, g, b)
    GLES20.glUniform1f(shader.uAlpha, alpha)
    emitMesh(mesh)
  }

  private fun uploadMatrices() {
    Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
    GLES20.glUniformMatrix4fv(shader.uMvp, 1, false, mvpMat, 0)
    GLES20.glUniformMatrix4fv(shader.uModel, 1, false, modelMat, 0)

    normalMat[0] = modelMat[0]; normalMat[1] = modelMat[1]; normalMat[2] = modelMat[2]
    normalMat[3] = modelMat[4]; normalMat[4] = modelMat[5]; normalMat[5] = modelMat[6]
    normalMat[6] = modelMat[8]; normalMat[7] = modelMat[9]; normalMat[8] = modelMat[10]
    GLES20.glUniformMatrix3fv(shader.uNormalMat, 1, false, normalMat, 0)
  }

  private fun emitMesh(mesh: GlMesh) {
    val stride = 8 * 4
    val vbo = mesh.ensureVbo(glContextEpoch)
    if (vbo != 0) {
      if (boundVboId != vbo) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        GLES20.glVertexAttribPointer(shader.aPos, 3, GLES20.GL_FLOAT, false, stride, 0)
        GLES20.glVertexAttribPointer(shader.aNormal, 3, GLES20.GL_FLOAT, false, stride, 12)
        GLES20.glVertexAttribPointer(shader.aTexCoord, 2, GLES20.GL_FLOAT, false, stride, 24)
        boundVboId = vbo
      }
    } else {
      if (boundVboId != 0) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        boundVboId = 0
      }
      val buf = mesh.buffer
      buf.position(0)
      GLES20.glVertexAttribPointer(shader.aPos, 3, GLES20.GL_FLOAT, false, stride, buf)
      buf.position(3)
      GLES20.glVertexAttribPointer(shader.aNormal, 3, GLES20.GL_FLOAT, false, stride, buf)
      buf.position(6)
      GLES20.glVertexAttribPointer(shader.aTexCoord, 2, GLES20.GL_FLOAT, false, stride, buf)
    }
    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
  }

  private fun worldX(sq: Square): Float = sq.col - 3.5f
  private fun worldZ(sq: Square): Float = sq.row - 3.5f
  private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
  private fun smoothStep(t: Float): Float = t * t * (3f - 2f * t)
  private fun fastIn(t: Float): Float = t * t

  companion object {
    private val CORNER_OFFSETS = floatArrayOf(-4.29f, 4.29f)
    private val SUNBURST_HEIGHTS = floatArrayOf(0.18f, 0.68f, 1.25f, 1.85f, 2.55f)
    private val CRESCENT_HEIGHTS = floatArrayOf(0.45f, 0.88f)
    private val BLADE_SIDES = floatArrayOf(-1f, 1f)
  }
}
