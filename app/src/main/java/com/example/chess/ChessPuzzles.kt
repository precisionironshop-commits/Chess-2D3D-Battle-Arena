package com.example.chess

enum class PuzzleCategory(val label: String) {
  ALL("All"),
  MATE_1("Mate in 1"),
  MATE_2("Mate in 2"),
  MATE_3("Mate in 3"),
}

data class ChessPuzzle(
  val id: String,
  val title: String,
  val goal: String,
  val mateIn: Int,
  val fen: String,
  val solutionUci: List<String>,
  val hintText: String,
  val stepTwoHint: String? = null,
  val stepThreeHint: String? = null,
) {
  val category: PuzzleCategory
    get() = when (mateIn) {
      1 -> PuzzleCategory.MATE_1
      2 -> PuzzleCategory.MATE_2
      else -> PuzzleCategory.MATE_3
    }

  fun initialPosition(): ChessPosition = ChessPuzzles.parseFen(fen)

  fun hintForStep(stepIndex: Int): String = when {
    stepIndex >= 4 && stepThreeHint != null -> stepThreeHint
    stepIndex >= 2 && stepTwoHint != null -> stepTwoHint
    else -> hintText
  }
}

object ChessPuzzles {
  val all: List<ChessPuzzle> = listOf(
    // ── Mate in 1 (16 puzzles) ───────────────────────────────────────────────
    ChessPuzzle(
      id = "back_rank_cannon",
      title = "Back-Rank Cannon",
      goal = "Mate in 1",
      mateIn = 1,
      fen = "3r2k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1",
      solutionUci = listOf("d1d8"),
      hintText = "Black's pawns trap the King on the back rank.",
    ),
    ChessPuzzle(
      id = "scholars_whirlwind",
      title = "Scholar's Strike",
      goal = "Mate in 1",
      mateIn = 1,
      fen = "r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4",
      solutionUci = listOf("h5f7"),
      hintText = "Look for the weakest pawn right beside Black's King.",
    ),
    ChessPuzzle(
      id = "arabian_siege",
      title = "Arabian Siege",
      goal = "Mate in 1",
      mateIn = 1,
      fen = "6rk/R6p/5N2/8/8/8/8/2K5 w - - 0 1",
      solutionUci = listOf("a7h7"),
      hintText = "Team up your Rook and Knight to corner the King.",
    ),
    ChessPuzzle(
      id = "double_lock_smite",
      title = "Corner Battery",
      goal = "Mate in 1",
      mateIn = 1,
      fen = "5rkr/6pp/6R1/8/8/8/1B6/6K1 w - - 0 1",
      solutionUci = listOf("g6g7"),
      hintText = "Follow your Bishop's long diagonal toward Black's King.",
    ),
    ChessPuzzle(
      id = "fools_mirror",
      title = "Fool's Mirror",
      goal = "Mate in 1",
      mateIn = 1,
      fen = "rnbqkbnr/pppp2pp/8/4pp2/6P1/5P2/PPPPP2P/RNBQKBNR b KQkq - 0 2",
      solutionUci = listOf("d8h4"),
      hintText = "White left a wide-open diagonal straight to their King.",
    ),
    ChessPuzzle(
      id = "epaulette_check",
      title = "Epaulette Guard",
      goal = "Mate in 1",
      mateIn = 1,
      fen = "3rkr2/8/8/8/8/4Q3/8/4K3 w - - 0 1",
      solutionUci = listOf("e3e6"),
      hintText = "Two Rooks act like shoulder guards blocking the King's side escapes.",
    ),
    ChessPuzzle(
      id = "swallow_tail",
      title = "Swallow's Tail",
      goal = "Mate in 1",
      mateIn = 1,
      fen = "8/8/3p1p2/4k3/8/5P2/2Q5/6K1 w - - 0 1",
      solutionUci = listOf("c2e4"),
      hintText = "Your Queen can seal the King between its own pawns.",
    ),
    ChessPuzzle(
      id = "lolli_kiss",
      title = "Pawn Crown Kiss",
      goal = "Mate in 1",
      mateIn = 1,
      fen = "5rk1/7p/5P1Q/8/8/8/8/6K1 w - - 0 1",
      solutionUci = listOf("h6g7"),
      hintText = "Push your Queen straight to the pawn-guarded square beside Black's King.",
    ),
    ChessPuzzle(
      id = "smothered_solo",
      title = "Corner Smother",
      goal = "Mate in 1",
      mateIn = 1,
      fen = "6rk/6pp/8/4N3/8/8/8/6K1 w - - 0 1",
      solutionUci = listOf("e5f7"),
      hintText = "Black's own pieces block every square around the King.",
    ),
    ChessPuzzle(
      id = "opera_finish",
      title = "Opera Finish",
      goal = "Mate in 1",
      mateIn = 1,
      fen = "4kb2/3p1p2/8/6B1/8/8/R7/6K1 w - - 0 1",
      solutionUci = listOf("a2a8"),
      hintText = "Your Bishop guards a long slice of the board while your Rook rises.",
    ),
    ChessPuzzle(
      id = "twin_rook_wall",
      title = "Twin Rook Wall",
      goal = "Mate in 1",
      mateIn = 1,
      fen = "5k2/R7/8/8/8/8/1R6/6K1 w - - 0 1",
      solutionUci = listOf("b2b8"),
      hintText = "One Rook holds the 7th rank; the other climbs to finish.",
    ),
    ChessPuzzle(
      id = "bishop_criss_cross",
      title = "Crisscross Bishops",
      goal = "Mate in 1",
      mateIn = 1,
      fen = "7k/8/6K1/8/1BB5/8/8/8 w - - 0 1",
      solutionUci = listOf("b4c3"),
      hintText = "Slide your dark-squared Bishop onto the long corner diagonal.",
    ),
    ChessPuzzle(
      id = "queen_box_finish",
      title = "Royal Box",
      goal = "Mate in 1",
      mateIn = 1,
      fen = "7k/5K2/8/8/8/6Q1/8/8 w - - 0 1",
      solutionUci = listOf("g3g7"),
      hintText = "Use your King as a sturdy shield right behind the winning move.",
    ),
    ChessPuzzle(
      id = "pawn_giant_mate",
      title = "Pawn's Decree",
      goal = "Mate in 1",
      mateIn = 1,
      fen = "5bkr/R4r1p/4N1P1/8/8/8/8/6K1 w - - 0 1",
      solutionUci = listOf("g6f7"),
      hintText = "Even the smallest soldier can topple a Rook with backup.",
    ),
    ChessPuzzle(
      id = "corridor_knight_rook",
      title = "Iron Corridor",
      goal = "Mate in 1",
      mateIn = 1,
      fen = "7k/6pp/5N2/8/8/8/8/R5K1 w - - 0 1",
      solutionUci = listOf("a1a8"),
      hintText = "Your Knight guards the King's only escape off the back rank.",
    ),
    ChessPuzzle(
      id = "diagonal_pin_mate",
      title = "G-File Guillotine",
      goal = "Mate in 1",
      mateIn = 1,
      fen = "5rk1/5ppp/7Q/8/8/8/8/6RK w - - 0 1",
      solutionUci = listOf("h6g7"),
      hintText = "Your Rook locks the g-file so Black's pawn can't stop the final kiss.",
    ),

    // ── Mate in 2 (10 puzzles) ───────────────────────────────────────────────
    ChessPuzzle(
      id = "smothered_trap",
      title = "Smothered Trap",
      goal = "Mate in 2",
      mateIn = 2,
      fen = "5r1k/6pp/7N/3Q4/8/8/8/6K1 w - - 0 1",
      solutionUci = listOf("d5g8", "f8g8", "h6f7"),
      hintText = "Consider a bold sacrifice that crowds Black's King.",
      stepTwoHint = "The King is boxed in — finish with a leap they can't capture.",
    ),
    ChessPuzzle(
      id = "royal_battery",
      title = "Royal Battery",
      goal = "Mate in 2",
      mateIn = 2,
      fen = "6k1/R4p1p/8/5Q2/8/8/5PPP/6K1 w - - 0 1",
      solutionUci = listOf("f5f7", "g8h8", "f7h7"),
      hintText = "Use your Rook on the 7th rank to back up a forcing check.",
      stepTwoHint = "Keep your Queen protected and close off the corner.",
    ),
    ChessPuzzle(
      id = "anastasia_echo",
      title = "Anastasia's Echo",
      goal = "Mate in 2",
      mateIn = 2,
      fen = "7k/4N1pp/8/7Q/8/R7/8/6K1 w - - 0 1",
      solutionUci = listOf("h5h7", "h8h7", "a3h3"),
      hintText = "Sacrifice your Queen to drag the King straight into the open h-file.",
      stepTwoHint = "Swing your Rook to the edge to seal every escape.",
    ),
    ChessPuzzle(
      id = "greek_gift_echo",
      title = "Tower Sacrifice",
      goal = "Mate in 2",
      mateIn = 2,
      fen = "r5k1/5ppp/8/8/8/3Q3P/5PP1/3R2K1 w - - 0 1",
      solutionUci = listOf("d3d8", "a8d8", "d1d8"),
      hintText = "Force the defender away with a daring back-rank offer.",
      stepTwoHint = "Finish with the piece that survived on the back rank.",
    ),
    ChessPuzzle(
      id = "ladder_rook_queen",
      title = "H-File Hammer",
      goal = "Mate in 2",
      mateIn = 2,
      fen = "6rk/5ppp/8/5P2/8/5Q2/8/7R w - - 0 1",
      solutionUci = listOf("h1h7", "h8h7", "f3h5"),
      hintText = "Smash open the edge pawn with your Rook to expose the King.",
      stepTwoHint = "Slide your Queen onto the open h-file; your pawn guards the escape.",
    ),
    ChessPuzzle(
      id = "back_rank_deflect",
      title = "Rook Decoy",
      goal = "Mate in 2",
      mateIn = 2,
      fen = "r5k1/5ppp/8/8/8/7P/3R1PP1/3R2K1 w - - 0 1",
      solutionUci = listOf("d2d8", "a8d8", "d1d8"),
      hintText = "Pull the defending Rook out of position with a bold offer.",
      stepTwoHint = "Recapture on the back rank to lock the King behind its pawns.",
    ),
    ChessPuzzle(
      id = "queen_knight_corner",
      title = "Corner Pincer",
      goal = "Mate in 2",
      mateIn = 2,
      fen = "6rk/6pp/8/8/5N2/5Q2/8/6K1 w - - 0 1",
      solutionUci = listOf("f4g6", "h7g6", "f3h3"),
      hintText = "Sacrifice your Knight right beside the corner to rip open the h-file.",
      stepTwoHint = "Swing your Queen onto the open edge file for checkmate.",
    ),
    ChessPuzzle(
      id = "bishop_rook_squeeze",
      title = "Bastion Squeeze",
      goal = "Mate in 2",
      mateIn = 2,
      fen = "5r1k/5ppp/8/8/8/8/1B4R1/6K1 w - - 0 1",
      solutionUci = listOf("b2g7", "h8g8", "g7f6"),
      hintText = "Capture the shield pawn with your Bishop to line up a hidden check.",
      stepTwoHint = "Pull your Bishop back one square to unleash the Rook and guard the corner.",
    ),
    ChessPuzzle(
      id = "twin_heavy_clamp",
      title = "Back-Rank Squeeze",
      goal = "Mate in 2",
      mateIn = 2,
      fen = "r5k1/5ppp/8/8/8/4R2P/5PP1/4Q1K1 w - - 0 1",
      solutionUci = listOf("e3e8", "a8e8", "e1e8"),
      hintText = "Offer your Rook on the back rank to deflect Black's guard.",
      stepTwoHint = "Bring your Queen straight up the open file to finish.",
    ),
    ChessPuzzle(
      id = "knight_fork_mate",
      title = "Knight's Lure",
      goal = "Mate in 2",
      mateIn = 2,
      fen = "5rk1/5ppp/8/5N2/8/7Q/8/6KR w - - 0 1",
      solutionUci = listOf("f5e7", "g8h8", "h3h7"),
      hintText = "Check with your Knight to herd the King straight into the corner.",
      stepTwoHint = "Strike the corner pawn with your Queen backed by the Rook.",
    ),

    // ── Mate in 3 (4 puzzles) ────────────────────────────────────────────────
    ChessPuzzle(
      id = "philidor_classic",
      title = "Philidor's Legacy",
      goal = "Mate in 3",
      mateIn = 3,
      fen = "5rk1/5Npp/8/8/8/1Q6/8/6K1 w - - 0 1",
      solutionUci = listOf("f7h6", "g8h8", "b3g8", "f8g8", "h6f7"),
      hintText = "Unleash a double check with your Knight and Queen.",
      stepTwoHint = "Sacrifice your Queen on the corner square so Black's Rook blocks the King.",
      stepThreeHint = "Leap your Knight back to deliver a smothered checkmate.",
    ),
    ChessPuzzle(
      id = "staircase_march",
      title = "Triple Hammer",
      goal = "Mate in 3",
      mateIn = 3,
      fen = "r1r3k1/5ppp/8/8/8/3Q3P/3R1PP1/3R2K1 w - - 0 1",
      solutionUci = listOf("d3d8", "c8d8", "d2d8", "a8d8", "d1d8"),
      hintText = "Start tearing down Black's back-rank defenders with a bold Queen offer.",
      stepTwoHint = "Keep sacrificing down the open file — force the second Rook in.",
      stepThreeHint = "Drop the final Rook onto the back rank.",
    ),
    ChessPuzzle(
      id = "corner_ladder_3",
      title = "Corner Cascade",
      goal = "Mate in 3",
      mateIn = 3,
      fen = "5rk1/5ppp/8/5N1Q/8/R7/8/6K1 w - - 0 1",
      solutionUci = listOf("f5e7", "g8h8", "h5h7", "h8h7", "a3h3"),
      hintText = "Herd the King into the corner with a forcing Knight check.",
      stepTwoHint = "Offer your Queen on the edge to drag the King onto the open h-file.",
      stepThreeHint = "Swing your Rook to the edge for checkmate.",
    ),
    ChessPuzzle(
      id = "shadow_smother_3",
      title = "Windmill Guillotine",
      goal = "Mate in 3",
      mateIn = 3,
      fen = "5rk1/5ppp/8/5N2/8/8/1B4R1/6K1 w - - 0 1",
      solutionUci = listOf("g2g7", "g8h8", "g7f7", "h8g8", "f5h6"),
      hintText = "Clear the g-file with a forcing Rook capture defended by your Knight.",
      stepTwoHint = "Swing the Rook off the g-file to unleash your Bishop's long diagonal.",
      stepThreeHint = "Leap your Knight to guard the Rook and trap the King on the edge.",
    ),
  )

  fun parseFen(fen: String): ChessPosition {
    val parts = fen.trim().split(" ")
    val rows = parts[0].split("/")
    var id = 1
    val board = List(8) { r ->
      val rowStr = rows[r]
      val list = MutableList<ChessPiece?>(8) { null }
      var col = 0
      for (ch in rowStr) {
        if (ch.isDigit()) {
          col += ch.digitToInt()
        } else if (col in 0..7) {
          val color = if (ch.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
          val type = when (ch.lowercaseChar()) {
            'p' -> PieceType.PAWN
            'n' -> PieceType.KNIGHT
            'b' -> PieceType.BISHOP
            'r' -> PieceType.ROOK
            'q' -> PieceType.QUEEN
            'k' -> PieceType.KING
            else -> PieceType.PAWN
          }
          list[col] = ChessPiece(id++, color, type)
          col++
        }
      }
      list.toList()
    }
    val turn = if (parts.getOrNull(1) == "b") PieceColor.BLACK else PieceColor.WHITE
    val castlingStr = parts.getOrNull(2) ?: "-"
    val castling = CastlingRights(
      whiteKingSide = 'K' in castlingStr,
      whiteQueenSide = 'Q' in castlingStr,
      blackKingSide = 'k' in castlingStr,
      blackQueenSide = 'q' in castlingStr,
    )
    val base = ChessPosition(
      board = board,
      turn = turn,
      castling = castling,
      fullMoveNumber = parts.getOrNull(5)?.toIntOrNull() ?: 1,
    )
    return base.copy(positionCounts = mapOf(base.positionKey() to 1))
  }
}
