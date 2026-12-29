package com.example.chess

import kotlin.random.Random

object ChessAi {

  private val pawnTable = arrayOf(
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0),
    intArrayOf(50, 50, 50, 50, 50, 50, 50, 50),
    intArrayOf(10, 10, 20, 30, 30, 20, 10, 10),
    intArrayOf(5, 5, 10, 27, 27, 10, 5, 5),
    intArrayOf(0, 0, 0, 24, 24, 0, 0, 0),
    intArrayOf(5, -5, -10, 0, 0, -10, -5, 5),
    intArrayOf(5, 10, 10, -20, -20, 10, 10, 5),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0),
  )

  private val knightTable = arrayOf(
    intArrayOf(-50, -40, -30, -30, -30, -30, -40, -50),
    intArrayOf(-40, -20, 0, 0, 0, 0, -20, -40),
    intArrayOf(-30, 0, 12, 16, 16, 12, 0, -30),
    intArrayOf(-30, 5, 16, 22, 22, 16, 5, -30),
    intArrayOf(-30, 0, 16, 22, 22, 16, 0, -30),
    intArrayOf(-30, 5, 12, 16, 16, 12, 5, -30),
    intArrayOf(-40, -20, 0, 5, 5, 0, -20, -40),
    intArrayOf(-50, -40, -30, -30, -30, -30, -40, -50),
  )

  private val bishopTable = arrayOf(
    intArrayOf(-20, -10, -10, -10, -10, -10, -10, -20),
    intArrayOf(-10, 0, 0, 0, 0, 0, 0, -10),
    intArrayOf(-10, 0, 8, 12, 12, 8, 0, -10),
    intArrayOf(-10, 6, 8, 12, 12, 8, 6, -10),
    intArrayOf(-10, 0, 12, 12, 12, 12, 0, -10),
    intArrayOf(-10, 10, 10, 10, 10, 10, 10, -10),
    intArrayOf(-10, 6, 0, 0, 0, 0, 6, -10),
    intArrayOf(-20, -10, -10, -10, -10, -10, -10, -20),
  )

  private val rookTable = arrayOf(
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0),
    intArrayOf(6, 12, 12, 12, 12, 12, 12, 6),
    intArrayOf(-5, 0, 0, 0, 0, 0, 0, -5),
    intArrayOf(-5, 0, 0, 0, 0, 0, 0, -5),
    intArrayOf(-5, 0, 0, 0, 0, 0, 0, -5),
    intArrayOf(-5, 0, 0, 0, 0, 0, 0, -5),
    intArrayOf(-5, 0, 0, 0, 0, 0, 0, -5),
    intArrayOf(0, 0, 0, 6, 6, 0, 0, 0),
  )

  private val queenTable = arrayOf(
    intArrayOf(-20, -10, -10, -5, -5, -10, -10, -20),
    intArrayOf(-10, 0, 0, 0, 0, 0, 0, -10),
    intArrayOf(-10, 0, 6, 6, 6, 6, 0, -10),
    intArrayOf(-5, 0, 6, 6, 6, 6, 0, -5),
    intArrayOf(0, 0, 6, 6, 6, 6, 0, -5),
    intArrayOf(-10, 6, 6, 6, 6, 6, 0, -10),
    intArrayOf(-10, 0, 6, 0, 0, 0, 0, -10),
    intArrayOf(-20, -10, -10, -5, -5, -10, -10, -20),
  )

  private val kingTable = arrayOf(
    intArrayOf(-30, -40, -40, -50, -50, -40, -40, -30),
    intArrayOf(-30, -40, -40, -50, -50, -40, -40, -30),
    intArrayOf(-30, -40, -40, -50, -50, -40, -40, -30),
    intArrayOf(-30, -40, -40, -50, -50, -40, -40, -30),
    intArrayOf(-20, -30, -30, -40, -40, -30, -30, -20),
    intArrayOf(-10, -20, -20, -20, -20, -20, -20, -10),
    intArrayOf(20, 20, 0, 0, 0, 0, 20, 20),
    intArrayOf(20, 30, 10, 0, 0, 10, 30, 20),
  )

  fun chooseMove(position: ChessPosition, difficulty: AiDifficulty): ChessMove? {
    val moves = orderMoves(ChessEngine.legalMoves(position))
    if (moves.isEmpty()) return null

    // Slight preference for captures on Squire so players experience fun battles quickly!
    val maximizing = position.turn == PieceColor.WHITE
    var bestScore = if (maximizing) Int.MIN_VALUE / 2 else Int.MAX_VALUE / 2
    val scoredMoves = mutableListOf<Pair<ChessMove, Int>>()

    for (move in moves) {
      val next = ChessEngine.applyMove(position, move)
      val noise = when (difficulty) {
        AiDifficulty.SQUIRE -> Random.nextInt(-65, 65) + if (move.isCapture) (if (maximizing) 40 else -40) else 0
        AiDifficulty.KNIGHT -> Random.nextInt(-18, 18) + if (move.to.row in 2..5 && move.to.col in 2..5) (if (maximizing) 12 else -12) else 0
        AiDifficulty.BISHOP -> Random.nextInt(-10, 10) + bishopStyleBonus(position, move, maximizing)
        AiDifficulty.MASTER -> Random.nextInt(-4, 4)
      }
      val score = minimax(
        position = next,
        depth = difficulty.depth - 1,
        alpha = Int.MIN_VALUE / 2,
        beta = Int.MAX_VALUE / 2,
        maximizing = !maximizing,
      ) + noise
      scoredMoves.add(move to score)
      if (maximizing && score > bestScore) {
        bestScore = score
      } else if (!maximizing && score < bestScore) {
        bestScore = score
      }
    }

    return scoredMoves.filter { it.second == bestScore }.random().first
  }

  private fun minimax(
    position: ChessPosition,
    depth: Int,
    alpha: Int,
    beta: Int,
    maximizing: Boolean,
  ): Int {
    val moves = ChessEngine.legalMoves(position)
    if (moves.isEmpty()) {
      return if (ChessEngine.isInCheck(position, position.turn)) {
        if (maximizing) -90000 - depth * 100 else 90000 + depth * 100
      } else {
        0
      }
    }
    if (depth <= 0) {
      return evaluate(position)
    }

    var a = alpha
    var b = beta
    val ordered = orderMoves(moves)

    if (maximizing) {
      var best = Int.MIN_VALUE / 2
      for (move in ordered) {
        val score = minimax(ChessEngine.applyMove(position, move), depth - 1, a, b, false)
        if (score > best) best = score
        if (best > a) a = best
        if (b <= a) break
      }
      return best
    } else {
      var best = Int.MAX_VALUE / 2
      for (move in ordered) {
        val score = minimax(ChessEngine.applyMove(position, move), depth - 1, a, b, true)
        if (score < best) best = score
        if (best < b) b = best
        if (b <= a) break
      }
      return best
    }
  }

  private fun orderMoves(moves: List<ChessMove>): List<ChessMove> =
    moves.sortedByDescending { move ->
      var score = 0
      if (move.capturedPiece != null) score += 100 + move.capturedPiece.type.value * 20
      if (move.promotion != null) score += move.promotion.value * 15
      if (move.isCastlingKingside || move.isCastlingQueenside) score += 15
      score
    }

  private fun bishopStyleBonus(position: ChessPosition, move: ChessMove, maximizing: Boolean): Int {
    val piece = position.pieceAt(move.from) ?: return 0
    var bonus = 0
    if (piece.type == PieceType.BISHOP || piece.type == PieceType.QUEEN) bonus += 16
    if (move.isCastlingKingside || move.isCastlingQueenside) bonus += 18
    return if (maximizing) bonus else -bonus
  }

  /**
   * Computes Chess.com-style Elo update with provisional K-factors:
   * - First 10 rated games: K = 40 (quick placement)
   * - Games 11–30: K = 24
   * - Established (30+): K = 16
   */
  fun kFactorForGames(ratedGamesPlayed: Int): Double = when {
    ratedGamesPlayed < 10 -> 40.0
    ratedGamesPlayed < 30 -> 24.0
    else -> 16.0
  }

  fun computeEloUpdate(
    currentRating: Int,
    opponentElo: Int,
    score: Double,
    ratedGamesPlayed: Int = 15,
  ): Int {
    val k = kFactorForGames(ratedGamesPlayed)
    val expected = 1.0 / (1.0 + Math.pow(10.0, (opponentElo - currentRating) / 400.0))
    val updated = currentRating + k * (score - expected)
    return updated.toInt().coerceIn(400, 2600)
  }

  /**
   * Computes the AI's think delay (ms) in timed battles from the human's last move time:
   * - < 10s: randomly 1s less, exact same time, or 1s longer (floored at 0.35s).
   * - >= 10s: defaults to 10.0s.
   * - Before the human's first move (playing as Black): 0.85s opening delay.
   */
  fun computeTimedAiDelayMs(
    lastHumanMoveSec: Float?,
    randomOffsetSec: Int = Random.nextInt(-1, 2),
  ): Long {
    if (lastHumanMoveSec == null) return 850L
    val targetSec = if (lastHumanMoveSec >= 10f) {
      10f
    } else {
      (lastHumanMoveSec + randomOffsetSec.coerceIn(-1, 1).toFloat()).coerceAtLeast(0.35f)
    }
    return (targetSec * 1000f).toLong()
  }

  fun classifyCpLoss(cpLoss: Int): MoveQuality = when {
    cpLoss <= 15 -> MoveQuality.BEST
    cpLoss <= 35 -> MoveQuality.EXCELLENT
    cpLoss <= 80 -> MoveQuality.GOOD
    cpLoss <= 150 -> MoveQuality.INACCURACY
    cpLoss <= 280 -> MoveQuality.MISTAKE
    else -> MoveQuality.BLUNDER
  }

  private fun accuracyFromAvgCpLoss(avgCpLoss: Double): Float {
    val raw = 103.1668 * kotlin.math.exp(-0.04354 * avgCpLoss.coerceAtLeast(0.0)) - 3.1669
    return raw.toFloat().coerceIn(0f, 100f)
  }

  fun computeMatchReview(moveEvaluations: List<Int>, moveHistory: List<MoveRecord>): MatchReviewSummary {
    val count = minOf(moveHistory.size, (moveEvaluations.size - 1).coerceAtLeast(0))
    val qualities = ArrayList<MoveQuality>(count)
    var wLossSum = 0.0; var wCount = 0
    var bLossSum = 0.0; var bCount = 0
    var wBest = 0; var wInacc = 0; var wMist = 0; var wBlund = 0
    var bBest = 0; var bInacc = 0; var bMist = 0; var bBlund = 0

    for (i in 0 until count) {
      val prev = moveEvaluations[i].coerceIn(-1200, 1200)
      val next = moveEvaluations[i + 1].coerceIn(-1200, 1200)
      val isWhite = moveHistory[i].color == PieceColor.WHITE
      val loss = (if (isWhite) prev - next else next - prev).coerceAtLeast(0)
      val q = classifyCpLoss(loss)
      qualities.add(q)
      if (isWhite) {
        wLossSum += loss.coerceAtMost(600)
        wCount++
        when (q) {
          MoveQuality.BEST, MoveQuality.EXCELLENT -> wBest++
          MoveQuality.INACCURACY -> wInacc++
          MoveQuality.MISTAKE -> wMist++
          MoveQuality.BLUNDER -> wBlund++
          MoveQuality.GOOD -> Unit
        }
      } else {
        bLossSum += loss.coerceAtMost(600)
        bCount++
        when (q) {
          MoveQuality.BEST, MoveQuality.EXCELLENT -> bBest++
          MoveQuality.INACCURACY -> bInacc++
          MoveQuality.MISTAKE -> bMist++
          MoveQuality.BLUNDER -> bBlund++
          MoveQuality.GOOD -> Unit
        }
      }
    }

    val wAcc = if (wCount > 0) accuracyFromAvgCpLoss(wLossSum / wCount) else 0f
    val bAcc = if (bCount > 0) accuracyFromAvgCpLoss(bLossSum / bCount) else 0f
    return MatchReviewSummary(
      whiteAccuracy = wAcc,
      blackAccuracy = bAcc,
      moveQualities = qualities,
      whiteBest = wBest,
      whiteInaccuracies = wInacc,
      whiteMistakes = wMist,
      whiteBlunders = wBlund,
      blackBest = bBest,
      blackInaccuracies = bInacc,
      blackMistakes = bMist,
      blackBlunders = bBlund,
    )
  }

  /**
   * Public evaluation in centipawns from White's perspective.
   * Positive = White advantage, Negative = Black advantage.
   */
  fun evaluateCentipawns(position: ChessPosition): Int {
    val status = ChessEngine.evaluateStatus(position)
    if (status == GameStatus.CHECKMATE) {
      return if (position.turn == PieceColor.WHITE) -10000 else 10000
    }
    if (status == GameStatus.STALEMATE ||
      status == GameStatus.DRAW_INSUFFICIENT ||
      status == GameStatus.DRAW_FIFTY_MOVE ||
      status == GameStatus.DRAW_REPETITION
    ) {
      return 0
    }
    return evaluate(position).coerceIn(-9900, 9900)
  }

  private fun evaluate(position: ChessPosition): Int {
    var score = 0
    for (r in 0..7) {
      for (c in 0..7) {
        val piece = position.board[r][c] ?: continue
        val mat = when (piece.type) {
          PieceType.PAWN -> 100
          PieceType.KNIGHT -> 320
          PieceType.BISHOP -> 335
          PieceType.ROOK -> 500
          PieceType.QUEEN -> 900
          PieceType.KING -> 20000
        }
        val tr = if (piece.color == PieceColor.WHITE) r else 7 - r
        val positional = when (piece.type) {
          PieceType.PAWN -> pawnTable[tr][c]
          PieceType.KNIGHT -> knightTable[tr][c]
          PieceType.BISHOP -> bishopTable[tr][c]
          PieceType.ROOK -> rookTable[tr][c]
          PieceType.QUEEN -> queenTable[tr][c]
          PieceType.KING -> kingTable[tr][c]
        }
        score += if (piece.color == PieceColor.WHITE) mat + positional else -(mat + positional)
      }
    }
    return score
  }
}
