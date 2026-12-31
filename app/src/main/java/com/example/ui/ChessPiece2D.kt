package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.example.chess.BoardTheme
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.gl.BoardRenderSnapshot
import kotlin.math.min

data class BoardStylePalette(
  val lightSquare: Color,
  val darkSquare: Color,
  val frameBg: Color,
  val metalAccent: Color,
  val backdrop: Color,
  val whitePieceFill: Color,
  val whitePieceShade: Color,
  val whitePieceStroke: Color,
  val blackPieceFill: Color,
  val blackPieceShade: Color,
  val blackPieceStroke: Color,
)

fun boardStylePalette(theme: BoardTheme): BoardStylePalette = when (theme) {
  BoardTheme.CLASSIC -> BoardStylePalette(
    lightSquare = Color(0xFFE0BC89),
    darkSquare = Color(0xFF7B4F2E),
    frameBg = Color(0xFF3E2313),
    metalAccent = Color(0xFFE8C06C),
    backdrop = Color(0xFF160F09),
    whitePieceFill = Color(0xFFF6E3C3),
    whitePieceShade = Color(0xFFCBA876),
    whitePieceStroke = Color(0xFF5A3B22),
    blackPieceFill = Color(0xFF5B3E2B),
    blackPieceShade = Color(0xFF2D1C12),
    blackPieceStroke = Color(0xFFD6B076),
  )
  BoardTheme.NORDIC -> BoardStylePalette(
    lightSquare = Color(0xFFDAD2C2),
    darkSquare = Color(0xFF566673),
    frameBg = Color(0xFF2B323A),
    metalAccent = Color(0xFFD0DCE6),
    backdrop = Color(0xFF12181E),
    whitePieceFill = Color(0xFFF4F1EC),
    whitePieceShade = Color(0xFFC2BCB2),
    whitePieceStroke = Color(0xFF333D47),
    blackPieceFill = Color(0xFF47535E),
    blackPieceShade = Color(0xFF222930),
    blackPieceStroke = Color(0xFFCFD8E2),
  )
  BoardTheme.OBSIDIAN -> BoardStylePalette(
    lightSquare = Color(0xFFE8E2DA),
    darkSquare = Color(0xFF343138),
    frameBg = Color(0xFF1B161C),
    metalAccent = Color(0xFFF0C4A4),
    backdrop = Color(0xFF110E14),
    whitePieceFill = Color(0xFFFAF6F0),
    whitePieceShade = Color(0xFFC6BDB2),
    whitePieceStroke = Color(0xFF3B3038),
    blackPieceFill = Color(0xFF423A46),
    blackPieceShade = Color(0xFF1B161E),
    blackPieceStroke = Color(0xFFEAC2A4),
  )
  BoardTheme.CRIMSON_BONE -> BoardStylePalette(
    lightSquare = Color(0xFFDECBB0),
    darkSquare = Color(0xFF74272D),
    frameBg = Color(0xFF2F1518),
    metalAccent = Color(0xFFCE8D55),
    backdrop = Color(0xFF160B0C),
    whitePieceFill = Color(0xFFF2E6CE),
    whitePieceShade = Color(0xFFC5B18C),
    whitePieceStroke = Color(0xFF4A1D21),
    blackPieceFill = Color(0xFF6B2228),
    blackPieceShade = Color(0xFF331013),
    blackPieceStroke = Color(0xFFDEA26A),
  )
  BoardTheme.JADE_STEEL -> BoardStylePalette(
    lightSquare = Color(0xFFCCD9CE),
    darkSquare = Color(0xFF2A5745),
    frameBg = Color(0xFF1D2A24),
    metalAccent = Color(0xFFC5D4DE),
    backdrop = Color(0xFF0E1613),
    whitePieceFill = Color(0xFFE9EFEA),
    whitePieceShade = Color(0xFFB1C0B4),
    whitePieceStroke = Color(0xFF223C32),
    blackPieceFill = Color(0xFF2B5243),
    blackPieceShade = Color(0xFF152A22),
    blackPieceStroke = Color(0xFFC5D8D2),
  )
  BoardTheme.ROYAL_LAPIS -> BoardStylePalette(
    lightSquare = Color(0xFFEFE2C2),
    darkSquare = Color(0xFF21356B),
    frameBg = Color(0xFF141B30),
    metalAccent = Color(0xFFF5C954),
    backdrop = Color(0xFF0A0E1B),
    whitePieceFill = Color(0xFFFBF2DA),
    whitePieceShade = Color(0xFFCDB986),
    whitePieceStroke = Color(0xFF1C2C59),
    blackPieceFill = Color(0xFF233870),
    blackPieceShade = Color(0xFF101B3A),
    blackPieceStroke = Color(0xFFF5CA58),
  )
}

/**
 * Sleek 2D horizontal lineup showing all 6 Staunton piece silhouettes standing on alternating
 * squares in the exact style of [theme].
 */
@Composable
fun PieceStyleLineupRow(
  theme: BoardTheme,
  modifier: Modifier = Modifier,
  height: Dp = 52.dp,
) {
  val palette = remember(theme) { boardStylePalette(theme) }
  val lineup = remember {
    listOf(
      PieceType.KING to PieceColor.WHITE,
      PieceType.QUEEN to PieceColor.BLACK,
      PieceType.ROOK to PieceColor.WHITE,
      PieceType.BISHOP to PieceColor.BLACK,
      PieceType.KNIGHT to PieceColor.WHITE,
      PieceType.PAWN to PieceColor.BLACK,
    )
  }

  Surface(
    shape = RoundedCornerShape(10.dp),
    border = BorderStroke(1.dp, palette.metalAccent.copy(alpha = 0.55f)),
    modifier = modifier
      .fillMaxWidth()
      .height(height),
  ) {
    Row(modifier = Modifier.fillMaxSize()) {
      lineup.forEachIndexed { idx, (type, color) ->
        val tileBg = if (idx % 2 == 0) palette.darkSquare else palette.lightSquare
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxSize()
            .background(tileBg)
            .padding(vertical = 4.dp, horizontal = 2.dp),
          contentAlignment = Alignment.Center,
        ) {
          ChessPiece2D(
            type = type,
            color = color,
            palette = palette,
            modifier = Modifier.fillMaxSize(),
          )
        }
      }
    }
  }
}

@Composable
fun ChessPiece2D(
  type: PieceType,
  color: PieceColor,
  palette: BoardStylePalette,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val fillTop = if (color == PieceColor.WHITE) palette.whitePieceFill else palette.blackPieceFill
    val fillBot = if (color == PieceColor.WHITE) palette.whitePieceShade else palette.blackPieceShade
    val stroke = if (color == PieceColor.WHITE) palette.whitePieceStroke else palette.blackPieceStroke
    val brush = Brush.verticalGradient(listOf(fillTop, fillBot))
    val sw = (min(size.width, size.height) * 0.048f).coerceAtLeast(1.2f)
    drawStauntonPiece2D(type, brush, stroke, sw)
  }
}

private fun DrawScope.drawStauntonPiece2D(
  type: PieceType,
  brush: Brush,
  stroke: Color,
  sw: Float,
) {
  val w = size.width
  val h = size.height
  val cx = w * 0.5f

  fun drawShape(path: Path) {
    drawPath(path = path, brush = brush, style = Fill)
    drawPath(path = path, color = stroke, style = Stroke(width = sw, cap = StrokeCap.Round))
  }

  // Ground contact shadow
  drawOval(
    color = Color.Black.copy(alpha = 0.24f),
    topLeft = Offset(w * 0.18f, h * 0.85f),
    size = Size(w * 0.64f, h * 0.09f),
  )

  when (type) {
    PieceType.PAWN -> {
      val body = Path().apply {
        moveTo(cx - w * 0.28f, h * 0.88f)
        lineTo(cx + w * 0.28f, h * 0.88f)
        cubicTo(cx + w * 0.27f, h * 0.72f, cx + w * 0.14f, h * 0.66f, cx + w * 0.12f, h * 0.46f)
        lineTo(cx - w * 0.12f, h * 0.46f)
        cubicTo(cx - w * 0.14f, h * 0.66f, cx - w * 0.27f, h * 0.72f, cx - w * 0.28f, h * 0.88f)
        close()
      }
      drawShape(body)
      drawRoundRect(brush, Offset(cx - w * 0.18f, h * 0.42f), Size(w * 0.36f, h * 0.08f), CornerRadius(w * 0.04f))
      drawRoundRect(stroke, Offset(cx - w * 0.18f, h * 0.42f), Size(w * 0.36f, h * 0.08f), CornerRadius(w * 0.04f), style = Stroke(sw))
      drawCircle(brush, radius = w * 0.175f, center = Offset(cx, h * 0.28f))
      drawCircle(stroke, radius = w * 0.175f, center = Offset(cx, h * 0.28f), style = Stroke(sw))
    }

    PieceType.ROOK -> {
      val body = Path().apply {
        moveTo(cx - w * 0.32f, h * 0.88f)
        lineTo(cx + w * 0.32f, h * 0.88f)
        lineTo(cx + w * 0.23f, h * 0.74f)
        lineTo(cx + w * 0.20f, h * 0.36f)
        lineTo(cx + w * 0.28f, h * 0.30f)
        lineTo(cx + w * 0.28f, h * 0.14f)
        lineTo(cx + w * 0.16f, h * 0.14f)
        lineTo(cx + w * 0.16f, h * 0.22f)
        lineTo(cx + w * 0.06f, h * 0.22f)
        lineTo(cx + w * 0.06f, h * 0.14f)
        lineTo(cx - w * 0.06f, h * 0.14f)
        lineTo(cx - w * 0.06f, h * 0.22f)
        lineTo(cx - w * 0.16f, h * 0.22f)
        lineTo(cx - w * 0.16f, h * 0.14f)
        lineTo(cx - w * 0.28f, h * 0.14f)
        lineTo(cx - w * 0.28f, h * 0.30f)
        lineTo(cx - w * 0.20f, h * 0.36f)
        lineTo(cx - w * 0.23f, h * 0.74f)
        close()
      }
      drawShape(body)
      drawLine(stroke, Offset(cx - w * 0.20f, h * 0.36f), Offset(cx + w * 0.20f, h * 0.36f), strokeWidth = sw * 0.85f)
      drawLine(stroke, Offset(cx - w * 0.23f, h * 0.74f), Offset(cx + w * 0.23f, h * 0.74f), strokeWidth = sw * 0.85f)
    }

    PieceType.KNIGHT -> {
      val horse = Path().apply {
        moveTo(cx - w * 0.30f, h * 0.88f)
        lineTo(cx + w * 0.30f, h * 0.88f)
        lineTo(cx + w * 0.28f, h * 0.73f)
        cubicTo(cx + w * 0.32f, h * 0.45f, cx + w * 0.26f, h * 0.22f, cx + w * 0.06f, h * 0.17f)
        lineTo(cx + w * 0.01f, h * 0.10f)
        lineTo(cx - w * 0.05f, h * 0.18f)
        cubicTo(cx - w * 0.22f, h * 0.24f, cx - w * 0.33f, h * 0.37f, cx - w * 0.30f, h * 0.47f)
        lineTo(cx - w * 0.16f, h * 0.46f)
        cubicTo(cx - w * 0.08f, h * 0.43f, cx - w * 0.02f, h * 0.42f, cx + w * 0.02f, h * 0.48f)
        cubicTo(cx - w * 0.08f, h * 0.56f, cx - w * 0.24f, h * 0.65f, cx - w * 0.28f, h * 0.74f)
        close()
      }
      drawShape(horse)
      drawCircle(color = stroke, radius = w * 0.032f, center = Offset(cx - w * 0.10f, h * 0.29f))
      drawLine(stroke, Offset(cx - w * 0.28f, h * 0.74f), Offset(cx + w * 0.28f, h * 0.74f), strokeWidth = sw * 0.85f)
    }

    PieceType.BISHOP -> {
      val body = Path().apply {
        moveTo(cx - w * 0.30f, h * 0.88f)
        lineTo(cx + w * 0.30f, h * 0.88f)
        lineTo(cx + w * 0.20f, h * 0.73f)
        lineTo(cx + w * 0.14f, h * 0.53f)
        cubicTo(cx + w * 0.28f, h * 0.44f, cx + w * 0.24f, h * 0.24f, cx, h * 0.16f)
        cubicTo(cx - w * 0.24f, h * 0.24f, cx - w * 0.28f, h * 0.44f, cx - w * 0.14f, h * 0.53f)
        lineTo(cx - w * 0.20f, h * 0.73f)
        close()
      }
      drawShape(body)
      drawCircle(brush, radius = w * 0.068f, center = Offset(cx, h * 0.12f))
      drawCircle(stroke, radius = w * 0.068f, center = Offset(cx, h * 0.12f), style = Stroke(sw))
      drawLine(stroke, Offset(cx - w * 0.05f, h * 0.34f), Offset(cx + w * 0.09f, h * 0.24f), strokeWidth = sw * 1.0f, cap = StrokeCap.Round)
      drawLine(stroke, Offset(cx - w * 0.17f, h * 0.53f), Offset(cx + w * 0.17f, h * 0.53f), strokeWidth = sw * 0.85f)
    }

    PieceType.QUEEN -> {
      val crown = Path().apply {
        moveTo(cx - w * 0.31f, h * 0.88f)
        lineTo(cx + w * 0.31f, h * 0.88f)
        lineTo(cx + w * 0.25f, h * 0.74f)
        lineTo(cx + w * 0.36f, h * 0.30f)
        lineTo(cx + w * 0.16f, h * 0.48f)
        lineTo(cx + w * 0.12f, h * 0.22f)
        lineTo(cx, h * 0.44f)
        lineTo(cx - w * 0.12f, h * 0.22f)
        lineTo(cx - w * 0.16f, h * 0.48f)
        lineTo(cx - w * 0.36f, h * 0.30f)
        lineTo(cx - w * 0.25f, h * 0.74f)
        close()
      }
      drawShape(crown)
      val orbs = listOf(
        Offset(cx - w * 0.36f, h * 0.26f),
        Offset(cx - w * 0.12f, h * 0.18f),
        Offset(cx + w * 0.12f, h * 0.18f),
        Offset(cx + w * 0.36f, h * 0.26f),
      )
      orbs.forEach { o ->
        drawCircle(brush, radius = w * 0.052f, center = o)
        drawCircle(stroke, radius = w * 0.052f, center = o, style = Stroke(sw * 0.85f))
      }
      drawLine(stroke, Offset(cx - w * 0.24f, h * 0.74f), Offset(cx + w * 0.24f, h * 0.74f), strokeWidth = sw * 0.85f)
    }

    PieceType.KING -> {
      // Top cross
      drawLine(stroke, Offset(cx, h * 0.07f), Offset(cx, h * 0.24f), strokeWidth = sw * 1.45f, cap = StrokeCap.Round)
      drawLine(stroke, Offset(cx - w * 0.085f, h * 0.135f), Offset(cx + w * 0.085f, h * 0.135f), strokeWidth = sw * 1.35f, cap = StrokeCap.Round)

      val body = Path().apply {
        moveTo(cx - w * 0.32f, h * 0.88f)
        lineTo(cx + w * 0.32f, h * 0.88f)
        lineTo(cx + w * 0.26f, h * 0.73f)
        cubicTo(cx + w * 0.38f, h * 0.44f, cx + w * 0.30f, h * 0.26f, cx + w * 0.11f, h * 0.29f)
        lineTo(cx, h * 0.38f)
        lineTo(cx - w * 0.11f, h * 0.29f)
        cubicTo(cx - w * 0.30f, h * 0.26f, cx - w * 0.38f, h * 0.44f, cx - w * 0.26f, h * 0.73f)
        close()
      }
      drawShape(body)
      drawLine(stroke, Offset(cx - w * 0.24f, h * 0.73f), Offset(cx + w * 0.24f, h * 0.73f), strokeWidth = sw * 0.85f)
    }
  }
}

/**
 * Crisp locked Top-Down 2D chessboard sharing the exact theme, coordinates, decals, highlights,
 * pinch-zoom (1.0f closest down to 0.72f zoomed out), and tap callbacks as the 3D board.
 */
@Composable
fun TopDown2DBoard(
  snapshot: BoardRenderSnapshot,
  canDragSquare: (Square) -> Boolean,
  onSquareTapped: (Square) -> Unit,
  onDragMove: (Square, Square) -> Unit,
  openingNames: com.example.chess.OpeningNames? = null,
  modifier: Modifier = Modifier,
) {
  val palette = remember(snapshot.boardTheme) { boardStylePalette(snapshot.boardTheme) }
  var zoomScale by remember { mutableFloatStateOf(1.0f) }

  // Smooth 180° rotation animation when flipping the 2D board
  val flipAnim = remember { androidx.compose.animation.core.Animatable(0f) }
  val hasMounted = remember { androidx.compose.runtime.mutableStateOf(false) }
  androidx.compose.runtime.LaunchedEffect(snapshot.boardFlipped) {
    if (!hasMounted.value) {
      hasMounted.value = true
    } else {
      flipAnim.snapTo(-180f)
      flipAnim.animateTo(
        targetValue = 0f,
        animationSpec = androidx.compose.animation.core.tween(
          durationMillis = 380,
          easing = androidx.compose.animation.core.FastOutSlowInEasing,
        ),
      )
    }
  }

  // Drag-to-move state in 2D
  val latestCanDrag by androidx.compose.runtime.rememberUpdatedState(canDragSquare)
  val latestOnTap by androidx.compose.runtime.rememberUpdatedState(onSquareTapped)
  val latestOnDragMove by androidx.compose.runtime.rememberUpdatedState(onDragMove)
  val latestFlipped by androidx.compose.runtime.rememberUpdatedState(snapshot.boardFlipped)

  val dragPieceSq = remember { androidx.compose.runtime.mutableStateOf<Square?>(null) }
  val dragOffset = remember { androidx.compose.runtime.mutableStateOf(Offset.Zero) }
  val hoverSq = remember { androidx.compose.runtime.mutableStateOf<Square?>(null) }
  val boardPxSize = remember { androidx.compose.runtime.mutableStateOf(Size.Zero) }

  // Map pieces by square for O(1) lookup
  val pieceMap = remember(snapshot.pieces) {
    snapshot.pieces.associateBy { it.square }
  }

  val brightnessFilter = remember(snapshot.brightness) {
    ((1.0f - snapshot.brightness.coerceIn(0.55f, 1.85f)) * 0.42f).coerceIn(-0.22f, 0.34f)
  }
  val warmthFilter = remember(snapshot.lightWarmth) {
    snapshot.lightWarmth.coerceIn(-1f, 1f)
  }

  val files = remember(snapshot.boardFlipped) {
    if (snapshot.boardFlipped) listOf("H", "G", "F", "E", "D", "C", "B", "A")
    else listOf("A", "B", "C", "D", "E", "F", "G", "H")
  }
  val ranks = remember(snapshot.boardFlipped) {
    if (snapshot.boardFlipped) listOf("1", "2", "3", "4", "5", "6", "7", "8")
    else listOf("8", "7", "6", "5", "4", "3", "2", "1")
  }

  fun offsetToSquare(offset: Offset, w: Float, h: Float, flipped: Boolean): Square {
    val colVis = (offset.x / (w / 8f)).toInt().coerceIn(0, 7)
    val rowVis = (offset.y / (h / 8f)).toInt().coerceIn(0, 7)
    val row = if (flipped) 7 - rowVis else rowVis
    val col = if (flipped) 7 - colVis else colVis
    return Square(row, col)
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(palette.backdrop)
      .pointerInput(Unit) {
        detectTapGestures(
          onDoubleTap = { zoomScale = 1.0f },
        )
      }
      .pointerInput(Unit) {
        awaitEachGesture {
          awaitFirstDown(requireUnconsumed = false)
          do {
            val event = awaitPointerEvent()
            if (event.changes.size >= 2) {
              val zoom = event.calculateZoom()
              if (zoom != 1f) {
                zoomScale = (zoomScale * zoom).coerceIn(0.72f, 1.0f)
                event.changes.forEach { it.consume() }
              }
            }
          } while (event.changes.any { it.pressed })
        }
      },
    contentAlignment = Alignment.Center,
  ) {
    val maxBoardSide = min(maxWidth.value, maxHeight.value * 0.68f).dp
    val outerSize = (maxBoardSide - 12.dp).coerceAtLeast(220.dp)

    Surface(
      shape = RoundedCornerShape(14.dp),
      color = palette.frameBg,
      border = BorderStroke(2.dp, palette.metalAccent.copy(alpha = 0.78f)),
      shadowElevation = 14.dp,
      modifier = Modifier
        .size(outerSize)
        .graphicsLayer {
          scaleX = zoomScale
          scaleY = zoomScale
          rotationZ = flipAnim.value
        },
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Inner 8x8 + left ranks
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(
            modifier = Modifier
              .height(outerSize - 38.dp)
              .padding(end = 5.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            ranks.forEach { r ->
              Text(
                text = r,
                color = palette.metalAccent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
              )
            }
          }

          // 8x8 Grid with tap, double-tap reset, and drag-to-move
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxSize()
              .clip(RoundedCornerShape(4.dp))
              .background(palette.metalAccent.copy(alpha = 0.6f))
              .padding(1.dp)
              .pointerInput(Unit) {
                detectTapGestures(
                  onDoubleTap = { zoomScale = 1.0f },
                  onTap = { offset ->
                    val sq = offsetToSquare(offset, size.width.toFloat(), size.height.toFloat(), latestFlipped)
                    latestOnTap(sq)
                  },
                )
              }
              .pointerInput(Unit) {
                awaitEachGesture {
                  val down = awaitFirstDown(requireUnconsumed = false)
                  boardPxSize.value = Size(size.width.toFloat(), size.height.toFloat())
                  val startSq = offsetToSquare(down.position, size.width.toFloat(), size.height.toFloat(), latestFlipped)
                  if (!latestCanDrag(startSq)) return@awaitEachGesture

                  var startedDrag = false
                  var lastPos = down.position
                  val slop = viewConfiguration.touchSlop
                  while (true) {
                    val event = awaitPointerEvent()
                    if (event.changes.size >= 2) {
                      dragPieceSq.value = null
                      hoverSq.value = null
                      break
                    }
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                      if (startedDrag) {
                        val dropSq = offsetToSquare(change.position, size.width.toFloat(), size.height.toFloat(), latestFlipped)
                        dragPieceSq.value = null
                        hoverSq.value = null
                        if (dropSq != startSq) {
                          latestOnDragMove(startSq, dropSq)
                        }
                      }
                      break
                    }
                    val dist = (change.position - down.position).getDistance()
                    if (!startedDrag && dist > slop) {
                      startedDrag = true
                      dragPieceSq.value = startSq
                      latestOnTap(startSq)
                    }
                    if (startedDrag) {
                      lastPos = change.position
                      dragOffset.value = lastPos
                      hoverSq.value = offsetToSquare(lastPos, size.width.toFloat(), size.height.toFloat(), latestFlipped)
                      change.consume()
                    }
                  }
                }
              },
          ) {
            Column(modifier = Modifier.fillMaxSize()) {
              for (rowVis in 0..7) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                  for (colVis in 0..7) {
                    val row = if (snapshot.boardFlipped) 7 - rowVis else rowVis
                    val col = if (snapshot.boardFlipped) 7 - colVis else colVis
                    val sq = Square(row, col)
                    val isLight = (row + col) % 2 == 0
                    val isLast = sq == snapshot.lastMoveFrom || sq == snapshot.lastMoveTo
                    val isSelected = sq == snapshot.selectedSquare
                    val isValid = sq in snapshot.validTargets
                    val isCapture = sq in snapshot.captureTargets
                    val isCheck = sq == snapshot.checkSquare
                    val isHint = sq == snapshot.hintFrom || sq == snapshot.hintTo
                    val isHover = sq == hoverSq.value && dragPieceSq.value != null
                    val decal = snapshot.decals.lastOrNull { it.square == sq && (snapshot.currentHalfMove - it.createdAtHalfMove) < 6 }

                    Box(
                      modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .background(if (isLight) palette.lightSquare else palette.darkSquare),
                      contentAlignment = Alignment.Center,
                    ) {
                      if (isLast) {
                        Box(Modifier.fillMaxSize().background(Color(0xFFE8B84E).copy(alpha = 0.28f)))
                      }
                      if (isSelected) {
                        Box(Modifier.fillMaxSize().background(Color(0xFFF5C84C).copy(alpha = 0.42f)))
                      }
                      if (isHint) {
                        Box(Modifier.fillMaxSize().background(Color(0xFF42E8F5).copy(alpha = 0.34f)))
                      }
                      if (isCheck) {
                        Box(Modifier.fillMaxSize().background(Color(0xFFE83028).copy(alpha = 0.52f)))
                      }
                      if (isHover) {
                        Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.24f)))
                      }
                      if (decal != null) {
                        val age = (snapshot.currentHalfMove - decal.createdAtHalfMove).coerceAtLeast(0)
                        val alpha = (1f - age / 6f) * 0.48f
                        Canvas(Modifier.fillMaxSize()) {
                          drawCircle(
                            brush = Brush.radialGradient(
                              listOf(Color(0xFF1A0F08).copy(alpha = alpha), Color.Transparent),
                            ),
                            radius = size.minDimension * 0.46f,
                          )
                        }
                      }

                      val piece = pieceMap[sq]
                      if (piece != null && dragPieceSq.value != sq) {
                        ChessPiece2D(
                          type = piece.type,
                          color = piece.color,
                          palette = palette,
                          modifier = Modifier.fillMaxSize(0.88f),
                        )
                      }

                      if (isValid) {
                        Canvas(Modifier.fillMaxSize()) {
                          drawCircle(
                            color = Color(0xFF66D87B).copy(alpha = 0.85f),
                            radius = size.minDimension * 0.16f,
                          )
                        }
                      }
                      if (isCapture) {
                        Canvas(Modifier.fillMaxSize()) {
                          drawCircle(
                            color = Color(0xFFE84830).copy(alpha = 0.88f),
                            radius = size.minDimension * 0.44f,
                            style = Stroke(width = size.minDimension * 0.08f),
                          )
                        }
                      }
                    }
                  }
                }
              }
            }

            // Floating dragged piece under finger
            val dragged = dragPieceSq.value?.let { pieceMap[it] }
            if (dragged != null && boardPxSize.value.width > 1f) {
              val sqPx = boardPxSize.value.width / 8f
              val floatPx = sqPx * 1.18f
              Box(
                modifier = Modifier
                  .fillMaxSize(),
              ) {
                ChessPiece2D(
                  type = dragged.type,
                  color = dragged.color,
                  palette = palette,
                  modifier = Modifier
                    .size(with(androidx.compose.ui.platform.LocalDensity.current) { floatPx.toDp() })
                    .graphicsLayer {
                      translationX = dragOffset.value.x - floatPx * 0.5f
                      translationY = dragOffset.value.y - floatPx * 0.72f
                      scaleX = 1.08f
                      scaleY = 1.08f
                    },
                )
              }
            }

            // Live warmth tint (cool blue <-> warm amber)
            if (warmthFilter > 0.04f) {
              Box(Modifier.fillMaxSize().background(Color(0xFFFFB854).copy(alpha = warmthFilter * 0.13f)))
            } else if (warmthFilter < -0.04f) {
              Box(Modifier.fillMaxSize().background(Color(0xFF8CC4FF).copy(alpha = -warmthFilter * 0.14f)))
            }

            // Live brightness tint layer matching slider
            if (brightnessFilter > 0.01f) {
              Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = brightnessFilter)))
            } else if (brightnessFilter < -0.01f) {
              Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = -brightnessFilter * 0.65f)))
            }
          }
        }

        // Bottom file coordinates
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 4.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          files.forEach { f ->
            Text(
              text = f,
              color = palette.metalAccent,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
              modifier = Modifier.weight(1f),
            )
          }
        }

        // Plain-text opening readout (2D mode only, clears after ~5 moves)
        if (openingNames != null) {
          val lineText = if (openingNames.black != null) {
            "White: ${openingNames.white}\nBlack: ${openingNames.black}"
          } else {
            "White: ${openingNames.white}"
          }
          Text(
            text = lineText,
            color = palette.metalAccent.copy(alpha = 0.86f),
            fontSize = 12.sp,
            lineHeight = 16.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 8.dp)
              .testTag("opening_names_text"),
          )
        }
      }
    }
  }
}
