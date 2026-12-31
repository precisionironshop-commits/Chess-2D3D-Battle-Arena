package com.example.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.opengl.GLES20
import android.opengl.GLUtils
import com.example.chess.BoardTheme
import com.example.chess.TabletopArena
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class WoodTextures {
  var currentTheme: BoardTheme? = null
    private set
  var currentArena: TabletopArena? = null
    private set

  var mapleSquare: Int = 0; private set
  var walnutSquare: Int = 0; private set
  var mahoganyFrame: Int = 0; private set
  var whiteWoodPiece: Int = 0; private set
  var blackWoodPiece: Int = 0; private set
  var brushedSteel: Int = 0; private set
  var polishedSteel: Int = 0; private set
  var forgedIron: Int = 0; private set
  var darkOak: Int = 0; private set
  var burnishedBrass: Int = 0; private set

  // Coordinate strips & persistent battle decal textures
  var filesStripTex: Int = 0; private set
  var filesStripFlippedTex: Int = 0; private set
  var ranksStripTex: Int = 0; private set
  var ranksStripFlippedTex: Int = 0; private set
  var scorchDecalTex: Int = 0; private set
  var crackDecalTex: Int = 0; private set

  // 3D arena environment textures
  var plankedOak: Int = 0; private set
  var tavernPlaster: Int = 0; private set
  var hearthStone: Int = 0; private set
  var courtyardStone: Int = 0; private set
  var libraryFloor: Int = 0; private set
  var libraryRug: Int = 0; private set
  var bookshelfTex: Int = 0; private set
  var leatherCrimson: Int = 0; private set
  var hedgeFoliage: Int = 0; private set

  init {
    brushedSteel = uploadMetalBitmap(128, 178, 186, 198, 224, 232, 240)
    polishedSteel = uploadMetalBitmap(128, 168, 178, 192, 238, 244, 250)
    forgedIron = uploadCastIronBitmap(128, 52, 56, 62, 108, 114, 122)
    darkOak = uploadWoodBitmap(128, 92, 58, 34, 48, 29, 16, 15f, 3.2f, false)
    scorchDecalTex = uploadScorchDecal(128)
    crackDecalTex = uploadCrackDecal(128)
    plankedOak = uploadPlankedWoodBitmap(256, 116, 74, 42, 68, 41, 22)
    tavernPlaster = uploadPlasterBitmap(128, 168, 146, 116)
    hearthStone = uploadStoneBlockBitmap(256, baseTone = 94f, warmth = 6f, mortarTone = 38f)
    courtyardStone = uploadStoneBlockBitmap(256, baseTone = 132f, warmth = -4f, mortarTone = 62f)
    libraryFloor = uploadPlankedWoodBitmap(256, 98, 60, 34, 54, 31, 16)
    libraryRug = uploadPersianRugBitmap(256)
    bookshelfTex = uploadBookshelfBitmap(512, 256)
    leatherCrimson = uploadFeltBitmap(128, 96, 30, 28)
    hedgeFoliage = uploadFoliageBitmap(128)
    applyTheme(BoardTheme.CLASSIC, TabletopArena.TAVERN)
  }

  fun ensureTheme(theme: BoardTheme, arena: TabletopArena = TabletopArena.TAVERN) {
    if (currentTheme != theme || currentArena != arena) {
      applyTheme(theme, arena)
    }
  }

  private fun applyTheme(theme: BoardTheme, arena: TabletopArena) {
    deleteIfValid(mapleSquare, walnutSquare, mahoganyFrame, whiteWoodPiece, blackWoodPiece, burnishedBrass, filesStripTex, filesStripFlippedTex, ranksStripTex, ranksStripFlippedTex)

    when (theme) {
      BoardTheme.CLASSIC -> {
        mapleSquare = uploadWoodBitmap(128, 228, 196, 148, 192, 152, 98, 11f, 2.4f, false)
        walnutSquare = uploadWoodBitmap(128, 104, 66, 40, 64, 38, 22, 12f, 2.8f, false)
        mahoganyFrame = uploadWoodBitmap(128, 76, 42, 24, 46, 23, 12, 16f, 3.0f, false)
        whiteWoodPiece = uploadWoodBitmap(128, 238, 216, 178, 204, 174, 128, 3.5f, 18f, true)
        blackWoodPiece = uploadWoodBitmap(128, 74, 52, 38, 44, 30, 21, 4.0f, 19f, true)
        burnishedBrass = uploadMetalBitmap(128, 198, 152, 68, 246, 210, 122)
        val labelColor = Color.rgb(236, 198, 116)
        filesStripTex = uploadFileStrip(listOf("A", "B", "C", "D", "E", "F", "G", "H"), labelColor)
        filesStripFlippedTex = uploadFileStrip(listOf("H", "G", "F", "E", "D", "C", "B", "A"), labelColor)
        ranksStripTex = uploadRankStrip(listOf("8", "7", "6", "5", "4", "3", "2", "1"), labelColor)
        ranksStripFlippedTex = uploadRankStrip(listOf("1", "2", "3", "4", "5", "6", "7", "8"), labelColor)
      }
      BoardTheme.NORDIC -> {
        mapleSquare = uploadWoodBitmap(128, 218, 210, 194, 184, 175, 158, 9f, 2.0f, false)
        walnutSquare = uploadWoodBitmap(128, 86, 100, 112, 58, 69, 78, 13f, 2.6f, false)
        mahoganyFrame = uploadWoodBitmap(128, 56, 62, 68, 36, 40, 46, 15f, 2.8f, false)
        whiteWoodPiece = uploadWoodBitmap(128, 236, 232, 224, 200, 194, 184, 3.2f, 16f, true)
        blackWoodPiece = uploadWoodBitmap(128, 64, 72, 82, 38, 44, 52, 3.8f, 18f, true)
        burnishedBrass = uploadMetalBitmap(128, 172, 184, 196, 226, 234, 242)
        val labelColor = Color.rgb(212, 222, 232)
        filesStripTex = uploadFileStrip(listOf("A", "B", "C", "D", "E", "F", "G", "H"), labelColor)
        filesStripFlippedTex = uploadFileStrip(listOf("H", "G", "F", "E", "D", "C", "B", "A"), labelColor)
        ranksStripTex = uploadRankStrip(listOf("8", "7", "6", "5", "4", "3", "2", "1"), labelColor)
        ranksStripFlippedTex = uploadRankStrip(listOf("1", "2", "3", "4", "5", "6", "7", "8"), labelColor)
      }
      BoardTheme.OBSIDIAN -> {
        mapleSquare = uploadMarbleBitmap(128, 234, 228, 220, 172, 164, 156)
        walnutSquare = uploadMarbleBitmap(128, 48, 46, 52, 22, 20, 26)
        mahoganyFrame = uploadWoodBitmap(128, 34, 28, 32, 16, 13, 17, 14f, 2.4f, false)
        whiteWoodPiece = uploadMarbleBitmap(128, 242, 238, 232, 186, 178, 168)
        blackWoodPiece = uploadMarbleBitmap(128, 64, 58, 68, 30, 26, 34)
        burnishedBrass = uploadMetalBitmap(128, 214, 168, 138, 250, 214, 184)
        val labelColor = Color.rgb(242, 202, 170)
        filesStripTex = uploadFileStrip(listOf("A", "B", "C", "D", "E", "F", "G", "H"), labelColor)
        filesStripFlippedTex = uploadFileStrip(listOf("H", "G", "F", "E", "D", "C", "B", "A"), labelColor)
        ranksStripTex = uploadRankStrip(listOf("8", "7", "6", "5", "4", "3", "2", "1"), labelColor)
        ranksStripFlippedTex = uploadRankStrip(listOf("1", "2", "3", "4", "5", "6", "7", "8"), labelColor)
      }
      BoardTheme.CRIMSON_BONE -> {
        mapleSquare = uploadWoodBitmap(128, 224, 204, 174, 184, 162, 130, 10f, 2.2f, false)
        walnutSquare = uploadWoodBitmap(128, 128, 42, 48, 76, 20, 24, 13f, 2.6f, false)
        mahoganyFrame = uploadWoodBitmap(128, 56, 24, 28, 30, 12, 15, 15f, 2.8f, false)
        whiteWoodPiece = uploadWoodBitmap(128, 242, 230, 206, 206, 190, 160, 3.2f, 16f, true)
        blackWoodPiece = uploadWoodBitmap(128, 114, 34, 40, 62, 16, 20, 4.0f, 18f, true)
        burnishedBrass = uploadMetalBitmap(128, 188, 122, 74, 238, 178, 124)
        val labelColor = Color.rgb(236, 182, 132)
        filesStripTex = uploadFileStrip(listOf("A", "B", "C", "D", "E", "F", "G", "H"), labelColor)
        filesStripFlippedTex = uploadFileStrip(listOf("H", "G", "F", "E", "D", "C", "B", "A"), labelColor)
        ranksStripTex = uploadRankStrip(listOf("8", "7", "6", "5", "4", "3", "2", "1"), labelColor)
        ranksStripFlippedTex = uploadRankStrip(listOf("1", "2", "3", "4", "5", "6", "7", "8"), labelColor)
      }
      BoardTheme.JADE_STEEL -> {
        mapleSquare = uploadMarbleBitmap(128, 206, 222, 208, 146, 168, 150)
        walnutSquare = uploadMarbleBitmap(128, 44, 98, 76, 20, 56, 44)
        mahoganyFrame = uploadWoodBitmap(128, 28, 46, 38, 14, 26, 22, 14f, 2.4f, false)
        whiteWoodPiece = uploadMarbleBitmap(128, 234, 240, 234, 174, 186, 176)
        blackWoodPiece = uploadMarbleBitmap(128, 40, 84, 68, 18, 46, 38)
        burnishedBrass = uploadMetalBitmap(128, 174, 192, 204, 230, 240, 248)
        val labelColor = Color.rgb(214, 232, 228)
        filesStripTex = uploadFileStrip(listOf("A", "B", "C", "D", "E", "F", "G", "H"), labelColor)
        filesStripFlippedTex = uploadFileStrip(listOf("H", "G", "F", "E", "D", "C", "B", "A"), labelColor)
        ranksStripTex = uploadRankStrip(listOf("8", "7", "6", "5", "4", "3", "2", "1"), labelColor)
        ranksStripFlippedTex = uploadRankStrip(listOf("1", "2", "3", "4", "5", "6", "7", "8"), labelColor)
      }
      BoardTheme.ROYAL_LAPIS -> {
        mapleSquare = uploadMarbleBitmap(128, 242, 228, 194, 196, 176, 134)
        walnutSquare = uploadMarbleBitmap(128, 36, 60, 128, 16, 30, 74)
        mahoganyFrame = uploadWoodBitmap(128, 20, 28, 54, 10, 14, 30, 14f, 2.2f, false)
        whiteWoodPiece = uploadMarbleBitmap(128, 250, 242, 218, 204, 186, 142)
        blackWoodPiece = uploadMarbleBitmap(128, 34, 54, 118, 16, 26, 66)
        burnishedBrass = uploadMetalBitmap(128, 226, 178, 58, 255, 224, 118)
        val labelColor = Color.rgb(250, 212, 108)
        filesStripTex = uploadFileStrip(listOf("A", "B", "C", "D", "E", "F", "G", "H"), labelColor)
        filesStripFlippedTex = uploadFileStrip(listOf("H", "G", "F", "E", "D", "C", "B", "A"), labelColor)
        ranksStripTex = uploadRankStrip(listOf("8", "7", "6", "5", "4", "3", "2", "1"), labelColor)
        ranksStripFlippedTex = uploadRankStrip(listOf("1", "2", "3", "4", "5", "6", "7", "8"), labelColor)
      }
    }
    currentTheme = theme
    currentArena = arena
  }

  private fun deleteIfValid(vararg ids: Int) {
    val valid = ids.filter { it > 0 }.toIntArray()
    if (valid.isNotEmpty()) {
      GLES20.glDeleteTextures(valid.size, valid, 0)
    }
  }

  private fun uploadWoodBitmap(
    size: Int,
    baseR: Int, baseG: Int, baseB: Int,
    grainR: Int, grainG: Int, grainB: Int,
    freqX: Float, freqY: Float,
    ringMode: Boolean,
  ): Int {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(size * size)
    for (y in 0 until size) {
      val ny = y.toFloat() / size
      for (x in 0 until size) {
        val nx = x.toFloat() / size
        val warp = sin(nx * 6.283f * 2f + ny * 4.1f) * 0.14f +
          cos(ny * 6.283f * 3f - nx * 2.7f) * 0.08f
        val wave = if (ringMode) {
          sin((ny * freqY + warp * 4f + sin(nx * 6.283f * freqX) * 0.12f) * 3.14159f)
        } else {
          sin((nx * freqX + warp * 5f + ny * freqY * 0.3f) * 3.14159f)
        }
        val fine = sin((nx * 55f + ny * 7f) * 3.14159f) * 0.08f
        val t = (0.5f + 0.5f * wave + fine).coerceIn(0f, 1f)
        val r = (grainR + (baseR - grainR) * t).toInt().coerceIn(0, 255)
        val g = (grainG + (baseG - grainG) * t).toInt().coerceIn(0, 255)
        val b = (grainB + (baseB - grainB) * t).toInt().coerceIn(0, 255)
        pixels[y * size + x] = Color.rgb(r, g, b)
      }
    }
    bmp.setPixels(pixels, 0, size, 0, 0, size, size)
    return uploadTexture(bmp, clamp = false)
  }

  private fun uploadMarbleBitmap(
    size: Int,
    baseR: Int, baseG: Int, baseB: Int,
    veinR: Int, veinG: Int, veinB: Int,
  ): Int {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(size * size)
    for (y in 0 until size) {
      val ny = y.toFloat() / size
      for (x in 0 until size) {
        val nx = x.toFloat() / size
        val turb = sin(nx * 9.2f + cos(ny * 7.4f) * 1.8f) * 0.45f +
          sin((nx + ny) * 14.0f + sin(ny * 12.0f)) * 0.25f
        val vein = abs(sin((nx * 3.2f + ny * 2.1f + turb) * 3.14159f)).coerceIn(0f, 1f)
        val t = vein * vein
        val r = (veinR + (baseR - veinR) * t).toInt().coerceIn(0, 255)
        val g = (veinG + (baseG - veinG) * t).toInt().coerceIn(0, 255)
        val b = (veinB + (baseB - veinB) * t).toInt().coerceIn(0, 255)
        pixels[y * size + x] = Color.rgb(r, g, b)
      }
    }
    bmp.setPixels(pixels, 0, size, 0, 0, size, size)
    return uploadTexture(bmp, clamp = false)
  }

  private fun uploadFeltBitmap(size: Int, br: Int, bg: Int, bb: Int): Int {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(size * size)
    var seed = 1337
    for (y in 0 until size) {
      for (x in 0 until size) {
        seed = (seed * 1103515245 + 12345) and 0x7fffffff
        val noise = ((seed shr 16) and 0xFF) / 255f - 0.5f
        val weave = sin(x * 0.9f) * cos(y * 0.9f) * 0.04f
        val d = (noise * 0.09f + weave)
        val r = (br + d * 42).toInt().coerceIn(8, 90)
        val g = (bg + d * 36).toInt().coerceIn(8, 80)
        val b = (bb + d * 32).toInt().coerceIn(8, 80)
        pixels[y * size + x] = Color.rgb(r, g, b)
      }
    }
    bmp.setPixels(pixels, 0, size, 0, 0, size, size)
    return uploadTexture(bmp, clamp = false)
  }

  private fun uploadPlankedWoodBitmap(
    size: Int,
    baseR: Int, baseG: Int, baseB: Int,
    grainR: Int, grainG: Int, grainB: Int,
  ): Int {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(size * size)
    val plankCount = 4
    val plankH = size / plankCount
    for (y in 0 until size) {
      val plank = y / plankH
      val ly = y % plankH
      val seamY = ly <= 1 || ly >= plankH - 1
      val plankTint = when (plank % 4) {
        0 -> 1.0f
        1 -> 0.89f
        2 -> 1.06f
        else -> 0.94f
      }
      val ny = y.toFloat() / size
      for (x in 0 until size) {
        val jointX = ((x + plank * (size / 2)) % size) < 2
        val nx = x.toFloat() / size
        val warp = sin(nx * 6.283f * 1.5f + plank * 1.7f) * 0.14f + cos(ny * 18.0f + nx * 4.0f) * 0.05f
        val wave = sin((ny * 24f + warp * 4f + plank * 2.1f) * 3.14159f)
        val fine = sin((nx * 14f + ny * 68f) * 3.14159f) * 0.07f
        val t = (0.5f + 0.5f * wave + fine).coerceIn(0f, 1f)
        val mul = if (seamY || jointX) 0.42f else plankTint
        val r = ((grainR + (baseR - grainR) * t) * mul).toInt().coerceIn(0, 255)
        val g = ((grainG + (baseG - grainG) * t) * mul).toInt().coerceIn(0, 255)
        val b = ((grainB + (baseB - grainB) * t) * mul).toInt().coerceIn(0, 255)
        pixels[y * size + x] = Color.rgb(r, g, b)
      }
    }
    bmp.setPixels(pixels, 0, size, 0, 0, size, size)
    return uploadTexture(bmp, clamp = false)
  }

  private fun uploadPlasterBitmap(size: Int, br: Int, bg: Int, bb: Int): Int {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(size * size)
    var seed = 2113
    for (y in 0 until size) {
      val ny = y.toFloat() / size
      for (x in 0 until size) {
        val nx = x.toFloat() / size
        seed = (seed * 1103515245 + 12345) and 0x7fffffff
        val grit = (((seed shr 16) and 0xFF) / 255f - 0.5f) * 14f
        val cloud = sin(nx * 12.56f + cos(ny * 9.42f)) * 7f + cos(ny * 15.7f) * 5f
        val d = grit + cloud
        pixels[y * size + x] = Color.rgb(
          (br + d).toInt().coerceIn(40, 235),
          (bg + d * 0.9f).toInt().coerceIn(35, 220),
          (bb + d * 0.75f).toInt().coerceIn(28, 195),
        )
      }
    }
    bmp.setPixels(pixels, 0, size, 0, 0, size, size)
    return uploadTexture(bmp, clamp = false)
  }

  private fun uploadStoneBlockBitmap(size: Int, baseTone: Float, warmth: Float, mortarTone: Float): Int {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(size * size)
    var seed = 4099
    val rows = 4
    val tileH = size / rows
    val tileW = size / 2
    for (y in 0 until size) {
      val row = y / tileH
      val ly = y % tileH
      val offset = if (row % 2 == 1) tileW / 2 else 0
      for (x in 0 until size) {
        val sx = (x + offset) % size
        val lx = sx % tileW
        val isMortar = ly < 3 || lx < 3
        val edgeBevel = ly < 6 || lx < 6
        seed = (seed * 1103515245 + 12345) and 0x7fffffff
        val grit = (((seed shr 16) and 0xFF) / 255f - 0.5f) * 20f
        val blockHash = ((row * 31 + (sx / tileW) * 17) % 5) * 6f - 10f
        val bevelDelta = if (edgeBevel && !isMortar) -10f else 0f
        val tone = if (isMortar) mortarTone else (baseTone + blockHash + bevelDelta)
        val r = (tone + grit + warmth).toInt().coerceIn(18, 220)
        val g = (tone + grit + warmth * 0.35f).toInt().coerceIn(18, 218)
        val b = (tone + grit - warmth * 0.85f).toInt().coerceIn(20, 224)
        pixels[y * size + x] = Color.rgb(r, g, b)
      }
    }
    bmp.setPixels(pixels, 0, size, 0, 0, size, size)
    return uploadTexture(bmp, clamp = false)
  }

  private fun uploadPersianRugBitmap(size: Int): Int {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    canvas.drawColor(Color.rgb(92, 24, 24))
    paint.style = Paint.Style.STROKE
    paint.color = Color.rgb(184, 144, 68)
    paint.strokeWidth = 10f
    canvas.drawRect(14f, 14f, size - 14f, size - 14f, paint)
    paint.color = Color.rgb(42, 22, 26)
    paint.strokeWidth = 6f
    canvas.drawRect(28f, 28f, size - 28f, size - 28f, paint)
    paint.color = Color.rgb(168, 128, 58)
    paint.strokeWidth = 4f
    canvas.drawRect(40f, 40f, size - 40f, size - 40f, paint)
    // Subtle woven corner diamonds
    paint.style = Paint.Style.FILL
    paint.color = Color.rgb(154, 114, 52)
    val c = size * 0.5f
    val path = android.graphics.Path().apply {
      moveTo(c, 58f); lineTo(size - 58f, c); lineTo(c, size - 58f); lineTo(58f, c); close()
    }
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 5f
    canvas.drawPath(path, paint)
    return uploadTexture(bmp, clamp = true)
  }

  private fun uploadBookshelfBitmap(w: Int, h: Int): Int {
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    // Flip Y so shelf ledges sit at the bottom when mapped onto OpenGL quad UVs (v=0 bottom, v=1 top)
    canvas.save()
    canvas.translate(0f, h.toFloat())
    canvas.scale(1f, -1f)
    // Dark recessed cabinet back
    canvas.drawColor(Color.rgb(34, 20, 12))

    val shelfCount = 4
    val shelfH = h.toFloat() / shelfCount
    val spineColors = intArrayOf(
      Color.rgb(112, 34, 30), // burgundy
      Color.rgb(38, 68, 46),  // forest green
      Color.rgb(34, 48, 76),  // navy
      Color.rgb(122, 82, 38), // saddle amber
      Color.rgb(86, 48, 28),  // chestnut
      Color.rgb(142, 118, 84),// antique parchment
      Color.rgb(74, 32, 38),  // oxblood
    )
    var seed = 7717
    fun nextRand(): Float {
      seed = (seed * 1103515245 + 12345) and 0x7fffffff
      return ((seed shr 16) and 0xFF) / 255f
    }

    for (s in 0 until shelfCount) {
      val bottomY = (s + 1) * shelfH - 7f
      var x = 6f
      while (x < w - 12f) {
        if (nextRand() < 0.08f) {
          x += 8f + nextRand() * 10f
          continue
        }
        val bw = 11f + nextRand() * 14f
        val bh = shelfH * (0.64f + nextRand() * 0.23f)
        val col = spineColors[(nextRand() * spineColors.size).toInt().coerceIn(0, spineColors.lastIndex)]
        paint.color = col
        canvas.drawRect(x, bottomY - bh, (x + bw - 1.5f).coerceAtMost(w - 4f), bottomY, paint)
        // Gold leaf spine bands
        paint.color = Color.rgb(212, 174, 96)
        canvas.drawRect(x + 1f, bottomY - bh + 6f, (x + bw - 2.5f).coerceAtMost(w - 4f), bottomY - bh + 8f, paint)
        canvas.drawRect(x + 1f, bottomY - 9f, (x + bw - 2.5f).coerceAtMost(w - 4f), bottomY - 7f, paint)
        // Spine edge highlight
        paint.color = Color.argb(46, 255, 240, 210)
        canvas.drawRect(x, bottomY - bh, x + 1.5f, bottomY, paint)
        x += bw
      }
      // Solid wooden shelf ledge
      paint.color = Color.rgb(86, 52, 28)
      canvas.drawRect(0f, bottomY, w.toFloat(), bottomY + 7f, paint)
      paint.color = Color.rgb(118, 76, 42)
      canvas.drawRect(0f, bottomY, w.toFloat(), bottomY + 2f, paint)
    }
    canvas.restore()
    return uploadTexture(bmp, clamp = false)
  }

  private fun uploadFoliageBitmap(size: Int): Int {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(size * size)
    var seed = 8821
    for (y in 0 until size) {
      for (x in 0 until size) {
        seed = (seed * 1103515245 + 12345) and 0x7fffffff
        val n = ((seed shr 16) and 0xFF) / 255f
        val d = sin(x * 0.45f) * cos(y * 0.45f) * 14f + (n - 0.5f) * 26f
        pixels[y * size + x] = Color.rgb(
          (48 + d * 0.7f).toInt().coerceIn(22, 92),
          (82 + d).toInt().coerceIn(36, 134),
          (44 + d * 0.6f).toInt().coerceIn(20, 82),
        )
      }
    }
    bmp.setPixels(pixels, 0, size, 0, 0, size, size)
    return uploadTexture(bmp, clamp = false)
  }

  private fun uploadMetalBitmap(
    size: Int,
    r0: Int, g0: Int, b0: Int,
    r1: Int, g1: Int, b1: Int,
  ): Int {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(size * size)
    var seed = 9187
    for (y in 0 until size) {
      val streakBase = abs(sin(y * 0.42f))
      for (x in 0 until size) {
        seed = (seed * 1664525 + 1013904223) and 0x7fffffff
        val n = ((seed shr 18) and 0xFF) / 255f * 0.16f
        val sheen = (streakBase * 0.55f + sin((x + y) * 0.12f) * 0.2f + n).coerceIn(0f, 1f)
        val r = (r0 + (r1 - r0) * sheen).toInt().coerceIn(0, 255)
        val g = (g0 + (g1 - g0) * sheen).toInt().coerceIn(0, 255)
        val b = (b0 + (b1 - b0) * sheen).toInt().coerceIn(0, 255)
        pixels[y * size + x] = Color.rgb(r, g, b)
      }
    }
    bmp.setPixels(pixels, 0, size, 0, 0, size, size)
    return uploadTexture(bmp, clamp = false)
  }

  private fun uploadCastIronBitmap(
    size: Int,
    r0: Int, g0: Int, b0: Int,
    r1: Int, g1: Int, b1: Int,
  ): Int {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(size * size)
    var seed = 5281
    for (y in 0 until size) {
      for (x in 0 until size) {
        seed = (seed * 1103515245 + 12345) and 0x7fffffff
        val pit = ((seed shr 16) and 0xFF) / 255f
        val macro = 0.5f + 0.5f * sin(x * 0.24f + cos(y * 0.21f) * 1.6f)
        val speck = if (pit < 0.14f) 0.12f else pit * 0.52f
        val t = (macro * 0.42f + speck).coerceIn(0f, 1f)
        val r = (r0 + (r1 - r0) * t).toInt().coerceIn(0, 255)
        val g = (g0 + (g1 - g0) * t).toInt().coerceIn(0, 255)
        val b = (b0 + (b1 - b0) * t).toInt().coerceIn(0, 255)
        pixels[y * size + x] = Color.rgb(r, g, b)
      }
    }
    bmp.setPixels(pixels, 0, size, 0, 0, size, size)
    return uploadTexture(bmp, clamp = false)
  }

  private fun uploadFileStrip(labels: List<String>, color: Int): Int {
    val w = 512; val h = 48
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      this.color = color
      textSize = 30f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val cellW = w / 8f
    val fm = paint.fontMetrics
    val baseline = h * 0.5f - (fm.ascent + fm.descent) * 0.5f
    labels.forEachIndexed { i, ch ->
      canvas.drawText(ch, cellW * (i + 0.5f), baseline, paint)
    }
    return uploadTexture(bmp, clamp = true)
  }

  private fun uploadRankStrip(labels: List<String>, color: Int): Int {
    val w = 48; val h = 512
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      this.color = color
      textSize = 30f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val cellH = h / 8f
    val fm = paint.fontMetrics
    labels.forEachIndexed { i, ch ->
      val cy = cellH * (i + 0.5f) - (fm.ascent + fm.descent) * 0.5f
      canvas.drawText(ch, w * 0.5f, cy, paint)
    }
    return uploadTexture(bmp, clamp = true)
  }

  private fun uploadScorchDecal(size: Int): Int {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val c = size * 0.5f
    val grad = RadialGradient(
      c, c, c * 0.9f,
      intArrayOf(
        Color.argb(215, 16, 10, 6),
        Color.argb(145, 38, 22, 12),
        Color.argb(40, 28, 16, 10),
        Color.argb(0, 0, 0, 0),
      ),
      floatArrayOf(0f, 0.36f, 0.72f, 1f),
      Shader.TileMode.CLAMP,
    )
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = grad }
    canvas.drawCircle(c, c, c * 0.92f, paint)
    return uploadTexture(bmp, clamp = true)
  }

  private fun uploadCrackDecal(size: Int): Int {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val c = size * 0.5f
    val dentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = RadialGradient(
        c, c, c * 0.65f,
        intArrayOf(Color.argb(140, 24, 15, 8), Color.argb(0, 24, 15, 8)),
        floatArrayOf(0f, 1f),
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawCircle(c, c, c * 0.65f, dentPaint)

    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.argb(190, 22, 14, 8)
      strokeWidth = 3.2f
      strokeCap = Paint.Cap.ROUND
    }
    val rays = 9
    for (i in 0 until rays) {
      val a = (i.toFloat() / rays) * 6.283f + (i % 2) * 0.2f
      val r1 = c * 0.14f
      val r2 = c * (0.58f + (i % 3) * 0.12f)
      val mx = c + cos(a + 0.08f) * (r1 + r2) * 0.48f
      val my = c + sin(a + 0.08f) * (r1 + r2) * 0.48f
      val ex = c + cos(a) * r2
      val ey = c + sin(a) * r2
      canvas.drawLine(c + cos(a) * r1, c + sin(a) * r1, mx, my, linePaint)
      canvas.drawLine(mx, my, ex, ey, linePaint)
    }
    return uploadTexture(bmp, clamp = true)
  }

  private fun uploadTexture(bmp: Bitmap, clamp: Boolean): Int {
    val ids = IntArray(1)
    GLES20.glGenTextures(1, ids, 0)
    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0])
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
    val wrap = if (clamp) GLES20.GL_CLAMP_TO_EDGE else GLES20.GL_REPEAT
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
    GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
    GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
    bmp.recycle()
    return ids[0]
  }
}
