package com.example.ui

import android.annotation.SuppressLint
import android.opengl.GLSurfaceView
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.ViewConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.gl.ActiveBattle
import com.example.gl.BoardRenderSnapshot
import com.example.gl.ChessRenderer
import kotlin.math.hypot

@SuppressLint("ClickableViewAccessibility")
@Composable
fun ChessBoardGlView(
  snapshot: BoardRenderSnapshot,
  canDragSquare: (Square) -> Boolean,
  onSquareTapped: (Square) -> Unit,
  onDragMove: (Square, Square) -> Unit,
  onSkipBattle: () -> Unit,
  onBattleImpact: (PieceType, Int) -> Unit,
  onBattleFinished: (ActiveBattle) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val cdBoard = context.getString(R.string.cd_board_view)

  val latestCanDrag by rememberUpdatedState(canDragSquare)
  val latestOnSquareTapped by rememberUpdatedState(onSquareTapped)
  val latestOnDragMove by rememberUpdatedState(onDragMove)
  val latestOnSkipBattle by rememberUpdatedState(onSkipBattle)
  val latestOnBattleImpact by rememberUpdatedState(onBattleImpact)
  val latestOnBattleFinished by rememberUpdatedState(onBattleFinished)

  val renderer = remember {
    ChessRenderer(
      onBattleImpact = { type, variant -> latestOnBattleImpact(type, variant) },
      onBattleFinished = { battle -> latestOnBattleFinished(battle) },
    )
  }

  val glView = remember {
    val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    var downX = 0f
    var downY = 0f
    var lastX = 0f
    var lastY = 0f
    var draggingOrbit = false
    var dragFromSquare: Square? = null
    var dragMovedPiece = false
    var pinchedThisGesture = false

    val doubleTapDetector = GestureDetector(
      context,
      object : GestureDetector.SimpleOnGestureListener() {
        override fun onDoubleTap(e: MotionEvent): Boolean {
          if (renderer.snapshot.activeBattle == null) {
            renderer.resetCameraAndZoom()
          }
          return true
        }
      },
    )

    val scaleDetector = ScaleGestureDetector(
      context,
      object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
          pinchedThisGesture = true
          draggingOrbit = true
          dragFromSquare = null
          dragMovedPiece = false
          renderer.clearDraggedPiece()
          return true
        }

        override fun onScale(detector: ScaleGestureDetector): Boolean {
          renderer.adjustZoom(detector.scaleFactor)
          return true
        }
      },
    )

    GLSurfaceView(context).apply {
      setEGLContextClientVersion(2)
      preserveEGLContextOnPause = true
      setRenderer(renderer)
      renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY

      setOnTouchListener { _, event ->
        doubleTapDetector.onTouchEvent(event)
        scaleDetector.onTouchEvent(event)
        when (event.actionMasked) {
          MotionEvent.ACTION_DOWN -> {
            downX = event.x
            downY = event.y
            lastX = event.x
            lastY = event.y
            draggingOrbit = false
            dragMovedPiece = false
            pinchedThisGesture = false
            dragFromSquare = if (renderer.snapshot.activeBattle == null) {
              renderer.screenToBoardSquare(event.x, event.y)?.takeIf { latestCanDrag(it) }
            } else null
            true
          }
          MotionEvent.ACTION_POINTER_DOWN -> {
            pinchedThisGesture = true
            draggingOrbit = true
            dragFromSquare = null
            dragMovedPiece = false
            renderer.clearDraggedPiece()
            true
          }
          MotionEvent.ACTION_MOVE -> {
            if (event.pointerCount == 1 && !scaleDetector.isInProgress && !pinchedThisGesture) {
              val totalDist = hypot(event.x - downX, event.y - downY)
              val activeDrag = dragFromSquare
              if (activeDrag != null) {
                if (totalDist > touchSlop * 0.9f) {
                  if (!dragMovedPiece) {
                    dragMovedPiece = true
                    latestOnSquareTapped(activeDrag)
                  }
                  renderer.screenToBoardPlane(event.x, event.y)?.let { (wx, wz) ->
                    renderer.setDraggedPiece(activeDrag, wx, wz)
                  }
                }
              } else if (totalDist > touchSlop * 1.4f) {
                draggingOrbit = true
                val dx = event.x - lastX
                val dy = event.y - lastY
                renderer.adjustOrbit(dxDeg = -dx * 0.24f, dyDeg = dy * 0.16f)
              }
              lastX = event.x
              lastY = event.y
            }
            true
          }
          MotionEvent.ACTION_UP -> {
            val activeDrag = dragFromSquare
            if (dragMovedPiece && activeDrag != null) {
              renderer.clearDraggedPiece()
              val dropSq = renderer.screenToBoardSquare(event.x, event.y)
              if (dropSq != null && dropSq != activeDrag) {
                latestOnDragMove(activeDrag, dropSq)
              }
            } else if (!draggingOrbit && !pinchedThisGesture) {
              if (renderer.snapshot.activeBattle != null) {
                latestOnSkipBattle()
              } else {
                val hit = renderer.screenToBoardSquare(event.x, event.y)
                if (hit != null) {
                  latestOnSquareTapped(hit)
                }
              }
            }
            dragFromSquare = null
            dragMovedPiece = false
            pinchedThisGesture = false
            true
          }
          MotionEvent.ACTION_CANCEL -> {
            renderer.clearDraggedPiece()
            dragFromSquare = null
            dragMovedPiece = false
            pinchedThisGesture = false
            draggingOrbit = false
            true
          }
          else -> true
        }
      }
    }
  }

  LaunchedEffect(snapshot) {
    renderer.snapshot = snapshot
  }

  LaunchedEffect(snapshot.cameraPreset) {
    renderer.resetOrbit()
  }

  DisposableEffect(lifecycleOwner, glView) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> glView.onResume()
        Lifecycle.Event.ON_PAUSE -> glView.onPause()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      glView.onPause()
    }
  }

  AndroidView(
    factory = { glView },
    modifier = modifier.semantics { contentDescription = cdBoard },
  )
}
