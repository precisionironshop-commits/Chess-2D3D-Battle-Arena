package com.example.chess

import kotlin.math.abs

object ChessEngine {

  private val knightOffsets = listOf(
    -2 to -1, -2 to 1, -1 to -2, -1 to 2,
    1 to -2, 1 to 2, 2 to -1, 2 to 1,
  )
  private val bishopDirs = listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
  private val rookDirs = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
  private val kingOffsets = listOf(
    -1 to -1, -1 to 0, -1 to 1,
    0 to -1, 0 to 1,
    1 to -1, 1 to 0, 1 to 1,
  )

  fun initialPosition(): ChessPosition {
    var id = 1
    val backRank = listOf(
      PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
      PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK,
    )
    val board = List(8) { row ->
      List(8) { col ->
        when (row) {
          0 -> ChessPiece(id++, PieceColor.BLACK, backRank[col])
          1 -> ChessPiece(id++, PieceColor.BLACK, PieceType.PAWN)
          6 -> ChessPiece(id++, PieceColor.WHITE, PieceType.PAWN)
          7 -> ChessPiece(id++, PieceColor.WHITE, backRank[col])
          else -> null
        }
      }
    }
    val base = ChessPosition(board = board, turn = PieceColor.WHITE)
    return base.copy(positionCounts = mapOf(base.positionKey() to 1))
  }

  fun legalMoves(position: ChessPosition, from: Square? = null): List<ChessMove> {
    val result = mutableListOf<ChessMove>()
    val startRow = from?.row ?: 0
    val endRow = from?.row ?: 7
    val startCol = from?.col ?: 0
    val endCol = from?.col ?: 7

    for (r in startRow..endRow) {
      for (c in startCol..endCol) {
        val piece = position.board[r][c] ?: continue
        if (piece.color != position.turn) continue
        val sq = Square(r, c)
        val pseudo = pseudoLegalMoves(position, sq, piece)
        for (move in pseudo) {
          val next = applyMoveRaw(position, move)
          if (!isInCheck(next, position.turn)) {
            result.add(move)
          }
        }
      }
    }
    return result
  }

  private fun pseudoLegalMoves(
    position: ChessPosition,
    from: Square,
    piece: ChessPiece,
  ): List<ChessMove> {
    val moves = mutableListOf<ChessMove>()
    val color = piece.color
    val opp = color.opposite()

    when (piece.type) {
      PieceType.PAWN -> {
        val dir = if (color == PieceColor.WHITE) -1 else 1
        val startRow = if (color == PieceColor.WHITE) 6 else 1
        val promoRow = if (color == PieceColor.WHITE) 0 else 7

        val oneStep = Square(from.row + dir, from.col)
        if (oneStep.isValid && position.pieceAt(oneStep) == null) {
          if (oneStep.row == promoRow) {
            addPromotions(moves, from, oneStep, null, null)
          } else {
            moves.add(ChessMove(from, oneStep))
            val twoStep = Square(from.row + dir * 2, from.col)
            if (from.row == startRow && position.pieceAt(twoStep) == null) {
              moves.add(ChessMove(from, twoStep))
            }
          }
        }

        for (dc in listOf(-1, 1)) {
          val targetSq = Square(from.row + dir, from.col + dc)
          if (!targetSq.isValid) continue
          val target = position.pieceAt(targetSq)
          if (target != null && target.color == opp) {
            if (targetSq.row == promoRow) {
              addPromotions(moves, from, targetSq, target, targetSq)
            } else {
              moves.add(ChessMove(from, targetSq, capturedPiece = target, capturedSquare = targetSq))
            }
          } else if (position.enPassantTarget == targetSq) {
            val epSq = Square(from.row, targetSq.col)
            val epPawn = position.pieceAt(epSq)
            if (epPawn != null && epPawn.color == opp && epPawn.type == PieceType.PAWN) {
              moves.add(
                ChessMove(
                  from = from,
                  to = targetSq,
                  isEnPassant = true,
                  capturedPiece = epPawn,
                  capturedSquare = epSq,
                )
              )
            }
          }
        }
      }

      PieceType.KNIGHT -> {
        for ((dr, dc) in knightOffsets) {
          val sq = Square(from.row + dr, from.col + dc)
          if (!sq.isValid) continue
          val target = position.pieceAt(sq)
          if (target == null || target.color == opp) {
            moves.add(ChessMove(from, sq, capturedPiece = target, capturedSquare = if (target != null) sq else null))
          }
        }
      }

      PieceType.BISHOP -> addSlidingMoves(position, from, opp, bishopDirs, moves)
      PieceType.ROOK -> addSlidingMoves(position, from, opp, rookDirs, moves)
      PieceType.QUEEN -> addSlidingMoves(position, from, opp, bishopDirs + rookDirs, moves)

      PieceType.KING -> {
        for ((dr, dc) in kingOffsets) {
          val sq = Square(from.row + dr, from.col + dc)
          if (!sq.isValid) continue
          val target = position.pieceAt(sq)
          if (target == null || target.color == opp) {
            moves.add(ChessMove(from, sq, capturedPiece = target, capturedSquare = if (target != null) sq else null))
          }
        }
        // Castling
        val homeRow = if (color == PieceColor.WHITE) 7 else 0
        if (from.row == homeRow && from.col == 4 && !isSquareAttacked(position, from, opp)) {
          val canKingSide = if (color == PieceColor.WHITE) position.castling.whiteKingSide else position.castling.blackKingSide
          val canQueenSide = if (color == PieceColor.WHITE) position.castling.whiteQueenSide else position.castling.blackQueenSide

          if (canKingSide) {
            val fSq = Square(homeRow, 5)
            val gSq = Square(homeRow, 6)
            val rook = position.board[homeRow][7]
            if (rook?.type == PieceType.ROOK && rook.color == color &&
              position.pieceAt(fSq) == null && position.pieceAt(gSq) == null &&
              !isSquareAttacked(position, fSq, opp) && !isSquareAttacked(position, gSq, opp)
            ) {
              moves.add(ChessMove(from, gSq, isCastlingKingside = true))
            }
          }

          if (canQueenSide) {
            val dSq = Square(homeRow, 3)
            val cSq = Square(homeRow, 2)
            val bSq = Square(homeRow, 1)
            val rook = position.board[homeRow][0]
            if (rook?.type == PieceType.ROOK && rook.color == color &&
              position.pieceAt(dSq) == null && position.pieceAt(cSq) == null && position.pieceAt(bSq) == null &&
              !isSquareAttacked(position, dSq, opp) && !isSquareAttacked(position, cSq, opp)
            ) {
              moves.add(ChessMove(from, cSq, isCastlingQueenside = true))
            }
          }
        }
      }
    }
    return moves
  }

  private fun addPromotions(
    moves: MutableList<ChessMove>,
    from: Square,
    to: Square,
    captured: ChessPiece?,
    capturedSq: Square?,
  ) {
    for (promo in listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)) {
      moves.add(
        ChessMove(
          from = from,
          to = to,
          promotion = promo,
          capturedPiece = captured,
          capturedSquare = capturedSq,
        )
      )
    }
  }

  private fun addSlidingMoves(
    position: ChessPosition,
    from: Square,
    opp: PieceColor,
    dirs: List<Pair<Int, Int>>,
    out: MutableList<ChessMove>,
  ) {
    for ((dr, dc) in dirs) {
      var r = from.row + dr
      var c = from.col + dc
      while (r in 0..7 && c in 0..7) {
        val sq = Square(r, c)
        val target = position.board[r][c]
        if (target == null) {
          out.add(ChessMove(from, sq))
        } else {
          if (target.color == opp) {
            out.add(ChessMove(from, sq, capturedPiece = target, capturedSquare = sq))
          }
          break
        }
        r += dr
        c += dc
      }
    }
  }

  fun findKing(position: ChessPosition, color: PieceColor): Square? {
    for (r in 0..7) {
      for (c in 0..7) {
        val p = position.board[r][c]
        if (p != null && p.color == color && p.type == PieceType.KING) {
          return Square(r, c)
        }
      }
    }
    return null
  }

  fun isInCheck(position: ChessPosition, color: PieceColor): Boolean {
    val kingSq = findKing(position, color) ?: return false
    return isSquareAttacked(position, kingSq, color.opposite())
  }

  fun isSquareAttacked(position: ChessPosition, target: Square, byColor: PieceColor): Boolean {
    // Pawns
    val pawnDir = if (byColor == PieceColor.WHITE) 1 else -1
    for (dc in listOf(-1, 1)) {
      val pr = target.row + pawnDir
      val pc = target.col + dc
      if (pr in 0..7 && pc in 0..7) {
        val p = position.board[pr][pc]
        if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
      }
    }
    // Knights
    for ((dr, dc) in knightOffsets) {
      val nr = target.row + dr
      val nc = target.col + dc
      if (nr in 0..7 && nc in 0..7) {
        val p = position.board[nr][nc]
        if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) return true
      }
    }
    // King
    for ((dr, dc) in kingOffsets) {
      val kr = target.row + dr
      val kc = target.col + dc
      if (kr in 0..7 && kc in 0..7) {
        val p = position.board[kr][kc]
        if (p != null && p.color == byColor && p.type == PieceType.KING) return true
      }
    }
    // Diagonal sliders (bishop/queen)
    for ((dr, dc) in bishopDirs) {
      var r = target.row + dr
      var c = target.col + dc
      while (r in 0..7 && c in 0..7) {
        val p = position.board[r][c]
        if (p != null) {
          if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) return true
          break
        }
        r += dr
        c += dc
      }
    }
    // Orthogonal sliders (rook/queen)
    for ((dr, dc) in rookDirs) {
      var r = target.row + dr
      var c = target.col + dc
      while (r in 0..7 && c in 0..7) {
        val p = position.board[r][c]
        if (p != null) {
          if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) return true
          break
        }
        r += dr
        c += dc
      }
    }
    return false
  }

  private fun applyMoveRaw(position: ChessPosition, move: ChessMove): ChessPosition {
    val grid = MutableList(8) { r -> position.board[r].toMutableList() }
    val moving = grid[move.from.row][move.from.col] ?: return position
    grid[move.from.row][move.from.col] = null
    if (move.isEnPassant) {
      grid[move.from.row][move.to.col] = null
    }
    grid[move.to.row][move.to.col] = if (move.promotion != null) {
      moving.copy(type = move.promotion)
    } else {
      moving
    }
    if (move.isCastlingKingside) {
      val row = move.from.row
      grid[row][5] = grid[row][7]
      grid[row][7] = null
    } else if (move.isCastlingQueenside) {
      val row = move.from.row
      grid[row][3] = grid[row][0]
      grid[row][0] = null
    }
    return position.copy(board = grid.map { it.toList() })
  }

  fun applyMove(position: ChessPosition, move: ChessMove): ChessPosition {
    val moving = position.pieceAt(move.from) ?: return position
    val raw = applyMoveRaw(position, move)

    var whiteCap = position.whiteCaptured
    var blackCap = position.blackCaptured
    if (move.capturedPiece != null) {
      if (moving.color == PieceColor.WHITE) {
        whiteCap = whiteCap + move.capturedPiece
      } else {
        blackCap = blackCap + move.capturedPiece
      }
    }

    var wk = position.castling.whiteKingSide
    var wq = position.castling.whiteQueenSide
    var bk = position.castling.blackKingSide
    var bq = position.castling.blackQueenSide

    if (moving.type == PieceType.KING) {
      if (moving.color == PieceColor.WHITE) {
        wk = false; wq = false
      } else {
        bk = false; bq = false
      }
    }
    if (move.from == Square(7, 0) || move.to == Square(7, 0)) wq = false
    if (move.from == Square(7, 7) || move.to == Square(7, 7)) wk = false
    if (move.from == Square(0, 0) || move.to == Square(0, 0)) bq = false
    if (move.from == Square(0, 7) || move.to == Square(0, 7)) bk = false

    val nextEp = if (moving.type == PieceType.PAWN && abs(move.to.row - move.from.row) == 2) {
      Square((move.from.row + move.to.row) / 2, move.from.col)
    } else {
      null
    }

    val nextHalf = if (moving.type == PieceType.PAWN || move.isCapture) 0 else position.halfMoveClock + 1
    val nextFull = if (position.turn == PieceColor.BLACK) position.fullMoveNumber + 1 else position.fullMoveNumber

    val updated = raw.copy(
      turn = position.turn.opposite(),
      castling = CastlingRights(wk, wq, bk, bq),
      enPassantTarget = nextEp,
      halfMoveClock = nextHalf,
      fullMoveNumber = nextFull,
      whiteCaptured = whiteCap,
      blackCaptured = blackCap,
      lastMove = move,
    )
    val key = updated.positionKey()
    val counts = position.positionCounts.toMutableMap()
    counts[key] = (counts[key] ?: 0) + 1
    return updated.copy(positionCounts = counts)
  }

  fun evaluateStatus(position: ChessPosition): GameStatus {
    val moves = legalMoves(position)
    val inCheck = isInCheck(position, position.turn)
    if (moves.isEmpty()) {
      return if (inCheck) GameStatus.CHECKMATE else GameStatus.STALEMATE
    }
    if (position.halfMoveClock >= 100) return GameStatus.DRAW_FIFTY_MOVE
    if ((position.positionCounts[position.positionKey()] ?: 0) >= 3) return GameStatus.DRAW_REPETITION
    if (isInsufficientMaterial(position)) return GameStatus.DRAW_INSUFFICIENT
    return if (inCheck) GameStatus.CHECK else GameStatus.ACTIVE
  }

  private fun isInsufficientMaterial(position: ChessPosition): Boolean {
    val pieces = mutableListOf<Pair<Square, ChessPiece>>()
    for (r in 0..7) {
      for (c in 0..7) {
        val p = position.board[r][c] ?: continue
        if (p.type != PieceType.KING) pieces.add(Square(r, c) to p)
      }
    }
    if (pieces.isEmpty()) return true
    if (pieces.size == 1) {
      val t = pieces[0].second.type
      return t == PieceType.KNIGHT || t == PieceType.BISHOP
    }
    if (pieces.size == 2 && pieces.all { it.second.type == PieceType.BISHOP }) {
      val sq1 = pieces[0].first
      val sq2 = pieces[1].first
      return (sq1.row + sq1.col) % 2 == (sq2.row + sq2.col) % 2
    }
    return false
  }

  fun materialScore(pieces: List<ChessPiece>): Int = pieces.sumOf { it.type.value }
}
