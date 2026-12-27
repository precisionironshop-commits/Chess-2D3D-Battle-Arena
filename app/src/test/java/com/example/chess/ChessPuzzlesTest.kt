package com.example.chess

import org.junit.Assert.assertTrue
import org.junit.Test

class ChessPuzzlesTest {

  @Test
  fun allPuzzlesHaveLegalForcingSolutionsEndingInCheckmate() {
    val errors = mutableListOf<String>()
    for (puzzle in ChessPuzzles.all) {
      var pos = puzzle.initialPosition()
      val initialStatus = ChessEngine.evaluateStatus(pos)
      if (initialStatus != GameStatus.ACTIVE) {
        errors += "Puzzle '${puzzle.id}' initial status is $initialStatus (expected ACTIVE)"
        continue
      }
      if (puzzle.solutionUci.size != puzzle.mateIn * 2 - 1) {
        errors += "Puzzle '${puzzle.id}' expected ${puzzle.mateIn * 2 - 1} moves, got ${puzzle.solutionUci.size}"
        continue
      }
      for ((index, uci) in puzzle.solutionUci.withIndex()) {
        val from = Square(8 - uci[1].digitToInt(), uci[0] - 'a')
        val to = Square(8 - uci[3].digitToInt(), uci[2] - 'a')
        val legalFrom = ChessEngine.legalMoves(pos, from)
        val move = legalFrom.firstOrNull { it.to == to }
        if (move == null) {
          errors += "Puzzle '${puzzle.id}' step $index move '$uci' is illegal! Legal from ${from.algebraic()}: ${legalFrom.map { it.from.algebraic() + it.to.algebraic() }}"
          break
        }
        if (index % 2 == 1) {
          val allLegal = ChessEngine.legalMoves(pos)
          if (allLegal.size != 1) {
            errors += "Puzzle '${puzzle.id}' defender reply '$uci' is not uniquely forced! All legal: ${allLegal.map { it.from.algebraic() + it.to.algebraic() }}"
          }
        }
        pos = ChessEngine.applyMove(pos, move)
        val status = ChessEngine.evaluateStatus(pos)
        if (index == puzzle.solutionUci.lastIndex) {
          if (status != GameStatus.CHECKMATE) {
            errors += "Puzzle '${puzzle.id}' final move '$uci' gave $status instead of CHECKMATE"
          }
        } else if (status != GameStatus.ACTIVE && status != GameStatus.CHECK) {
          errors += "Puzzle '${puzzle.id}' intermediate move '$uci' ended early with $status"
          break
        }
      }
    }
    assertTrue("Puzzle validation errors:\n" + errors.joinToString("\n"), errors.isEmpty())
  }
}
