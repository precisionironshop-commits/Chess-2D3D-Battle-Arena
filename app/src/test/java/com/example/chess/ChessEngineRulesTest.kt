package com.example.chess

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessEngineRulesTest {

  @Test
  fun pawnsNeverCaptureHorizontallyExceptEnPassant() {
    // White pawn on e5, Black pawn on d5 (NO enPassantTarget) -> d5 is NOT capturable.
    val pos = ChessPuzzles.parseFen("4k3/8/8/3pP3/8/8/8/4K3 w - - 0 1")
    val e5Moves = ChessEngine.legalMoves(pos, Square(3, 4))
    assertTrue("Expected pawn push e5e6", e5Moves.any { it.to == Square(2, 4) })
    assertFalse("Pawn must NEVER capture sideways without en passant", e5Moves.any { it.to == Square(3, 3) || it.capturedSquare == Square(3, 3) })
  }

  @Test
  fun enPassantWorksOnlyImmediatelyAndCapturesDiagonally() {
    // Start with White pawn on e5, Black pawn on d7. Black plays d7d5 -> White can capture exd6 e.p.
    val start = ChessPuzzles.parseFen("4k3/3p4/8/4P3/8/8/8/4K3 b - - 0 1")
    val d7d5 = ChessEngine.legalMoves(start, Square(1, 3)).first { it.to == Square(3, 3) }
    val afterDouble = ChessEngine.applyMove(start, d7d5)
    assertEquals(Square(2, 3), afterDouble.enPassantTarget)

    val epMove = ChessEngine.legalMoves(afterDouble, Square(3, 4)).firstOrNull { it.isEnPassant }
    assertNotNull("En passant move should be legal right after double push", epMove)
    assertEquals(Square(2, 3), epMove!!.to) // lands diagonally on d6
    assertEquals(Square(3, 3), epMove.capturedSquare) // removes pawn on d5

    val afterEp = ChessEngine.applyMove(afterDouble, epMove)
    assertNull("d5 pawn should be removed", afterEp.pieceAt(Square(3, 3)))
    assertEquals(PieceColor.WHITE, afterEp.pieceAt(Square(2, 3))?.color)
    assertEquals(1, afterEp.whiteCaptured.size)

    // If White makes a different move, en passant right expires
    val ke2 = ChessEngine.legalMoves(afterDouble, Square(7, 4)).first { it.to == Square(6, 4) }
    val afterWait = ChessEngine.applyMove(afterDouble, ke2)
    assertNull(afterWait.enPassantTarget)
    val blackWait = ChessEngine.legalMoves(afterWait, Square(0, 4)).first { it.to == Square(0, 3) }
    val backToWhite = ChessEngine.applyMove(afterWait, blackWait)
    assertFalse(ChessEngine.legalMoves(backToWhite, Square(3, 4)).any { it.isEnPassant })
  }

  @Test
  fun enPassantBlockedWhenExposingKingToHorizontalPin() {
    // Rank 5: Black Rook a5, White Pawn d5, Black Pawn e5 (just double-pushed), White King h5
    val base = ChessPuzzles.parseFen("4k3/8/8/r2Pp2K/8/8/8/8 w - - 0 1")
    val pinnedPos = base.copy(enPassantTarget = Square(2, 4))
    val legal = ChessEngine.legalMoves(pinnedPos, Square(3, 3))
    assertFalse("En passant must be illegal if it exposes king horizontally", legal.any { it.isEnPassant })
  }

  @Test
  fun castlingRulesEnforced() {
    // Legal kingside & queenside castling
    val pos = ChessPuzzles.parseFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
    val kingMoves = ChessEngine.legalMoves(pos, Square(7, 4))
    assertTrue(kingMoves.any { it.isCastlingKingside && it.to == Square(7, 6) })
    assertTrue(kingMoves.any { it.isCastlingQueenside && it.to == Square(7, 2) })

    // Cannot castle through check (f1 attacked by black rook on f8)
    val attackedThrough = ChessPuzzles.parseFen("5r2/8/8/8/8/8/8/R3K2R w KQ - 0 1")
    assertFalse(ChessEngine.legalMoves(attackedThrough, Square(7, 4)).any { it.isCastlingKingside })

    // Cannot castle out of check
    val inCheck = ChessPuzzles.parseFen("4r3/8/8/8/8/8/8/R3K2R w KQ - 0 1")
    assertFalse(ChessEngine.legalMoves(inCheck, Square(7, 4)).any { it.isCastlingKingside || it.isCastlingQueenside })

    // Capturing rook on h1 clears white kingside castling right
    val rookCapPos = ChessPuzzles.parseFen("4k2r/8/8/8/8/8/7r/R3K2R b KQ - 0 1")
    val capH1 = ChessEngine.legalMoves(rookCapPos, Square(6, 7)).first { it.to == Square(7, 7) }
    val afterCap = ChessEngine.applyMove(rookCapPos, capH1)
    assertFalse(afterCap.castling.whiteKingSide)
    assertTrue(afterCap.castling.whiteQueenSide)
  }

  @Test
  fun pawnPromotionsOfferAllFourPieces() {
    val pos = ChessPuzzles.parseFen("4k3/P7/8/8/8/8/8/4K3 w - - 0 1")
    val promos = ChessEngine.legalMoves(pos, Square(1, 0)).filter { it.to == Square(0, 0) }
    assertEquals(
      setOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT),
      promos.map { it.promotion }.toSet(),
    )
  }

  @Test
  fun stalemateAndInsufficientMaterialDetected() {
    val stalemate = ChessPuzzles.parseFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")
    assertEquals(GameStatus.STALEMATE, ChessEngine.evaluateStatus(stalemate))

    val kVsK = ChessPuzzles.parseFen("4k3/8/8/8/8/8/8/4K3 w - - 0 1")
    assertEquals(GameStatus.DRAW_INSUFFICIENT, ChessEngine.evaluateStatus(kVsK))

    val kbVsKbSame = ChessPuzzles.parseFen("4k3/8/8/8/2b5/8/4B3/4K3 w - - 0 1")
    assertEquals(GameStatus.DRAW_INSUFFICIENT, ChessEngine.evaluateStatus(kbVsKbSame))
  }

  @Test
  fun fiftyMoveDrawAndThreefoldRepetitionDetected() {
    val fifty = ChessPuzzles.parseFen("4k3/8/8/8/8/8/4R3/4K3 w - - 100 60").copy(halfMoveClock = 100)
    assertEquals(GameStatus.DRAW_FIFTY_MOVE, ChessEngine.evaluateStatus(fifty))

    val base = ChessPuzzles.parseFen("4k3/8/8/8/8/8/4R3/4K3 w - - 0 1")
    val three = base.copy(positionCounts = mapOf(base.positionKey() to 3))
    assertEquals(GameStatus.DRAW_REPETITION, ChessEngine.evaluateStatus(three))
  }

  @Test
  fun initialPositionGeneratesTwentyLegalMoves() {
    val initial = ChessEngine.initialPosition()
    assertEquals(20, ChessEngine.legalMoves(initial).size)
  }

  @Test
  fun timedAiDelayMatchesHumanPaceWithinBounds() {
    // Under 10s: exactly -1s, 0s, or +1s
    assertEquals(4000L, ChessAi.computeTimedAiDelayMs(5.0f, randomOffsetSec = -1))
    assertEquals(5000L, ChessAi.computeTimedAiDelayMs(5.0f, randomOffsetSec = 0))
    assertEquals(6000L, ChessAi.computeTimedAiDelayMs(5.0f, randomOffsetSec = 1))

    // Very fast human move floors at 0.35s so the AI turn stays readable
    assertEquals(350L, ChessAi.computeTimedAiDelayMs(0.6f, randomOffsetSec = -1))

    // 10s or longer always defaults to 10s regardless of random offset
    assertEquals(10_000L, ChessAi.computeTimedAiDelayMs(10.0f, randomOffsetSec = 1))
    assertEquals(10_000L, ChessAi.computeTimedAiDelayMs(24.5f, randomOffsetSec = -1))

    // Human playing Black before moving yet gets brief opening delay
    assertEquals(850L, ChessAi.computeTimedAiDelayMs(null))
  }

  @Test
  fun openingBookIdentifiesBothSidesAndClearsAfterFiveMoves() {
    fun history(vararg sans: String): List<MoveRecord> =
      sans.mapIndexed { idx, san ->
        MoveRecord(
          moveNumber = (idx / 2) + 1,
          color = if (idx % 2 == 0) PieceColor.WHITE else PieceColor.BLACK,
          notation = san,
        )
      }

    assertNull(OpeningBook.identify(emptyList()))

    val oneMove = OpeningBook.identify(history("e4"))
    assertEquals("King's Pawn Opening", oneMove?.white)
    assertNull(oneMove?.black)

    val sicilian = OpeningBook.identify(history("e4", "c5", "Nf3", "d6"))
    assertEquals("Open Sicilian", sicilian?.white)
    assertEquals("Sicilian (d6 Setup)", sicilian?.black)

    val qgd = OpeningBook.identify(history("d4", "d5", "c4", "e6"))
    assertEquals("Queen's Gambit", qgd?.white)
    assertEquals("Queen's Gambit Declined", qgd?.black)

    // Still shown at exactly 10 half-moves (end of move 5)
    assertNotNull(OpeningBook.identify(history("e4", "e5", "Nf3", "Nc6", "Bc4", "Bc5", "c3", "Nf6", "d3", "d6")))
    // Clears automatically once move 6 begins (11 half-moves)
    assertNull(OpeningBook.identify(history("e4", "e5", "Nf3", "Nc6", "Bc4", "Bc5", "c3", "Nf6", "d3", "d6", "O-O")))
  }
}
