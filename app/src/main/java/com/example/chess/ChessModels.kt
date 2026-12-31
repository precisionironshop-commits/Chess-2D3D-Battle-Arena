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
  val styleTag: String,
  val glyph: String,
) {
  SQUIRE("Novice", 1, "Bram", "Aggressive · hunts captures", "♟"),
  KNIGHT("Easy", 2, "Alden", "Balanced · guards the center", "♞"),
  BISHOP("Medium", 2, "Isolde", "Positional · sharp diagonals", "♝"),
  MASTER("Hard", 3, "Vaelor", "Tactician · deep search", "♚"),
}

enum class MilitaryRank(
  val tier: Int,
  val roman: String,
  val title: String,
  val requirement: String,
) {
  RECRUIT(1, "I", "Recruit", "Starting rank"),
  FOOTMAN(2, "II", "Footman", "Win 1 game vs AI"),
  MAN_AT_ARMS(3, "III", "Man-at-Arms", "Beat Easy (Alden)"),
  SQUIRE(4, "IV", "Squire", "Beat Easy 2× or Medium"),
  KNIGHT(5, "V", "Knight", "Beat Medium (Isolde) 2×"),
  CAPTAIN(6, "VI", "Captain", "Beat Hard (Vaelor) once"),
  LORD_COMMANDER(7, "VII", "Lord Commander", "Beat Hard 2× in a row"),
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

enum class BoardTheme(
  val label: String,
  val requiredRank: MilitaryRank? = null,
) {
  CLASSIC("Maple & Walnut"),
  NORDIC("Oak & Slate"),
  OBSIDIAN("Marble & Obsidian"),
  CRIMSON_BONE("Crimson & Bone", MilitaryRank.MAN_AT_ARMS),
  JADE_STEEL("Jade & Steel", MilitaryRank.KNIGHT),
  ROYAL_LAPIS("Royal Gold & Lapis", MilitaryRank.LORD_COMMANDER);

  fun isUnlockedFor(rank: MilitaryRank): Boolean =
    requiredRank == null || rank.tier >= requiredRank.tier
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
  val hardWinStreak: Int = 0,
  val bestHardWinStreak: Int = 0,
  val puzzleStreak: Int = 0,
  val bestPuzzleStreak: Int = 0,
  val passPlayGames: Int = 0,
  val capturesByPiece: Map<PieceType, Int> = emptyMap(),
) {
  val totalWins: Int get() = winsSquire + winsKnight + winsBishop + winsMaster
  val totalCaptures: Int get() = capturesByPiece.values.sum()

  val currentRank: MilitaryRank
    get() = when {
      bestHardWinStreak >= 2 -> MilitaryRank.LORD_COMMANDER
      winsMaster >= 1 -> MilitaryRank.CAPTAIN
      winsBishop >= 2 -> MilitaryRank.KNIGHT
      winsBishop >= 1 || winsKnight >= 2 -> MilitaryRank.SQUIRE
      winsKnight >= 1 -> MilitaryRank.MAN_AT_ARMS
      totalWins >= 1 -> MilitaryRank.FOOTMAN
      else -> MilitaryRank.RECRUIT
    }

  fun nextRankHint(): String = when (currentRank) {
    MilitaryRank.RECRUIT -> "Next: Footman · Win 1 game vs AI"
    MilitaryRank.FOOTMAN -> "Next: Man-at-Arms · Beat Easy (Alden)"
    MilitaryRank.MAN_AT_ARMS -> "Next: Squire · Easy ${winsKnight}/2 or beat Medium"
    MilitaryRank.SQUIRE -> "Next: Knight · Medium ${winsBishop}/2"
    MilitaryRank.KNIGHT -> "Next: Captain · Beat Hard (Vaelor) once"
    MilitaryRank.CAPTAIN -> "Next: Lord Commander · Hard streak ${hardWinStreak}/2"
    MilitaryRank.LORD_COMMANDER -> "Highest rank achieved"
  }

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
