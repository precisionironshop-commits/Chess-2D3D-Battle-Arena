package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.chess.BattleSpeed
import com.example.chess.ChessPiece
import com.example.chess.GameMode
import com.example.chess.GameStatus
import com.example.chess.MoveRecord
import com.example.chess.PieceColor
import com.example.chess.TimeControl
import com.example.ui.theme.BattleAmber
import com.example.ui.theme.BattleCrimson
import com.example.ui.theme.BrassGold
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WalnutBorder
import com.example.ui.theme.WalnutElevated
import com.example.ui.theme.WalnutSurface
import kotlin.math.ceil

@Composable
fun TimberBattleScreen(viewModel: ChessViewModel = viewModel()) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val haptics = LocalHapticFeedback.current
  var showWarmthSlider by remember { mutableStateOf(false) }
  var hideGameOverForReview by remember { mutableStateOf(false) }

  LaunchedEffect(state.impactHapticTick) {
    if (state.impactHapticTick > 0 && state.hapticsEnabled) {
      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
  }
  LaunchedEffect(state.isGameOver, state.mode) {
    if (!state.isGameOver) hideGameOverForReview = false
  }

  val anyOverlayOpen = state.showNewMatchSheet || state.showBattleShowcase ||
    state.showSettingsStats || state.showPuzzlesSheet || state.showResignConfirm ||
    state.pendingPromotionMoves != null
  BackHandler(enabled = !state.showIntroOverlay && !anyOverlayOpen) {
    viewModel.exitToMenu()
  }

  val renderSnapshot = remember(
    state.position,
    state.reviewPositions,
    state.reviewIndex,
    state.status,
    state.selectedSquare,
    state.legalMovesForSelected,
    state.hintFrom,
    state.hintTo,
    state.activeBattle,
    state.activeSlide,
    state.activePromotion,
    state.decals,
    state.totalHalfMoves,
    state.boardTheme,
    state.arena,
    state.cameraPreset,
    state.boardFlipped,
    state.showIntroOverlay,
    state.brightness,
    state.lightWarmth,
  ) { state.toRenderSnapshot() }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(EspressoBg),
  ) {
    ChessBoardGlView(
      snapshot = renderSnapshot,
      onSquareTapped = { viewModel.onBoardSquareTapped(it) },
      onSkipBattle = { viewModel.skipActiveBattle() },
      onBattleImpact = { type, variant -> viewModel.onBattleImpact(type, variant) },
      onBattleFinished = { viewModel.onBattleFinished(it) },
      modifier = Modifier.fillMaxSize(),
    )

    // Smooth snap transition between 3D orbit and locked 2D top-down
    AnimatedVisibility(
      visible = state.topDownLocked && state.activeBattle == null && !state.showIntroOverlay,
      enter = fadeIn(tween(240)) + scaleIn(tween(240), initialScale = 0.93f),
      exit = fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 0.93f),
    ) {
      TopDown2DBoard(
        snapshot = renderSnapshot,
        canDragSquare = { viewModel.canDragSquare(it) },
        onSquareTapped = { viewModel.onBoardSquareTapped(it) },
        onDragMove = { from, to -> viewModel.onDragMove(from, to) },
        modifier = Modifier.fillMaxSize(),
      )
    }

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(145.dp)
        .align(Alignment.TopCenter)
        .background(Brush.verticalGradient(listOf(EspressoBg.copy(alpha = 0.78f), Color.Transparent))),
    )
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(155.dp)
        .align(Alignment.BottomCenter)
        .background(Brush.verticalGradient(listOf(Color.Transparent, EspressoBg.copy(alpha = 0.82f)))),
    )

    if (!state.showIntroOverlay) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          TopHudBar(
            state = state,
            onExitClick = { viewModel.exitToMenu() },
            onSettingsClick = { viewModel.setShowSettingsStats(true) },
            onCameraClick = {
              if (state.topDownLocked) viewModel.toggleTopDownLock()
              else viewModel.cycleCameraPreset()
            },
            onFlipClick = { viewModel.toggleFlipBoard() },
            onSoundClick = { viewModel.toggleSound() },
          )

          if (state.activeBattle == null) {
            if (state.mode == GameMode.PUZZLE && state.activePuzzle != null) {
              PuzzleBanner(
                title = state.activePuzzle!!.title,
                feedback = state.puzzleFeedback ?: state.activePuzzle!!.goal,
                solved = state.puzzleSolved,
                onRetry = { viewModel.retryPuzzle() },
                onNext = { viewModel.nextPuzzle() },
              )
            } else {
              val topIsBlack = !state.boardFlipped
              val clockSec = if (state.timeControl != TimeControl.UNTIMED) {
                if (topIsBlack) state.blackTimeSec else state.whiteTimeSec
              } else null
              CapturedTray(
                label = if (topIsBlack) {
                  if (state.mode == GameMode.VS_AI && state.humanColor == PieceColor.WHITE) "${state.difficulty.opponentName} · ${state.difficulty.elo}" else "Black"
                } else {
                  if (state.mode == GameMode.VS_AI && state.humanColor == PieceColor.BLACK) "${state.difficulty.opponentName} · ${state.difficulty.elo}" else "White"
                },
                isLightSide = !topIsBlack,
                isTurn = !state.isReviewing && ((topIsBlack && state.position.turn == PieceColor.BLACK) || (!topIsBlack && state.position.turn == PieceColor.WHITE)),
                capturedPieces = if (topIsBlack) state.displayedPosition.blackCaptured else state.displayedPosition.whiteCaptured,
                advantage = if (topIsBlack) -state.whiteAdvantage else state.whiteAdvantage,
                clockSeconds = clockSec,
              )
              if (state.moveHistory.isNotEmpty()) {
                EvaluationBar(
                  evalCp = state.currentEvalCp,
                  turningPoint = state.biggestTurningPoint,
                  onJumpTurningPoint = { viewModel.jumpToTurningPoint() },
                )
              }
            }

            if (state.moveHistory.isNotEmpty()) {
              MoveHistoryStrip(
                moves = state.moveHistory,
                moveQualities = state.matchReview?.moveQualities ?: emptyList(),
                reviewIndex = state.reviewIndex,
                canStepBack = (state.reviewIndex ?: state.reviewPositions.lastIndex) > 0,
                canStepForward = state.isReviewing,
                onSelectHalfMove = { viewModel.selectReviewHalfMove(it) },
                onStepBack = { viewModel.stepReview(-1) },
                onStepForward = { viewModel.stepReview(1) },
                onExitReview = { viewModel.exitReview() },
              )
            }
          }
        }

        Column(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.navigationBarsPadding(),
        ) {
          if (state.activeBattle == null) {
            if (state.mode != GameMode.PUZZLE) {
              val bottomIsWhite = !state.boardFlipped
              val clockSec = if (state.timeControl != TimeControl.UNTIMED) {
                if (bottomIsWhite) state.whiteTimeSec else state.blackTimeSec
              } else null
              CapturedTray(
                label = if (bottomIsWhite) "White" else "Black",
                isLightSide = bottomIsWhite,
                isTurn = !state.isReviewing && ((bottomIsWhite && state.position.turn == PieceColor.WHITE) || (!bottomIsWhite && state.position.turn == PieceColor.BLACK)),
                capturedPieces = if (bottomIsWhite) state.displayedPosition.whiteCaptured else state.displayedPosition.blackCaptured,
                advantage = if (bottomIsWhite) state.whiteAdvantage else -state.whiteAdvantage,
                clockSeconds = clockSec,
              )
            }

            LightingControlsBar(
              brightness = state.brightness,
              lightWarmth = state.lightWarmth,
              showWarmthSlider = showWarmthSlider,
              topDownLocked = state.topDownLocked,
              onBrightnessChange = { viewModel.setBrightness(it) },
              onWarmthChange = { viewModel.setLightWarmth(it) },
              onToggleWarmthSlider = { showWarmthSlider = !showWarmthSlider },
              onToggleTopDownLock = { viewModel.toggleTopDownLock() },
              onFlipBoard = { viewModel.toggleFlipBoard() },
            )

            BottomActionBar(
              battleSpeed = state.battleSpeed,
              canUndo = state.canUndo && !state.isAiThinking && !state.isReviewing,
              canHint = !state.isGameOver && !state.isAiThinking && !state.isHintLoading && !state.isReviewing &&
                (state.mode != GameMode.VS_AI || state.position.turn == state.humanColor),
              canResign = state.mode != GameMode.PUZZLE && !state.isGameOver && !state.isReviewing,
              isHintLoading = state.isHintLoading,
              showResultsChip = state.isGameOver && hideGameOverForReview && state.mode != GameMode.PUZZLE,
              onShowResults = { hideGameOverForReview = false },
              onUndo = { viewModel.undo() },
              onHint = { viewModel.requestHint() },
              onResign = { viewModel.requestResign() },
              onCycleSpeed = { viewModel.cycleBattleSpeed() },
              onOpenPuzzles = { viewModel.setShowPuzzlesSheet(true) },
              onPreviewBattles = { viewModel.setShowBattleShowcase(true) },
            )
          }
        }
      }
    }

    // Epic Battle Callout Banner
    AnimatedVisibility(
      visible = state.activeBattle != null,
      enter = slideInVertically { -it } + fadeIn(),
      exit = slideOutVertically { -it } + fadeOut(),
      modifier = Modifier
        .align(Alignment.TopCenter)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(top = 68.dp, start = 18.dp, end = 18.dp),
    ) {
      state.activeBattle?.let { battle ->
        Surface(
          onClick = { viewModel.skipActiveBattle() },
          shape = RoundedCornerShape(18.dp),
          color = if (battle.isGiantSlayer) Color(0xFFB3301A).copy(alpha = 0.96f) else BattleCrimson.copy(alpha = 0.94f),
          border = BorderStroke(if (battle.isGiantSlayer) 2.5.dp else 2.dp, BrassGold),
          shadowElevation = 10.dp,
          modifier = Modifier.testTag("battle_callout_banner"),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = battle.title,
              style = MaterialTheme.typography.headlineSmall,
              color = IvoryText,
              letterSpacing = 1.4.sp,
              textAlign = TextAlign.Center,
            )
            Text(
              text = if (battle.isEnPassant) {
                "En passant · Pawn captures in passing · Tap to skip"
              } else {
                "${battle.attacker.type.displayName} takes ${battle.defender.type.displayName} · Tap to skip"
              },
              style = MaterialTheme.typography.labelMedium,
              color = BrassGold,
            )
          }
        }
      }
    }

    AnimatedVisibility(
      visible = state.showIntroOverlay,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      IntroOverlay(
        hasSavedMatch = state.hasSavedMatch,
        playerRating = state.stats.playerRating,
        onResume = { viewModel.resumeSavedMatch() },
        onPlayAi = { viewModel.setShowNewMatchSheet(true) },
        onPassPlay = { viewModel.startQuickGame(GameMode.PASS_AND_PLAY) },
        onOpenPuzzles = { viewModel.setShowPuzzlesSheet(true) },
        onWatchBattles = { viewModel.setShowBattleShowcase(true) },
        onOpenStyleStats = { viewModel.setShowSettingsStats(true) },
      )
    }

    if (state.showBattleShowcase) {
      BattleShowcaseOverlay(
        onSelectPiece = { type, giant, variant -> viewModel.previewBattle(type, giant, variant) },
        onDismiss = { viewModel.setShowBattleShowcase(false) },
      )
    }

    if (state.showPuzzlesSheet) {
      PuzzlesOverlay(
        solvedIds = state.solvedPuzzleIds,
        currentStreak = state.stats.puzzleStreak,
        bestStreak = state.stats.bestPuzzleStreak,
        onSelectPuzzle = { viewModel.startPuzzle(it) },
        onDismiss = { viewModel.setShowPuzzlesSheet(false) },
      )
    }

    if (state.showSettingsStats) {
      SettingsStatsOverlay(
        theme = state.boardTheme,
        arena = state.arena,
        speed = state.battleSpeed,
        hapticsEnabled = state.hapticsEnabled,
        autoFlipPassPlay = state.autoFlipPassPlay,
        stats = state.stats,
        onSelectTheme = { viewModel.setBoardTheme(it) },
        onSelectArena = { viewModel.setArena(it) },
        onSelectSpeed = { viewModel.setBattleSpeed(it) },
        onToggleHaptics = { viewModel.toggleHaptics() },
        onToggleAutoFlipPassPlay = { viewModel.toggleAutoFlipPassPlay() },
        onResetStats = { viewModel.resetStats() },
        onDismiss = { viewModel.setShowSettingsStats(false) },
      )
    }

    if (state.showNewMatchSheet) {
      NewMatchOverlay(
        currentMode = if (state.showIntroOverlay) GameMode.VS_AI else state.mode,
        currentColor = state.humanColor,
        currentDifficulty = state.difficulty,
        currentTimeControl = state.timeControl,
        autoFlipPassPlay = state.autoFlipPassPlay,
        stats = state.stats,
        onToggleAutoFlipPassPlay = { viewModel.toggleAutoFlipPassPlay() },
        onStart = { m, c, d, tc -> viewModel.startQuickGame(m, c, d, tc) },
        onDismiss = { viewModel.setShowNewMatchSheet(false) },
      )
    }

    state.pendingPromotionMoves?.let { moves ->
      if (moves.isNotEmpty()) {
        PromotionPickerOverlay(
          color = state.position.turn,
          onSelect = { viewModel.onPromotionSelected(it) },
          onCancel = { viewModel.cancelPromotion() },
        )
      }
    }

    if (state.showResignConfirm) {
      ResignConfirmOverlay(
        onConfirm = { viewModel.confirmResign() },
        onDismiss = { viewModel.cancelResign() },
      )
    }

    AnimatedVisibility(
      visible = state.isGameOver && state.mode != GameMode.PUZZLE && !hideGameOverForReview &&
        state.activeBattle == null && !state.showIntroOverlay && !state.showNewMatchSheet &&
        !state.showSettingsStats && !state.showPuzzlesSheet && !state.showResignConfirm,
      enter = fadeIn() + scaleIn(initialScale = 0.94f),
      exit = fadeOut(),
    ) {
      GameOverOverlay(
        status = state.status,
        loserTurn = state.effectiveLoserTurn,
        playerRating = if (state.mode == GameMode.VS_AI) state.stats.playerRating else null,
        peakRating = if (state.mode == GameMode.VS_AI) state.stats.peakRating else null,
        ratingDelta = if (state.mode == GameMode.VS_AI) state.lastRatingDelta else null,
        matchReview = state.matchReview,
        turningPoint = state.biggestTurningPoint,
        onJumpToTurningPoint = {
          hideGameOverForReview = true
          viewModel.jumpToTurningPoint()
        },
        canReviewMoves = state.reviewPositions.size > 1,
        onPlayAgain = { viewModel.startQuickGame(state.mode, state.humanColor, state.difficulty, state.timeControl) },
        onReviewMoves = {
          hideGameOverForReview = true
          viewModel.startReview()
        },
        onOpenNewMatch = { viewModel.setShowNewMatchSheet(true) },
      )
    }
  }
}

@Composable
private fun EvaluationBar(
  evalCp: Int,
  turningPoint: com.example.chess.TurningPoint?,
  onJumpTurningPoint: () -> Unit,
) {
  val clamped = evalCp.coerceIn(-900, 900)
  val whiteFraction = (0.5f + clamped / 1800f).coerceIn(0.08f, 0.92f)
  val label = when {
    evalCp >= 9000 -> "M+"
    evalCp <= -9000 -> "M-"
    else -> "%+.1f".format(evalCp / 100f)
  }
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(22.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(6.dp),
      border = BorderStroke(1.dp, WalnutBorder.copy(alpha = 0.7f)),
      color = EspressoBg.copy(alpha = 0.85f),
      modifier = Modifier
        .weight(1f)
        .height(10.dp)
        .testTag("eval_bar"),
    ) {
      Row(modifier = Modifier.fillMaxSize()) {
        Box(
          modifier = Modifier
            .weight(whiteFraction)
            .fillMaxSize()
            .background(IvoryText.copy(alpha = 0.92f)),
        )
        Box(
          modifier = Modifier
            .weight(1f - whiteFraction)
            .fillMaxSize()
            .background(Color(0xFF3E2B1E)),
        )
      }
    }
    Text(
      text = label,
      fontFamily = FontFamily.Monospace,
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold,
      color = if (evalCp >= 0) IvoryText else ParchmentMuted,
      maxLines = 1,
    )
    if (turningPoint != null) {
      Surface(
        onClick = onJumpTurningPoint,
        shape = RoundedCornerShape(6.dp),
        color = WalnutElevated.copy(alpha = 0.9f),
        border = BorderStroke(0.8.dp, BattleAmber.copy(alpha = 0.65f)),
        modifier = Modifier.testTag("eval_turning_point_chip"),
      ) {
        Text(
          text = "Swing ${turningPoint.moveNumber}${if (turningPoint.color == PieceColor.WHITE) "." else "..."}${turningPoint.notation}",
          style = MaterialTheme.typography.labelSmall,
          color = BrassGold,
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun TopHudBar(
  state: ChessUiState,
  onExitClick: () -> Unit,
  onSettingsClick: () -> Unit,
  onCameraClick: () -> Unit,
  onFlipClick: () -> Unit,
  onSoundClick: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      modifier = Modifier.weight(1f, fill = false),
    ) {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = WalnutSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, WalnutBorder),
      ) {
        IconButton(onClick = onExitClick, modifier = Modifier.testTag("hud_exit_button")) {
          Icon(
            Icons.AutoMirrored.Rounded.ExitToApp,
            contentDescription = stringResource(R.string.cd_exit_menu),
            tint = IvoryText,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (state.status == GameStatus.CHECK) BattleCrimson.copy(alpha = 0.90f) else WalnutSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, if (state.status == GameStatus.CHECK) BrassGold else WalnutBorder),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (state.isAiThinking) {
            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = BrassGold)
          } else {
            Box(
              modifier = Modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(if (state.displayedPosition.turn == PieceColor.WHITE) IvoryText else Color(0xFF4B3524)),
            )
          }
          val text = when {
            state.isReviewing -> "Review"
            state.isAiThinking -> stringResource(R.string.label_thinking)
            state.status == GameStatus.CHECK -> "${if (state.position.turn == PieceColor.WHITE) "White" else "Black"} · ${stringResource(R.string.label_check)}"
            state.position.turn == PieceColor.WHITE -> "White"
            else -> "Black"
          }
          Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = IvoryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    Spacer(Modifier.width(6.dp))

    Surface(
      shape = RoundedCornerShape(16.dp),
      color = WalnutSurface.copy(alpha = 0.88f),
      border = BorderStroke(1.dp, WalnutBorder),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onSettingsClick, modifier = Modifier.testTag("hud_settings_button")) {
          Icon(Icons.Rounded.Tune, contentDescription = stringResource(R.string.cd_settings_stats), tint = BrassGold, modifier = Modifier.size(20.dp))
        }
        IconButton(onClick = onCameraClick, modifier = Modifier.testTag("hud_camera_button")) {
          Icon(
            imageVector = if (state.topDownLocked) Icons.Rounded.Lock else Icons.Rounded.Cameraswitch,
            contentDescription = stringResource(if (state.topDownLocked) R.string.cd_top_down_unlock else R.string.cd_camera_view),
            tint = if (state.topDownLocked) BrassGold else IvoryText,
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(onClick = onFlipClick, modifier = Modifier.testTag("hud_flip_button")) {
          Icon(Icons.Rounded.FlipCameraAndroid, contentDescription = stringResource(R.string.cd_flip_board), tint = IvoryText, modifier = Modifier.size(20.dp))
        }
        IconButton(onClick = onSoundClick, modifier = Modifier.testTag("hud_sound_button")) {
          Icon(
            if (state.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
            contentDescription = stringResource(R.string.cd_sound_toggle),
            tint = if (state.soundEnabled) BrassGold else ParchmentMuted,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun PuzzleBanner(
  title: String,
  feedback: String,
  solved: Boolean,
  onRetry: () -> Unit,
  onNext: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (solved) Color(0xFF1F3B27).copy(alpha = 0.92f) else WalnutSurface.copy(alpha = 0.88f),
    border = BorderStroke(1.dp, if (solved) Color(0xFF66D87B) else BrassGold.copy(alpha = 0.72f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(text = title, style = MaterialTheme.typography.labelLarge, color = BrassGold, maxLines = 1)
        Text(text = feedback, style = MaterialTheme.typography.bodySmall, color = IvoryText, maxLines = 2, overflow = TextOverflow.Ellipsis)
      }
      Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        if (!solved) {
          TextButton(onClick = onRetry, modifier = Modifier.height(48.dp).testTag("puzzle_retry_button")) {
            Text("Reset", color = ParchmentMuted, style = MaterialTheme.typography.labelMedium)
          }
        }
        TextButton(onClick = onNext, modifier = Modifier.height(48.dp).testTag("puzzle_next_button")) {
          Text("Next", color = if (solved) Color(0xFF66D87B) else BrassGold, style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}

@Composable
private fun MoveHistoryStrip(
  moves: List<MoveRecord>,
  moveQualities: List<com.example.chess.MoveQuality> = emptyList(),
  reviewIndex: Int?,
  canStepBack: Boolean,
  canStepForward: Boolean,
  onSelectHalfMove: (Int) -> Unit,
  onStepBack: () -> Unit,
  onStepForward: () -> Unit,
  onExitReview: () -> Unit,
) {
  val listState = rememberLazyListState()
  val activeHalf = reviewIndex ?: moves.size

  LaunchedEffect(moves.size, reviewIndex) {
    if (moves.isNotEmpty()) {
      val target = (activeHalf - 1).coerceIn(0, moves.lastIndex)
      listState.animateScrollToItem(target)
    }
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = WalnutSurface.copy(alpha = 0.80f),
      border = BorderStroke(1.dp, WalnutBorder.copy(alpha = 0.5f)),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onStepBack,
          enabled = canStepBack,
          modifier = Modifier.testTag("review_prev_button"),
        ) {
          Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            contentDescription = stringResource(R.string.cd_review_prev),
            tint = if (canStepBack) IvoryText else ParchmentMuted.copy(alpha = 0.3f),
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(
          onClick = onStepForward,
          enabled = canStepForward,
          modifier = Modifier.testTag("review_next_button"),
        ) {
          Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = stringResource(R.string.cd_review_next),
            tint = if (canStepForward) IvoryText else ParchmentMuted.copy(alpha = 0.3f),
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }

    LazyRow(
      state = listState,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
      modifier = Modifier
        .weight(1f)
        .testTag("move_history_strip"),
    ) {
      itemsIndexed(moves) { index, rec ->
        val halfIdx = index + 1
        val isActive = halfIdx == activeHalf
        val quality = moveQualities.getOrNull(index)
        val badge = when (quality) {
          com.example.chess.MoveQuality.BLUNDER -> " ??"
          com.example.chess.MoveQuality.MISTAKE -> " ?"
          com.example.chess.MoveQuality.INACCURACY -> " ?!"
          else -> ""
        }
        val badgeColor = when (quality) {
          com.example.chess.MoveQuality.BLUNDER -> Color(0xFFEF6C64)
          com.example.chess.MoveQuality.MISTAKE -> Color(0xFFEFA854)
          com.example.chess.MoveQuality.INACCURACY -> Color(0xFFF3D16B)
          else -> BrassGold
        }
        val text = if (rec.color == PieceColor.WHITE) "${rec.moveNumber}.${rec.notation}" else rec.notation
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (isActive) WalnutElevated.copy(alpha = 0.94f) else EspressoBg.copy(alpha = 0.58f),
          border = BorderStroke(1.dp, if (isActive) BrassGold.copy(alpha = 0.85f) else WalnutBorder.copy(alpha = 0.38f)),
          modifier = Modifier
            .clickable { onSelectHalfMove(halfIdx) }
            .testTag("move_chip_$halfIdx"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = text,
              style = MaterialTheme.typography.labelMedium,
              color = if (isActive) BrassGold else ParchmentMuted,
              maxLines = 1,
            )
            if (badge.isNotEmpty()) {
              Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = badgeColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    if (reviewIndex != null) {
      Surface(
        onClick = onExitReview,
        shape = RoundedCornerShape(10.dp),
        color = BrassGold,
        modifier = Modifier.testTag("review_live_chip"),
      ) {
        Text(
          text = stringResource(R.string.btn_live),
          style = MaterialTheme.typography.labelMedium,
          color = EspressoBg,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
        )
      }
    }
  }
}

@Composable
private fun CapturedTray(
  label: String,
  isLightSide: Boolean,
  isTurn: Boolean,
  capturedPieces: List<ChessPiece>,
  advantage: Int,
  clockSeconds: Float? = null,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = WalnutSurface.copy(alpha = 0.78f),
    border = BorderStroke(1.dp, if (isTurn) BrassGold.copy(alpha = 0.8f) else WalnutBorder.copy(alpha = 0.6f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(if (isLightSide) IvoryText else Color(0xFF5D422E)),
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelLarge,
          color = if (isTurn) BrassGold else ParchmentMuted,
          fontWeight = if (isTurn) FontWeight.Bold else FontWeight.Medium,
          maxLines = 1,
        )
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        val sorted = capturedPieces.sortedByDescending { it.type.value }
        if (sorted.isNotEmpty()) {
          Text(
            text = sorted.joinToString("") { it.type.glyph },
            fontSize = 14.sp,
            color = if (isLightSide) Color(0xFFA07C58) else IvoryText.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (advantage > 0) {
          Text(
            text = "+$advantage",
            style = MaterialTheme.typography.labelMedium,
            color = BrassGold,
            fontWeight = FontWeight.Bold,
          )
        }
        if (clockSeconds != null) {
          val totalSec = ceil(clockSeconds.coerceAtLeast(0f)).toInt()
          val m = totalSec / 60
          val s = totalSec % 60
          val lowTime = totalSec <= 15
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = when {
              lowTime && isTurn -> BattleCrimson.copy(alpha = 0.92f)
              isTurn -> BrassGold
              else -> EspressoBg.copy(alpha = 0.65f)
            },
          ) {
            Text(
              text = "%d:%02d".format(m, s),
              fontFamily = FontFamily.Monospace,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              color = if (isTurn && !lowTime) EspressoBg else IvoryText,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun BottomActionBar(
  battleSpeed: BattleSpeed,
  canUndo: Boolean,
  canHint: Boolean,
  canResign: Boolean,
  isHintLoading: Boolean,
  showResultsChip: Boolean,
  onShowResults: () -> Unit,
  onUndo: () -> Unit,
  onHint: () -> Unit,
  onResign: () -> Unit,
  onCycleSpeed: () -> Unit,
  onOpenPuzzles: () -> Unit,
  onPreviewBattles: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = WalnutSurface.copy(alpha = 0.86f),
      border = BorderStroke(1.dp, WalnutBorder),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onUndo,
          enabled = canUndo,
          modifier = Modifier.testTag("undo_button"),
        ) {
          Icon(
            Icons.AutoMirrored.Rounded.Undo,
            contentDescription = stringResource(R.string.cd_undo),
            modifier = Modifier.size(20.dp),
            tint = if (canUndo) IvoryText else ParchmentMuted.copy(alpha = 0.35f),
          )
        }
        IconButton(
          onClick = onHint,
          enabled = canHint,
          modifier = Modifier.testTag("hint_button"),
        ) {
          if (isHintLoading) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF56EAFA))
          } else {
            Icon(
              Icons.Rounded.Lightbulb,
              contentDescription = stringResource(R.string.cd_hint),
              modifier = Modifier.size(20.dp),
              tint = if (canHint) Color(0xFF56EAFA) else ParchmentMuted.copy(alpha = 0.35f),
            )
          }
        }
      }
    }

    if (showResultsChip) {
      Surface(
        onClick = onShowResults,
        shape = RoundedCornerShape(14.dp),
        color = BrassGold,
        modifier = Modifier
          .height(48.dp)
          .testTag("show_results_chip"),
      ) {
        Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
          Text(text = "Results", style = MaterialTheme.typography.labelLarge, color = EspressoBg, fontWeight = FontWeight.Bold)
        }
      }
    } else {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Surface(
          onClick = onCycleSpeed,
          shape = RoundedCornerShape(14.dp),
          color = WalnutSurface.copy(alpha = 0.86f),
          border = BorderStroke(1.dp, if (battleSpeed == BattleSpeed.OFF) BattleAmber.copy(alpha = 0.55f) else WalnutBorder),
          modifier = Modifier
            .height(48.dp)
            .testTag("speed_chip"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(Icons.Rounded.Speed, contentDescription = stringResource(R.string.cd_speed), modifier = Modifier.size(16.dp), tint = BrassGold)
            Text(
              text = when (battleSpeed) {
                BattleSpeed.OFF -> "Off"
                BattleSpeed.QUICK -> "Fast"
                BattleSpeed.NORMAL -> "1x"
                BattleSpeed.SLOW_MO -> "Slow"
              },
              style = MaterialTheme.typography.labelLarge,
              color = IvoryText,
              maxLines = 1,
            )
          }
        }

        if (canResign) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = WalnutSurface.copy(alpha = 0.86f),
            border = BorderStroke(1.dp, BattleCrimson.copy(alpha = 0.72f)),
          ) {
            IconButton(
              onClick = onResign,
              modifier = Modifier.testTag("resign_button"),
            ) {
              Icon(
                Icons.Rounded.Flag,
                contentDescription = stringResource(R.string.cd_resign),
                modifier = Modifier.size(20.dp),
                tint = Color(0xFFEF6C64),
              )
            }
          }
        }
      }
    }

    Surface(
      shape = RoundedCornerShape(14.dp),
      color = WalnutElevated.copy(alpha = 0.90f),
      border = BorderStroke(1.dp, BattleAmber.copy(alpha = 0.65f)),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onOpenPuzzles,
          modifier = Modifier.testTag("bottom_puzzles_button"),
        ) {
          Icon(
            Icons.Rounded.Extension,
            contentDescription = stringResource(R.string.cd_puzzles),
            modifier = Modifier.size(20.dp),
            tint = BrassGold,
          )
        }
        IconButton(
          onClick = onPreviewBattles,
          modifier = Modifier.testTag("bottom_battles_button"),
        ) {
          Icon(
            Icons.Rounded.Gavel,
            contentDescription = stringResource(R.string.cd_battle_preview),
            modifier = Modifier.size(20.dp),
            tint = BattleAmber,
          )
        }
      }
    }
  }
}

@Composable
private fun LightingControlsBar(
  brightness: Float,
  lightWarmth: Float,
  showWarmthSlider: Boolean,
  topDownLocked: Boolean,
  onBrightnessChange: (Float) -> Unit,
  onWarmthChange: (Float) -> Unit,
  onToggleWarmthSlider: () -> Unit,
  onToggleTopDownLock: () -> Unit,
  onFlipBoard: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    AnimatedVisibility(visible = showWarmthSlider) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = WalnutSurface.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, WalnutBorder.copy(alpha = 0.72f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(Icons.Rounded.AcUnit, contentDescription = "Cool light", tint = Color(0xFF90C8FF), modifier = Modifier.size(18.dp))
          Slider(
            value = lightWarmth,
            onValueChange = onWarmthChange,
            valueRange = -1f..1f,
            colors = SliderDefaults.colors(
              thumbColor = BrassGold,
              activeTrackColor = Color(0xFFFFB854),
              inactiveTrackColor = Color(0xFF6DA6E6),
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("warmth_slider"),
          )
          Icon(Icons.Rounded.LocalFireDepartment, contentDescription = "Warm light", tint = Color(0xFFFFA84B), modifier = Modifier.size(18.dp))
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = WalnutSurface.copy(alpha = 0.80f),
        border = BorderStroke(1.dp, WalnutBorder.copy(alpha = 0.72f)),
        modifier = Modifier.weight(1f),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(Icons.Rounded.BrightnessLow, contentDescription = null, tint = ParchmentMuted, modifier = Modifier.size(17.dp))
          Slider(
            value = brightness,
            onValueChange = onBrightnessChange,
            valueRange = 0.55f..1.85f,
            colors = SliderDefaults.colors(
              thumbColor = BrassGold,
              activeTrackColor = BrassGold,
              inactiveTrackColor = WalnutBorder,
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("brightness_slider"),
          )
          Icon(Icons.Rounded.WbSunny, contentDescription = stringResource(R.string.cd_brightness_slider), tint = BrassGold, modifier = Modifier.size(17.dp))
        }
      }

      Surface(
        onClick = onToggleWarmthSlider,
        shape = RoundedCornerShape(14.dp),
        color = if (showWarmthSlider) WalnutElevated else WalnutSurface.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, if (showWarmthSlider) BrassGold else WalnutBorder),
        modifier = Modifier
          .size(48.dp)
          .testTag("warmth_toggle_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            Icons.Rounded.Thermostat,
            contentDescription = stringResource(R.string.cd_warmth_toggle),
            tint = if (showWarmthSlider) BrassGold else Color(0xFFFFB854),
            modifier = Modifier.size(20.dp),
          )
        }
      }

      if (topDownLocked) {
        Surface(
          onClick = onFlipBoard,
          shape = RoundedCornerShape(14.dp),
          color = WalnutSurface.copy(alpha = 0.86f),
          border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.65f)),
          modifier = Modifier
            .size(48.dp)
            .testTag("rotate_180_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              Icons.Rounded.FlipCameraAndroid,
              contentDescription = stringResource(R.string.cd_rotate_180),
              tint = BrassGold,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      Surface(
        onClick = onToggleTopDownLock,
        shape = RoundedCornerShape(14.dp),
        color = if (topDownLocked) BrassGold else WalnutSurface.copy(alpha = 0.86f),
        border = BorderStroke(1.2.dp, if (topDownLocked) BrassGold else WalnutBorder),
        modifier = Modifier
          .height(48.dp)
          .testTag("top_down_lock_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = if (topDownLocked) Icons.Rounded.Lock else Icons.Rounded.GridView,
            contentDescription = stringResource(if (topDownLocked) R.string.cd_top_down_unlock else R.string.cd_top_down_lock),
            tint = if (topDownLocked) EspressoBg else BrassGold,
            modifier = Modifier.size(17.dp),
          )
          Text(
            text = if (topDownLocked) "2D" else "Top",
            style = MaterialTheme.typography.labelLarge,
            color = if (topDownLocked) EspressoBg else IvoryText,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun IntroOverlay(
  hasSavedMatch: Boolean,
  playerRating: Int,
  onResume: () -> Unit,
  onPlayAi: () -> Unit,
  onPassPlay: () -> Unit,
  onOpenPuzzles: () -> Unit,
  onWatchBattles: () -> Unit,
  onOpenStyleStats: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          listOf(
            EspressoBg.copy(alpha = 0.56f),
            EspressoBg.copy(alpha = 0.14f),
            EspressoBg.copy(alpha = 0.74f),
          )
        )
      )
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(horizontal = 24.dp, vertical = 22.dp),
  ) {
    IconButton(
      onClick = onOpenStyleStats,
      modifier = Modifier
        .align(Alignment.TopEnd)
        .testTag("intro_style_stats_button"),
    ) {
      Icon(Icons.Rounded.Tune, contentDescription = stringResource(R.string.cd_settings_stats), tint = BrassGold)
    }

    Column(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = stringResource(R.string.intro_title).uppercase(),
        style = MaterialTheme.typography.displayMedium,
        color = BrassGold,
        letterSpacing = 3.sp,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = "Classic wooden chess. Epic 3D captures.",
        style = MaterialTheme.typography.bodyMedium,
        color = IvoryText.copy(alpha = 0.88f),
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(8.dp))
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = WalnutSurface.copy(alpha = 0.80f),
        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.50f)),
        modifier = Modifier.testTag("intro_rating_pill"),
      ) {
        Text(
          text = "Rating $playerRating",
          style = MaterialTheme.typography.labelMedium,
          color = BrassGold,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )
      }
    }

    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .widthIn(max = 380.dp)
        .navigationBarsPadding(),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (hasSavedMatch) {
        Button(
          onClick = onResume,
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("intro_resume_button"),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = EspressoBg),
        ) {
          Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(20.dp))
          Spacer(Modifier.width(8.dp))
          Text(text = stringResource(R.string.btn_resume_match), style = MaterialTheme.typography.titleMedium)
        }
        OutlinedButton(
          onClick = onPlayAi,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("intro_play_ai_button"),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.2.dp, BrassGold.copy(alpha = 0.65f)),
          colors = ButtonDefaults.outlinedButtonColors(containerColor = WalnutSurface.copy(alpha = 0.82f), contentColor = IvoryText),
        ) {
          Text(text = "New Match vs AI", style = MaterialTheme.typography.labelLarge)
        }
      } else {
        Button(
          onClick = onPlayAi,
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("intro_play_ai_button"),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = EspressoBg),
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
          Spacer(Modifier.width(8.dp))
          Text(text = stringResource(R.string.btn_play_ai), style = MaterialTheme.typography.titleMedium)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onPassPlay,
          contentPadding = PaddingValues(horizontal = 8.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("intro_pass_play_button"),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.2.dp, BrassGold.copy(alpha = 0.65f)),
          colors = ButtonDefaults.outlinedButtonColors(containerColor = WalnutSurface.copy(alpha = 0.82f), contentColor = IvoryText),
        ) {
          Text(text = stringResource(R.string.btn_pass_play), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
          onClick = onOpenPuzzles,
          contentPadding = PaddingValues(horizontal = 8.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("intro_puzzles_button"),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.2.dp, BrassGold.copy(alpha = 0.65f)),
          colors = ButtonDefaults.outlinedButtonColors(containerColor = WalnutSurface.copy(alpha = 0.82f), contentColor = BrassGold),
        ) {
          Icon(Icons.Rounded.Extension, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(text = stringResource(R.string.btn_puzzles), style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
        OutlinedButton(
          onClick = onWatchBattles,
          contentPadding = PaddingValues(horizontal = 8.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("intro_watch_battles_button"),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.2.dp, BattleAmber.copy(alpha = 0.78f)),
          colors = ButtonDefaults.outlinedButtonColors(containerColor = WalnutSurface.copy(alpha = 0.82f), contentColor = BattleAmber),
        ) {
          Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(text = "Battles", style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
      }
    }
  }
}
