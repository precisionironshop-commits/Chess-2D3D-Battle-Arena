package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ChessSoundEngine
import com.example.chess.AiDifficulty
import com.example.chess.BattleSpeed
import com.example.chess.BoardTheme
import com.example.chess.TabletopArena
import com.example.chess.TurningPoint
import com.example.chess.ChessAi
import com.example.chess.ChessEngine
import com.example.chess.ChessMove
import com.example.chess.ChessPiece
import com.example.chess.ChessPosition
import com.example.chess.ChessPuzzle
import com.example.chess.ChessPuzzles
import com.example.chess.GameMode
import com.example.chess.GameStats
import com.example.chess.GameStatus
import com.example.chess.GameStorage
import com.example.chess.MilitaryRank
import com.example.chess.MoveRecord
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.SavedMatch
import com.example.chess.Square
import com.example.chess.TimeControl
import com.example.gl.ActiveBattle
import com.example.gl.ActivePromotion
import com.example.gl.ActiveSlide
import com.example.gl.BattleDecal
import com.example.gl.BoardRenderSnapshot
import com.example.gl.CameraPreset
import com.example.gl.RenderPiece
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ChessUiState(
  val position: ChessPosition = ChessEngine.initialPosition(),
  val reviewPositions: List<ChessPosition> = listOf(ChessEngine.initialPosition()),
  val reviewIndex: Int? = null,
  val status: GameStatus = GameStatus.ACTIVE,
  val timeoutLoser: PieceColor? = null,
  val selectedSquare: Square? = null,
  val legalMovesForSelected: List<ChessMove> = emptyList(),
  val pendingPromotionMoves: List<ChessMove>? = null,
  val activeBattle: ActiveBattle? = null,
  val activeSlide: ActiveSlide? = null,
  val activePromotion: ActivePromotion? = null,
  val decals: List<BattleDecal> = emptyList(),
  val totalHalfMoves: Int = 0,
  val moveHistory: List<MoveRecord> = emptyList(),
  val hintFrom: Square? = null,
  val hintTo: Square? = null,
  val isHintLoading: Boolean = false,
  val mode: GameMode = GameMode.VS_AI,
  val difficulty: AiDifficulty = AiDifficulty.SQUIRE,
  val humanColor: PieceColor = PieceColor.WHITE,
  val timeControl: TimeControl = TimeControl.UNTIMED,
  val whiteTimeSec: Float = 0f,
  val blackTimeSec: Float = 0f,
  val boardTheme: BoardTheme = BoardTheme.CLASSIC,
  val arena: TabletopArena = TabletopArena.TAVERN,
  val battleSpeed: BattleSpeed = BattleSpeed.NORMAL,
  val cameraPreset: CameraPreset = CameraPreset.CLASSIC,
  val boardFlipped: Boolean = false,
  val soundEnabled: Boolean = true,
  val hapticsEnabled: Boolean = true,
  val brightness: Float = 1.12f,
  val lightWarmth: Float = 0.15f,
  val topDownLocked: Boolean = false,
  val autoFlipPassPlay: Boolean = false,
  val isAiThinking: Boolean = false,
  val canUndo: Boolean = false,
  val hasSavedMatch: Boolean = false,
  val stats: GameStats = GameStats(),
  val promotedToRank: MilitaryRank? = null,
  val newlyUnlockedSets: List<String> = emptyList(),
  val moveEvaluations: List<Int> = listOf(0),
  val activePuzzle: ChessPuzzle? = null,
  val puzzleStepIndex: Int = 0,
  val puzzleFeedback: String? = null,
  val puzzleSolved: Boolean = false,
  val solvedPuzzleIds: Set<String> = emptySet(),
  val showIntroOverlay: Boolean = true,
  val showNewMatchSheet: Boolean = false,
  val showBattleShowcase: Boolean = false,
  val showSettingsStats: Boolean = false,
  val showPuzzlesSheet: Boolean = false,
  val showResignConfirm: Boolean = false,
  val impactHapticTick: Int = 0,
) {
  val isReviewing: Boolean get() = reviewIndex != null

  val displayedPosition: ChessPosition
    get() = reviewIndex?.let { reviewPositions.getOrNull(it) } ?: position

  val isGameOver: Boolean
    get() = status == GameStatus.CHECKMATE ||
      status == GameStatus.STALEMATE ||
      status == GameStatus.DRAW_INSUFFICIENT ||
      status == GameStatus.DRAW_FIFTY_MOVE ||
      status == GameStatus.DRAW_REPETITION ||
      status == GameStatus.TIMEOUT ||
      status == GameStatus.RESIGNED

  val effectiveLoserTurn: PieceColor
    get() = timeoutLoser ?: position.turn

  val whiteAdvantage: Int
    get() = ChessEngine.materialScore(displayedPosition.whiteCaptured) - ChessEngine.materialScore(displayedPosition.blackCaptured)

  val currentEvalCp: Int
    get() {
      val idx = (reviewIndex ?: moveEvaluations.lastIndex).coerceIn(0, (moveEvaluations.size - 1).coerceAtLeast(0))
      return moveEvaluations.getOrElse(idx) { 0 }
    }

  val biggestTurningPoint: TurningPoint?
    get() {
      if (moveEvaluations.size < 2 || moveHistory.isEmpty()) return null
      var bestDrop = 0
      var bestIdx = -1
      val count = minOf(moveHistory.size, moveEvaluations.size - 1)
      for (i in 0 until count) {
        val before = moveEvaluations[i]
        val after = moveEvaluations[i + 1]
        val mover = moveHistory[i].color
        // Positive drop means the mover lost advantage
        val drop = if (mover == PieceColor.WHITE) before - after else after - before
        if (drop > bestDrop && drop >= 180) {
          bestDrop = drop
          bestIdx = i
        }
      }
      if (bestIdx < 0) return null
      val rec = moveHistory[bestIdx]
      return TurningPoint(
        halfMoveIndex = bestIdx + 1,
        moveNumber = rec.moveNumber,
        color = rec.color,
        notation = rec.notation,
        swingCp = bestDrop,
      )
    }

  val matchReview: com.example.chess.MatchReviewSummary?
    get() = if (moveHistory.isEmpty() || moveEvaluations.size < 2) {
      null
    } else {
      ChessAi.computeMatchReview(moveEvaluations, moveHistory)
    }

  fun toRenderSnapshot(): BoardRenderSnapshot {
    val shown = displayedPosition
    val pieces = mutableListOf<RenderPiece>()
    for (r in 0..7) {
      for (c in 0..7) {
        val p = shown.board[r][c] ?: continue
        pieces.add(RenderPiece(p.id, p.type, p.color, Square(r, c)))
      }
    }
    val validTargets = mutableSetOf<Square>()
    val captureTargets = mutableSetOf<Square>()
    if (!isReviewing) {
      for (m in legalMovesForSelected) {
        if (m.isCapture) captureTargets.add(m.to) else validTargets.add(m.to)
      }
    }
    val shownStatus = if (isReviewing) ChessEngine.evaluateStatus(shown) else status
    val checkSq = if (shownStatus == GameStatus.CHECK || shownStatus == GameStatus.CHECKMATE) {
      ChessEngine.findKing(shown, shown.turn)
    } else null
    return BoardRenderSnapshot(
      pieces = pieces,
      selectedSquare = if (isReviewing) null else selectedSquare,
      validTargets = validTargets,
      captureTargets = captureTargets,
      lastMoveFrom = shown.lastMove?.from,
      lastMoveTo = shown.lastMove?.to,
      checkSquare = checkSq,
      hintFrom = if (isReviewing) null else hintFrom,
      hintTo = if (isReviewing) null else hintTo,
      activeBattle = if (isReviewing) null else activeBattle,
      activeSlide = if (isReviewing) null else activeSlide,
      activePromotion = if (isReviewing) null else activePromotion,
      decals = if (isReviewing) emptyList() else decals,
      currentHalfMove = totalHalfMoves,
      boardTheme = boardTheme,
      arena = arena,
      cameraPreset = cameraPreset,
      boardFlipped = boardFlipped,
      introIdleSpin = showIntroOverlay,
      brightness = brightness,
      lightWarmth = lightWarmth,
      whiteCaptured = shown.whiteCaptured,
      blackCaptured = shown.blackCaptured,
    )
  }
}

class ChessViewModel(application: Application) : AndroidViewModel(application) {
  private val storage = GameStorage(application)
  val soundEngine = ChessSoundEngine()

  private var savedMatchCache: SavedMatch? = storage.loadMatch()
  private var savedReviewCache: List<ChessPosition>? = null
  private var savedUndoCache: List<UndoEntry>? = null

  private val initialStats = storage.loadStats()
  private val initialTheme = storage.loadTheme().let { loaded ->
    if (loaded.isUnlockedFor(initialStats.currentRank)) loaded else BoardTheme.CLASSIC
  }

  private val _uiState = MutableStateFlow(
    ChessUiState(
      boardTheme = initialTheme,
      arena = storage.loadArena(),
      battleSpeed = storage.loadBattleSpeed(),
      soundEnabled = storage.loadSoundEnabled().also { soundEngine.enabled = it },
      hapticsEnabled = storage.loadHapticsEnabled(),
      brightness = storage.loadBrightness(),
      lightWarmth = storage.loadLightWarmth(),
      topDownLocked = storage.loadTopDownLocked(),
      autoFlipPassPlay = storage.loadAutoFlipPassPlay(),
      solvedPuzzleIds = storage.loadSolvedPuzzles(),
      stats = initialStats,
      hasSavedMatch = savedMatchCache != null,
    )
  )
  val uiState: StateFlow<ChessUiState> = _uiState.asStateFlow()

  private val history = ArrayDeque<UndoEntry>()
  private var pendingBattleMove: ChessMove? = null
  private var pendingBattleAttacker: ChessPiece? = null
  private var aiJob: Job? = null
  private var hintJob: Job? = null
  private var clockJob: Job? = null
  private var lastTickSecond: Int = -1
  private var battleVariantCounter: Int = 0
  private var currentHumanTurnElapsedSec: Float = 0f
  private var lastHumanMoveElapsedSec: Float? = null

  private data class UndoEntry(
    val position: ChessPosition,
    val moveHistory: List<MoveRecord>,
    val halfMoves: Int,
    val reviewPositions: List<ChessPosition>,
  )

  init {
    startClockTicker()
  }

  private fun startClockTicker() {
    clockJob?.cancel()
    clockJob = viewModelScope.launch {
      var lastNs = System.nanoTime()
      while (true) {
        delay(200L)
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastNs) / 1e9f).coerceIn(0f, 0.5f)
        lastNs = nowNs

        val s = _uiState.value
        val shouldTick = s.timeControl != TimeControl.UNTIMED &&
          s.mode != GameMode.PUZZLE &&
          !s.showIntroOverlay &&
          !s.showNewMatchSheet &&
          !s.showSettingsStats &&
          !s.showBattleShowcase &&
          !s.showPuzzlesSheet &&
          !s.showResignConfirm &&
          !s.isGameOver &&
          !s.isReviewing &&
          s.activeBattle == null &&
          s.pendingPromotionMoves == null

        if (!shouldTick) {
          lastTickSecond = -1
          continue
        }

        if (s.mode == GameMode.VS_AI && s.position.turn == s.humanColor) {
          currentHumanTurnElapsedSec += dt
        }

        if (s.position.turn == PieceColor.WHITE) {
          val next = (s.whiteTimeSec - dt).coerceAtLeast(0f)
          if (next <= 0f) {
            aiJob?.cancel()
            storage.clearSavedMatch()
            val prevRank = s.stats.currentRank
            val updatedStats = recordOutcomeIfFinished(
              current = s.stats,
              status = GameStatus.TIMEOUT,
              loserTurn = PieceColor.WHITE,
              mode = s.mode,
              humanColor = s.humanColor,
              difficulty = s.difficulty,
              captureAttackerType = null,
            )
            val promoted = if (s.mode == GameMode.VS_AI && updatedStats.currentRank.tier > prevRank.tier) updatedStats.currentRank else null
            val unlocked = if (promoted != null) unlockedThemesBetween(prevRank, promoted) else emptyList()
            _uiState.update {
              it.copy(
                whiteTimeSec = 0f,
                status = GameStatus.TIMEOUT,
                timeoutLoser = PieceColor.WHITE,
                isAiThinking = false,
                hasSavedMatch = false,
                stats = updatedStats,
                promotedToRank = promoted,
                newlyUnlockedSets = unlocked,
              )
            }
          } else {
            val secInt = kotlin.math.ceil(next).toInt()
            if (secInt <= 15 && secInt != lastTickSecond) {
              lastTickSecond = secInt
              soundEngine.playClockTick()
            }
            _uiState.update { it.copy(whiteTimeSec = next) }
          }
        } else {
          val next = (s.blackTimeSec - dt).coerceAtLeast(0f)
          if (next <= 0f) {
            aiJob?.cancel()
            storage.clearSavedMatch()
            val prevRank = s.stats.currentRank
            val updatedStats = recordOutcomeIfFinished(
              current = s.stats,
              status = GameStatus.TIMEOUT,
              loserTurn = PieceColor.BLACK,
              mode = s.mode,
              humanColor = s.humanColor,
              difficulty = s.difficulty,
              captureAttackerType = null,
            )
            val promoted = if (s.mode == GameMode.VS_AI && updatedStats.currentRank.tier > prevRank.tier) updatedStats.currentRank else null
            val unlocked = if (promoted != null) unlockedThemesBetween(prevRank, promoted) else emptyList()
            _uiState.update {
              it.copy(
                blackTimeSec = 0f,
                status = GameStatus.TIMEOUT,
                timeoutLoser = PieceColor.BLACK,
                isAiThinking = false,
                hasSavedMatch = false,
                stats = updatedStats,
                promotedToRank = promoted,
                newlyUnlockedSets = unlocked,
              )
            }
          } else {
            val secInt = kotlin.math.ceil(next).toInt()
            if (secInt <= 15 && secInt != lastTickSecond) {
              lastTickSecond = secInt
              soundEngine.playClockTick()
            }
            _uiState.update { it.copy(blackTimeSec = next) }
          }
        }
      }
    }
  }

  fun resumeSavedMatch() {
    val saved = savedMatchCache ?: storage.loadMatch() ?: return
    savedMatchCache = saved
    val status = ChessEngine.evaluateStatus(saved.position)
    aiJob?.cancel()
    currentHumanTurnElapsedSec = 0f
    lastHumanMoveElapsedSec = null
    history.clear()
    savedUndoCache?.let { history.addAll(it) }
    val restoredReview = savedReviewCache ?: listOf(saved.position)
    _uiState.update {
      it.copy(
        position = saved.position,
        reviewPositions = restoredReview,
        reviewIndex = null,
        status = status,
        timeoutLoser = null,
        moveHistory = saved.moveHistory,
        totalHalfMoves = saved.moveHistory.size,
        mode = saved.mode,
        humanColor = saved.humanColor,
        difficulty = saved.difficulty,
        timeControl = saved.timeControl,
        whiteTimeSec = saved.whiteTimeSec,
        blackTimeSec = saved.blackTimeSec,
        boardFlipped = saved.boardFlipped,
        activePuzzle = null,
        puzzleFeedback = null,
        puzzleSolved = false,
        selectedSquare = null,
        legalMovesForSelected = emptyList(),
        hintFrom = null,
        hintTo = null,
        decals = emptyList(),
        canUndo = history.isNotEmpty(),
        moveEvaluations = savedReviewCache?.map { ChessAi.evaluateCentipawns(it) } ?: listOf(ChessAi.evaluateCentipawns(saved.position)),
        promotedToRank = null,
        newlyUnlockedSets = emptyList(),
        showIntroOverlay = false,
        showNewMatchSheet = false,
        showBattleShowcase = false,
        showSettingsStats = false,
        showPuzzlesSheet = false,
        showResignConfirm = false,
      )
    }
    maybeTriggerAiTurn()
  }

  fun exitToMenu() {
    aiJob?.cancel()
    hintJob?.cancel()
    currentHumanTurnElapsedSec = 0f
    val s = _uiState.value
    val canSave = s.mode != GameMode.PUZZLE && !s.isGameOver && !s.showIntroOverlay
    if (canSave) {
      val saved = SavedMatch(
        position = s.position,
        moveHistory = s.moveHistory,
        mode = s.mode,
        humanColor = s.humanColor,
        difficulty = s.difficulty,
        boardFlipped = s.boardFlipped,
        timeControl = s.timeControl,
        whiteTimeSec = s.whiteTimeSec,
        blackTimeSec = s.blackTimeSec,
      )
      storage.saveMatch(saved)
      savedMatchCache = saved
      savedReviewCache = s.reviewPositions
      savedUndoCache = history.toList()
    }
    _uiState.update {
      it.copy(
        activeBattle = null,
        pendingPromotionMoves = null,
        selectedSquare = null,
        legalMovesForSelected = emptyList(),
        isAiThinking = false,
        isHintLoading = false,
        hasSavedMatch = if (canSave) true else savedMatchCache != null,
        showIntroOverlay = true,
        showNewMatchSheet = false,
        showBattleShowcase = false,
        showSettingsStats = false,
        showPuzzlesSheet = false,
        showResignConfirm = false,
      )
    }
  }

  fun requestResign() {
    val s = _uiState.value
    if (s.mode == GameMode.PUZZLE || s.isGameOver || s.activeBattle != null) return
    _uiState.update { it.copy(showResignConfirm = true) }
  }

  fun cancelResign() {
    _uiState.update { it.copy(showResignConfirm = false) }
  }

  fun confirmResign() {
    val s = _uiState.value
    if (s.mode == GameMode.PUZZLE || s.isGameOver) {
      _uiState.update { it.copy(showResignConfirm = false) }
      return
    }
    aiJob?.cancel()
    hintJob?.cancel()
    pendingBattleMove = null
    pendingBattleAttacker = null
    val loser = if (s.mode == GameMode.VS_AI) s.humanColor else s.position.turn
    storage.clearSavedMatch()
    savedMatchCache = null
    savedReviewCache = null
    savedUndoCache = null
    soundEngine.playVictoryFanfare()

    val prevRank = s.stats.currentRank
    val updatedStats = recordOutcomeIfFinished(
      current = s.stats,
      status = GameStatus.RESIGNED,
      loserTurn = loser,
      mode = s.mode,
      humanColor = s.humanColor,
      difficulty = s.difficulty,
      captureAttackerType = null,
    )
    val promoted = if (s.mode == GameMode.VS_AI && updatedStats.currentRank.tier > prevRank.tier) updatedStats.currentRank else null
    val unlocked = if (promoted != null) unlockedThemesBetween(prevRank, promoted) else emptyList()

    _uiState.update {
      it.copy(
        status = GameStatus.RESIGNED,
        timeoutLoser = loser,
        selectedSquare = null,
        legalMovesForSelected = emptyList(),
        pendingPromotionMoves = null,
        activeBattle = null,
        isAiThinking = false,
        hasSavedMatch = false,
        showResignConfirm = false,
        stats = updatedStats,
        promotedToRank = promoted,
        newlyUnlockedSets = unlocked,
      )
    }
  }

  fun startQuickGame(
    mode: GameMode,
    humanColor: PieceColor = PieceColor.WHITE,
    difficulty: AiDifficulty = AiDifficulty.SQUIRE,
    timeControl: TimeControl = _uiState.value.timeControl,
  ) {
    aiJob?.cancel()
    hintJob?.cancel()
    currentHumanTurnElapsedSec = 0f
    lastHumanMoveElapsedSec = null
    history.clear()
    pendingBattleMove = null
    pendingBattleAttacker = null
    storage.clearSavedMatch()
    savedMatchCache = null
    savedReviewCache = null
    savedUndoCache = null

    val initial = ChessEngine.initialPosition()
    _uiState.update {
      it.copy(
        position = initial,
        reviewPositions = listOf(initial),
        reviewIndex = null,
        status = GameStatus.ACTIVE,
        timeoutLoser = null,
        selectedSquare = null,
        legalMovesForSelected = emptyList(),
        pendingPromotionMoves = null,
        activeBattle = null,
        activeSlide = null,
        activePromotion = null,
        decals = emptyList(),
        totalHalfMoves = 0,
        moveHistory = emptyList(),
        hintFrom = null,
        hintTo = null,
        isHintLoading = false,
        mode = mode,
        difficulty = difficulty,
        humanColor = humanColor,
        timeControl = timeControl,
        whiteTimeSec = timeControl.initialSeconds.toFloat(),
        blackTimeSec = timeControl.initialSeconds.toFloat(),
        boardFlipped = (mode == GameMode.VS_AI && humanColor == PieceColor.BLACK),
        activePuzzle = null,
        puzzleFeedback = null,
        puzzleSolved = false,
        isAiThinking = false,
        canUndo = false,
        hasSavedMatch = false,
        promotedToRank = null,
        newlyUnlockedSets = emptyList(),
        moveEvaluations = listOf(0),
        showIntroOverlay = false,
        showNewMatchSheet = false,
        showBattleShowcase = false,
        showSettingsStats = false,
        showPuzzlesSheet = false,
      )
    }
    if (mode == GameMode.VS_AI && humanColor == PieceColor.BLACK) {
      maybeTriggerAiTurn()
    }
  }

  fun startPuzzle(puzzle: ChessPuzzle) {
    aiJob?.cancel()
    hintJob?.cancel()
    history.clear()
    pendingBattleMove = null
    pendingBattleAttacker = null
    val initial = puzzle.initialPosition()
    val status = ChessEngine.evaluateStatus(initial)
    _uiState.update {
      it.copy(
        position = initial,
        reviewPositions = listOf(initial),
        reviewIndex = null,
        status = status,
        timeoutLoser = null,
        selectedSquare = null,
        legalMovesForSelected = emptyList(),
        pendingPromotionMoves = null,
        activeBattle = null,
        activeSlide = null,
        activePromotion = null,
        decals = emptyList(),
        totalHalfMoves = 0,
        moveHistory = emptyList(),
        hintFrom = null,
        hintTo = null,
        isHintLoading = false,
        mode = GameMode.PUZZLE,
        humanColor = initial.turn,
        timeControl = TimeControl.UNTIMED,
        whiteTimeSec = 0f,
        blackTimeSec = 0f,
        boardFlipped = initial.turn == PieceColor.BLACK,
        activePuzzle = puzzle,
        puzzleStepIndex = 0,
        puzzleFeedback = puzzle.goal,
        puzzleSolved = false,
        isAiThinking = false,
        canUndo = false,
        showIntroOverlay = false,
        showNewMatchSheet = false,
        showBattleShowcase = false,
        showSettingsStats = false,
        showPuzzlesSheet = false,
      )
    }
  }

  fun retryPuzzle() {
    _uiState.value.activePuzzle?.let { startPuzzle(it) }
  }

  fun nextPuzzle() {
    val cur = _uiState.value.activePuzzle
    val list = ChessPuzzles.all
    val idx = if (cur == null) 0 else (list.indexOfFirst { it.id == cur.id } + 1) % list.size
    startPuzzle(list[idx])
  }

  fun showPuzzleHint() {
    val s = _uiState.value
    val puzzle = s.activePuzzle ?: return
    val uci = puzzle.solutionUci.getOrNull(s.puzzleStepIndex) ?: return
    if (uci.length < 4) return
    val from = Square(8 - uci[1].digitToInt(), uci[0] - 'a')
    val to = Square(8 - uci[3].digitToInt(), uci[2] - 'a')
    soundEngine.playHintChime()
    _uiState.update {
      it.copy(
        hintFrom = from,
        hintTo = to,
        puzzleFeedback = puzzle.hintForStep(s.puzzleStepIndex),
      )
    }
  }

  fun setShowNewMatchSheet(show: Boolean) {
    _uiState.update {
      it.copy(
        showNewMatchSheet = show,
        showBattleShowcase = if (show) false else it.showBattleShowcase,
        showSettingsStats = if (show) false else it.showSettingsStats,
        showPuzzlesSheet = if (show) false else it.showPuzzlesSheet,
      )
    }
  }

  fun setShowBattleShowcase(show: Boolean) {
    _uiState.update {
      it.copy(
        showBattleShowcase = show,
        showNewMatchSheet = if (show) false else it.showNewMatchSheet,
        showSettingsStats = if (show) false else it.showSettingsStats,
        showPuzzlesSheet = if (show) false else it.showPuzzlesSheet,
      )
    }
  }

  fun setShowSettingsStats(show: Boolean) {
    _uiState.update {
      it.copy(
        showSettingsStats = show,
        showNewMatchSheet = if (show) false else it.showNewMatchSheet,
        showBattleShowcase = if (show) false else it.showBattleShowcase,
        showPuzzlesSheet = if (show) false else it.showPuzzlesSheet,
      )
    }
  }

  fun setShowPuzzlesSheet(show: Boolean) {
    _uiState.update {
      it.copy(
        showPuzzlesSheet = show,
        showNewMatchSheet = if (show) false else it.showNewMatchSheet,
        showBattleShowcase = if (show) false else it.showBattleShowcase,
        showSettingsStats = if (show) false else it.showSettingsStats,
      )
    }
  }

  fun setBoardTheme(theme: BoardTheme) {
    if (!theme.isUnlockedFor(_uiState.value.stats.currentRank)) return
    storage.saveTheme(theme)
    _uiState.update { it.copy(boardTheme = theme) }
  }

  fun setArena(arena: TabletopArena) {
    storage.saveArena(arena)
    _uiState.update { it.copy(arena = arena) }
  }

  fun jumpToTurningPoint() {
    val tp = _uiState.value.biggestTurningPoint ?: return
    selectReviewHalfMove(tp.halfMoveIndex)
  }

  fun setBattleSpeed(speed: BattleSpeed) {
    storage.saveBattleSpeed(speed)
    _uiState.update { it.copy(battleSpeed = speed) }
  }

  fun cycleBattleSpeed() {
    val vals = BattleSpeed.entries
    val next = vals[(_uiState.value.battleSpeed.ordinal + 1) % vals.size]
    setBattleSpeed(next)
  }

  fun resetStats() {
    storage.resetStats()
    val resetStats = GameStats()
    val curTheme = _uiState.value.boardTheme
    val nextTheme = if (curTheme.isUnlockedFor(resetStats.currentRank)) curTheme else BoardTheme.CLASSIC
    if (nextTheme != curTheme) storage.saveTheme(nextTheme)
    _uiState.update { it.copy(stats = resetStats, boardTheme = nextTheme) }
  }

  fun cycleCameraPreset() {
    _uiState.update {
      val vals = CameraPreset.entries
      val next = vals[(it.cameraPreset.ordinal + 1) % vals.size]
      it.copy(cameraPreset = next)
    }
  }

  fun toggleFlipBoard() {
    _uiState.update { it.copy(boardFlipped = !it.boardFlipped) }
  }

  fun toggleSound() {
    _uiState.update {
      val next = !it.soundEnabled
      soundEngine.enabled = next
      storage.saveSoundEnabled(next)
      it.copy(soundEnabled = next)
    }
  }

  fun toggleHaptics() {
    _uiState.update {
      val next = !it.hapticsEnabled
      storage.saveHapticsEnabled(next)
      it.copy(hapticsEnabled = next)
    }
  }

  fun setBrightness(value: Float) {
    val clamped = value.coerceIn(0.55f, 1.85f)
    storage.saveBrightness(clamped)
    _uiState.update { it.copy(brightness = clamped) }
  }

  fun setLightWarmth(value: Float) {
    val clamped = value.coerceIn(-1f, 1f)
    storage.saveLightWarmth(clamped)
    _uiState.update { it.copy(lightWarmth = clamped) }
  }

  fun toggleTopDownLock() {
    _uiState.update {
      val next = !it.topDownLocked
      storage.saveTopDownLocked(next)
      it.copy(topDownLocked = next)
    }
  }

  fun toggleAutoFlipPassPlay() {
    _uiState.update {
      val next = !it.autoFlipPassPlay
      storage.saveAutoFlipPassPlay(next)
      val nextFlip = if (next && it.mode == GameMode.PASS_AND_PLAY) {
        it.position.turn == PieceColor.BLACK
      } else {
        it.boardFlipped
      }
      it.copy(autoFlipPassPlay = next, boardFlipped = nextFlip)
    }
  }

  fun selectReviewHalfMove(halfMoveIndex: Int) {
    val s = _uiState.value
    if (s.activeBattle != null) return
    val clamped = halfMoveIndex.coerceIn(0, s.reviewPositions.lastIndex)
    val nextIdx = if (clamped == s.reviewPositions.lastIndex) null else clamped
    _uiState.update { it.copy(reviewIndex = nextIdx, selectedSquare = null, legalMovesForSelected = emptyList()) }
  }

  fun stepReview(delta: Int) {
    val s = _uiState.value
    if (s.reviewPositions.size <= 1 || s.activeBattle != null) return
    val current = s.reviewIndex ?: s.reviewPositions.lastIndex
    selectReviewHalfMove(current + delta)
  }

  fun startReview() {
    val s = _uiState.value
    if (s.reviewPositions.size <= 1 || s.activeBattle != null) return
    val target = s.reviewIndex ?: if (s.reviewPositions.size > 2) 1 else 0
    selectReviewHalfMove(target)
  }

  fun exitReview() {
    _uiState.update { it.copy(reviewIndex = null) }
  }

  fun canDragSquare(sq: Square): Boolean {
    val state = _uiState.value
    if (state.showIntroOverlay || state.showNewMatchSheet || state.showBattleShowcase || state.showSettingsStats || state.showPuzzlesSheet) return false
    if (state.pendingPromotionMoves != null || state.activeBattle != null || state.isReviewing) return false
    if (state.isGameOver || state.isAiThinking) return false
    if ((state.mode == GameMode.VS_AI || state.mode == GameMode.PUZZLE) && state.position.turn != state.humanColor) return false
    val piece = state.position.pieceAt(sq) ?: return false
    return piece.color == state.position.turn
  }

  fun onDragMove(from: Square, to: Square) {
    val state = _uiState.value
    if (!canDragSquare(from)) return
    val matchingMoves = ChessEngine.legalMoves(state.position, from).filter { it.to == to }
    if (matchingMoves.isEmpty()) return
    if (matchingMoves.size > 1 && matchingMoves.all { it.promotion != null }) {
      _uiState.update { it.copy(selectedSquare = from, legalMovesForSelected = matchingMoves, pendingPromotionMoves = matchingMoves) }
    } else {
      handleCandidateMove(matchingMoves.first())
    }
  }

  fun requestHint() {
    val state = _uiState.value
    if (state.mode == GameMode.PUZZLE) {
      showPuzzleHint()
      return
    }
    if (state.isGameOver || state.isAiThinking || state.activeBattle != null || state.isHintLoading || state.isReviewing) return
    if (state.mode == GameMode.VS_AI && state.position.turn != state.humanColor) return

    hintJob?.cancel()
    hintJob = viewModelScope.launch {
      _uiState.update { it.copy(isHintLoading = true) }
      val suggestion = withContext(Dispatchers.Default) {
        ChessAi.chooseMove(state.position, AiDifficulty.KNIGHT)
      }
      if (suggestion != null) {
        soundEngine.playHintChime()
        _uiState.update {
          it.copy(
            isHintLoading = false,
            hintFrom = suggestion.from,
            hintTo = suggestion.to,
            selectedSquare = suggestion.from,
            legalMovesForSelected = ChessEngine.legalMoves(it.position, suggestion.from),
          )
        }
      } else {
        _uiState.update { it.copy(isHintLoading = false) }
      }
    }
  }

  fun onBoardSquareTapped(sq: Square) {
    val state = _uiState.value
    if (state.showIntroOverlay || state.showNewMatchSheet || state.showBattleShowcase || state.showSettingsStats || state.showPuzzlesSheet) return
    if (state.pendingPromotionMoves != null) return
    if (state.activeBattle != null) {
      skipActiveBattle()
      return
    }
    if (state.isReviewing) {
      exitReview()
      return
    }
    if (state.isGameOver || state.isAiThinking) return
    if ((state.mode == GameMode.VS_AI || state.mode == GameMode.PUZZLE) && state.position.turn != state.humanColor) return

    val matchingMoves = state.legalMovesForSelected.filter { it.to == sq }
    if (matchingMoves.isNotEmpty()) {
      if (matchingMoves.size > 1 && matchingMoves.all { it.promotion != null }) {
        _uiState.update { it.copy(pendingPromotionMoves = matchingMoves) }
      } else {
        handleCandidateMove(matchingMoves.first())
      }
      return
    }

    val piece = state.position.pieceAt(sq)
    if (piece != null && piece.color == state.position.turn) {
      val moves = ChessEngine.legalMoves(state.position, sq)
      _uiState.update {
        it.copy(
          selectedSquare = sq,
          legalMovesForSelected = moves,
        )
      }
    } else {
      _uiState.update { it.copy(selectedSquare = null, legalMovesForSelected = emptyList()) }
    }
  }

  private fun handleCandidateMove(move: ChessMove) {
    val state = _uiState.value
    if (state.mode == GameMode.PUZZLE && state.activePuzzle != null) {
      val puzzle = state.activePuzzle
      val expectedUci = puzzle.solutionUci.getOrNull(state.puzzleStepIndex)
      val playedUci = "${move.from.algebraic()}${move.to.algebraic()}"
      val testNext = ChessEngine.applyMove(state.position, move)
      val isDirectMate = ChessEngine.evaluateStatus(testNext) == GameStatus.CHECKMATE
      if (playedUci != expectedUci && !isDirectMate) {
        val resetStreak = if (state.stats.puzzleStreak > 0) {
          state.stats.copy(puzzleStreak = 0).also { storage.saveStats(it) }
        } else state.stats
        _uiState.update {
          it.copy(
            selectedSquare = null,
            legalMovesForSelected = emptyList(),
            stats = resetStreak,
            puzzleFeedback = "Not quite — ${puzzle.hintForStep(state.puzzleStepIndex)}",
          )
        }
        return
      }
    }
    executeMove(move)
  }

  fun onPromotionSelected(type: PieceType) {
    val move = _uiState.value.pendingPromotionMoves?.firstOrNull { it.promotion == type } ?: return
    _uiState.update { it.copy(pendingPromotionMoves = null) }
    handleCandidateMove(move)
  }

  fun cancelPromotion() {
    _uiState.update { it.copy(pendingPromotionMoves = null) }
  }

  private fun executeMove(move: ChessMove) {
    val state = _uiState.value
    val attacker = state.position.pieceAt(move.from) ?: return
    val defender = move.capturedPiece
    val defenderSq = move.capturedSquare ?: move.to

    if (state.mode == GameMode.VS_AI && state.position.turn == state.humanColor) {
      lastHumanMoveElapsedSec = currentHumanTurnElapsedSec
      currentHumanTurnElapsedSec = 0f
    }

    history.addLast(UndoEntry(state.position, state.moveHistory, state.totalHalfMoves, state.reviewPositions))
    hintJob?.cancel()

    if (defender != null) {
      if (state.battleSpeed == BattleSpeed.OFF) {
        // Instant crisp capture for fast Blitz play
        finalizeInstantCapture(state, attacker, move, defenderSq)
        return
      }
      pendingBattleMove = move
      pendingBattleAttacker = attacker
      soundEngine.playBattleStart()
      val baseDur = 1.65f * state.battleSpeed.durationMultiplier
      val variant = battleVariantCounter++ % 2
      _uiState.update {
        it.copy(
          reviewIndex = null,
          selectedSquare = null,
          legalMovesForSelected = emptyList(),
          hintFrom = null,
          hintTo = null,
          isHintLoading = false,
          activeBattle = ActiveBattle(
            attacker = attacker,
            defender = defender,
            from = move.from,
            to = move.to,
            defenderSquare = defenderSq,
            variant = variant,
            isPreview = false,
            durationSec = baseDur,
            startTimeNanos = System.nanoTime(),
          ),
          canUndo = history.isNotEmpty(),
        )
      }
    } else {
      finalizeNonCaptureMove(state, attacker, move)
    }
  }

  private fun applyIncrement(state: ChessUiState, movedColor: PieceColor): Pair<Float, Float> {
    val inc = state.timeControl.incrementSeconds.toFloat()
    if (inc <= 0f || state.timeControl == TimeControl.UNTIMED || state.mode == GameMode.PUZZLE) {
      return state.whiteTimeSec to state.blackTimeSec
    }
    return if (movedColor == PieceColor.WHITE) {
      (state.whiteTimeSec + inc) to state.blackTimeSec
    } else {
      state.whiteTimeSec to (state.blackTimeSec + inc)
    }
  }

  private fun finalizeInstantCapture(state: ChessUiState, attacker: ChessPiece, move: ChessMove, defenderSq: Square) {
    soundEngine.playInstantCaptureSnap()
    val nextPos = ChessEngine.applyMove(state.position, move)
    val nextStatus = ChessEngine.evaluateStatus(nextPos)
    val notation = GameStorage.formatNotation(attacker, move, nextStatus)
    val updatedHistory = state.moveHistory + MoveRecord(state.position.fullMoveNumber, attacker.color, notation)
    val nextHalf = state.totalHalfMoves + 1
    val nextReview = state.reviewPositions + nextPos
    val (nextW, nextB) = applyIncrement(state, attacker.color)

    val promoVfx = if (move.promotion != null) {
      soundEngine.playPromotionForge()
      ActivePromotion(move.to, attacker.color)
    } else null

    if (nextStatus == GameStatus.CHECK) soundEngine.playCheckChime()
    val nextDecals = state.decals.filter { nextHalf - it.createdAtHalfMove < 6 } +
      BattleDecal(defenderSq, attacker.type, nextHalf)
    val updatedStats = recordOutcomeIfFinished(
      state.stats, nextStatus, nextPos.turn, state.mode, state.humanColor, state.difficulty, attacker.type
    )
    val hapticBump = if (state.hapticsEnabled) state.impactHapticTick + 1 else state.impactHapticTick

    val nextEval = ChessAi.evaluateCentipawns(nextPos)
    val prevRank = state.stats.currentRank
    val promoted = if (state.mode == GameMode.VS_AI && isTerminalStatus(nextStatus) && updatedStats.currentRank.tier > prevRank.tier) {
      updatedStats.currentRank
    } else null
    val unlocked = if (promoted != null) unlockedThemesBetween(prevRank, promoted) else emptyList()

    _uiState.update {
      it.copy(
        position = nextPos,
        reviewPositions = nextReview,
        moveEvaluations = it.moveEvaluations + nextEval,
        reviewIndex = null,
        status = nextStatus,
        selectedSquare = null,
        legalMovesForSelected = emptyList(),
        hintFrom = null,
        hintTo = null,
        isHintLoading = false,
        activeBattle = null,
        activeSlide = ActiveSlide(attacker.id, attacker.type, move.from, move.to),
        activePromotion = promoVfx,
        decals = nextDecals,
        moveHistory = updatedHistory,
        totalHalfMoves = nextHalf,
        whiteTimeSec = nextW,
        blackTimeSec = nextB,
        stats = updatedStats,
        promotedToRank = promoted ?: it.promotedToRank,
        newlyUnlockedSets = if (unlocked.isNotEmpty()) unlocked else it.newlyUnlockedSets,
        canUndo = history.isNotEmpty(),
        impactHapticTick = hapticBump,
      )
    }
    afterMoveCompleted(nextPos, updatedHistory, nextStatus)
  }

  private fun finalizeNonCaptureMove(state: ChessUiState, moving: ChessPiece, move: ChessMove) {
    val nextPos = ChessEngine.applyMove(state.position, move)
    val nextStatus = ChessEngine.evaluateStatus(nextPos)
    val notation = GameStorage.formatNotation(moving, move, nextStatus)
    val updatedHistory = state.moveHistory + MoveRecord(state.position.fullMoveNumber, moving.color, notation)
    val nextHalf = state.totalHalfMoves + 1
    val nextReview = state.reviewPositions + nextPos
    val (nextW, nextB) = applyIncrement(state, moving.color)

    val rookId: Int?
    val rookFrom: Square?
    val rookTo: Square?
    if (move.isCastlingKingside) {
      rookFrom = Square(move.from.row, 7)
      rookTo = Square(move.from.row, 5)
      rookId = state.position.pieceAt(rookFrom)?.id
    } else if (move.isCastlingQueenside) {
      rookFrom = Square(move.from.row, 0)
      rookTo = Square(move.from.row, 3)
      rookId = state.position.pieceAt(rookFrom)?.id
    } else {
      rookId = null; rookFrom = null; rookTo = null
    }

    val promoVfx = if (move.promotion != null) {
      soundEngine.playPromotionForge()
      ActivePromotion(move.to, moving.color)
    } else {
      soundEngine.playWoodTap(moving.type)
      null
    }

    if (nextStatus == GameStatus.CHECK) soundEngine.playCheckChime()
    val updatedStats = recordOutcomeIfFinished(state.stats, nextStatus, nextPos.turn, state.mode, state.humanColor, state.difficulty, null)
    val activeDecals = state.decals.filter { nextHalf - it.createdAtHalfMove < 6 }

    val nextEval = ChessAi.evaluateCentipawns(nextPos)
    val prevRank = state.stats.currentRank
    val promoted = if (state.mode == GameMode.VS_AI && isTerminalStatus(nextStatus) && updatedStats.currentRank.tier > prevRank.tier) {
      updatedStats.currentRank
    } else null
    val unlocked = if (promoted != null) unlockedThemesBetween(prevRank, promoted) else emptyList()

    _uiState.update {
      it.copy(
        position = nextPos,
        reviewPositions = nextReview,
        moveEvaluations = it.moveEvaluations + nextEval,
        reviewIndex = null,
        status = nextStatus,
        selectedSquare = null,
        legalMovesForSelected = emptyList(),
        hintFrom = null,
        hintTo = null,
        isHintLoading = false,
        moveHistory = updatedHistory,
        totalHalfMoves = nextHalf,
        whiteTimeSec = nextW,
        blackTimeSec = nextB,
        decals = activeDecals,
        activeSlide = ActiveSlide(moving.id, moving.type, move.from, move.to, rookId, rookFrom, rookTo),
        activePromotion = promoVfx,
        stats = updatedStats,
        promotedToRank = promoted ?: it.promotedToRank,
        newlyUnlockedSets = if (unlocked.isNotEmpty()) unlocked else it.newlyUnlockedSets,
        canUndo = history.isNotEmpty(),
      )
    }
    afterMoveCompleted(nextPos, updatedHistory, nextStatus)
  }

  fun onBattleImpact(type: PieceType, variant: Int = 0) {
    soundEngine.playBattleImpact(type, variant)
    if (_uiState.value.hapticsEnabled) {
      _uiState.update { it.copy(impactHapticTick = it.impactHapticTick + 1) }
    }
  }

  fun onBattleFinished(battle: ActiveBattle) {
    if (battle.isPreview) {
      _uiState.update {
        if (it.activeBattle?.startTimeNanos == battle.startTimeNanos) it.copy(activeBattle = null) else it
      }
      return
    }
    val move = pendingBattleMove
    val attacker = pendingBattleAttacker
    if (move == null || attacker == null) {
      _uiState.update { it.copy(activeBattle = null) }
      return
    }
    pendingBattleMove = null
    pendingBattleAttacker = null

    val state = _uiState.value
    val nextPos = ChessEngine.applyMove(state.position, move)
    val nextStatus = ChessEngine.evaluateStatus(nextPos)
    val notation = GameStorage.formatNotation(attacker, move, nextStatus)
    val updatedHistory = state.moveHistory + MoveRecord(state.position.fullMoveNumber, attacker.color, notation)
    val nextHalf = state.totalHalfMoves + 1
    val nextReview = state.reviewPositions + nextPos
    val (nextW, nextB) = applyIncrement(state, attacker.color)

    val promoVfx = if (move.promotion != null) {
      soundEngine.playPromotionForge()
      ActivePromotion(move.to, attacker.color)
    } else null

    if (nextStatus == GameStatus.CHECK) soundEngine.playCheckChime()

    val nextDecals = (state.decals.filter { nextHalf - it.createdAtHalfMove < 6 } +
      BattleDecal(battle.defenderSquare, attacker.type, nextHalf))

    val updatedStats = recordOutcomeIfFinished(
      state.stats, nextStatus, nextPos.turn, state.mode, state.humanColor, state.difficulty, attacker.type
    )

    val nextEval = ChessAi.evaluateCentipawns(nextPos)
    val prevRank = state.stats.currentRank
    val promoted = if (state.mode == GameMode.VS_AI && isTerminalStatus(nextStatus) && updatedStats.currentRank.tier > prevRank.tier) {
      updatedStats.currentRank
    } else null
    val unlocked = if (promoted != null) unlockedThemesBetween(prevRank, promoted) else emptyList()

    _uiState.update {
      it.copy(
        position = nextPos,
        reviewPositions = nextReview,
        moveEvaluations = it.moveEvaluations + nextEval,
        reviewIndex = null,
        status = nextStatus,
        activeBattle = null,
        activeSlide = null,
        activePromotion = promoVfx,
        decals = nextDecals,
        moveHistory = updatedHistory,
        totalHalfMoves = nextHalf,
        whiteTimeSec = nextW,
        blackTimeSec = nextB,
        stats = updatedStats,
        promotedToRank = promoted ?: it.promotedToRank,
        newlyUnlockedSets = if (unlocked.isNotEmpty()) unlocked else it.newlyUnlockedSets,
        canUndo = history.isNotEmpty(),
      )
    }
    afterMoveCompleted(nextPos, updatedHistory, nextStatus)
  }

  private fun afterMoveCompleted(nextPos: ChessPosition, updatedHistory: List<MoveRecord>, nextStatus: GameStatus) {
    val s = _uiState.value
    if (s.mode == GameMode.PUZZLE && s.activePuzzle != null) {
      val puzzle = s.activePuzzle
      if (nextStatus == GameStatus.CHECKMATE) {
        val nextSolved = s.solvedPuzzleIds + puzzle.id
        storage.saveSolvedPuzzles(nextSolved)
        val newStreak = s.stats.puzzleStreak + 1
        val nextStats = s.stats.copy(
          puzzleStreak = newStreak,
          bestPuzzleStreak = maxOf(s.stats.bestPuzzleStreak, newStreak),
        )
        storage.saveStats(nextStats)
        _uiState.update {
          it.copy(
            puzzleSolved = true,
            puzzleFeedback = "Solved! · Streak $newStreak",
            solvedPuzzleIds = nextSolved,
            stats = nextStats,
          )
        }
        return
      }
      val nextStep = s.puzzleStepIndex + 1
      _uiState.update { it.copy(puzzleStepIndex = nextStep, puzzleFeedback = puzzle.goal) }
      // Auto-play scripted defender response for Mate-in-2 puzzles
      if (nextPos.turn != s.humanColor) {
        val replyUci = puzzle.solutionUci.getOrNull(nextStep)
        if (replyUci != null && replyUci.length >= 4) {
          val from = Square(8 - replyUci[1].digitToInt(), replyUci[0] - 'a')
          val to = Square(8 - replyUci[3].digitToInt(), replyUci[2] - 'a')
          aiJob?.cancel()
          aiJob = viewModelScope.launch {
            delay(360L)
            val replyMove = ChessEngine.legalMoves(_uiState.value.position, from).firstOrNull { it.to == to }
            if (replyMove != null) {
              executeMove(replyMove)
            }
          }
        }
      }
      return
    }
    if (s.mode == GameMode.PASS_AND_PLAY && s.autoFlipPassPlay && !isTerminalStatus(nextStatus)) {
      _uiState.update { it.copy(boardFlipped = nextPos.turn == PieceColor.BLACK) }
    }
    persistCurrentMatch(nextPos, updatedHistory, nextStatus)
    maybeTriggerAiTurn()
  }

  private fun isTerminalStatus(status: GameStatus): Boolean =
    status == GameStatus.CHECKMATE ||
      status == GameStatus.STALEMATE ||
      status == GameStatus.DRAW_INSUFFICIENT ||
      status == GameStatus.DRAW_FIFTY_MOVE ||
      status == GameStatus.DRAW_REPETITION ||
      status == GameStatus.TIMEOUT ||
      status == GameStatus.RESIGNED

  private fun recordOutcomeIfFinished(
    current: GameStats,
    status: GameStatus,
    loserTurn: PieceColor,
    mode: GameMode,
    humanColor: PieceColor,
    difficulty: AiDifficulty,
    captureAttackerType: PieceType?,
  ): GameStats {
    var updated = current
    if (captureAttackerType != null) {
      val map = updated.capturesByPiece.toMutableMap()
      map[captureAttackerType] = (map[captureAttackerType] ?: 0) + 1
      updated = updated.copy(capturesByPiece = map)
    }
    val isWin = status == GameStatus.CHECKMATE || status == GameStatus.TIMEOUT || status == GameStatus.RESIGNED
    val isDraw = status == GameStatus.STALEMATE ||
      status == GameStatus.DRAW_INSUFFICIENT ||
      status == GameStatus.DRAW_FIFTY_MOVE ||
      status == GameStatus.DRAW_REPETITION
    if ((isWin || isDraw) && mode != GameMode.PUZZLE) {
      if (status != GameStatus.RESIGNED) soundEngine.playVictoryFanfare()
      if (mode == GameMode.PASS_AND_PLAY) {
        updated = updated.copy(passPlayGames = updated.passPlayGames + 1)
      } else {
        if (isWin && loserTurn != humanColor) {
          val nextHardStreak = if (difficulty == AiDifficulty.MASTER) updated.hardWinStreak + 1 else updated.hardWinStreak
          val nextBestHardStreak = maxOf(updated.bestHardWinStreak, nextHardStreak)
          updated = when (difficulty) {
            AiDifficulty.SQUIRE -> updated.copy(winsSquire = updated.winsSquire + 1)
            AiDifficulty.KNIGHT -> updated.copy(winsKnight = updated.winsKnight + 1)
            AiDifficulty.BISHOP -> updated.copy(winsBishop = updated.winsBishop + 1)
            AiDifficulty.MASTER -> updated.copy(
              winsMaster = updated.winsMaster + 1,
              hardWinStreak = nextHardStreak,
              bestHardWinStreak = nextBestHardStreak,
            )
          }
        } else if (isWin) {
          updated = updated.copy(
            lossesAi = updated.lossesAi + 1,
            hardWinStreak = if (difficulty == AiDifficulty.MASTER) 0 else updated.hardWinStreak,
          )
        } else {
          updated = updated.copy(
            drawsAi = updated.drawsAi + 1,
            hardWinStreak = if (difficulty == AiDifficulty.MASTER) 0 else updated.hardWinStreak,
          )
        }
      }
    }
    if (updated != current) {
      storage.saveStats(updated)
    }
    return updated
  }

  private fun unlockedThemesBetween(fromRank: MilitaryRank, toRank: MilitaryRank): List<String> =
    BoardTheme.entries
      .filter { it.requiredRank != null && it.requiredRank.tier in (fromRank.tier + 1)..toRank.tier }
      .map { it.label }

  private fun persistCurrentMatch(pos: ChessPosition, moveHist: List<MoveRecord>, status: GameStatus) {
    val s = _uiState.value
    if (s.mode == GameMode.PUZZLE) return
    val isOver = status == GameStatus.CHECKMATE ||
      status == GameStatus.STALEMATE ||
      status == GameStatus.DRAW_INSUFFICIENT ||
      status == GameStatus.DRAW_FIFTY_MOVE ||
      status == GameStatus.DRAW_REPETITION ||
      status == GameStatus.TIMEOUT
    if (isOver) {
      storage.clearSavedMatch()
      savedMatchCache = null
      savedReviewCache = null
      savedUndoCache = null
    } else {
      val saved = SavedMatch(pos, moveHist, s.mode, s.humanColor, s.difficulty, s.boardFlipped, s.timeControl, s.whiteTimeSec, s.blackTimeSec)
      storage.saveMatch(saved)
      savedMatchCache = saved
    }
  }

  fun skipActiveBattle() {
    val battle = _uiState.value.activeBattle ?: return
    onBattleFinished(battle)
  }

  fun previewBattle(attackerType: PieceType, giantSlayer: Boolean = false, variant: Int = 0) {
    val speed = _uiState.value.battleSpeed
    val mult = if (speed == BattleSpeed.OFF) 1.0f else speed.durationMultiplier
    soundEngine.playBattleStart()
    val demoAttacker = ChessPiece(id = 9001, color = PieceColor.WHITE, type = attackerType)
    val demoDefender = ChessPiece(
      id = 9002,
      color = PieceColor.BLACK,
      type = when {
        giantSlayer -> PieceType.QUEEN
        attackerType == PieceType.PAWN -> PieceType.PAWN
        else -> PieceType.KNIGHT
      },
    )
    val dur = 1.72f * mult
    _uiState.update {
      it.copy(
        showIntroOverlay = false,
        showBattleShowcase = false,
        activeBattle = ActiveBattle(
          attacker = demoAttacker,
          defender = demoDefender,
          from = Square(4, 3),
          to = Square(3, 4),
          defenderSquare = Square(3, 4),
          variant = variant,
          isPreview = true,
          durationSec = dur,
          startTimeNanos = System.nanoTime(),
        ),
      )
    }
  }

  fun undo() {
    val state = _uiState.value
    if (state.activeBattle != null) {
      skipActiveBattle()
      return
    }
    aiJob?.cancel()
    hintJob?.cancel()
    currentHumanTurnElapsedSec = 0f
    if (history.isEmpty()) return
    var entry = history.removeLast()
    if ((state.mode == GameMode.VS_AI || state.mode == GameMode.PUZZLE) && entry.position.turn != state.humanColor && history.isNotEmpty()) {
      entry = history.removeLast()
    }
    val status = ChessEngine.evaluateStatus(entry.position)
    _uiState.update {
      it.copy(
        position = entry.position,
        reviewPositions = entry.reviewPositions,
        reviewIndex = null,
        status = status,
        timeoutLoser = null,
        moveHistory = entry.moveHistory,
        totalHalfMoves = entry.halfMoves,
        decals = it.decals.filter { d -> d.createdAtHalfMove <= entry.halfMoves },
        selectedSquare = null,
        legalMovesForSelected = emptyList(),
        hintFrom = null,
        hintTo = null,
        pendingPromotionMoves = null,
        puzzleStepIndex = if (it.mode == GameMode.PUZZLE) entry.halfMoves else 0,
        puzzleSolved = false,
        puzzleFeedback = it.activePuzzle?.goal,
        boardFlipped = if (it.mode == GameMode.PASS_AND_PLAY && it.autoFlipPassPlay) {
          entry.position.turn == PieceColor.BLACK
        } else it.boardFlipped,
        isAiThinking = false,
        canUndo = history.isNotEmpty(),
      )
    }
    persistCurrentMatch(entry.position, entry.moveHistory, status)
  }

  private fun maybeTriggerAiTurn() {
    val state = _uiState.value
    if (state.mode != GameMode.VS_AI) return
    if (state.isGameOver) return
    if (state.position.turn == state.humanColor) return

    aiJob?.cancel()
    aiJob = viewModelScope.launch {
      _uiState.update { it.copy(isAiThinking = true) }
      val isTimed = state.timeControl != TimeControl.UNTIMED
      val targetDelayMs = if (isTimed) {
        ChessAi.computeTimedAiDelayMs(lastHumanMoveElapsedSec)
      } else {
        340L
      }
      val computeStartNs = System.nanoTime()
      val pos = _uiState.value.position
      val chosen = withContext(Dispatchers.Default) {
        ChessAi.chooseMove(pos, _uiState.value.difficulty)
      }
      val computeElapsedMs = ((System.nanoTime() - computeStartNs) / 1_000_000L).coerceAtLeast(0L)
      var remainingMs = (targetDelayMs - computeElapsedMs).coerceAtLeast(0L)

      // Count down remaining wait only while the match clock is active (not paused by overlays/review/battle)
      while (remainingMs > 0L) {
        val cur = _uiState.value
        if (cur.isGameOver || cur.mode != GameMode.VS_AI || cur.position.turn == cur.humanColor) {
          _uiState.update { it.copy(isAiThinking = false) }
          return@launch
        }
        val step = minOf(remainingMs, 100L)
        delay(step)
        val after = _uiState.value
        val activeClock = !after.showIntroOverlay &&
          !after.showNewMatchSheet &&
          !after.showSettingsStats &&
          !after.showBattleShowcase &&
          !after.showPuzzlesSheet &&
          !after.showResignConfirm &&
          !after.isReviewing &&
          after.activeBattle == null
        if (!isTimed || activeClock) {
          remainingMs -= step
        }
      }

      val finalState = _uiState.value
      _uiState.update { it.copy(isAiThinking = false) }
      if (chosen != null && !finalState.isGameOver && finalState.mode == GameMode.VS_AI && finalState.position.turn != finalState.humanColor) {
        executeMove(chosen)
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    soundEngine.release()
  }
}
