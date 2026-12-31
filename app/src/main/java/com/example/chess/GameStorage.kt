package com.example.chess

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SavedMatch(
  val position: ChessPosition,
  val moveHistory: List<MoveRecord>,
  val mode: GameMode,
  val humanColor: PieceColor,
  val difficulty: AiDifficulty,
  val boardFlipped: Boolean,
  val timeControl: TimeControl = TimeControl.UNTIMED,
  val whiteTimeSec: Float = 0f,
  val blackTimeSec: Float = 0f,
)

class GameStorage(context: Context) {
  private val prefs = context.applicationContext.getSharedPreferences("timber_battle_prefs", Context.MODE_PRIVATE)

  fun loadTheme(): BoardTheme {
    val name = prefs.getString(KEY_THEME, BoardTheme.CLASSIC.name) ?: BoardTheme.CLASSIC.name
    return BoardTheme.entries.firstOrNull { it.name == name } ?: BoardTheme.CLASSIC
  }

  fun saveTheme(theme: BoardTheme) {
    prefs.edit().putString(KEY_THEME, theme.name).apply()
  }

  fun loadArena(): TabletopArena {
    val name = prefs.getString(KEY_ARENA, TabletopArena.TAVERN.name) ?: TabletopArena.TAVERN.name
    return TabletopArena.entries.firstOrNull { it.name == name } ?: TabletopArena.TAVERN
  }

  fun saveArena(arena: TabletopArena) {
    prefs.edit().putString(KEY_ARENA, arena.name).apply()
  }

  fun loadBattleSpeed(): BattleSpeed {
    val name = prefs.getString(KEY_SPEED, BattleSpeed.NORMAL.name) ?: BattleSpeed.NORMAL.name
    return BattleSpeed.entries.firstOrNull { it.name == name } ?: BattleSpeed.NORMAL
  }

  fun saveBattleSpeed(speed: BattleSpeed) {
    prefs.edit().putString(KEY_SPEED, speed.name).apply()
  }

  fun loadSoundEnabled(): Boolean = prefs.getBoolean(KEY_SOUND, true)

  fun saveSoundEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_SOUND, enabled).apply()
  }

  fun loadHapticsEnabled(): Boolean = prefs.getBoolean(KEY_HAPTICS, true)

  fun saveHapticsEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_HAPTICS, enabled).apply()
  }

  fun loadBrightness(): Float = prefs.getFloat(KEY_BRIGHTNESS, 1.12f).coerceIn(0.55f, 1.85f)

  fun saveBrightness(value: Float) {
    prefs.edit().putFloat(KEY_BRIGHTNESS, value.coerceIn(0.55f, 1.85f)).apply()
  }

  fun loadLightWarmth(): Float = prefs.getFloat(KEY_WARMTH, 0.15f).coerceIn(-1f, 1f)

  fun saveLightWarmth(value: Float) {
    prefs.edit().putFloat(KEY_WARMTH, value.coerceIn(-1f, 1f)).apply()
  }

  fun loadTopDownLocked(): Boolean = prefs.getBoolean(KEY_TOP_DOWN_LOCKED, false)

  fun saveTopDownLocked(locked: Boolean) {
    prefs.edit().putBoolean(KEY_TOP_DOWN_LOCKED, locked).apply()
  }

  fun loadAutoFlipPassPlay(): Boolean = prefs.getBoolean(KEY_AUTO_FLIP_PP, false)

  fun saveAutoFlipPassPlay(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_AUTO_FLIP_PP, enabled).apply()
  }

  fun loadSolvedPuzzles(): Set<String> = prefs.getStringSet(KEY_SOLVED_PUZZLES, emptySet())?.toSet() ?: emptySet()

  fun saveSolvedPuzzles(ids: Set<String>) {
    prefs.edit().putStringSet(KEY_SOLVED_PUZZLES, ids.toSet()).apply()
  }

  fun loadStats(): GameStats {
    val raw = prefs.getString(KEY_STATS, null) ?: return GameStats()
    return try {
      val obj = JSONObject(raw)
      val capObj = obj.optJSONObject("captures") ?: JSONObject()
      val capMap = mutableMapOf<PieceType, Int>()
      for (t in PieceType.entries) {
        val v = capObj.optInt(t.name, 0)
        if (v > 0) capMap[t] = v
      }
      val streak = obj.optInt("hardWinStreak", 0).coerceAtLeast(0)
      val bestStreak = obj.optInt("bestHardWinStreak", streak).coerceAtLeast(streak)
      GameStats(
        winsSquire = obj.optInt("winsSquire", 0),
        winsKnight = obj.optInt("winsKnight", 0),
        winsBishop = obj.optInt("winsBishop", 0),
        winsMaster = obj.optInt("winsMaster", 0),
        lossesAi = obj.optInt("lossesAi", 0),
        drawsAi = obj.optInt("drawsAi", 0),
        hardWinStreak = streak,
        bestHardWinStreak = bestStreak,
        puzzleStreak = obj.optInt("puzzleStreak", 0),
        bestPuzzleStreak = obj.optInt("bestPuzzleStreak", 0),
        passPlayGames = obj.optInt("passPlayGames", 0),
        capturesByPiece = capMap,
      )
    } catch (_: Throwable) {
      GameStats()
    }
  }

  fun saveStats(stats: GameStats) {
    val capObj = JSONObject()
    stats.capturesByPiece.forEach { (type, count) ->
      capObj.put(type.name, count)
    }
    val obj = JSONObject().apply {
      put("winsSquire", stats.winsSquire)
      put("winsKnight", stats.winsKnight)
      put("winsBishop", stats.winsBishop)
      put("winsMaster", stats.winsMaster)
      put("lossesAi", stats.lossesAi)
      put("drawsAi", stats.drawsAi)
      put("hardWinStreak", stats.hardWinStreak)
      put("bestHardWinStreak", maxOf(stats.bestHardWinStreak, stats.hardWinStreak))
      put("puzzleStreak", stats.puzzleStreak)
      put("bestPuzzleStreak", stats.bestPuzzleStreak)
      put("passPlayGames", stats.passPlayGames)
      put("captures", capObj)
    }
    prefs.edit().putString(KEY_STATS, obj.toString()).apply()
  }

  fun resetStats() {
    prefs.edit().remove(KEY_STATS).apply()
  }

  fun clearSavedMatch() {
    prefs.edit().remove(KEY_MATCH).apply()
  }

  fun saveMatch(match: SavedMatch) {
    try {
      val pos = match.position
      val boardArr = JSONArray()
      for (r in 0..7) {
        val rowArr = JSONArray()
        for (c in 0..7) {
          val p = pos.board[r][c]
          if (p == null) {
            rowArr.put(JSONObject.NULL)
          } else {
            rowArr.put(
              JSONObject().apply {
                put("id", p.id)
                put("c", p.color.name)
                put("t", p.type.name)
              }
            )
          }
        }
        boardArr.put(rowArr)
      }
      val histArr = JSONArray()
      for (rec in match.moveHistory) {
        histArr.put(
          JSONObject().apply {
            put("n", rec.moveNumber)
            put("c", rec.color.name)
            put("s", rec.notation)
          }
        )
      }
      val obj = JSONObject().apply {
        put("board", boardArr)
        put("turn", pos.turn.name)
        put("wk", pos.castling.whiteKingSide)
        put("wq", pos.castling.whiteQueenSide)
        put("bk", pos.castling.blackKingSide)
        put("bq", pos.castling.blackQueenSide)
        pos.enPassantTarget?.let {
          put("epR", it.row)
          put("epC", it.col)
        }
        put("half", pos.halfMoveClock)
        put("full", pos.fullMoveNumber)
        put("wCap", serializePieces(pos.whiteCaptured))
        put("bCap", serializePieces(pos.blackCaptured))
        pos.lastMove?.let {
          put("lmFR", it.from.row)
          put("lmFC", it.from.col)
          put("lmTR", it.to.row)
          put("lmTC", it.to.col)
        }
        put("hist", histArr)
        put("mode", match.mode.name)
        put("human", match.humanColor.name)
        put("diff", match.difficulty.name)
        put("flip", match.boardFlipped)
        put("tc", match.timeControl.name)
        put("wt", match.whiteTimeSec.toDouble())
        put("bt", match.blackTimeSec.toDouble())
      }
      prefs.edit().putString(KEY_MATCH, obj.toString()).apply()
    } catch (_: Throwable) {
      // Ignore serialization failures gracefully
    }
  }

  fun loadMatch(): SavedMatch? {
    val raw = prefs.getString(KEY_MATCH, null) ?: return null
    return try {
      val obj = JSONObject(raw)
      val boardArr = obj.getJSONArray("board")
      val board = List(8) { r ->
        val rowArr = boardArr.getJSONArray(r)
        List(8) { c ->
          if (rowArr.isNull(c)) null
          else {
            val pObj = rowArr.getJSONObject(c)
            ChessPiece(
              id = pObj.getInt("id"),
              color = PieceColor.valueOf(pObj.getString("c")),
              type = PieceType.valueOf(pObj.getString("t")),
            )
          }
        }
      }
      val ep = if (obj.has("epR") && obj.has("epC")) Square(obj.getInt("epR"), obj.getInt("epC")) else null
      val lastMove = if (obj.has("lmFR")) {
        ChessMove(
          from = Square(obj.getInt("lmFR"), obj.getInt("lmFC")),
          to = Square(obj.getInt("lmTR"), obj.getInt("lmTC")),
        )
      } else null
      val posBase = ChessPosition(
        board = board,
        turn = PieceColor.valueOf(obj.getString("turn")),
        castling = CastlingRights(
          whiteKingSide = obj.optBoolean("wk", false),
          whiteQueenSide = obj.optBoolean("wq", false),
          blackKingSide = obj.optBoolean("bk", false),
          blackQueenSide = obj.optBoolean("bq", false),
        ),
        enPassantTarget = ep,
        halfMoveClock = obj.optInt("half", 0),
        fullMoveNumber = obj.optInt("full", 1),
        whiteCaptured = deserializePieces(obj.optJSONArray("wCap")),
        blackCaptured = deserializePieces(obj.optJSONArray("bCap")),
        lastMove = lastMove,
      )
      val pos = posBase.copy(positionCounts = mapOf(posBase.positionKey() to 1))
      val histArr = obj.optJSONArray("hist") ?: JSONArray()
      val history = List(histArr.length()) { i ->
        val h = histArr.getJSONObject(i)
        MoveRecord(
          moveNumber = h.getInt("n"),
          color = PieceColor.valueOf(h.getString("c")),
          notation = h.getString("s"),
        )
      }
      val tcName = obj.optString("tc", TimeControl.UNTIMED.name)
      val tc = TimeControl.entries.firstOrNull { it.name == tcName } ?: TimeControl.UNTIMED
      val modeName = obj.optString("mode", GameMode.VS_AI.name)
      val mode = GameMode.entries.firstOrNull { it.name == modeName }?.takeIf { it != GameMode.PUZZLE } ?: GameMode.VS_AI
      SavedMatch(
        position = pos,
        moveHistory = history,
        mode = mode,
        humanColor = PieceColor.entries.firstOrNull { it.name == obj.optString("human", PieceColor.WHITE.name) } ?: PieceColor.WHITE,
        difficulty = AiDifficulty.entries.firstOrNull { it.name == obj.optString("diff", AiDifficulty.SQUIRE.name) } ?: AiDifficulty.SQUIRE,
        boardFlipped = obj.optBoolean("flip", false),
        timeControl = tc,
        whiteTimeSec = obj.optDouble("wt", tc.initialSeconds.toDouble()).toFloat(),
        blackTimeSec = obj.optDouble("bt", tc.initialSeconds.toDouble()).toFloat(),
      )
    } catch (_: Throwable) {
      null
    }
  }

  private fun serializePieces(list: List<ChessPiece>): JSONArray {
    val arr = JSONArray()
    for (p in list) {
      arr.put(JSONObject().apply {
        put("id", p.id)
        put("c", p.color.name)
        put("t", p.type.name)
      })
    }
    return arr
  }

  private fun deserializePieces(arr: JSONArray?): List<ChessPiece> {
    if (arr == null) return emptyList()
    return List(arr.length()) { i ->
      val o = arr.getJSONObject(i)
      ChessPiece(o.getInt("id"), PieceColor.valueOf(o.getString("c")), PieceType.valueOf(o.getString("t")))
    }
  }

  companion object {
    private const val KEY_THEME = "board_theme"
    private const val KEY_ARENA = "tabletop_arena"
    private const val KEY_SPEED = "battle_speed"
    private const val KEY_SOUND = "sound_enabled"
    private const val KEY_HAPTICS = "haptics_enabled"
    private const val KEY_BRIGHTNESS = "board_brightness"
    private const val KEY_WARMTH = "light_warmth"
    private const val KEY_TOP_DOWN_LOCKED = "top_down_locked"
    private const val KEY_AUTO_FLIP_PP = "auto_flip_pass_play"
    private const val KEY_SOLVED_PUZZLES = "solved_puzzles"
    private const val KEY_STATS = "game_stats"
    private const val KEY_MATCH = "saved_match"

    fun formatNotation(piece: ChessPiece, move: ChessMove, nextStatus: GameStatus): String {
      val base = when {
        move.isCastlingKingside -> "O-O"
        move.isCastlingQueenside -> "O-O-O"
        else -> {
          val prefix = when (piece.type) {
            PieceType.PAWN -> if (move.isCapture) "${'a' + move.from.col}" else ""
            PieceType.KNIGHT -> "N"
            PieceType.BISHOP -> "B"
            PieceType.ROOK -> "R"
            PieceType.QUEEN -> "Q"
            PieceType.KING -> "K"
          }
          val cap = if (move.isCapture) "x" else ""
          val promo = move.promotion?.let {
            "=" + when (it) {
              PieceType.QUEEN -> "Q"
              PieceType.ROOK -> "R"
              PieceType.BISHOP -> "B"
              PieceType.KNIGHT -> "N"
              else -> ""
            }
          } ?: ""
          "$prefix$cap${move.to.algebraic()}$promo"
        }
      }
      val suffix = when (nextStatus) {
        GameStatus.CHECKMATE -> "#"
        GameStatus.CHECK -> "+"
        else -> ""
      }
      val ep = if (move.isEnPassant) " e.p." else ""
      return "$base$suffix$ep"
    }
  }
}
