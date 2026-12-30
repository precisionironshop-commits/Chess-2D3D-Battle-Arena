package com.example.chess

enum class PieceColor {
  WHITE,
  BLACK;

  fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(
  val value: Int,
  val glyph: String,
  val battleTitle: String,
  val altBattleTitle: String,
  val displayName: String,
) {
  PAWN(1, "♟", "BARBARIAN HAMMER!", "SHIELD BASH TOSS!", "Pawn"),
  KNIGHT(3, "♞", "LANCE JOUST!", "WARHORSE SLAM!", "Knight"),
  BISHOP(3, "♝", "LIGHTNING SMITE!", "SUNBURST PILLAR!", "Bishop"),
  ROOK(5, "♜", "SIEGE CANNON!", "IRON RAM CHARGE!", "Rook"),
  QUEEN(9, "♛", "BLADE WHIRLWIND!", "TWIN-EDGE CRESCENT!", "Queen"),
  KING(100, "♚", "ROYAL EXECUTION!", "CROWN SHOCKWAVE!", "King"),
}

data class ChessPiece(
  val id: Int,
  val color: PieceColor,
  val type: PieceType,
)

data class Square(val row: Int, val col: Int) {
  val isValid: Boolean get() = row in 0..7 && col in 0..7

  fun algebraic(): String {
    val file = ('a' + col)
    val rank = 8 - row
    return "$file$rank"
  }
}

data class ChessMove(
  val from: Square,
  val to: Square,
  val promotion: PieceType? = null,
  val isEnPassant: Boolean = false,
  val isCastlingKingside: Boolean = false,
  val isCastlingQueenside: Boolean = false,
  val capturedPiece: ChessPiece? = null,
  val capturedSquare: Square? = null,
) {
  val isCapture: Boolean get() = capturedPiece != null
}

enum class GameMode(val label: String) {
  VS_AI("vs AI"),
  PASS_AND_PLAY("Pass & Play"),
  PUZZLE("Puzzle"),
}

enum class TimeControl(val label: String, val initialSeconds: Int, val incrementSeconds: Int) {
  UNTIMED("Untimed", 0, 0),
  BLITZ_3_2("Blitz 3+2", 180, 2),
  RAPID_10_0("Rapid 10+0", 600, 0),
}

enum class AiDifficulty(
  val label: String,
  val depth: Int,
  val opponentName: String,
  val elo: Int,
  val styleTag: String,
  val glyph: String,
) {
  SQUIRE("Squire", 1, "Bram", 850, "Aggressive · hunts captures", "♟"),
  KNIGHT("Knight", 2, "Alden", 1150, "Balanced · guards the center", "♞"),
  BISHOP("Bishop", 2, "Isolde", 1400, "Positional · sharp diagonals", "♝"),
  MASTER("Master", 3, "Vaelor", 1650, "Tactician · deep search", "♚"),
}

enum class GameStatus {
  ACTIVE,
  CHECK,
  CHECKMATE,
  STALEMATE,
  DRAW_INSUFFICIENT,
  DRAW_FIFTY_MOVE,
  DRAW_REPETITION,
  TIMEOUT,
  RESIGNED,
}

enum class BoardTheme(val label: String) {
  CLASSIC("Maple & Walnut"),
  NORDIC("Oak & Slate"),
  OBSIDIAN("Marble & Obsidian"),
}

enum class TabletopArena(val label: String, val subtitle: String) {
  TAVERN("Tavern Hearth", "Oak table & crackling fireplace"),
  COURTYARD("Castle Courtyard", "Stone walls & evening sky"),
  LIBRARY("Old Wood Library", "Mahogany shelves & warm study glow"),
}

enum class BattleSpeed(val label: String, val durationMultiplier: Float) {
  OFF("Off", 0f),
  QUICK("Quick", 0.58f),
  NORMAL("Normal", 1.0f),
  SLOW_MO("Slow-Mo", 1.85f),
}

data class TurningPoint(
  val halfMoveIndex: Int,
  val moveNumber: Int,
  val color: PieceColor,
  val notation: String,
  val swingCp: Int,
) {
  val swingPawnsLabel: String
    get() = "%+.1f".format(-swingCp / 100f)
}

enum class MoveQuality(val symbol: String, val label: String) {
  BEST("★", "Best"),
  EXCELLENT("!", "Great"),
  GOOD("", "Good"),
  INACCURACY("?!", "Inacc."),
  MISTAKE("?", "Mist."),
  BLUNDER("??", "Blund."),
}

data class MatchReviewSummary(
  val whiteAccuracy: Float,
  val blackAccuracy: Float,
  val moveQualities: List<MoveQuality>,
  val whiteBest: Int,
  val whiteInaccuracies: Int,
  val whiteMistakes: Int,
  val whiteBlunders: Int,
  val blackBest: Int,
  val blackInaccuracies: Int,
  val blackMistakes: Int,
  val blackBlunders: Int,
)

data class GameStats(
  val winsSquire: Int = 0,
  val winsKnight: Int = 0,
  val winsBishop: Int = 0,
  val winsMaster: Int = 0,
  val lossesAi: Int = 0,
  val drawsAi: Int = 0,
  val playerRating: Int = 800,
  val peakRating: Int = 800,
  val puzzleStreak: Int = 0,
  val bestPuzzleStreak: Int = 0,
  val passPlayGames: Int = 0,
  val capturesByPiece: Map<PieceType, Int> = emptyMap(),
) {
  val totalWins: Int get() = winsSquire + winsKnight + winsBishop + winsMaster
  val ratedGamesPlayed: Int get() = totalWins + lossesAi + drawsAi
  val totalCaptures: Int get() = capturesByPiece.values.sum()

  fun winsAgainst(diff: AiDifficulty): Int = when (diff) {
    AiDifficulty.SQUIRE -> winsSquire
    AiDifficulty.KNIGHT -> winsKnight
    AiDifficulty.BISHOP -> winsBishop
    AiDifficulty.MASTER -> winsMaster
  }
}

data class MoveRecord(
  val moveNumber: Int,
  val color: PieceColor,
  val notation: String,
)

data class CastlingRights(
  val whiteKingSide: Boolean = true,
  val whiteQueenSide: Boolean = true,
  val blackKingSide: Boolean = true,
  val blackQueenSide: Boolean = true,
)

data class ChessPosition(
  val board: List<List<ChessPiece?>>,
  val turn: PieceColor = PieceColor.WHITE,
  val castling: CastlingRights = CastlingRights(),
  val enPassantTarget: Square? = null,
  val halfMoveClock: Int = 0,
  val fullMoveNumber: Int = 1,
  val whiteCaptured: List<ChessPiece> = emptyList(),
  val blackCaptured: List<ChessPiece> = emptyList(),
  val lastMove: ChessMove? = null,
  val positionCounts: Map<String, Int> = emptyMap(),
) {
  fun pieceAt(sq: Square): ChessPiece? = if (sq.isValid) board[sq.row][sq.col] else null

  fun positionKey(): String {
    val sb = StringBuilder(80)
    for (r in 0..7) {
      for (c in 0..7) {
        val p = board[r][c]
        if (p == null) {
          sb.append('.')
        } else {
          val ch = when (p.type) {
            PieceType.PAWN -> 'p'
            PieceType.KNIGHT -> 'n'
            PieceType.BISHOP -> 'b'
            PieceType.ROOK -> 'r'
            PieceType.QUEEN -> 'q'
            PieceType.KING -> 'k'
          }
          sb.append(if (p.color == PieceColor.WHITE) ch.uppercaseChar() else ch)
        }
      }
    }
    sb.append(if (turn == PieceColor.WHITE) 'W' else 'B')
    if (castling.whiteKingSide) sb.append('K')
    if (castling.whiteQueenSide) sb.append('Q')
    if (castling.blackKingSide) sb.append('k')
    if (castling.blackQueenSide) sb.append('q')
    enPassantTarget?.let { sb.append(it.algebraic()) }
    return sb.toString()
  }
}
