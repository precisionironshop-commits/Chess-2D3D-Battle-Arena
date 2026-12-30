package com.example.gl

import android.opengl.GLES20
import android.opengl.Matrix
import com.example.chess.TabletopArena
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full 3D tabletop + spacious room/courtyard architecture (expanded to keep cameras comfortably inside):
 * - TAVERN: Planked oak tavern table, Tudor hall walls, barrels, grand stone fireplace with live fire
 * - COURTYARD: Weathered timber table, castle battlements, corner watchtowers, torches
 * - LIBRARY: Classic walnut study table, Persian rug, floor-to-ceiling wood bookshelves & ladder
 */
class ArenaEnvironment {
  // ---- Shared Table Geometry (top sits exactly at y = -0.34 right under board & side trays) ----
  private val tableTop: GlMesh = MeshBuilder().apply {
    addBox(0f, -0.51f, 0f, 14.5f, 0.34f, 10.2f, 2.2f)
  }.build()

  private val tableTrimH: GlMesh = MeshBuilder().apply {
    addBox(0f, -0.51f, 0f, 14.72f, 0.40f, 0.24f, 2.0f)
  }.build()

  private val tableTrimV: GlMesh = MeshBuilder().apply {
    addBox(0f, -0.51f, 0f, 0.24f, 0.40f, 10.42f, 2.0f)
  }.build()

  private val tableApronH: GlMesh = MeshBuilder().apply {
    addBox(0f, -0.89f, 0f, 13.1f, 0.44f, 0.26f, 2.0f)
  }.build()

  private val tableApronV: GlMesh = MeshBuilder().apply {
    addBox(0f, -0.89f, 0f, 0.26f, 0.44f, 8.9f, 2.0f)
  }.build()

  private val tableLeg: GlMesh = MeshBuilder().apply {
    addCylinder(0f, -2.44f, 0f, 0.34f, 0.44f, 3.52f, 12)
    addBox(0f, -4.08f, 0f, 0.88f, 0.24f, 0.88f, 1.0f)
    addBox(0f, -0.82f, 0f, 0.94f, 0.32f, 0.94f, 1.0f)
  }.build()

  private val tableCornerBracket: GlMesh = MeshBuilder().apply {
    addBox(0f, -0.49f, 0f, 0.42f, 0.42f, 0.42f, 1.0f)
  }.build()

  // Expanded room floor (48×48) spanning well past all perimeter walls at ±21.5
  private val floorPlane: GlMesh = MeshBuilder().apply {
    addPlaneQuad(48f, 48f, -4.20f, 10f, 10f)
  }.build()

  // ---- Expanded Castle Courtyard Architecture (walls at ±21.5) ----
  private val castleWallH: GlMesh = MeshBuilder().apply {
    // Curtain wall from floor y=-4.2 to y=+5.8 (10.0 tall, 44.0 wide)
    addBox(0f, 0.8f, 0f, 44.0f, 10.0f, 1.8f, 5.5f)
    // Battlement merlons spanning full wall
    for (i in -8..8) {
      addBox(i * 2.55f, 6.75f, 0f, 1.42f, 1.95f, 1.95f, 1.4f)
    }
    // Stone pilasters / buttresses for bold shadow relief
    for (px in floatArrayOf(-15.0f, -7.8f, 0f, 7.8f, 15.0f)) {
      addBox(px, 0.6f, 0.85f, 1.45f, 9.8f, 0.95f, 2.2f)
    }
  }.build()

  private val castleTower: GlMesh = MeshBuilder().apply {
    addBox(0f, 2.6f, 0f, 5.6f, 13.6f, 5.6f, 3.0f)
    addBox(0f, 9.75f, 0f, 6.3f, 0.85f, 6.3f, 3.0f)
    for (sx in floatArrayOf(-2.25f, 2.25f)) {
      for (sz in floatArrayOf(-2.25f, 2.25f)) {
        addBox(sx, 10.85f, sz, 1.45f, 1.45f, 1.45f, 1.2f)
      }
    }
  }.build()

  private val courtyardHedge: GlMesh = MeshBuilder().apply {
    addBox(0f, -3.05f, 0f, 5.8f, 2.30f, 1.75f, 2.6f)
  }.build()

  private val wallTorchBracket: GlMesh = MeshBuilder().apply {
    addBox(0f, 0f, 0f, 0.24f, 1.35f, 0.24f, 1f)
    addCylinder(0f, 0.72f, 0.20f, 0.16f, 0.34f, 0.36f, 10)
  }.build()

  // ---- Expanded Tavern Room & Grand Stone Fireplace (walls at ±21.5) ----
  private val roomWallH: GlMesh = MeshBuilder().apply {
    addBox(0f, 3.2f, 0f, 44.6f, 14.8f, 0.9f, 5.0f)
  }.build()

  private val roomWainscotH: GlMesh = MeshBuilder().apply {
    addBox(0f, -2.05f, 0.48f, 44.6f, 4.3f, 0.28f, 5.5f)
    addBox(0f, 0.15f, 0.56f, 44.6f, 0.32f, 0.42f, 5.5f)
  }.build()

  private val timberPost: GlMesh = MeshBuilder().apply {
    addBox(0f, 3.2f, 0f, 0.92f, 14.8f, 0.85f, 3.0f)
  }.build()

  private val fireplaceStone: GlMesh = MeshBuilder().apply {
    // Raised grand hearth slab
    addBox(0f, -3.05f, 1.75f, 12.2f, 2.30f, 3.6f, 2.8f)
    // Thick masonry piers
    addBox(-4.2f, 0.85f, 1.25f, 2.85f, 6.10f, 2.75f, 2.4f)
    addBox(4.2f, 0.85f, 1.25f, 2.85f, 6.10f, 2.75f, 2.4f)
    // Heavy stone lintel & tall chimney breast
    addBox(0f, 4.45f, 1.25f, 11.4f, 1.75f, 2.75f, 3.0f)
    addBox(0f, 7.85f, 1.0f, 8.6f, 5.4f, 2.2f, 2.8f)
  }.build()

  private val fireplaceBackBox: GlMesh = MeshBuilder().apply {
    addBox(0f, 0.75f, 0.38f, 5.9f, 5.8f, 0.72f, 1.0f)
  }.build()

  private val fireplaceMantel: GlMesh = MeshBuilder().apply {
    addBox(0f, 3.72f, 1.98f, 12.4f, 0.52f, 2.05f, 2.6f)
  }.build()

  private val firewoodLogs: GlMesh = MeshBuilder().apply {
    addCylinder(-0.18f, -1.42f, 1.38f, 0.36f, 0.34f, 3.35f, 10, axisY = false)
    addTubeSegment(Vec3(-1.35f, -1.62f, 0.85f), Vec3(1.50f, -0.92f, 1.85f), 0.30f, 0.24f, 9)
    addTubeSegment(Vec3(1.42f, -1.58f, 0.92f), Vec3(-1.26f, -0.98f, 1.78f), 0.28f, 0.22f, 9)
  }.build()

  private val flameCone: GlMesh = MeshBuilder().apply {
    addCylinder(0f, 0.55f, 0f, 0.42f, 0.02f, 1.12f, 10)
  }.build()

  private val aleBarrel: GlMesh = MeshBuilder().apply {
    addLathe(
      listOf(
        0.92f to 0f,
        1.14f to 0.72f,
        1.20f to 1.50f,
        1.14f to 2.28f,
        0.92f to 3.00f,
      ),
      segments = 14,
    )
  }.build()

  private val barrelHoops: GlMesh = MeshBuilder().apply {
    addCylinder(0f, 0.52f, 0f, 1.13f, 1.14f, 0.16f, 14)
    addCylinder(0f, 2.48f, 0f, 1.14f, 1.13f, 0.16f, 14)
  }.build()

  private val tankardMesh: GlMesh = MeshBuilder().apply {
    addCylinder(0f, 0.24f, 0f, 0.16f, 0.14f, 0.48f, 12)
    addBox(0.18f, 0.24f, 0f, 0.12f, 0.28f, 0.06f, 1f)
  }.build()

  private val mantelCandle: GlMesh = MeshBuilder().apply {
    addCylinder(0f, 0.42f, 0f, 0.28f, 0.22f, 0.84f, 12)
  }.build()

  // ---- Expanded Classic Old-Wood Library (walls at ±21.5) ----
  private val bookcasePanel: GlMesh = MeshBuilder().apply {
    addBox(0f, 2.8f, 0f, 8.4f, 14.0f, 0.8f, 1.0f)
  }.build()

  private val bookcaseFrame: GlMesh = MeshBuilder().apply {
    addBox(-4.26f, 2.8f, 0.34f, 0.68f, 14.3f, 0.98f, 2.2f)
    addBox(4.26f, 2.8f, 0.34f, 0.68f, 14.3f, 0.98f, 2.2f)
    addBox(0f, 9.85f, 0.48f, 9.4f, 0.95f, 1.25f, 2.6f)
    addBox(0f, -3.85f, 0.38f, 9.1f, 0.72f, 1.05f, 2.6f)
  }.build()

  private val libraryRugQuad: GlMesh = MeshBuilder().apply {
    addPlaneQuad(22.0f, 17.5f, -4.16f, 1f, 1f)
  }.build()

  private val rollingLadder: GlMesh = MeshBuilder().apply {
    addTubeSegment(Vec3(-0.92f, -4.18f, 2.15f), Vec3(-0.92f, 7.6f, 0.35f), 0.12f, 0.12f, 8)
    addTubeSegment(Vec3(0.92f, -4.18f, 2.15f), Vec3(0.92f, 7.6f, 0.35f), 0.12f, 0.12f, 8)
    for (i in 0..10) {
      val t = i / 10f
      val ry = -3.3f + t * 10.2f
      val rz = 1.98f - t * 1.52f
      addBox(0f, ry, rz, 1.92f, 0.12f, 0.30f, 1f)
    }
  }.build()

  private val deskBooks: GlMesh = MeshBuilder().apply {
    addBox(0f, 0.06f, 0f, 0.82f, 0.12f, 0.60f, 1f)
    addBox(0.04f, 0.18f, -0.02f, 0.72f, 0.11f, 0.52f, 1f)
    addBox(-0.02f, 0.29f, 0.03f, 0.64f, 0.10f, 0.46f, 1f)
  }.build()

  private val brassLampBase: GlMesh = MeshBuilder().apply {
    addCylinder(0f, 0.05f, 0f, 0.26f, 0.22f, 0.10f, 14)
    addCylinder(0f, 0.36f, 0f, 0.05f, 0.04f, 0.56f, 10)
    addCylinder(0f, 0.68f, 0f, 0.34f, 0.16f, 0.24f, 14)
  }.build()

  /**
   * Computes subtle ambient room point light for calm play (overridden during capture battles).
   */
  fun computeAmbientLight(
    arena: TabletopArena,
    timeSec: Float,
    outPosColorStrength: FloatArray,
  ) {
    when (arena) {
      TabletopArena.TAVERN -> {
        val flicker = 0.88f + 0.12f * sin(timeSec * 11.3f) + 0.07f * cos(timeSec * 19.7f)
        outPosColorStrength[0] = 0f
        outPosColorStrength[1] = 0.65f
        outPosColorStrength[2] = -14.8f
        outPosColorStrength[3] = 1.0f
        outPosColorStrength[4] = 0.58f
        outPosColorStrength[5] = 0.22f
        outPosColorStrength[6] = 6.2f * flicker
      }
      TabletopArena.LIBRARY -> {
        val pulse = 0.96f + 0.04f * sin(timeSec * 3.1f)
        outPosColorStrength[0] = 6.55f
        outPosColorStrength[1] = 0.72f
        outPosColorStrength[2] = -4.25f
        outPosColorStrength[3] = 1.0f
        outPosColorStrength[4] = 0.78f
        outPosColorStrength[5] = 0.42f
        outPosColorStrength[6] = 2.8f * pulse
      }
      TabletopArena.COURTYARD -> {
        val flicker = 0.90f + 0.10f * sin(timeSec * 9.1f)
        outPosColorStrength[0] = -12.5f
        outPosColorStrength[1] = 2.4f
        outPosColorStrength[2] = -15.5f
        outPosColorStrength[3] = 1.0f
        outPosColorStrength[4] = 0.68f
        outPosColorStrength[5] = 0.30f
        outPosColorStrength[6] = 3.2f * flicker
      }
    }
  }

  fun drawArena(
    arena: TabletopArena,
    textures: WoodTextures,
    timeSec: Float,
    modelMat: FloatArray,
    drawMesh: (GlMesh, Int, Float, Float, Float, Float, Float, Float) -> Unit,
    drawEmissive: (GlMesh, Float, Float, Float, Float) -> Unit,
    unitSphere: GlMesh,
  ) {
    when (arena) {
      TabletopArena.TAVERN -> drawTavern(textures, timeSec, modelMat, drawMesh, drawEmissive, unitSphere)
      TabletopArena.COURTYARD -> drawCourtyard(textures, timeSec, modelMat, drawMesh, drawEmissive, unitSphere)
      TabletopArena.LIBRARY -> drawLibrary(textures, timeSec, modelMat, drawMesh, drawEmissive, unitSphere)
    }
  }

  private fun drawTable(
    topTex: Int,
    frameTex: Int,
    accentTex: Int,
    topTint: Float,
    modelMat: FloatArray,
    drawMesh: (GlMesh, Int, Float, Float, Float, Float, Float, Float) -> Unit,
  ) {
    Matrix.setIdentityM(modelMat, 0)
    drawMesh(tableTop, topTex, topTint, topTint * 0.95f, topTint * 0.90f, 18f, 0.22f, 1f)

    for (sz in PAIR_TABLE_TRIM_Z) {
      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, 0f, 0f, sz)
      drawMesh(tableTrimH, frameTex, 0.92f, 0.86f, 0.80f, 24f, 0.28f, 1f)
    }
    for (sx in PAIR_TABLE_TRIM_X) {
      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, sx, 0f, 0f)
      drawMesh(tableTrimV, frameTex, 0.92f, 0.86f, 0.80f, 24f, 0.28f, 1f)
    }
    for (sz in PAIR_APRON_Z) {
      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, 0f, 0f, sz)
      drawMesh(tableApronH, frameTex, 0.72f, 0.66f, 0.62f, 14f, 0.14f, 1f)
    }
    for (sx in PAIR_APRON_X) {
      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, sx, 0f, 0f)
      drawMesh(tableApronV, frameTex, 0.72f, 0.66f, 0.62f, 14f, 0.14f, 1f)
    }
    for (lx in PAIR_LEG_X) {
      for (lz in PAIR_LEG_Z) {
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, lx, 0f, lz)
        drawMesh(tableLeg, frameTex, 0.78f, 0.72f, 0.68f, 16f, 0.16f, 1f)
      }
    }
    for (cx in PAIR_TABLE_TRIM_X) {
      for (cz in PAIR_TABLE_TRIM_Z) {
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, cx, 0f, cz)
        drawMesh(tableCornerBracket, accentTex, 0.96f, 0.92f, 0.86f, 52f, 0.76f, 1f)
      }
    }
  }

  private fun drawCourtyard(
    textures: WoodTextures,
    timeSec: Float,
    modelMat: FloatArray,
    drawMesh: (GlMesh, Int, Float, Float, Float, Float, Float, Float) -> Unit,
    drawEmissive: (GlMesh, Float, Float, Float, Float) -> Unit,
    unitSphere: GlMesh,
  ) {
    Matrix.setIdentityM(modelMat, 0)
    drawMesh(floorPlane, textures.courtyardStone, 0.88f, 0.90f, 0.96f, 8f, 0.08f, 1f)

    drawTable(textures.plankedOak, textures.darkOak, textures.forgedIron, 0.92f, modelMat, drawMesh)

    // Expanded perimeter castle curtain walls (±21.5)
    drawWallTransform(0f, -21.5f, 0f, modelMat)
    drawMesh(castleWallH, textures.courtyardStone, 0.90f, 0.92f, 0.98f, 10f, 0.08f, 1f)
    drawWallTransform(0f, 21.5f, 180f, modelMat)
    drawMesh(castleWallH, textures.courtyardStone, 0.84f, 0.88f, 0.95f, 10f, 0.08f, 1f)
    drawWallTransform(-21.5f, 0f, 90f, modelMat)
    drawMesh(castleWallH, textures.courtyardStone, 0.86f, 0.89f, 0.96f, 10f, 0.08f, 1f)
    drawWallTransform(21.5f, 0f, -90f, modelMat)
    drawMesh(castleWallH, textures.courtyardStone, 0.86f, 0.89f, 0.96f, 10f, 0.08f, 1f)

    // 4 tall corner watchtowers
    for (tx in PAIR_WALL_POS) {
      for (tz in PAIR_WALL_POS) {
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, tx, 0f, tz)
        drawMesh(castleTower, textures.courtyardStone, 0.82f, 0.85f, 0.92f, 10f, 0.08f, 1f)
      }
    }

    // Low courtyard garden hedges flanking rear & front walls
    for (hx in PAIR_HEDGE_X) {
      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, hx, 0f, -19.2f)
      drawMesh(courtyardHedge, textures.hedgeFoliage, 0.88f, 0.96f, 0.84f, 6f, 0.04f, 1f)
      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, hx, 0f, 19.2f)
      drawMesh(courtyardHedge, textures.hedgeFoliage, 0.84f, 0.92f, 0.80f, 6f, 0.04f, 1f)
    }

    // Flickering forged-iron castle wall torches on rear buttresses
    val flicker = 0.86f + 0.14f * sin(timeSec * 12.5f)
    for (px in PAIR_TORCH_X) {
      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, px, 2.25f, -19.95f)
      drawMesh(wallTorchBracket, textures.forgedIron, 0.95f, 0.95f, 0.98f, 44f, 0.65f, 1f)
      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, px, 3.22f, -19.72f)
      Matrix.scaleM(modelMat, 0, 0.42f, 0.72f * flicker, 0.42f)
      drawEmissive(flameCone, 1.0f, 0.64f, 0.18f, 0.95f)
      drawScaledSphere(px, 3.32f, -19.72f, 0.76f * flicker, modelMat, unitSphere, drawEmissive, 1.0f, 0.66f, 0.24f, 0.28f)
    }
  }

  private fun drawTavern(
    textures: WoodTextures,
    timeSec: Float,
    modelMat: FloatArray,
    drawMesh: (GlMesh, Int, Float, Float, Float, Float, Float, Float) -> Unit,
    drawEmissive: (GlMesh, Float, Float, Float, Float) -> Unit,
    unitSphere: GlMesh,
  ) {
    Matrix.setIdentityM(modelMat, 0)
    drawMesh(floorPlane, textures.plankedOak, 0.72f, 0.66f, 0.60f, 14f, 0.14f, 1f)

    drawTable(textures.plankedOak, textures.darkOak, textures.forgedIron, 1.02f, modelMat, drawMesh)

    // Wooden tankard + flickering table candle at far back corner of the table
    Matrix.setIdentityM(modelMat, 0)
    Matrix.translateM(modelMat, 0, -6.62f, -0.34f, -4.35f)
    drawMesh(tankardMesh, textures.darkOak, 0.98f, 0.86f, 0.74f, 24f, 0.30f, 1f)
    Matrix.setIdentityM(modelMat, 0)
    Matrix.translateM(modelMat, 0, 6.62f, -0.34f, -4.35f)
    drawMesh(brassLampBase, textures.burnishedBrass, 1.0f, 0.92f, 0.74f, 52f, 0.72f, 1f)
    val cPulse = 0.88f + 0.12f * sin(timeSec * 14.2f)
    drawScaledSphere(6.62f, 0.32f, -4.35f, 0.24f * cPulse, modelMat, unitSphere, drawEmissive, 1.0f, 0.78f, 0.34f, 0.50f)

    // Spacious tavern plaster & wainscot walls (±21.5)
    drawWallTransform(0f, -21.5f, 0f, modelMat)
    drawMesh(roomWallH, textures.tavernPlaster, 0.86f, 0.78f, 0.68f, 6f, 0.04f, 1f)
    drawMesh(roomWainscotH, textures.darkOak, 0.86f, 0.76f, 0.66f, 14f, 0.12f, 1f)
    drawWallTransform(0f, 21.5f, 180f, modelMat)
    drawMesh(roomWallH, textures.tavernPlaster, 0.78f, 0.70f, 0.62f, 6f, 0.04f, 1f)
    drawMesh(roomWainscotH, textures.darkOak, 0.78f, 0.70f, 0.62f, 14f, 0.12f, 1f)
    drawWallTransform(-21.5f, 0f, 90f, modelMat)
    drawMesh(roomWallH, textures.tavernPlaster, 0.80f, 0.72f, 0.64f, 6f, 0.04f, 1f)
    drawMesh(roomWainscotH, textures.darkOak, 0.80f, 0.72f, 0.64f, 14f, 0.12f, 1f)
    drawWallTransform(21.5f, 0f, -90f, modelMat)
    drawMesh(roomWallH, textures.tavernPlaster, 0.80f, 0.72f, 0.64f, 6f, 0.04f, 1f)
    drawMesh(roomWainscotH, textures.darkOak, 0.80f, 0.72f, 0.64f, 14f, 0.12f, 1f)

    // Exposed Tudor timber vertical beams on rear & front walls
    for (bx in PAIR_BEAM_X) {
      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, bx, 0f, -20.85f)
      drawMesh(timberPost, textures.darkOak, 0.72f, 0.62f, 0.54f, 12f, 0.10f, 1f)
      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, bx, 0f, 20.85f)
      drawMesh(timberPost, textures.darkOak, 0.68f, 0.58f, 0.50f, 12f, 0.10f, 1f)
    }

    // ---- Grand Stone Tavern Fireplace centered on rear wall ----
    Matrix.setIdentityM(modelMat, 0)
    Matrix.translateM(modelMat, 0, 0f, 0f, -20.85f)
    drawMesh(fireplaceStone, textures.hearthStone, 0.96f, 0.90f, 0.84f, 10f, 0.10f, 1f)
    drawMesh(fireplaceBackBox, textures.forgedIron, 0.24f, 0.18f, 0.16f, 4f, 0.04f, 1f)
    drawMesh(fireplaceMantel, textures.darkOak, 0.92f, 0.80f, 0.70f, 18f, 0.18f, 1f)
    drawMesh(firewoodLogs, textures.darkOak, 0.42f, 0.28f, 0.18f, 6f, 0.04f, 1f)

    val emberGlow = 0.78f + 0.22f * sin(timeSec * 6.8f)
    drawScaledSphere(0f, -1.62f, -19.45f, 1.38f, modelMat, unitSphere, drawEmissive, 1.0f, 0.30f, 0.06f, 0.44f * emberGlow)

    // Tall roaring layered flames
    drawFlameTongue(0.0f, -1.32f, -19.42f, 1.85f, 3.15f, timeSec, 0.0f, modelMat, drawEmissive, 1.0f, 0.38f, 0.06f, 0.95f)
    drawFlameTongue(-0.92f, -1.36f, -19.36f, 1.32f, 2.38f, timeSec, 1.7f, modelMat, drawEmissive, 1.0f, 0.46f, 0.08f, 0.92f)
    drawFlameTongue(0.90f, -1.36f, -19.36f, 1.28f, 2.28f, timeSec, 3.1f, modelMat, drawEmissive, 1.0f, 0.46f, 0.08f, 0.92f)
    drawFlameTongue(0.0f, -1.24f, -19.28f, 1.15f, 2.30f, timeSec, 4.4f, modelMat, drawEmissive, 1.0f, 0.76f, 0.24f, 0.96f)
    drawFlameTongue(-0.44f, -1.24f, -19.24f, 0.86f, 1.74f, timeSec, 5.2f, modelMat, drawEmissive, 1.0f, 0.90f, 0.48f, 0.98f)
    drawFlameTongue(0.42f, -1.24f, -19.24f, 0.82f, 1.66f, timeSec, 2.6f, modelMat, drawEmissive, 1.0f, 0.90f, 0.48f, 0.98f)

    // Warm soft hearth halo floating in front of firebox
    drawScaledSphere(0f, 0.35f, -18.85f, 3.10f * emberGlow, modelMat, unitSphere, drawEmissive, 1.0f, 0.52f, 0.14f, 0.17f)

    // Rising ambient fireplace sparks
    for (i in 0 until 7) {
      val phase = (timeSec * 0.50f + i * 0.143f) % 1.0f
      val sx = sin(timeSec * 2.1f + i * 1.9f) * 1.15f
      val sy = -0.85f + phase * 4.8f
      val sz = -19.25f + cos(timeSec * 1.8f + i * 1.3f) * 0.36f
      val alpha = (1f - phase) * 0.92f
      drawScaledSphere(sx, sy, sz, 0.085f, modelMat, unitSphere, drawEmissive, 1.0f, 0.78f, 0.26f, alpha)
    }

    // Large oak ale barrels flanking fireplace
    for (bx in PAIR_BARREL_X) {
      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, bx, -4.20f, -18.6f)
      drawMesh(aleBarrel, textures.plankedOak, 0.88f, 0.74f, 0.62f, 16f, 0.16f, 1f)
      drawMesh(barrelHoops, textures.forgedIron, 0.90f, 0.92f, 0.96f, 44f, 0.64f, 1f)
    }

    // Brass mantel candlesticks
    for (mx in PAIR_MANTEL_X) {
      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, mx, 3.98f, -18.92f)
      drawMesh(mantelCandle, textures.burnishedBrass, 1.0f, 0.92f, 0.72f, 52f, 0.74f, 1f)
      drawScaledSphere(mx, 4.98f, -18.92f, 0.36f * cPulse, modelMat, unitSphere, drawEmissive, 1.0f, 0.78f, 0.32f, 0.45f)
    }
  }

  private fun drawLibrary(
    textures: WoodTextures,
    timeSec: Float,
    modelMat: FloatArray,
    drawMesh: (GlMesh, Int, Float, Float, Float, Float, Float, Float) -> Unit,
    drawEmissive: (GlMesh, Float, Float, Float, Float) -> Unit,
    unitSphere: GlMesh,
  ) {
    Matrix.setIdentityM(modelMat, 0)
    drawMesh(floorPlane, textures.libraryFloor, 0.82f, 0.74f, 0.66f, 22f, 0.24f, 1f)
    Matrix.setIdentityM(modelMat, 0)
    drawMesh(libraryRugQuad, textures.libraryRug, 0.96f, 0.90f, 0.86f, 8f, 0.06f, 1f)

    drawTable(textures.mahoganyFrame, textures.darkOak, textures.burnishedBrass, 1.08f, modelMat, drawMesh)

    Matrix.setIdentityM(modelMat, 0)
    Matrix.translateM(modelMat, 0, -6.58f, -0.34f, -4.25f)
    Matrix.rotateM(modelMat, 0, 14f, 0f, 1f, 0f)
    drawMesh(deskBooks, textures.leatherCrimson, 0.96f, 0.86f, 0.78f, 14f, 0.16f, 1f)

    Matrix.setIdentityM(modelMat, 0)
    Matrix.translateM(modelMat, 0, 6.55f, -0.34f, -4.25f)
    drawMesh(brassLampBase, textures.burnishedBrass, 1.0f, 0.94f, 0.76f, 60f, 0.82f, 1f)
    val glow = 0.94f + 0.06f * sin(timeSec * 3.4f)
    drawScaledSphere(6.55f, 0.22f, -4.25f, 0.38f * glow, modelMat, unitSphere, drawEmissive, 1.0f, 0.84f, 0.44f, 0.44f)

    // Spacious floor-to-ceiling old-wood bookshelves lining all 4 walls (±21.5)
    for (bPos in PAIR_BOOKCASE_POS) {
      drawWallTransform(bPos, -21.2f, 0f, modelMat)
      drawMesh(bookcasePanel, textures.bookshelfTex, 0.98f, 0.92f, 0.86f, 10f, 0.10f, 1f)
      drawMesh(bookcaseFrame, textures.mahoganyFrame, 1.0f, 0.88f, 0.78f, 24f, 0.28f, 1f)

      drawWallTransform(bPos, 21.2f, 180f, modelMat)
      drawMesh(bookcasePanel, textures.bookshelfTex, 0.92f, 0.86f, 0.80f, 10f, 0.10f, 1f)
      drawMesh(bookcaseFrame, textures.mahoganyFrame, 0.94f, 0.82f, 0.72f, 24f, 0.28f, 1f)

      drawWallTransform(-21.2f, bPos, 90f, modelMat)
      drawMesh(bookcasePanel, textures.bookshelfTex, 0.94f, 0.88f, 0.82f, 10f, 0.10f, 1f)
      drawMesh(bookcaseFrame, textures.mahoganyFrame, 0.96f, 0.84f, 0.74f, 24f, 0.28f, 1f)

      drawWallTransform(21.2f, bPos, -90f, modelMat)
      drawMesh(bookcasePanel, textures.bookshelfTex, 0.94f, 0.88f, 0.82f, 10f, 0.10f, 1f)
      drawMesh(bookcaseFrame, textures.mahoganyFrame, 0.96f, 0.84f, 0.74f, 24f, 0.28f, 1f)
    }

    // Wooden rolling ladder leaning against the rear bookcase
    Matrix.setIdentityM(modelMat, 0)
    Matrix.translateM(modelMat, 0, 4.4f, 0f, -20.8f)
    drawMesh(rollingLadder, textures.darkOak, 1.02f, 0.88f, 0.74f, 20f, 0.24f, 1f)
  }

  private fun drawFlameTongue(
    cx: Float, baseY: Float, cz: Float,
    baseRadius: Float, height: Float,
    timeSec: Float, phaseOffset: Float,
    modelMat: FloatArray,
    drawEmissive: (GlMesh, Float, Float, Float, Float) -> Unit,
    r: Float, g: Float, b: Float, alpha: Float,
  ) {
    val swayX = sin(timeSec * 8.4f + phaseOffset) * 0.10f
    val stretchY = 0.86f + 0.22f * sin(timeSec * 12.1f + phaseOffset * 1.4f)
    val squashXZ = 0.92f + 0.10f * cos(timeSec * 9.7f + phaseOffset)
    Matrix.setIdentityM(modelMat, 0)
    Matrix.translateM(modelMat, 0, cx + swayX * 0.4f, baseY, cz)
    Matrix.rotateM(modelMat, 0, swayX * 42f, 0f, 0f, 1f)
    Matrix.scaleM(modelMat, 0, baseRadius * squashXZ, height * stretchY, baseRadius * squashXZ)
    drawEmissive(flameCone, r, g, b, alpha)
  }

  private fun drawScaledSphere(
    x: Float, y: Float, z: Float, radius: Float,
    modelMat: FloatArray,
    unitSphere: GlMesh,
    drawEmissive: (GlMesh, Float, Float, Float, Float) -> Unit,
    r: Float, g: Float, b: Float, alpha: Float,
  ) {
    Matrix.setIdentityM(modelMat, 0)
    Matrix.translateM(modelMat, 0, x, y, z)
    Matrix.scaleM(modelMat, 0, radius, radius, radius)
    if (alpha < 0.9f) GLES20.glDepthMask(false)
    drawEmissive(unitSphere, r, g, b, alpha)
    if (alpha < 0.9f) GLES20.glDepthMask(true)
  }

  private fun drawWallTransform(tx: Float, tz: Float, rotY: Float, modelMat: FloatArray) {
    Matrix.setIdentityM(modelMat, 0)
    Matrix.translateM(modelMat, 0, tx, 0f, tz)
    if (rotY != 0f) Matrix.rotateM(modelMat, 0, rotY, 0f, 1f, 0f)
  }

  companion object {
    private val PAIR_TABLE_TRIM_X = floatArrayOf(-7.26f, 7.26f)
    private val PAIR_TABLE_TRIM_Z = floatArrayOf(-5.12f, 5.12f)
    private val PAIR_APRON_X = floatArrayOf(-6.45f, 6.45f)
    private val PAIR_APRON_Z = floatArrayOf(-4.35f, 4.35f)
    private val PAIR_LEG_X = floatArrayOf(-6.20f, 6.20f)
    private val PAIR_LEG_Z = floatArrayOf(-4.10f, 4.10f)
    private val PAIR_WALL_POS = floatArrayOf(-21.5f, 21.5f)
    private val PAIR_HEDGE_X = floatArrayOf(-11.8f, 11.8f)
    private val PAIR_TORCH_X = floatArrayOf(-7.8f, 7.8f)
    private val PAIR_BEAM_X = floatArrayOf(-16.5f, -9.0f, 9.0f, 16.5f)
    private val PAIR_BARREL_X = floatArrayOf(-8.6f, 8.6f)
    private val PAIR_MANTEL_X = floatArrayOf(-4.5f, 4.5f)
    private val PAIR_BOOKCASE_POS = floatArrayOf(-17.0f, -8.5f, 0f, 8.5f, 17.0f)
  }
}
