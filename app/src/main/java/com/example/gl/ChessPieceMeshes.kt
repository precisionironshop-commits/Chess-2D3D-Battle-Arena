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

  val tabletop: GlMesh = MeshBuilder().apply {
    addPlaneQuad(42f, 42f, -0.34f, 10f, 10f)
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

  val bucklerShield: GlMesh = MeshBuilder().apply {
    addCylinder(0f, 0f, 0f, 0.24f, 0.24f, 0.055f, 14)
    addSphere(0f, 0.03f, 0f, 0.075f, 6, 10)
  }.build()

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

  // Epic Battle Props!
  val vikingHelmet: GlMesh = buildVikingHelmet()
  val vikingHorns: GlMesh = buildVikingHorns()
  val warhammerWood: GlMesh = buildWarhammerWood()
  val warhammerBrass: GlMesh = buildWarhammerBrass()
  val barbarianShoulders: GlMesh = buildBarbarianShoulders()

  val joustLance: GlMesh = buildJoustLance()
  val knightShield: GlMesh = buildKnightShield()
  val knightPlume: GlMesh = buildKnightPlume()

  val siegeCannonBarrel: GlMesh = buildSiegeCannonBarrel()
  val siegeCannonCarriage: GlMesh = buildSiegeCannonCarriage()

  val bishopCrozier: GlMesh = buildBishopCrozier()
  val lightningBolt: GlMesh = buildLightningBolt()

  val swordBlade: GlMesh = buildSwordBlade(length = 1.15f, width = 0.095f)
  val royalSwordBlade: GlMesh = buildSwordBlade(length = 1.42f, width = 0.14f)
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

  val unitDisc: GlMesh = MeshBuilder().apply {
    addCylinder(0f, 0f, 0f, 1f, 1f, 0.16f, 22)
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

  private fun buildWarhammerWood(): GlMesh = MeshBuilder().apply {
    // Long sturdy handle extending along +Y from grip origin (0,0,0)
    addCylinder(0f, 0.42f, 0f, 0.042f, 0.048f, 1.12f, 10)
    // Huge chunky barrel warhammer head along X axis!
    addCylinder(0f, 0.96f, 0f, 0.22f, 0.22f, 0.66f, 14, axisY = false)
  }.build()

  private fun buildWarhammerBrass(): GlMesh = MeshBuilder().apply {
    // Brass binding hoops on the giant hammer head
    addCylinder(-0.27f, 0.96f, 0f, 0.238f, 0.238f, 0.06f, 14, axisY = false)
    addCylinder(0.27f, 0.96f, 0f, 0.238f, 0.238f, 0.06f, 14, axisY = false)
    addCylinder(0f, 0.96f, 0f, 0.235f, 0.235f, 0.07f, 14, axisY = false)
    // Iron cap pommel & collar
    addSphere(0f, -0.14f, 0f, 0.068f, 6, 8)
    addCylinder(0f, 0.72f, 0f, 0.068f, 0.072f, 0.09f, 10)
  }.build()

  private fun buildJoustLance(): GlMesh = MeshBuilder().apply {
    // Pointing forward along -Z
    addTubeSegment(Vec3(0f, 0f, 0.28f), Vec3(0f, 0f, -0.05f), 0.055f, 0.135f, 10)
    addTubeSegment(Vec3(0f, 0f, -0.05f), Vec3(0f, 0f, -1.35f), 0.095f, 0.015f, 10)
  }.build()

  private fun buildKnightShield(): GlMesh = MeshBuilder().apply {
    addBox(0f, 0f, 0f, 0.055f, 0.42f, 0.34f)
    addCylinder(0f, 0f, 0f, 0.065f, 0.065f, 0.08f, 10, axisY = false)
  }.build()

  private fun buildKnightPlume(): GlMesh = MeshBuilder().apply {
    addTubeSegment(Vec3(0f, 0f, 0.02f), Vec3(0f, 0.18f, 0.12f), 0.055f, 0.085f, 8)
    addTubeSegment(Vec3(0f, 0.18f, 0.12f), Vec3(0f, 0.08f, 0.30f), 0.082f, 0.022f, 8)
  }.build()

  private fun buildSiegeCannonBarrel(): GlMesh = MeshBuilder().apply {
    // Facing -Z
    addTubeSegment(Vec3(0f, 0f, 0.22f), Vec3(0f, 0f, -0.58f), 0.16f, 0.115f, 14)
    addTubeSegment(Vec3(0f, 0f, -0.56f), Vec3(0f, 0f, -0.64f), 0.142f, 0.138f, 14)
    addSphere(0f, 0f, 0.25f, 0.12f, 8, 12)
  }.build()

  private fun buildSiegeCannonCarriage(): GlMesh = MeshBuilder().apply {
    addBox(0f, -0.10f, 0.02f, 0.42f, 0.14f, 0.42f)
    addCylinder(-0.24f, -0.12f, 0f, 0.15f, 0.15f, 0.06f, 14, axisY = false)
    addCylinder(0.24f, -0.12f, 0f, 0.15f, 0.15f, 0.06f, 14, axisY = false)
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

  private fun buildSwordBlade(length: Float, width: Float): GlMesh = MeshBuilder().apply {
    // Handle & pommel
    addCylinder(0f, -0.14f, 0f, 0.032f, 0.036f, 0.26f, 8)
    addSphere(0f, -0.28f, 0f, 0.055f, 6, 8)
    // Crossguard
    addBox(0f, 0f, 0f, width * 3.1f, 0.065f, 0.085f)
    // Tapered double-edged blade extending along +Y
    addTubeSegment(Vec3(0f, 0.03f, 0f), Vec3(0f, length * 0.82f, 0f), width * 0.72f, width * 0.56f, 4)
    addTubeSegment(Vec3(0f, length * 0.82f, 0f), Vec3(0f, length, 0f), width * 0.56f, 0.008f, 4)
  }.build()
}
