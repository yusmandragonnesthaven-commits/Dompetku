package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class SoundKind { IN, OUT, TAP, DEL, OK }

object SoundEffects {
  private const val SAMPLE_RATE = 22050
  private val scope = CoroutineScope(Dispatchers.Default)

  fun play(kind: SoundKind, enabled: Boolean) {
    if (!enabled) return
    val notes: List<Pair<Double, Int>> = when (kind) {
      SoundKind.IN -> listOf(660.0 to 0, 880.0 to 90, 1175.0 to 180)
      SoundKind.OUT -> listOf(500.0 to 0, 380.0 to 90)
      SoundKind.TAP -> listOf(700.0 to 0)
      SoundKind.DEL -> listOf(300.0 to 0, 200.0 to 80)
      SoundKind.OK -> listOf(520.0 to 0, 780.0 to 100)
    }
    scope.launch {
      try {
        val totalMs = (notes.maxOfOrNull { it.second } ?: 0) + 180
        val totalSamples = (SAMPLE_RATE * totalMs) / 1000
        val buffer = ShortArray(totalSamples)
        for ((freq, delayMs) in notes) {
          val startSample = (SAMPLE_RATE * delayMs) / 1000
          val noteSamples = (SAMPLE_RATE * 160) / 1000
          for (i in 0 until noteSamples) {
            val idx = startSample + i
            if (idx >= totalSamples) break
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 22.0) * (1.0 - exp(-t * 200.0))
            val sample = (sin(2.0 * PI * freq * t) * env * 4500.0).toInt()
            val mixed = (buffer[idx].toInt() + sample).coerceIn(-32767, 32767)
            buffer[idx] = mixed.toShort()
          }
        }
        val track = AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build()
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(SAMPLE_RATE)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build()
          )
          .setBufferSizeInBytes(buffer.size * 2)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()
        track.write(buffer, 0, buffer.size)
        track.play()
        kotlinx.coroutines.delay(totalMs.toLong() + 60L)
        track.stop()
        track.release()
      } catch (_: Throwable) {
      }
    }
  }
}
