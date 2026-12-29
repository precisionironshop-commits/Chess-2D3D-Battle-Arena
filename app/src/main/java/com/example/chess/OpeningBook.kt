package com.example.chess

data class OpeningNames(
  val white: String,
  val black: String? = null,
)

/**
 * Lightweight opening recognizer covering classic White openings and Black defenses.
 * Active for the first 5 full moves (up to 10 half-moves), then clears automatically.
 */
object OpeningBook {
  const val MAX_HALF_MOVES = 10

  fun identify(moveHistory: List<MoveRecord>): OpeningNames? {
    if (moveHistory.isEmpty() || moveHistory.size > MAX_HALF_MOVES) return null

    val san = moveHistory.map { cleanSan(it.notation) }
    val w1 = san.getOrNull(0) ?: return null
    val b1 = san.getOrNull(1)
    val w2 = san.getOrNull(2)
    val b2 = san.getOrNull(3)
    val w3 = san.getOrNull(4)
    val b3 = san.getOrNull(5)
    val w4 = san.getOrNull(6)
    val b4 = san.getOrNull(7)

    val whiteName = identifyWhite(w1, b1, w2, b2, w3, w4)
    val blackName = if (b1 != null) identifyBlack(w1, b1, w2, b2, w3, b3, w4, b4) else null
    return OpeningNames(white = whiteName, black = blackName)
  }

  private fun cleanSan(raw: String): String =
    raw.replace(" e.p.", "")
      .replace("+", "")
      .replace("#", "")
      .replace("!", "")
      .replace("?", "")
      .trim()

  private fun identifyWhite(
    w1: String,
    b1: String?,
    w2: String?,
    b2: String?,
    w3: String?,
    w4: String?,
  ): String {
    if (w1 == "e4") {
      if (b1 == "e5") {
        if (w2 == "Nf3") {
          return when {
            b2 == "Nc6" && w3 == "Bc4" -> "Italian Game"
            b2 == "Nc6" && w3 == "Bb5" -> "Ruy Lopez"
            b2 == "Nc6" && w3 == "d4" -> "Scotch Game"
            b2 == "Nc6" && w3 == "Nc3" -> "Three Knights Game"
            w3 == "Nxe5" -> "King's Knight Opening"
            else -> "King's Knight Opening"
          }
        }
        return when (w2) {
          "f4" -> "King's Gambit"
          "Nc3" -> "Vienna Game"
          "Bc4" -> if (w3 == "Qh5" || w4 == "Qh5") "Wayward Queen Attack" else "Bishop's Opening"
          "d4" -> "Center Game"
          "Qh5" -> "Wayward Queen Attack"
          else -> "King's Pawn Opening"
        }
      }
      return when {
        b1 == "c5" && w2 == "Nf3" -> "Open Sicilian"
        b1 == "c5" && w2 == "Nc3" -> "Closed Sicilian"
        b1 == "c5" && w2 == "c3" -> "Alapin Sicilian"
        b1 == "e6" && w2 == "d4" -> "French Main Line"
        b1 == "c6" && w2 == "d4" -> "Caro-Kann Main Line"
        b1 == "d5" && w2 == "exd5" -> "Scandinavian Line"
        else -> "King's Pawn Opening"
      }
    }

    if (w1 == "d4") {
      if (w2 == "Bf4" || w3 == "Bf4") return "London System"
      if (w2 == "c4") {
        return when {
          b1 == "d5" -> "Queen's Gambit"
          b1 == "Nf6" -> "Queen's Pawn (c4)"
          else -> "Queen's Pawn Opening"
        }
      }
      return when (w2) {
        "Nf3" -> if (w3 == "Bf4") "London System" else "Queen's Pawn Game"
        "Nc3" -> "Jobava / Richter Setup"
        "e4" -> "Blackmar-Diemer Gambit"
        "Bg5" -> "Trompowsky Attack"
        else -> "Queen's Pawn Opening"
      }
    }

    return when (w1) {
      "c4" -> "English Opening"
      "Nf3" -> if (w2 == "c4" || w2 == "g3") "Réti Opening" else "Zukertort Opening"
      "f4" -> "Bird's Opening"
      "b3" -> "Larsen's Opening"
      "g3" -> "King's Fianchetto"
      "Nc3" -> "Van Geet Opening"
      "b4" -> "Polish Opening"
      "e3" -> "Van 't Kruijs Opening"
      "d3" -> "Mieses Opening"
      "c3" -> "Saragossa Opening"
      "g4" -> "Grob's Attack"
      "h3" -> "Clemenz Opening"
      "a3" -> "Anderssen's Opening"
      "h4" -> "Desprez Opening"
      "a4" -> "Ware Opening"
      "f3" -> "Barnes Opening"
      "Na3" -> "Durkin Attack"
      "Nh3" -> "Amar Opening"
      else -> "$w1 Opening"
    }
  }

  private fun identifyBlack(
    w1: String,
    b1: String,
    w2: String?,
    b2: String?,
    w3: String?,
    b3: String?,
    w4: String?,
    b4: String?,
  ): String {
    if (w1 == "e4") {
      return when (b1) {
        "e5" -> when {
          w2 == "Nf3" && b2 == "Nf6" -> "Petrov Defense"
          w2 == "Nf3" && b2 == "d6" -> "Philidor Defense"
          w2 == "Nf3" && b2 == "f5" -> "Latvian Gambit"
          w2 == "Nf3" && b2 == "Nc6" && w3 == "Bc4" && b3 == "Bc5" -> "Giuoco Piano"
          w2 == "Nf3" && b2 == "Nc6" && w3 == "Bc4" && b3 == "Nf6" -> "Two Knights Defense"
          w2 == "Nf3" && b2 == "Nc6" && w3 == "Bb5" && b3 == "a6" -> "Morphy Defense"
          w2 == "Nf3" && b2 == "Nc6" && w3 == "Bb5" && b3 == "Nf6" -> "Berlin Defense"
          w2 == "f4" && b2 == "exf4" -> "King's Gambit Accepted"
          w2 == "f4" && b2 == "Bc5" -> "King's Gambit Declined"
          else -> "Open Game"
        }
        "c5" -> when {
          w2 == "Nf3" && b2 == "d6" -> "Sicilian (d6 Setup)"
          w2 == "Nf3" && b2 == "Nc6" -> "Old Sicilian"
          w2 == "Nf3" && b2 == "e6" -> "Sicilian (e6 Setup)"
          b2 == "g6" -> "Sicilian Dragon Setup"
          else -> "Sicilian Defense"
        }
        "e6" -> "French Defense"
        "c6" -> "Caro-Kann Defense"
        "d5" -> "Scandinavian Defense"
        "d6" -> "Pirc Defense"
        "g6" -> "Modern Defense"
        "Nf6" -> "Alekhine's Defense"
        "Nc6" -> "Nimzowitsch Defense"
        "b6" -> "Owen's Defense"
        else -> "$b1 Defense"
      }
    }

    if (w1 == "d4") {
      return when (b1) {
        "d5" -> when {
          w2 == "c4" && b2 == "e6" -> "Queen's Gambit Declined"
          w2 == "c4" && b2 == "c6" -> "Slav Defense"
          w2 == "c4" && b2 == "dxc4" -> "Queen's Gambit Accepted"
          w2 == "c4" && b2 == "Nc6" -> "Chigorin Defense"
          w2 == "c4" && b2 == "e5" -> "Albin Countergambit"
          else -> "Closed Game"
        }
        "Nf6" -> when {
          w2 == "c4" && b2 == "g6" && w3 == "Nc3" && b3 == "d5" -> "Grünfeld Defense"
          w2 == "c4" && b2 == "g6" -> "King's Indian Defense"
          w2 == "c4" && b2 == "e6" && w3 == "Nc3" && b3 == "Bb4" -> "Nimzo-Indian Defense"
          w2 == "c4" && b2 == "e6" && w3 == "Nf3" && b3 == "b6" -> "Queen's Indian Defense"
          w2 == "c4" && b2 == "c5" -> "Benoni Defense"
          w2 == "c4" && b2 == "e5" -> "Budapest Gambit"
          b2 == "g6" && (b3 == "Bg7" || b4 == "Bg7") -> "King's Indian Setup"
          else -> "Indian Defense"
        }
        "f5" -> "Dutch Defense"
        "e6" -> "Horwitz Defense"
        "c5" -> "Old Benoni"
        "g6" -> "Modern Defense"
        "d6" -> "Pirc Setup"
        "e5" -> "Englund Gambit"
        else -> "$b1 Defense"
      }
    }

    if (w1 == "c4") {
      return when (b1) {
        "c5" -> "Symmetrical English"
        "e5" -> "Reversed Sicilian"
        "Nf6" -> "Indian Response"
        "e6" -> "Agincourt Defense"
        "c6" -> "Caro-Kann Setup"
        "g6" -> "Modern Setup"
        else -> "$b1 Response"
      }
    }

    return when (b1) {
      "d5" -> "Center Counter"
      "Nf6" -> "Indian Response"
      "e5" -> "King's Pawn Response"
      "c5" -> "Sicilian Setup"
      "e6" -> "French Setup"
      "c6" -> "Caro-Kann Setup"
      "g6" -> "Modern Setup"
      else -> "$b1 Response"
    }
  }
}
