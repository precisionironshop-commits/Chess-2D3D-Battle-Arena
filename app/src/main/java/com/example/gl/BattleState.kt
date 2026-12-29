package com.example.gl

import com.example.chess.BoardTheme
import com.example.chess.ChessPiece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.chess.TabletopArena

enum class CameraPreset(val label: String, val pitchDeg: Float, val distance: Float, val yawOffsetDeg: Float) {
  CLASSIC("Classic", 46f, 12.2f, 0f),
  DRAMATIC("Low 3D", 28f, 11.4f, -14f),
  TOP_DOWN("Top", 74f, 11.8f, 0f),
}

data class ActiveBattle(
  val attacker: ChessPiece,
  val defender: ChessPiece,
  val from: Square,
  val to: Square,
  val defenderSquare: Square,
  val variant: Int = 0,
  val isPreview: Boolean = false,
  val durationSec: Float = 1.65f,
  val startTimeNanos: Long = System.nanoTime(),
) {
  val isGiantSlayer: Boolean
    get() = attacker.type == PieceType.PAWN && (defender.type == PieceType.QUEEN || defender.type == PieceType.ROOK)

  val isEnPassant: Boolean
    get() = attacker.type == PieceType.PAWN && defenderSquare != to

  val title: String
    get() = when {
      isGiantSlayer -> "GIANT HAMMER SQUISH!"
      isEnPassant -> "EN PASSANT!"
      variant % 2 == 1 -> attacker.type.altBattleTitle
      else -> attacker.type.battleTitle
    }
}

data class ActiveSlide(
  val pieceId: Int,
  val pieceType: PieceType,
  val from: Square,
  val to: Square,
  val secondaryPieceId: Int? = null,
  val secondaryFrom: Square? = null,
  val secondaryTo: Square? = null,
  val durationSec: Float = 0.26f,
  val startTimeNanos: Long = System.nanoTime(),
)

data class ActivePromotion(
  val square: Square,
  val color: PieceColor,
  val durationSec: Float = 0.85f,
  val startTimeNanos: Long = System.nanoTime(),
)

data class BattleDecal(
  val square: Square,
  val type: PieceType,
  val createdAtHalfMove: Int,
)

data class BoardRenderSnapshot(
  val pieces: List<RenderPiece> = emptyList(),
  val selectedSquare: Square? = null,
  val validTargets: Set<Square> = emptySet(),
  val captureTargets: Set<Square> = emptySet(),
  val lastMoveFrom: Square? = null,
  val lastMoveTo: Square? = null,
  val checkSquare: Square? = null,
  val hintFrom: Square? = null,
  val hintTo: Square? = null,
  val activeBattle: ActiveBattle? = null,
  val activeSlide: ActiveSlide? = null,
  val activePromotion: ActivePromotion? = null,
  val decals: List<BattleDecal> = emptyList(),
  val currentHalfMove: Int = 0,
  val boardTheme: BoardTheme = BoardTheme.CLASSIC,
  val arena: TabletopArena = TabletopArena.TAVERN,
  val cameraPreset: CameraPreset = CameraPreset.CLASSIC,
  val boardFlipped: Boolean = false,
  val introIdleSpin: Boolean = false,
  val brightness: Float = 1.12f,
  val lightWarmth: Float = 0.15f,
  val whiteCaptured: List<ChessPiece> = emptyList(),
  val blackCaptured: List<ChessPiece> = emptyList(),
)

data class RenderPiece(
  val id: Int,
  val type: PieceType,
  val color: PieceColor,
  val square: Square,
)

data class SplinterParticle(
  val x: Float,
  val y: Float,
  val z: Float,
  val vx: Float,
  val vy: Float,
  val vz: Float,
  val rx: Float,
  val ry: Float,
  val rz: Float,
  val scale: Float,
  val kind: ParticleKind = ParticleKind.SPLINTER,
)

enum class ParticleKind {
  SPLINTER,
  GLOW,
  DUST,
}

data class DustMote(
  val baseX: Float,
  val baseY: Float,
  val baseZ: Float,
  val phase: Float,
  val speed: Float,
  val radius: Float,
)
