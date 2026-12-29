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
  onSquareTapped: (Square) -> Unit,
  onSkipBattle: () -> Unit,
  onBattleImpact: (PieceType, Int) -> Unit,
  onBattleFinished: (ActiveBattle) -> Unit,
  isHiddenIn2D: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val cdBoard = context.getString(R.string.cd_board_view)

  val latestOnSquareTapped by rememberUpdatedState(onSquareTapped)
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
            pinchedThisGesture = false
            true
          }
          MotionEvent.ACTION_POINTER_DOWN -> {
            pinchedThisGesture = true
            draggingOrbit = true
            true
          }
          MotionEvent.ACTION_MOVE -> {
            if (event.pointerCount == 1 && !scaleDetector.isInProgress && !pinchedThisGesture) {
              val totalDist = hypot(event.x - downX, event.y - downY)
              if (draggingOrbit || totalDist > touchSlop * 1.1f) {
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
            if (!draggingOrbit && !pinchedThisGesture) {
              if (renderer.snapshot.activeBattle != null) {
                latestOnSkipBattle()
              } else {
                val hit = renderer.screenToBoardSquare(event.x, event.y)
                if (hit != null) {
                  latestOnSquareTapped(hit)
                }
              }
            }
            pinchedThisGesture = false
            draggingOrbit = false
            true
          }
          MotionEvent.ACTION_CANCEL -> {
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

  LaunchedEffect(isHiddenIn2D, glView) {
    glView.renderMode = if (isHiddenIn2D) {
      GLSurfaceView.RENDERMODE_WHEN_DIRTY
    } else {
      GLSurfaceView.RENDERMODE_CONTINUOUSLY
    }
    if (!isHiddenIn2D) {
      glView.requestRender()
    }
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
