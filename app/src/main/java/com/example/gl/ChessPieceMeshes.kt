package com.example.gl

import com.example.chess.PieceType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class ChessPieceMeshes {
  // Normal 3D wooden Staunton chess pieces
  val pieceMeshes: Map<PieceType, GlMesh> = mapOf(
    PieceType.PAWN to buildPawn(),
    PieceType.ROOK to buildRook(),
    PieceType.KNIGHT to buildKnight(),
    PieceType.BISHOP to buildBishop(),
    PieceType.QUEEN to buildQueen(),
    PieceType.KING to buildKing(),
  )

  // Board & UI marker meshes
  val squareTile: GlMesh = MeshBuilder().apply {
    addBox(0f, -0.06f, 0f, 1.0f, 0.12f, 1.0f, 1f)
  }.build()

  val lightBoardTiles: GlMesh = MeshBuilder().apply {
    for (row in 0..7) {
      for (col in 0..7) {
        if ((row + col) % 2 == 0) {
          addBox(col - 3.5f, -0.06f, row - 3.5f, 1.0f, 0.12f, 1.0f, 1f)
        }
      }
    }
  }.build()

  val darkBoardTiles: GlMesh = MeshBuilder().apply {
    for (row in 0..7) {
      for (col in 0..7) {
        if ((row + col) % 2 != 0) {
          addBox(col - 3.5f, -0.06f, row - 3.5f, 1.0f, 0.12f, 1.0f, 1f)
        }
      }
    }
  }.build()

  val boardFrameBarH: GlMesh = MeshBuilder().apply {
    addBox(0f, -0.08f, 0f, 9.16f, 0.32f, 0.58f, 1.4f)
  }.build()

  val boardFrameBarV: GlMesh = MeshBuilder().apply {
    addBox(0f, -0.08f, 0f, 0.58f, 0.32f, 8.02f, 1.4f)
  }.build()

  val boardSubBase: GlMesh = MeshBuilder().apply {
    addBox(0f, -0.26f, 0f, 9.38f, 0.14f, 9.38f, 1.5f)
  }.build()

  val brassCornerStud: GlMesh = MeshBuilder().apply {
    addCylinder(0f, 0.085f, 0f, 0.085f, 0.06f, 0.045f, 14)
  }.build()

  val brassInlayH: GlMesh = MeshBuilder().apply {
    addBox(0f, 0.008f, 0f, 8.12f, 0.016f, 0.055f, 1f)
  }.build()

  val brassInlayV: GlMesh = MeshBuilder().apply {
    addBox(0f, 0.008f, 0f, 0.055f, 0.016f, 8.12f, 1f)
  }.build()

  val capturedTrayBase: GlMesh = MeshBuilder().apply {
    addBox(0f, -0.25f, 0f, 1.56f, 0.16f, 6.20f, 1.0f)
  }.build()

  val capturedTrayTrim: GlMesh = MeshBuilder().apply {
    addBox(0f, -0.165f, -3.09f, 1.60f, 0.03f, 0.045f, 1f)
    addBox(0f, -0.165f, 3.09f, 1.60f, 0.03f, 0.045f, 1f)
    addBox(-0.77f, -0.165f, 0f, 0.045f, 0.03f, 6.20f, 1f)
    addBox(0.77f, -0.165f, 0f, 0.045f, 0.03f, 6.20f, 1f)
  }.build()

  val shadowDisc: GlMesh = MeshBuilder().apply {
    addDisc(0.41f, 0.004f, 22)
  }.build()

  val selectRing: GlMesh = MeshBuilder().apply {
    addRing(0.36f, 0.455f, 0.012f, 28)
  }.build()

  val validDot: GlMesh = MeshBuilder().apply {
    addDisc(0.14f, 0.015f, 18)
  }.build()

  val captureRing: GlMesh = MeshBuilder().apply {
    addRing(0.34f, 0.46f, 0.016f, 28)
  }.build()

  val coordStripH: GlMesh = MeshBuilder().apply {
    val n = Vec3(0f, 1f, 0f)
    // Facing viewer looking from +Z toward -Z: -Z edge is top of bitmap (v=0), +Z edge is bottom (v=1)
    addQuad(
      Vec3(-4.0f, 0.088f, 0.23f), Vec3(4.0f, 0.088f, 0.23f),
      Vec3(4.0f, 0.088f, -0.23f), Vec3(-4.0f, 0.088f, -0.23f),
      n, n, n, n,
      0f, 1f, 1f, 0f,
    )
  }.build()

  val coordStripV: GlMesh = MeshBuilder().apply {
    val n = Vec3(0f, 1f, 0f)
    // Facing viewer looking from +Z toward -Z: -Z edge is rank 8 (v=0), +Z edge is rank 1 (v=1)
    addQuad(
      Vec3(-0.23f, 0.088f, 4.0f), Vec3(0.23f, 0.088f, 4.0f),
      Vec3(0.23f, 0.088f, -4.0f), Vec3(-0.23f, 0.088f, -4.0f),
      n, n, n, n,
      0f, 1f, 1f, 0f,
    )
  }.build()

  val decalQuad: GlMesh = MeshBuilder().apply {
    addPlaneQuad(0.96f, 0.96f, 0.0038f, 1f, 1f)
  }.build()

  val bucklerShieldWood: GlMesh = buildBucklerShieldWood()
  val bucklerShieldIron: GlMesh = buildBucklerShieldIron()

  val promoCrown: GlMesh = MeshBuilder().apply {
    addRing(0.22f, 0.30f, 0f, 20)
    for (i in 0 until 6) {
      val a = (i.toFloat() / 6f) * 2f * PI.toFloat()
      addTubeSegment(
        Vec3(cos(a) * 0.25f, 0f, sin(a) * 0.25f),
        Vec3(cos(a) * 0.29f, 0.22f, sin(a) * 0.29f),
        0.04f, 0.012f, 6,
      )
    }
  }.build()

  // Realistic Multi-Material Battle Props (Oak + Forged Iron + Polished Steel)
  val vikingHelmet: GlMesh = buildVikingHelmet()
  val vikingHorns: GlMesh = buildVikingHorns()
  val warhammerShaft: GlMesh = buildWarhammerShaft()
  val warhammerHead: GlMesh = buildWarhammerHead()
  val warhammerTrim: GlMesh = buildWarhammerTrim()
  val barbarianShoulders: GlMesh = buildBarbarianShoulders()

  val joustLanceWood: GlMesh = buildJoustLanceWood()
  val joustLanceMetal: GlMesh = buildJoustLanceMetal()
  val knightShieldWood: GlMesh = buildKnightShieldWood()
  val knightShieldIron: GlMesh = buildKnightShieldIron()
  val knightPlume: GlMesh = buildKnightPlume()

  val siegeCannonBarrel: GlMesh = buildSiegeCannonBarrel()
  val siegeCannonCarriage: GlMesh = buildSiegeCannonCarriage()
  val siegeCannonIron: GlMesh = buildSiegeCannonIron()

  val bishopCrozier: GlMesh = buildBishopCrozier()
  val lightningBolt: GlMesh = buildLightningBolt()

  val swordBlade: GlMesh = buildBevelSwordBlade(length = 1.18f, baseHalfW = 0.058f, halfThick = 0.022f)
  val swordGrip: GlMesh = buildSwordGrip(gripLen = 0.26f, gripR = 0.026f)
  val swordGuard: GlMesh = buildSwordGuard(guardHalfW = 0.19f, gripLen = 0.26f)

  val royalSwordBlade: GlMesh = buildBevelSwordBlade(length = 1.44f, baseHalfW = 0.072f, halfThick = 0.026f)
  val royalSwordGrip: GlMesh = buildSwordGrip(gripLen = 0.30f, gripR = 0.030f)
  val royalSwordGuard: GlMesh = buildSwordGuard(guardHalfW = 0.24f, gripLen = 0.30f)

  val slashArc: GlMesh = MeshBuilder().apply {
    addArcRibbon(0.42f, 1.38f, (PI * 1.45).toFloat(), 0f, 24)
  }.build()

  val unitSphere: GlMesh = MeshBuilder().apply {
    addSphere(0f, 0f, 0f, 1f, 10, 14)
  }.build()

  val shockRing: GlMesh = MeshBuilder().apply {
    addRing(0.68f, 1.0f, 0.02f, 32)
  }.build()

  val splinterBox: GlMesh = MeshBuilder().apply {
    addBox(0f, 0f, 0f, 0.09f, 0.24f, 0.06f, 1f)
  }.build()

  private fun buildPawn(): GlMesh = MeshBuilder().apply {
    addLathe(
      listOf(
        0.31f to 0.00f,
        0.31f to 0.06f,
        0.27f to 0.10f,
        0.23f to 0.14f,
        0.19f to 0.20f,
        0.14f to 0.34f,
        0.105f to 0.50f,
        0.165f to 0.54f,
        0.175f to 0.56f,
        0.12f to 0.59f,
        0.10f to 0.62f,
        0.155f to 0.67f,
        0.175f to 0.74f,
        0.155f to 0.81f,
        0.10f to 0.86f,
        0.02f to 0.885f,
      ),
      segments = 24,
    )
  }.build()

  private fun buildRook(): GlMesh = MeshBuilder().apply {
    addLathe(
      listOf(
        0.34f to 0.00f,
        0.34f to 0.07f,
        0.29f to 0.12f,
        0.26f to 0.16f,
        0.22f to 0.23f,
        0.19f to 0.42f,
        0.175f to 0.68f,
        0.22f to 0.74f,
        0.25f to 0.79f,
        0.25f to 0.90f,
        0.18f to 0.90f,
        0.18f to 0.84f,
        0.02f to 0.84f,
      ),
      segments = 24,
    )
    // 6 carved wooden merlon battlements around the parapet
    val merlons = 6
    for (i in 0 until merlons) {
      val a = (i.toFloat() / merlons) * 2f * PI.toFloat()
      val r = 0.215f
      val mx = cos(a) * r
      val mz = sin(a) * r
      addCylinder(mx, 0.965f, mz, 0.068f, 0.065f, 0.13f, segments = 6)
    }
  }.build()

  private fun buildKnight(): GlMesh = MeshBuilder().apply {
    // Classic stepped Staunton pedestal base
    addLathe(
      listOf(
        0.34f to 0.00f,
        0.34f to 0.07f,
        0.29f to 0.12f,
        0.24f to 0.18f,
        0.255f to 0.21f,
        0.21f to 0.26f,
        0.18f to 0.30f,
      ),
      segments = 24,
    )
    // Sculpted arched wooden horse neck, chest, jaw, snout, mane & ears (facing -Z by default)
    addTubeSegment(Vec3(0f, 0.28f, 0.04f), Vec3(0f, 0.56f, 0.10f), 0.18f, 0.165f, 12)
    addTubeSegment(Vec3(0f, 0.54f, 0.10f), Vec3(0f, 0.84f, 0.05f), 0.165f, 0.15f, 12)
    addTubeSegment(Vec3(0f, 0.82f, 0.05f), Vec3(0f, 0.98f, -0.02f), 0.145f, 0.125f, 12)
    // Jaw / head / tapered snout
    addTubeSegment(Vec3(0f, 0.92f, 0.02f), Vec3(0f, 0.82f, -0.20f), 0.13f, 0.095f, 12)
    addTubeSegment(Vec3(0f, 0.82f, -0.19f), Vec3(0f, 0.74f, -0.32f), 0.088f, 0.062f, 10)
    // Mane ridge running down back of neck
    addBox(0f, 0.67f, 0.21f, 0.07f, 0.48f, 0.10f)
    addBox(0f, 0.95f, 0.13f, 0.065f, 0.18f, 0.11f)
    // Pointed carved horse ears
    addTubeSegment(Vec3(-0.07f, 0.98f, 0.03f), Vec3(-0.09f, 1.15f, 0.06f), 0.042f, 0.012f, 8)
    addTubeSegment(Vec3(0.07f, 0.98f, 0.03f), Vec3(0.09f, 1.15f, 0.06f), 0.042f, 0.012f, 8)
  }.build()

  private fun buildBishop(): GlMesh = MeshBuilder().apply {
    addLathe(
      listOf(
        0.33f to 0.00f,
        0.33f to 0.07f,
        0.28f to 0.12f,
        0.23f to 0.18f,
        0.18f to 0.28f,
        0.135f to 0.50f,
        0.12f to 0.68f,
        0.21f to 0.72f,
        0.22f to 0.75f,
        0.14f to 0.78f,
        0.195f to 0.87f,
        0.21f to 0.96f,
        0.17f to 1.07f,
        0.10f to 1.16f,
        0.04f to 1.21f,
        0.068f to 1.25f,
        0.055f to 1.30f,
        0.01f to 1.32f,
      ),
      segments = 24,
    )
  }.build()

  private fun buildQueen(): GlMesh = MeshBuilder().apply {
    addLathe(
      listOf(
        0.36f to 0.00f,
        0.36f to 0.075f,
        0.305f to 0.13f,
        0.255f to 0.19f,
        0.195f to 0.30f,
        0.15f to 0.56f,
        0.13f to 0.82f,
        0.22f to 0.86f,
        0.23f to 0.89f,
        0.155f to 0.92f,
        0.19f to 0.98f,
        0.235f to 1.12f,
        0.265f to 1.20f,
        0.21f to 1.20f,
        0.17f to 1.14f,
        0.12f to 1.26f,
        0.05f to 1.34f,
        0.08f to 1.39f,
        0.06f to 1.44f,
        0.01f to 1.46f,
      ),
      segments = 26,
    )
    // 8 scalloped coronet points with tiny pearl finials
    val points = 8
    for (i in 0 until points) {
      val a = (i.toFloat() / points) * 2f * PI.toFloat()
      val r = 0.245f
      val px = cos(a) * r
      val pz = sin(a) * r
      addSphere(px, 1.235f, pz, 0.042f, 6, 8)
    }
  }.build()

  private fun buildKing(): GlMesh = MeshBuilder().apply {
    addLathe(
      listOf(
        0.38f to 0.00f,
        0.38f to 0.08f,
        0.32f to 0.14f,
        0.27f to 0.21f,
        0.21f to 0.34f,
        0.165f to 0.62f,
        0.145f to 0.89f,
        0.24f to 0.93f,
        0.25f to 0.96f,
        0.17f to 1.00f,
        0.21f to 1.08f,
        0.255f to 1.24f,
        0.235f to 1.32f,
        0.15f to 1.38f,
        0.04f to 1.41f,
      ),
      segments = 26,
    )
    // Crisp carved royal cross finial on top
    addBox(0f, 1.54f, 0f, 0.07f, 0.28f, 0.07f)
    addBox(0f, 1.58f, 0f, 0.23f, 0.068f, 0.068f)
  }.build()

  private fun buildVikingHelmet(): GlMesh = MeshBuilder().apply {
    addSphere(0f, 0.0f, 0f, 0.21f, 8, 16)
    // Rim band
    addCylinder(0f, -0.02f, 0f, 0.228f, 0.228f, 0.065f, 16)
    // Nasal guard
    addBox(0f, -0.08f, -0.22f, 0.045f, 0.14f, 0.04f)
  }.build()

  private fun buildVikingHorns(): GlMesh = MeshBuilder().apply {
    // Left horn sweeping out and up
    addTubeSegment(Vec3(-0.18f, 0.04f, 0f), Vec3(-0.34f, 0.09f, -0.04f), 0.055f, 0.036f, 8)
    addTubeSegment(Vec3(-0.34f, 0.09f, -0.04f), Vec3(-0.40f, 0.26f, -0.06f), 0.036f, 0.010f, 8)
    // Right horn sweeping out and up
    addTubeSegment(Vec3(0.18f, 0.04f, 0f), Vec3(0.34f, 0.09f, -0.04f), 0.055f, 0.036f, 8)
    addTubeSegment(Vec3(0.34f, 0.09f, -0.04f), Vec3(0.40f, 0.26f, -0.06f), 0.036f, 0.010f, 8)
  }.build()

  private fun buildBarbarianShoulders(): GlMesh = MeshBuilder().apply {
    addSphere(-0.22f, 0f, 0f, 0.125f, 6, 10)
    addSphere(0.22f, 0f, 0f, 0.125f, 6, 10)
    addBox(0f, 0f, 0f, 0.36f, 0.10f, 0.18f)
  }.build()

  private fun buildBucklerShieldWood(): GlMesh = MeshBuilder().apply {
    // Planked circular oak shield lying in XZ plane
    addCylinder(0f, 0f, 0f, 0.235f, 0.235f, 0.036f, 20)
    // Subtle raised wood plank dividers
    addBox(-0.085f, 0.019f, 0f, 0.008f, 0.008f, 0.43f)
    addBox(0.085f, 0.019f, 0f, 0.008f, 0.008f, 0.43f)
  }.build()

  private fun buildBucklerShieldIron(): GlMesh = MeshBuilder().apply {
    // Hollow outer forged iron rim band so the planked oak wood face shows through!
    val segs = 20
    val rIn = 0.214f
    val rOut = 0.254f
    val hHalf = 0.023f
    for (i in 0 until segs) {
      val a0 = (i.toFloat() / segs) * 2f * PI.toFloat()
      val a1 = ((i + 1).toFloat() / segs) * 2f * PI.toFloat()
      val c0 = cos(a0); val s0 = sin(a0)
      val c1 = cos(a1); val s1 = sin(a1)
      // Outer cylinder rim wall
      addFlatQuad(
        Vec3(rOut * c0, -hHalf, rOut * s0),
        Vec3(rOut * c1, -hHalf, rOut * s1),
        Vec3(rOut * c1, hHalf, rOut * s1),
        Vec3(rOut * c0, hHalf, rOut * s0),
      )
      // Top flat rim flange
      addFlatQuad(
        Vec3(rIn * c0, hHalf, rIn * s0),
        Vec3(rOut * c0, hHalf, rOut * s0),
        Vec3(rOut * c1, hHalf, rOut * s1),
        Vec3(rIn * c1, hHalf, rIn * s1),
      )
      // Bottom flat rim flange
      addFlatQuad(
        Vec3(rOut * c0, -hHalf, rOut * s0),
        Vec3(rIn * c0, -hHalf, rIn * s0),
        Vec3(rIn * c1, -hHalf, rIn * s1),
        Vec3(rOut * c1, -hHalf, rOut * s1),
      )
    }
    // Central hemispherical steel boss dome + flange collar
    addCylinder(0f, 0.022f, 0f, 0.088f, 0.080f, 0.016f, 14)
    addSphere(0f, 0.026f, 0f, 0.068f, 8, 14)
    // Iron rivets around the outer rim
    for (i in 0 until 8) {
      val a = (i.toFloat() / 8f) * 2f * PI.toFloat()
      addSphere(cos(a) * 0.234f, 0.026f, sin(a) * 0.234f, 0.013f, 5, 6)
    }
    // Cross-iron reinforcement straps & grip bar on back
    addBox(0f, 0.021f, 0f, 0.43f, 0.008f, 0.022f)
    addBox(0f, 0.021f, 0f, 0.022f, 0.008f, 0.43f)
    addBox(0f, -0.024f, 0f, 0.34f, 0.014f, 0.028f)
  }.build()

  private fun buildWarhammerShaft(): GlMesh = MeshBuilder().apply {
    // Tapered oiled oak haft extending along +Y from grip origin (0,0,0)
    addCylinder(0f, 0.40f, 0f, 0.028f, 0.036f, 1.16f, 12)
  }.build()

  private fun buildWarhammerHead(): GlMesh = MeshBuilder().apply {
    // Central forged iron socket block & langet side straps wrapping the oak shaft
    addBox(0f, 0.90f, 0f, 0.11f, 0.14f, 0.10f)
    addBox(-0.040f, 0.72f, 0f, 0.014f, 0.28f, 0.036f)
    addBox(0.040f, 0.72f, 0f, 0.014f, 0.28f, 0.036f)
    // Heavy octagonal iron striking hammer poll extending -X (neck -> flared face -> bevel crown)
    addCylinder(-0.11f, 0.90f, 0f, 0.056f, 0.070f, 0.12f, 8, axisY = false)
    addCylinder(-0.20f, 0.90f, 0f, 0.076f, 0.092f, 0.075f, 8, axisY = false)
    addCylinder(-0.252f, 0.90f, 0f, 0.095f, 0.080f, 0.032f, 8, axisY = false)
    // Subtle four-point impact ridges on the striking face
    addBox(-0.268f, 0.90f, 0f, 0.016f, 0.145f, 0.028f)
    addBox(-0.268f, 0.90f, 0f, 0.016f, 0.028f, 0.145f)
    // Back armor-piercing forged iron beak/spike extending +X
    addTubeSegment(Vec3(0.05f, 0.90f, 0f), Vec3(0.16f, 0.89f, 0f), 0.052f, 0.030f, 4)
    addTubeSegment(Vec3(0.16f, 0.89f, 0f), Vec3(0.28f, 0.85f, 0f), 0.030f, 0.008f, 4)
    // Top finial thrusting spike
    addTubeSegment(Vec3(0f, 0.96f, 0f), Vec3(0f, 1.15f, 0f), 0.030f, 0.007f, 4)
    // Faceted iron end-cap pommel
    addCylinder(0f, -0.19f, 0f, 0.044f, 0.034f, 0.065f, 8)
    addSphere(0f, -0.225f, 0f, 0.038f, 6, 8)
  }.build()

  private fun buildWarhammerTrim(): GlMesh = MeshBuilder().apply {
    // Riveted steel/brass collar bands around shaft socket & grip
    addCylinder(0f, 0.82f, 0f, 0.042f, 0.044f, 0.026f, 12)
    addCylinder(0f, 0.58f, 0f, 0.037f, 0.038f, 0.020f, 12)
    addCylinder(0f, 0.14f, 0f, 0.034f, 0.035f, 0.022f, 12)
    addCylinder(0f, -0.14f, 0f, 0.034f, 0.036f, 0.022f, 12)
  }.build()

  private fun buildJoustLanceWood(): GlMesh = MeshBuilder().apply {
    // Long fluted wooden lance shaft pointing forward along -Z
    addTubeSegment(Vec3(0f, 0f, 0.34f), Vec3(0f, 0f, 0.00f), 0.038f, 0.044f, 10)
    addTubeSegment(Vec3(0f, 0f, -0.06f), Vec3(0f, 0f, -1.16f), 0.056f, 0.022f, 10)
  }.build()

  private fun buildJoustLanceMetal(): GlMesh = MeshBuilder().apply {
    // Flared steel vamplate hand guard
    addTubeSegment(Vec3(0f, 0f, -0.02f), Vec3(0f, 0f, -0.14f), 0.135f, 0.058f, 14)
    addTubeSegment(Vec3(0f, 0f, 0.01f), Vec3(0f, 0f, -0.03f), 0.128f, 0.138f, 14)
    // Iron butt cap & socket collar
    addSphere(0f, 0f, 0.35f, 0.042f, 6, 8)
    addTubeSegment(Vec3(0f, 0f, -1.11f), Vec3(0f, 0f, -1.18f), 0.028f, 0.030f, 8)
    // Sharp faceted diamond-section steel spear tip
    addTubeSegment(Vec3(0f, 0f, -1.17f), Vec3(0f, 0f, -1.48f), 0.036f, 0.004f, 4)
  }.build()

  private fun buildKnightShieldWood(): GlMesh = MeshBuilder().apply {
    // Classic tapered wooden heater shield facing along X axis (thickness 0.044)
    val hx = 0.022f
    val pts = listOf(
      Pair(0.22f, 0.165f),   // top corners
      Pair(0.06f, 0.168f),   // straight upper flanks
      Pair(-0.08f, 0.132f),  // curved taper
      Pair(-0.19f, 0.068f),  // lower taper
      Pair(-0.26f, 0.0f),    // bottom point
    )
    for (i in 0 until pts.size - 1) {
      val (y0, w0) = pts[i]
      val (y1, w1) = pts[i + 1]
      // Right face (+X)
      addFlatQuad(
        Vec3(hx, y0, -w0), Vec3(hx, y1, -w1), Vec3(hx, y1, w1), Vec3(hx, y0, w0),
        0f, 0f, 1f, 1f,
      )
      // Left face (-X)
      addFlatQuad(
        Vec3(-hx, y0, w0), Vec3(-hx, y1, w1), Vec3(-hx, y1, -w1), Vec3(-hx, y0, -w0),
        0f, 0f, 1f, 1f,
      )
      // Side edges (-Z and +Z)
      addFlatQuad(
        Vec3(-hx, y0, -w0), Vec3(-hx, y1, -w1), Vec3(hx, y1, -w1), Vec3(hx, y0, -w0),
      )
      addFlatQuad(
        Vec3(hx, y0, w0), Vec3(hx, y1, w1), Vec3(-hx, y1, w1), Vec3(-hx, y0, w0),
      )
    }
    // Top flat rim cap
    addFlatQuad(
      Vec3(-hx, 0.22f, -0.165f), Vec3(hx, 0.22f, -0.165f),
      Vec3(hx, 0.22f, 0.165f), Vec3(-hx, 0.22f, 0.165f),
    )
  }.build()

  private fun buildKnightShieldIron(): GlMesh = MeshBuilder().apply {
    val hx = 0.028f
    val border = 0.020f
    // Top forged iron binding strip
    addBox(0f, 0.215f, 0f, hx * 2f + 0.008f, border * 1.1f, 0.342f)
    // Edge iron rims tracing both tapered flanks
    val pts = listOf(
      Vec3(0f, 0.22f, 0.166f),
      Vec3(0f, 0.06f, 0.169f),
      Vec3(0f, -0.08f, 0.133f),
      Vec3(0f, -0.19f, 0.069f),
      Vec3(0f, -0.262f, 0f),
    )
    for (s in listOf(-1f, 1f)) {
      for (i in 0 until pts.size - 1) {
        val a = Vec3(0f, pts[i].y, pts[i].z * s)
        val b = Vec3(0f, pts[i + 1].y, pts[i + 1].z * s)
        addTubeSegment(a, b, 0.026f, 0.026f, 6)
      }
    }
    // Iron cross brace & central steel boss dome
    addBox(0f, 0.02f, 0f, hx * 2f + 0.006f, 0.44f, 0.032f)
    addBox(0f, 0.05f, 0f, hx * 2f + 0.006f, 0.032f, 0.31f)
    addCylinder(-0.006f, 0.05f, 0f, 0.054f, 0.044f, 0.085f, 10, axisY = false)
    addSphere(0.024f, 0.05f, 0f, 0.042f, 6, 10)
    addSphere(-0.024f, 0.05f, 0f, 0.042f, 6, 10)
  }.build()

  private fun buildKnightPlume(): GlMesh = MeshBuilder().apply {
    addTubeSegment(Vec3(0f, 0f, 0.02f), Vec3(0f, 0.18f, 0.12f), 0.055f, 0.085f, 8)
    addTubeSegment(Vec3(0f, 0.18f, 0.12f), Vec3(0f, 0.08f, 0.30f), 0.082f, 0.022f, 8)
  }.build()

  private fun buildSiegeCannonBarrel(): GlMesh = MeshBuilder().apply {
    // Authentic cast-iron tapered field cannon barrel pointing along -Z
    addTubeSegment(Vec3(0f, 0.01f, 0.28f), Vec3(0f, 0.01f, 0.06f), 0.148f, 0.138f, 16)
    addTubeSegment(Vec3(0f, 0.01f, 0.06f), Vec3(0f, 0.01f, -0.22f), 0.132f, 0.114f, 16)
    addTubeSegment(Vec3(0f, 0.01f, -0.22f), Vec3(0f, 0.01f, -0.58f), 0.109f, 0.090f, 16)
    // Reinforcing cast-iron astragal bands
    for ((zPos, rad) in listOf(0.24f to 0.160f, 0.05f to 0.148f, -0.22f to 0.124f, -0.50f to 0.104f)) {
      addTubeSegment(Vec3(0f, 0.01f, zPos + 0.022f), Vec3(0f, 0.01f, zPos - 0.022f), rad, rad, 16)
    }
    // Flared tulip muzzle swell
    addTubeSegment(Vec3(0f, 0.01f, -0.56f), Vec3(0f, 0.01f, -0.64f), 0.095f, 0.126f, 16)
    addTubeSegment(Vec3(0f, 0.01f, -0.64f), Vec3(0f, 0.01f, -0.68f), 0.126f, 0.114f, 16)
    // Breech ring & cascabel knob
    addTubeSegment(Vec3(0f, 0.01f, 0.27f), Vec3(0f, 0.01f, 0.32f), 0.135f, 0.055f, 14)
    addSphere(0f, 0.01f, 0.365f, 0.058f, 8, 12)
    // Side trunnion pivot axles resting in the wooden cheeks
    addCylinder(-0.18f, -0.01f, -0.06f, 0.036f, 0.036f, 0.12f, 10, axisY = false)
    addCylinder(0.18f, -0.01f, -0.06f, 0.036f, 0.036f, 0.12f, 10, axisY = false)
  }.build()

  private fun buildSiegeCannonCarriage(): GlMesh = MeshBuilder().apply {
    // Stepped oak side cheeks framing the cast-iron barrel
    for (sx in listOf(-0.165f, 0.165f)) {
      addBox(sx, -0.06f, -0.04f, 0.062f, 0.16f, 0.42f)
      addBox(sx, -0.10f, 0.18f, 0.062f, 0.11f, 0.20f)
      addBox(sx, -0.13f, 0.30f, 0.062f, 0.08f, 0.14f)
    }
    // Cross axle timbers & bottom plank
    addBox(0f, -0.13f, 0.04f, 0.38f, 0.07f, 0.48f)
    addBox(0f, -0.14f, -0.14f, 0.48f, 0.068f, 0.075f)
    addBox(0f, -0.15f, 0.22f, 0.48f, 0.064f, 0.070f)
    // 4 solid oak truck wheels (front larger, rear slightly smaller)
    for (sx in listOf(-0.235f, 0.235f)) {
      addCylinder(sx, -0.155f, -0.14f, 0.125f, 0.125f, 0.056f, 16, axisY = false)
      addCylinder(sx, -0.165f, 0.22f, 0.108f, 0.108f, 0.054f, 16, axisY = false)
    }
  }.build()

  private fun buildSiegeCannonIron(): GlMesh = MeshBuilder().apply {
    // Iron tire rims & hub caps on all 4 wooden wheels + trunnion cap straps
    for (sx in listOf(-0.235f, 0.235f)) {
      addCylinder(sx, -0.155f, -0.14f, 0.132f, 0.132f, 0.040f, 16, axisY = false)
      addCylinder(sx * 1.13f, -0.155f, -0.14f, 0.036f, 0.030f, 0.028f, 10, axisY = false)
      addCylinder(sx, -0.165f, 0.22f, 0.115f, 0.115f, 0.038f, 16, axisY = false)
      addCylinder(sx * 1.13f, -0.165f, 0.22f, 0.032f, 0.028f, 0.028f, 10, axisY = false)
    }
    // Iron trunnion brackets bolted to cheeks
    for (sx in listOf(-0.165f, 0.165f)) {
      addBox(sx, 0.01f, -0.06f, 0.074f, 0.048f, 0.10f)
    }
  }.build()

  private fun buildBishopCrozier(): GlMesh = MeshBuilder().apply {
    addCylinder(0f, 0.55f, 0f, 0.032f, 0.036f, 1.35f, 10)
    addRing(0.08f, 0.14f, 1.24f, 16)
    addSphere(0f, 1.26f, 0f, 0.08f, 8, 12)
  }.build()

  private fun buildLightningBolt(): GlMesh = MeshBuilder().apply {
    // Tall jagged 3D thunderbolt dropping from y = 4.2 down to y = 0
    val pts = listOf(
      Vec3(0.08f, 4.2f, -0.05f),
      Vec3(-0.22f, 3.2f, 0.12f),
      Vec3(0.18f, 2.3f, -0.08f),
      Vec3(-0.18f, 1.35f, 0.10f),
      Vec3(0.12f, 0.65f, -0.04f),
      Vec3(0.0f, 0.0f, 0.0f),
    )
    for (i in 0 until pts.size - 1) {
      val r0 = 0.095f - i * 0.01f
      val r1 = 0.085f - i * 0.01f
      addTubeSegment(pts[i], pts[i + 1], r0, r1.coerceAtLeast(0.03f), 6)
    }
    // Side branch forks
    addTubeSegment(pts[2], Vec3(0.55f, 1.65f, 0.25f), 0.045f, 0.012f, 5)
    addTubeSegment(pts[3], Vec3(-0.52f, 0.72f, -0.22f), 0.04f, 0.012f, 5)
  }.build()

  /**
   * Builds a true flat diamond-bevelled double-edged forged steel sword blade extending along +Y.
   * Distinct sharp central spine faces catch specular metallic light cleanly!
   */
  private fun buildBevelSwordBlade(length: Float, baseHalfW: Float, halfThick: Float): GlMesh = MeshBuilder().apply {
    val y0 = 0.028f
    val yMid = length * 0.78f
    val wMid = baseHalfW * 0.74f
    val tMid = halfThick * 0.76f
    val tip = Vec3(0f, length, 0f)

    val bL = Vec3(-baseHalfW, y0, 0f)
    val bR = Vec3(baseHalfW, y0, 0f)
    val bF = Vec3(0f, y0, halfThick)
    val bB = Vec3(0f, y0, -halfThick)

    val mL = Vec3(-wMid, yMid, 0f)
    val mR = Vec3(wMid, yMid, 0f)
    val mF = Vec3(0f, yMid, tMid)
    val mB = Vec3(0f, yMid, -tMid)

    // 4 bevelled flat steel blade faces (bottom -> taper shoulder)
    addFlatQuad(bL, bF, mF, mL)
    addFlatQuad(bF, bR, mR, mF)
    addFlatQuad(bR, bB, mB, mR)
    addFlatQuad(bB, bL, mL, mB)

    // 4 bevelled triangular point faces meeting cleanly at the tip
    addFlatTri(mL, mF, tip)
    addFlatTri(mF, mR, tip)
    addFlatTri(mR, mB, tip)
    addFlatTri(mB, mL, tip)

    // Subtle ricasso base cap
    addFlatQuad(bL, bB, bR, bF)
  }.build()

  private fun buildSwordGrip(gripLen: Float, gripR: Float): GlMesh = MeshBuilder().apply {
    // Oiled leather/oak wrapped grip handle below the crossguard
    addCylinder(0f, -gripLen * 0.5f, 0f, gripR * 0.90f, gripR * 1.05f, gripLen, 10)
    // Waist rings hinting at cord wrap
    addCylinder(0f, -gripLen * 0.33f, 0f, gripR * 1.12f, gripR * 1.12f, 0.016f, 10)
    addCylinder(0f, -gripLen * 0.67f, 0f, gripR * 1.08f, gripR * 1.08f, 0.016f, 10)
  }.build()

  private fun buildSwordGuard(guardHalfW: Float, gripLen: Float): GlMesh = MeshBuilder().apply {
    // Forged steel/brass crossguard with flared quillon tips
    addBox(0f, 0f, 0f, guardHalfW * 2f, 0.036f, 0.056f)
    addSphere(-guardHalfW, 0.006f, 0f, 0.028f, 6, 8)
    addSphere(guardHalfW, 0.006f, 0f, 0.028f, 6, 8)
    // Blade rain-guard collar
    addBox(0f, 0.026f, 0f, guardHalfW * 0.72f, 0.024f, 0.062f)
    // Faceted wheel pommel at bottom of grip
    addCylinder(0f, -gripLen - 0.032f, 0f, 0.050f, 0.050f, 0.032f, 8)
    addSphere(0f, -gripLen - 0.032f, 0f, 0.038f, 6, 8)
  }.build()
}
