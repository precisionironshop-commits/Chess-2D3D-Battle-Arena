package com.example.gl

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved triangle mesh: position (3), normal (3), texcoord (2) = 8 floats/vertex.
 */
class GlMesh(data: FloatArray) {
  val vertexCount: Int = data.size / 8
  val buffer: FloatBuffer = ByteBuffer
    .allocateDirect(data.size * 4)
    .order(ByteOrder.nativeOrder())
    .asFloatBuffer()
    .apply {
      put(data)
      position(0)
    }

  private var vboId: Int = 0
  private var vboEpoch: Int = -1

  fun ensureVbo(epoch: Int): Int {
    if (vboEpoch == epoch) return vboId
    vboEpoch = epoch
    vboId = 0
    if (vertexCount <= 0) return 0

    val ids = IntArray(1)
    GLES20.glGenBuffers(1, ids, 0)
    val id = ids[0]
    if (id == 0) return 0

    buffer.position(0)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, id)
    GLES20.glBufferData(
      GLES20.GL_ARRAY_BUFFER,
      buffer.capacity() * 4,
      buffer,
      GLES20.GL_STATIC_DRAW,
    )
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    vboId = id
    return id
  }
}

data class Vec3(val x: Float, val y: Float, val z: Float) {
  operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
  operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
  operator fun times(s: Float) = Vec3(x * s, y * s, z * s)

  fun cross(o: Vec3) = Vec3(
    y * o.z - z * o.y,
    z * o.x - x * o.z,
    x * o.y - y * o.x,
  )

  fun normalized(): Vec3 {
    val len = sqrt(x * x + y * y + z * z)
    return if (len > 1e-6f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
  }
}

class MeshBuilder {
  private val data = ArrayList<Float>(1024)

  private fun pushVertex(p: Vec3, n: Vec3, u: Float, v: Float) {
    data.add(p.x); data.add(p.y); data.add(p.z)
    data.add(n.x); data.add(n.y); data.add(n.z)
    data.add(u); data.add(v)
  }

  fun addTri(
    a: Vec3, b: Vec3, c: Vec3,
    na: Vec3, nb: Vec3, nc: Vec3,
    ua: Float, va: Float, ub: Float, vb: Float, uc: Float, vc: Float,
  ) {
    pushVertex(a, na, ua, va)
    pushVertex(b, nb, ub, vb)
    pushVertex(c, nc, uc, vc)
  }

  fun addFlatTri(
    a: Vec3, b: Vec3, c: Vec3,
    ua: Float = 0f, va: Float = 0f,
    ub: Float = 1f, vb: Float = 0f,
    uc: Float = 0.5f, vc: Float = 1f,
  ) {
    val n = (b - a).cross(c - a).normalized()
    addTri(a, b, c, n, n, n, ua, va, ub, vb, uc, vc)
  }

  fun addQuad(
    a: Vec3, b: Vec3, c: Vec3, d: Vec3,
    na: Vec3, nb: Vec3, nc: Vec3, nd: Vec3,
    u0: Float = 0f, v0: Float = 0f, u1: Float = 1f, v1: Float = 1f,
  ) {
    addTri(a, b, c, na, nb, nc, u0, v0, u1, v0, u1, v1)
    addTri(a, c, d, na, nc, nd, u0, v0, u1, v1, u0, v1)
  }

  fun addFlatQuad(
    a: Vec3, b: Vec3, c: Vec3, d: Vec3,
    u0: Float = 0f, v0: Float = 0f, u1: Float = 1f, v1: Float = 1f,
  ) {
    val n = (b - a).cross(c - a).normalized()
    addQuad(a, b, c, d, n, n, n, n, u0, v0, u1, v1)
  }

  /**
   * Builds a smooth surface of revolution around the Y axis.
   * Profile is a list of (radius, y) pairs from bottom to top.
   */
  fun addLathe(
    profile: List<Pair<Float, Float>>,
    segments: Int = 24,
    capBottom: Boolean = true,
    capTop: Boolean = true,
    uScale: Float = 1f,
    vScale: Float = 1f,
  ) {
    val nRings = profile.size
    // Compute smooth per-ring radial normals
    val ringNormals = ArrayList<Pair<Float, Float>>(nRings)
    for (i in 0 until nRings) {
      val prev = profile[(i - 1).coerceAtLeast(0)]
      val next = profile[(i + 1).coerceAtMost(nRings - 1)]
      val dr = next.first - prev.first
      val dy = next.second - prev.second
      // Outward normal for CCW profile going bottom->top is (dy, -dr)
      val len = sqrt(dr * dr + dy * dy).coerceAtLeast(1e-5f)
      ringNormals.add((dy / len) to (-dr / len))
    }

    val yMin = profile.first().second
    val ySpan = (profile.last().second - yMin).coerceAtLeast(0.01f)

    for (i in 0 until nRings - 1) {
      val (r0, y0) = profile[i]
      val (r1, y1) = profile[i + 1]
      val (nr0, ny0) = ringNormals[i]
      val (nr1, ny1) = ringNormals[i + 1]
      // Detect sharp crease when two consecutive points share almost same position or huge angle
      val isStep = kotlin.math.abs(r1 - r0) > 0.001f && kotlin.math.abs(y1 - y0) < 0.004f
      val v0 = ((y0 - yMin) / ySpan) * vScale
      val v1 = ((y1 - yMin) / ySpan) * vScale

      for (s in 0 until segments) {
        val a0 = (s.toFloat() / segments) * (2f * PI.toFloat())
        val a1 = ((s + 1).toFloat() / segments) * (2f * PI.toFloat())
        val c0 = cos(a0); val s0 = sin(a0)
        val c1 = cos(a1); val s1 = sin(a1)
        val u0 = (s.toFloat() / segments) * uScale
        val u1 = ((s + 1).toFloat() / segments) * uScale

        val p00 = Vec3(r0 * c0, y0, r0 * s0)
        val p10 = Vec3(r0 * c1, y0, r0 * s1)
        val p11 = Vec3(r1 * c1, y1, r1 * s1)
        val p01 = Vec3(r1 * c0, y1, r1 * s0)

        if (isStep) {
          val ny = if (r1 > r0) -1f else 1f
          val fn = Vec3(0f, ny, 0f)
          // Flip winding if facing down
          if (ny > 0f) {
            addQuad(p00, p01, p11, p10, fn, fn, fn, fn, u0, v0, u1, v1)
          } else {
            addQuad(p00, p10, p11, p01, fn, fn, fn, fn, u0, v0, u1, v1)
          }
        } else {
          val n00 = Vec3(nr0 * c0, ny0, nr0 * s0).normalized()
          val n10 = Vec3(nr0 * c1, ny0, nr0 * s1).normalized()
          val n11 = Vec3(nr1 * c1, ny1, nr1 * s1).normalized()
          val n01 = Vec3(nr1 * c0, ny1, nr1 * s0).normalized()
          addQuad(p00, p01, p11, p10, n00, n01, n11, n10, u0, v0, u1, v1)
        }
      }
    }

    if (capBottom && profile.first().first > 0.001f) {
      val (r, y) = profile.first()
      val center = Vec3(0f, y, 0f)
      val n = Vec3(0f, -1f, 0f)
      for (s in 0 until segments) {
        val a0 = (s.toFloat() / segments) * (2f * PI.toFloat())
        val a1 = ((s + 1).toFloat() / segments) * (2f * PI.toFloat())
        val p0 = Vec3(r * cos(a0), y, r * sin(a0))
        val p1 = Vec3(r * cos(a1), y, r * sin(a1))
        addTri(center, p0, p1, n, n, n, 0.5f, 0.5f, 0.5f + 0.5f * cos(a0), 0.5f + 0.5f * sin(a0), 0.5f + 0.5f * cos(a1), 0.5f + 0.5f * sin(a1))
      }
    }

    if (capTop && profile.last().first > 0.001f) {
      val (r, y) = profile.last()
      val center = Vec3(0f, y, 0f)
      val n = Vec3(0f, 1f, 0f)
      for (s in 0 until segments) {
        val a0 = (s.toFloat() / segments) * (2f * PI.toFloat())
        val a1 = ((s + 1).toFloat() / segments) * (2f * PI.toFloat())
        val p0 = Vec3(r * cos(a0), y, r * sin(a0))
        val p1 = Vec3(r * cos(a1), y, r * sin(a1))
        addTri(center, p1, p0, n, n, n, 0.5f, 0.5f, 0.5f + 0.5f * cos(a1), 0.5f + 0.5f * sin(a1), 0.5f + 0.5f * cos(a0), 0.5f + 0.5f * sin(a0))
      }
    }
  }

  fun addBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, uvScale: Float = 1f) {
    val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
    val p000 = Vec3(cx - hx, cy - hy, cz - hz)
    val p100 = Vec3(cx + hx, cy - hy, cz - hz)
    val p110 = Vec3(cx + hx, cy + hy, cz - hz)
    val p010 = Vec3(cx - hx, cy + hy, cz - hz)
    val p001 = Vec3(cx - hx, cy - hy, cz + hz)
    val p101 = Vec3(cx + hx, cy - hy, cz + hz)
    val p111 = Vec3(cx + hx, cy + hy, cz + hz)
    val p011 = Vec3(cx - hx, cy + hy, cz + hz)

    addFlatQuad(p001, p101, p111, p011, 0f, 0f, uvScale, uvScale) // Front (+Z)
    addFlatQuad(p100, p000, p010, p110, 0f, 0f, uvScale, uvScale) // Back (-Z)
    addFlatQuad(p000, p001, p011, p010, 0f, 0f, uvScale, uvScale) // Left (-X)
    addFlatQuad(p101, p100, p110, p111, 0f, 0f, uvScale, uvScale) // Right (+X)
    addFlatQuad(p011, p111, p110, p010, 0f, 0f, uvScale, uvScale) // Top (+Y)
    addFlatQuad(p000, p100, p101, p001, 0f, 0f, uvScale, uvScale) // Bottom (-Y)
  }

  fun addCylinder(
    cx: Float, cy: Float, cz: Float,
    rBottom: Float, rTop: Float, height: Float,
    segments: Int = 16,
    axisY: Boolean = true,
  ) {
    val hy = height * 0.5f
    for (s in 0 until segments) {
      val a0 = (s.toFloat() / segments) * (2f * PI.toFloat())
      val a1 = ((s + 1).toFloat() / segments) * (2f * PI.toFloat())
      val c0 = cos(a0); val s0 = sin(a0)
      val c1 = cos(a1); val s1 = sin(a1)
      val u0 = s.toFloat() / segments
      val u1 = (s + 1).toFloat() / segments

      if (axisY) {
        val p00 = Vec3(cx + rBottom * c0, cy - hy, cz + rBottom * s0)
        val p10 = Vec3(cx + rBottom * c1, cy - hy, cz + rBottom * s1)
        val p11 = Vec3(cx + rTop * c1, cy + hy, cz + rTop * s1)
        val p01 = Vec3(cx + rTop * c0, cy + hy, cz + rTop * s0)
        val slope = (rBottom - rTop) / height.coerceAtLeast(1e-4f)
        val n0 = Vec3(c0, slope, s0).normalized()
        val n1 = Vec3(c1, slope, s1).normalized()
        addQuad(p00, p01, p11, p10, n0, n0, n1, n1, u0, 0f, u1, 1f)
        if (rTop > 0.001f) {
          addTri(Vec3(cx, cy + hy, cz), p11, p01, Vec3(0f, 1f, 0f), Vec3(0f, 1f, 0f), Vec3(0f, 1f, 0f), 0.5f, 0.5f, u1, 1f, u0, 1f)
        }
        if (rBottom > 0.001f) {
          addTri(Vec3(cx, cy - hy, cz), p00, p10, Vec3(0f, -1f, 0f), Vec3(0f, -1f, 0f), Vec3(0f, -1f, 0f), 0.5f, 0.5f, u0, 0f, u1, 0f)
        }
      } else {
        // Along X axis (great for hammerheads & cannon barrels!)
        val p00 = Vec3(cx - hy, cy + rBottom * c0, cz + rBottom * s0)
        val p10 = Vec3(cx - hy, cy + rBottom * c1, cz + rBottom * s1)
        val p11 = Vec3(cx + hy, cy + rTop * c1, cz + rTop * s1)
        val p01 = Vec3(cx + hy, cy + rTop * c0, cz + rTop * s0)
        val slope = (rBottom - rTop) / height.coerceAtLeast(1e-4f)
        val n0 = Vec3(slope, c0, s0).normalized()
        val n1 = Vec3(slope, c1, s1).normalized()
        addQuad(p00, p10, p11, p01, n0, n1, n1, n0, u0, 0f, u1, 1f)
        if (rTop > 0.001f) {
          addTri(Vec3(cx + hy, cy, cz), p01, p11, Vec3(1f, 0f, 0f), Vec3(1f, 0f, 0f), Vec3(1f, 0f, 0f), 0.5f, 0.5f, u0, 1f, u1, 1f)
        }
        if (rBottom > 0.001f) {
          addTri(Vec3(cx - hy, cy, cz), p10, p00, Vec3(-1f, 0f, 0f), Vec3(-1f, 0f, 0f), Vec3(-1f, 0f, 0f), 0.5f, 0.5f, u1, 0f, u0, 0f)
        }
      }
    }
  }

  /**
   * Cylinder between arbitrary 3D endpoints — awesome for curved knight necks, horns, lightning bolts!
   */
  fun addTubeSegment(a: Vec3, b: Vec3, rA: Float, rB: Float, segments: Int = 10, capA: Boolean = true, capB: Boolean = true) {
    val dir = (b - a).normalized()
    val ref = if (kotlin.math.abs(dir.y) < 0.9f) Vec3(0f, 1f, 0f) else Vec3(1f, 0f, 0f)
    val uAxis = dir.cross(ref).normalized()
    val vAxis = dir.cross(uAxis).normalized()

    for (s in 0 until segments) {
      val a0 = (s.toFloat() / segments) * (2f * PI.toFloat())
      val a1 = ((s + 1).toFloat() / segments) * (2f * PI.toFloat())
      val d0 = uAxis * cos(a0) + vAxis * sin(a0)
      val d1 = uAxis * cos(a1) + vAxis * sin(a1)
      val p00 = a + d0 * rA
      val p10 = a + d1 * rA
      val p11 = b + d1 * rB
      val p01 = b + d0 * rB
      addQuad(p00, p01, p11, p10, d0, d0, d1, d1, s.toFloat() / segments, 0f, (s + 1).toFloat() / segments, 1f)
      if (capA && rA > 0.001f) {
        addTri(a, p00, p10, dir * -1f, dir * -1f, dir * -1f, 0.5f, 0.5f, 0f, 0f, 1f, 0f)
      }
      if (capB && rB > 0.001f) {
        addTri(b, p11, p01, dir, dir, dir, 0.5f, 0.5f, 1f, 1f, 0f, 1f)
      }
    }
  }

  fun addSphere(cx: Float, cy: Float, cz: Float, radius: Float, rings: Int = 10, sectors: Int = 16) {
    for (r in 0 until rings) {
      val t0 = (r.toFloat() / rings) * PI.toFloat()
      val t1 = ((r + 1).toFloat() / rings) * PI.toFloat()
      val y0 = -cos(t0); val sr0 = sin(t0)
      val y1 = -cos(t1); val sr1 = sin(t1)
      for (s in 0 until sectors) {
        val p0 = (s.toFloat() / sectors) * (2f * PI.toFloat())
        val p1 = ((s + 1).toFloat() / sectors) * (2f * PI.toFloat())
        val n00 = Vec3(sr0 * cos(p0), y0, sr0 * sin(p0))
        val n10 = Vec3(sr0 * cos(p1), y0, sr0 * sin(p1))
        val n11 = Vec3(sr1 * cos(p1), y1, sr1 * sin(p1))
        val n01 = Vec3(sr1 * cos(p0), y1, sr1 * sin(p0))
        val c = Vec3(cx, cy, cz)
        addQuad(
          c + n00 * radius, c + n01 * radius, c + n11 * radius, c + n10 * radius,
          n00, n01, n11, n10,
          s.toFloat() / sectors, r.toFloat() / rings,
          (s + 1).toFloat() / sectors, (r + 1).toFloat() / rings,
        )
      }
    }
  }

  fun addRing(innerR: Float, outerR: Float, y: Float = 0f, segments: Int = 28) {
    val n = Vec3(0f, 1f, 0f)
    for (s in 0 until segments) {
      val a0 = (s.toFloat() / segments) * (2f * PI.toFloat())
      val a1 = ((s + 1).toFloat() / segments) * (2f * PI.toFloat())
      val c0 = cos(a0); val s0 = sin(a0)
      val c1 = cos(a1); val s1 = sin(a1)
      val i0 = Vec3(innerR * c0, y, innerR * s0)
      val o0 = Vec3(outerR * c0, y, outerR * s0)
      val o1 = Vec3(outerR * c1, y, outerR * s1)
      val i1 = Vec3(innerR * c1, y, innerR * s1)
      addQuad(i0, o0, o1, i1, n, n, n, n, 0f, 0f, 1f, 1f)
    }
  }

  fun addDisc(radius: Float, y: Float = 0f, segments: Int = 24) {
    val center = Vec3(0f, y, 0f)
    val n = Vec3(0f, 1f, 0f)
    for (s in 0 until segments) {
      val a0 = (s.toFloat() / segments) * (2f * PI.toFloat())
      val a1 = ((s + 1).toFloat() / segments) * (2f * PI.toFloat())
      val p0 = Vec3(radius * cos(a0), y, radius * sin(a0))
      val p1 = Vec3(radius * cos(a1), y, radius * sin(a1))
      addTri(center, p1, p0, n, n, n, 0.5f, 0.5f, 0.5f + 0.5f * cos(a1), 0.5f + 0.5f * sin(a1), 0.5f + 0.5f * cos(a0), 0.5f + 0.5f * sin(a0))
    }
  }

  fun addPlaneQuad(w: Float, d: Float, y: Float = 0f, uScale: Float = 1f, vScale: Float = 1f) {
    val hw = w * 0.5f; val hd = d * 0.5f
    val n = Vec3(0f, 1f, 0f)
    addQuad(
      Vec3(-hw, y, hd), Vec3(hw, y, hd), Vec3(hw, y, -hd), Vec3(-hw, y, -hd),
      n, n, n, n,
      0f, 0f, uScale, vScale,
    )
  }

  fun addArcRibbon(innerR: Float, outerR: Float, sweepRad: Float, y: Float = 0f, segments: Int = 20) {
    val n = Vec3(0f, 1f, 0f)
    for (s in 0 until segments) {
      val a0 = (s.toFloat() / segments) * sweepRad
      val a1 = ((s + 1).toFloat() / segments) * sweepRad
      val c0 = cos(a0); val s0 = sin(a0)
      val c1 = cos(a1); val s1 = sin(a1)
      val i0 = Vec3(innerR * c0, y, innerR * s0)
      val o0 = Vec3(outerR * c0, y, outerR * s0)
      val o1 = Vec3(outerR * c1, y, outerR * s1)
      val i1 = Vec3(innerR * c1, y, innerR * s1)
      addQuad(i0, o0, o1, i1, n, n, n, n, s.toFloat() / segments, 0f, (s + 1).toFloat() / segments, 1f)
      // Underside so visible from any angle
      addQuad(i0, i1, o1, o0, Vec3(0f, -1f, 0f), Vec3(0f, -1f, 0f), Vec3(0f, -1f, 0f), Vec3(0f, -1f, 0f), 0f, 0f, 1f, 1f)
    }
  }

  fun build(): GlMesh = GlMesh(data.toFloatArray())
}
