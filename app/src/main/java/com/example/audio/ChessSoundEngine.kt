package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.chess.PieceType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

class ChessSoundEngine {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val sampleRate = 22050
  private val thudSampleRate = 44100

  @Volatile
  var enabled: Boolean = true

  fun playWoodTap(pieceType: PieceType = PieceType.PAWN) {
    if (!enabled) return
    val base = when (pieceType) {
      PieceType.KING, PieceType.QUEEN -> ThudSpec(
        thumpStartHz = 112f,
        thumpEndHz = 74f,
        thumpDecay = 30f,
        knockHz = 212f,
        knockOverHz = 338f,
        knockDecay = 68f,
        feltCutoffHz = 520f,
        feltDecay = 95f,
        attackRate = 560f,
        settleDelaySec = 0.024f,
        settleGain = 0.11f,
        durSec = 0.16f,
        gain = 0.92f,
      )
      PieceType.ROOK -> ThudSpec(
        thumpStartHz = 128f,
        thumpEndHz = 84f,
        thumpDecay = 34f,
        knockHz = 248f,
        knockOverHz = 396f,
        knockDecay = 78f,
        feltCutoffHz = 600f,
        feltDecay = 108f,
        attackRate = 620f,
        settleDelaySec = 0.021f,
        settleGain = 0.08f,
        durSec = 0.14f,
        gain = 0.86f,
      )
      PieceType.BISHOP, PieceType.KNIGHT -> ThudSpec(
        thumpStartHz = 144f,
        thumpEndHz = 94f,
        thumpDecay = 40f,
        knockHz = 286f,
        knockOverHz = 456f,
        knockDecay = 90f,
        feltCutoffHz = 680f,
        feltDecay = 122f,
        attackRate = 680f,
        settleDelaySec = 0.019f,
        settleGain = 0.06f,
        durSec = 0.125f,
        gain = 0.80f,
      )
      PieceType.PAWN -> ThudSpec(
        thumpStartHz = 166f,
        thumpEndHz = 108f,
        thumpDecay = 47f,
        knockHz = 336f,
        knockOverHz = 538f,
        knockDecay = 108f,
        feltCutoffHz = 760f,
        feltDecay = 140f,
        attackRate = 760f,
        settleDelaySec = 0f,
        settleGain = 0f,
        durSec = 0.11f,
        gain = 0.72f,
      )
    }
    playFeltWoodThud(base, preKnockGain = 0f)
  }

  private fun playFeltWoodThud(spec: ThudSpec, preKnockGain: Float) {
    // Subtle natural variation so consecutive moves feel handcrafted rather than identical
    val pitchJitter = 1f + (Random.nextFloat() * 2f - 1f) * 0.045f
    val gainJitter = 1f + (Random.nextFloat() * 2f - 1f) * 0.055f
    val dt = 1f / thudSampleRate
    val twoPi = 2f * PI.toFloat()

    // One-pole LP coefficient applied twice (2-pole cascaded) to muffle high frequencies like baize/felt
    val lpRc = 1f / (twoPi * spec.feltCutoffHz * pitchJitter)
    val lpAlpha = (dt / (lpRc + dt)).coerceIn(0.01f, 0.99f)
    val boardRc = 1f / (twoPi * (spec.knockHz * 1.65f * pitchJitter))
    val boardAlpha = (dt / (boardRc + dt)).coerceIn(0.01f, 0.99f)

    var thumpPhase = 0f
    var knockPhase = 0f
    var overPhase = 0f
    var settlePhase = 0f
    var lp1 = 0f
    var lp2 = 0f
    var bodyLp = 0f
    var prePhase = 0f

    val totalDur = spec.durSec
    val fadeStart = totalDur - 0.012f
    val preOffset = if (preKnockGain > 0f) 0.014f else 0f

    playPcm(totalDur, rate = thudSampleRate) { t ->
      var preSample = 0f
      if (preKnockGain > 0f && t < preOffset + 0.03f) {
        // Brief muffled wood-on-wood nudge right as a captured piece is displaced
        val pt = t
        val pFreq = (360f * pitchJitter) * exp(-pt * 65f) + (190f * pitchJitter)
        prePhase += twoPi * pFreq * dt
        val pEnv = (1f - exp(-pt * 900f)) * exp(-pt * 155f)
        preSample = sin(prePhase) * pEnv * preKnockGain
      }

      val it = (t - preOffset).coerceAtLeast(0f)
      val active = if (t >= preOffset) 1f else 0f

      // Smooth felt-pad compression attack
      val attack = 1f - exp(-it * spec.attackRate)

      // 1. Hollow wooden board cavity thump (phase-integrated downward pitch drop)
      val instThumpHz = (spec.thumpEndHz + (spec.thumpStartHz - spec.thumpEndHz) * exp(-it * 78f)) * pitchJitter
      thumpPhase += twoPi * instThumpHz * dt
      val thump = sin(thumpPhase) * exp(-it * spec.thumpDecay) * attack

      // 2. Muted hardwood piece knock (primary + subtle inharmonic overtone, fast decay)
      knockPhase += twoPi * (spec.knockHz * pitchJitter) * dt
      overPhase += twoPi * (spec.knockOverHz * pitchJitter) * dt
      val knock = (sin(knockPhase) * 0.62f + sin(overPhase) * 0.16f) * exp(-it * spec.knockDecay) * attack
      bodyLp += boardAlpha * (knock - bodyLp)

      // 3. Soft felt-pad contact impulse (2-pole low-pass filtered noise — no harsh hiss)
      val rawNoise = Random.nextFloat() * 2f - 1f
      lp1 += lpAlpha * (rawNoise - lp1)
      lp2 += lpAlpha * (lp1 - lp2)
      val felt = lp2 * 3.1f * exp(-it * spec.feltDecay) * attack

      // 4. Tiny weighted settle as a heavier piece comes fully to rest on its pad
      var settle = 0f
      if (spec.settleGain > 0f && it > spec.settleDelaySec) {
        val st = it - spec.settleDelaySec
        settlePhase += twoPi * (spec.thumpEndHz * 1.18f * pitchJitter) * dt
        settle = sin(settlePhase) * (1f - exp(-st * 650f)) * exp(-st * 76f) * spec.settleGain
      }

      val fadeOut = if (t > fadeStart) ((totalDur - t) / 0.012f).coerceIn(0f, 1f) else 1f
      val raw = preSample + active * (thump * 0.96f + bodyLp * 0.54f + felt * 0.42f + settle)
      // Gentle soft-clipping for dense warm wooden punch
      tanh((raw * spec.gain * gainJitter * 1.32f).toDouble()).toFloat() * 0.88f * fadeOut
    }
  }

  fun release() {
    scope.cancel()
  }

  private data class ThudSpec(
    val thumpStartHz: Float,
    val thumpEndHz: Float,
    val thumpDecay: Float,
    val knockHz: Float,
    val knockOverHz: Float,
    val knockDecay: Float,
    val feltCutoffHz: Float,
    val feltDecay: Float,
    val attackRate: Float,
    val settleDelaySec: Float,
    val settleGain: Float,
    val durSec: Float,
    val gain: Float,
  )

  fun playBattleStart() {
    if (!enabled) return
    playPcm(0.14f) { t ->
      val env = exp(-t * 14f)
      val freq = 140f + t * 420f
      sin(2f * PI.toFloat() * freq * t) * env * 0.32f
    }
  }

  fun playBattleImpact(attackerType: PieceType, variant: Int = 0) {
    if (!enabled) return
    val alt = variant % 2 == 1
    when (attackerType) {
      PieceType.PAWN -> if (alt) playPcm(0.28f) { t ->
        // Heavy oak buckler bash + tumbling air whoosh
        val bash = sin(2f * PI.toFloat() * (160f * exp(-t * 10f) + 54f) * t) * exp(-t * 13f)
        val rattle = (Random.nextFloat() * 2f - 1f) * exp(-t * 32f) * 0.62f
        (bash * 0.85f + rattle * 0.65f) * 0.72f
      } else playPcm(0.32f) { t ->
        val thud = sin(2f * PI.toFloat() * (145f * exp(-t * 9f) + 42f) * t) * exp(-t * 11f)
        val squish = sin(2f * PI.toFloat() * (280f - t * 340f).coerceAtLeast(70f) * t) * exp(-t * 14f) * 0.5f
        val crack = (Random.nextFloat() * 2f - 1f) * exp(-t * 60f) * 0.65f
        (thud * 0.85f + squish + crack) * 0.72f
      }
      PieceType.KNIGHT -> if (alt) playPcm(0.34f) { t ->
        // Deep warhorse body-slam + armor crunch
        val slam = sin(2f * PI.toFloat() * (112f * exp(-t * 8f) + 38f) * t) * exp(-t * 9f)
        val armor = (sin(2f * PI.toFloat() * 440f * t) + 0.45f * sin(2f * PI.toFloat() * 720f * t)) * exp(-t * 18f)
        val dust = (Random.nextFloat() * 2f - 1f) * exp(-t * 28f) * 0.45f
        (slam * 0.85f + armor * 0.35f + dust) * 0.74f
      } else playPcm(0.28f) { t ->
        val clang = (sin(2f * PI.toFloat() * 520f * t) + 0.6f * sin(2f * PI.toFloat() * 980f * t)) * exp(-t * 15f)
        val hit = (Random.nextFloat() * 2f - 1f) * exp(-t * 45f) * 0.55f
        (clang * 0.45f + hit) * 0.68f
      }
      PieceType.ROOK -> if (alt) playPcm(0.42f) { t ->
        // Iron battering ram crunch + stone rumble
        val crunch = sin(2f * PI.toFloat() * (86f * exp(-t * 5f) + 30f) * t) * exp(-t * 7f)
        val metal = sin(2f * PI.toFloat() * 240f * t) * exp(-t * 14f) * 0.42f
        val shatter = (Random.nextFloat() * 2f - 1f) * exp(-t * 14f) * 0.68f
        (crunch * 0.82f + metal + shatter) * 0.76f
      } else playPcm(0.46f) { t ->
        val boom = sin(2f * PI.toFloat() * (98f * exp(-t * 6f) + 32f) * t) * exp(-t * 5.8f)
        val blast = (Random.nextFloat() * 2f - 1f) * exp(-t * 11f) * 0.75f
        (boom * 0.85f + blast) * 0.75f
      }
      PieceType.BISHOP -> if (alt) playPcm(0.44f) { t ->
        // Warm solar choir-bell chime + harmonic wash
        val chord = (sin(2f * PI.toFloat() * 440f * t) * 0.5f +
          sin(2f * PI.toFloat() * 659f * t) * 0.35f +
          sin(2f * PI.toFloat() * 880f * t) * 0.25f) * exp(-t * 6.5f)
        val boom = sin(2f * PI.toFloat() * 110f * t) * exp(-t * 12f) * 0.45f
        (chord + boom) * 0.66f
      } else playPcm(0.36f) { t ->
        val zap = (Random.nextFloat() * 2f - 1f) * exp(-t * 12f)
        val buzz = sin(2f * PI.toFloat() * (880f * exp(-t * 4f) + 120f) * t) * exp(-t * 10f)
        (zap * 0.62f + buzz * 0.42f) * 0.62f
      }
      PieceType.QUEEN -> if (alt) playPcm(0.34f) { t ->
        // Twin steel crescents slicing in rapid sequence
        val slash1 = sin(2f * PI.toFloat() * (1420f - t * 2400f).coerceAtLeast(320f) * t) * exp(-t * 18f)
        val slash2 = if (t > 0.06f) sin(2f * PI.toFloat() * (1620f - (t - 0.06f) * 2400f).coerceAtLeast(360f) * t) * exp(-(t - 0.06f) * 18f) else 0f
        val air = (Random.nextFloat() * 2f - 1f) * exp(-t * 24f) * 0.42f
        (slash1 * 0.46f + slash2 * 0.46f + air) * 0.62f
      } else playPcm(0.30f) { t ->
        val ring = (sin(2f * PI.toFloat() * 1180f * t) + 0.5f * sin(2f * PI.toFloat() * 1740f * t)) * exp(-t * 14f)
        val slice = (Random.nextFloat() * 2f - 1f) * exp(-t * 30f) * 0.5f
        (ring * 0.42f + slice) * 0.58f
      }
      PieceType.KING -> if (alt) playPcm(0.50f) { t ->
        // Crown shockwave — resonant low bell + majestic sub drop
        val sub = sin(2f * PI.toFloat() * (96f * exp(-t * 4.2f) + 34f) * t) * exp(-t * 4.5f)
        val bell = (sin(2f * PI.toFloat() * 261.6f * t) + 0.5f * sin(2f * PI.toFloat() * 523.2f * t)) * exp(-t * 5.2f)
        (sub * 0.72f + bell * 0.48f) * 0.74f
      } else playPcm(0.42f) { t ->
        val gong = (sin(2f * PI.toFloat() * 196f * t) + 0.6f * sin(2f * PI.toFloat() * 294f * t) + 0.35f * sin(2f * PI.toFloat() * 392f * t)) * exp(-t * 4.5f)
        val slam = sin(2f * PI.toFloat() * 68f * t) * exp(-t * 16f)
        (gong * 0.45f + slam * 0.65f) * 0.72f
      }
    }
  }

  fun playCheckChime() {
    if (!enabled) return
    // Distinct warm medieval brass check horn (root + fifth swell)
    playPcm(0.46f) { t ->
      val attack = (t / 0.04f).coerceIn(0f, 1f)
      val release = exp(-(t - 0.04f).coerceAtLeast(0f) * 4.8f)
      val env = attack * release
      val base = 220f
      val fifth = 330f
      val horn = sin(2f * PI.toFloat() * base * t) * 0.50f +
        sin(2f * PI.toFloat() * base * 2f * t) * 0.24f +
        sin(2f * PI.toFloat() * fifth * t) * 0.36f +
        sin(2f * PI.toFloat() * fifth * 2f * t) * 0.14f
      horn * env * 0.42f
    }
  }

  fun playClockTick() {
    if (!enabled) return
    playPcm(0.045f) { t ->
      val env = exp(-t * 120f)
      (sin(2f * PI.toFloat() * 980f * t) * 0.45f +
        (Random.nextFloat() * 2f - 1f) * 0.25f) * env * 0.28f
    }
  }

  fun playInstantCaptureSnap() {
    if (!enabled) return
    playFeltWoodThud(
      ThudSpec(
        thumpStartHz = 136f,
        thumpEndHz = 82f,
        thumpDecay = 31f,
        knockHz = 262f,
        knockOverHz = 418f,
        knockDecay = 72f,
        feltCutoffHz = 720f,
        feltDecay = 98f,
        attackRate = 780f,
        settleDelaySec = 0.022f,
        settleGain = 0.12f,
        durSec = 0.165f,
        gain = 1.0f,
      ),
      preKnockGain = 0.28f,
    )
  }

  fun playVictoryFanfare() {
    if (!enabled) return
    // Subtle dignified brass cadence on game end (no loud celebration)
    playPcm(0.42f) { t ->
      val env = exp(-t * 5.2f)
      (sin(2f * PI.toFloat() * 293.66f * t) * 0.45f +
        sin(2f * PI.toFloat() * 440f * t) * 0.30f) * env * 0.28f
    }
  }

  fun playPromotionForge() {
    if (!enabled) return
    playPcm(0.45f) { t ->
      val clang = (sin(2f * PI.toFloat() * 784f * t) + 0.5f * sin(2f * PI.toFloat() * 1175f * t) + 0.3f * sin(2f * PI.toFloat() * 1568f * t)) * exp(-t * 6.5f)
      val shimmer = sin(2f * PI.toFloat() * (520f + t * 880f) * t) * exp(-t * 7f) * 0.32f
      (clang * 0.45f + shimmer) * 0.55f
    }
  }

  fun playHintChime() {
    if (!enabled) return
    playPcm(0.18f) { t ->
      val freq = if (t < 0.08f) 660f else 880f
      val env = exp(-((t % 0.09f) * 18f))
      sin(2f * PI.toFloat() * freq * t) * env * 0.25f
    }
  }

  private fun playPcm(
    durationSec: Float,
    rate: Int = sampleRate,
    generator: (Float) -> Float,
  ) {
    scope.launch {
      try {
        val count = (rate * durationSec).toInt().coerceAtLeast(1)
        val samples = ShortArray(count)
        for (i in 0 until count) {
          val t = i.toFloat() / rate
          val v = generator(t).coerceIn(-0.98f, 0.98f)
          samples[i] = (v * Short.MAX_VALUE).toInt().toShort()
        }
        val track = AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_GAME)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build()
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(rate)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build()
          )
          .setBufferSizeInBytes(samples.size * 2)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()
        track.write(samples, 0, samples.size)
        track.play()
        // Wait briefly then release so resources never leak
        kotlinx.coroutines.delay((durationSec * 1000f).toLong() + 120L)
        track.stop()
        track.release()
      } catch (_: Throwable) {
        // Ignore audio errors on headless/muted devices
      }
    }
  }
}
