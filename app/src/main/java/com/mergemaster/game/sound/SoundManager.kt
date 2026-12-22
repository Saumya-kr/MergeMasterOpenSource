package com.mergemaster.game.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import com.mergemaster.game.PrefsManager
import com.mergemaster.game.R
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.*

class SoundManager(private val ctx: Context) {

    private var pool: SoundPool? = null
    private var idMerge = 0; private var idSwipe = 0; private var idTap = 0
    private var idCelebrate = 0
    private var ready = false

    private var mediaPlayer: MediaPlayer? = null
    @Volatile private var isInitializing = false  // prevents init loop

    var enabled: Boolean = PrefsManager.getSoundEnabled(ctx)
        set(v) { field = v; PrefsManager.saveSoundEnabled(ctx, v) }

    var bgMusicEnabled: Boolean = PrefsManager.getBgMusicEnabled(ctx)
        set(v) {
            field = v
            PrefsManager.saveBgMusicEnabled(ctx, v)
            if (v) resumeBg() else pauseBg()
        }

    init {
        // Load SFX tones (tiny, fast)
        try {
            pool = SoundPool.Builder().setMaxStreams(5)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                ).build().also { sp ->
                    sp.setOnLoadCompleteListener { _, _, _ -> ready = true }
                    idMerge     = loadMergeChime(sp)   // marimba two-note ding
                    idSwipe     = loadTone(sp, 280f,  35, 0.40f)
                    idTap       = loadTone(sp, 520f,  50, 0.55f)
                    idCelebrate = loadChime(sp)
                }
        } catch (_: Exception) {}

        // Initialise music once — off main thread, guarded
        if (bgMusicEnabled) startMusicAsync()
    }

    // ── Internal: start music safely, only once at a time ──────────
    private fun startMusicAsync() {
        if (isInitializing || mediaPlayer?.isPlaying == true) return
        isInitializing = true
        Thread {
            try {
                val afd = ctx.resources.openRawResourceFd(R.raw.lofi_chill_fixed)
                    ?: run { isInitializing = false; return@Thread }
                val mp = MediaPlayer()
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                mp.isLooping = true
                mp.setVolume(0.65f, 0.65f)
                mp.setOnPreparedListener {
                    mediaPlayer = it
                    isInitializing = false
                    // Only start if still desired
                    if (bgMusicEnabled) {
                        try { it.start() } catch (_: Exception) {}
                    }
                }
                mp.setOnErrorListener { _, _, _ ->
                    isInitializing = false
                    mediaPlayer = null
                    false // don't retry automatically
                }
                mp.prepareAsync()  // non-blocking stream
            } catch (_: Exception) {
                isInitializing = false
            }
        }.also { it.isDaemon = true; it.start() }
    }

    // ── Activity.onResume ─────────────────────────────────────────
    fun resumeBg() {
        if (!bgMusicEnabled) return
        val mp = mediaPlayer
        when {
            mp == null && !isInitializing -> startMusicAsync()   // init once
            mp != null && !mp.isPlaying   -> try { mp.start() } catch (_: Exception) {}
        }
    }

    // ── Activity.onPause ──────────────────────────────────────────
    fun pauseBg() {
        try {
            if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause()
        } catch (_: Exception) {}
    }

    // ── Sound effects ─────────────────────────────────────────────
    fun playMerge()     = play(idMerge,     0.28f)
    fun playSwipe()     = play(idSwipe,     0.85f)
    fun playTap()       = play(idTap,       0.85f)
    fun playCelebrate() = play(idCelebrate, 0.65f)

    private fun play(id: Int, vol: Float) {
        if (!enabled || !ready || id == 0) return
        try { pool?.play(id, vol, vol, 1, 0, 1f) } catch (_: Exception) {}
    }

    fun release() {
        try { mediaPlayer?.stop(); mediaPlayer?.release(); mediaPlayer = null } catch (_: Exception) {}
        try { pool?.release(); pool = null } catch (_: Exception) {}
        isInitializing = false
    }

    // ── Marimba two-note merge chime: E5 → B5 ───────────────────
    // Marimba timbre = fundamental + 4th harmonic (2 octaves up) + hint of 2nd
    // The perfect 5th jump (E5→B5) gives a bright, satisfying "bong-BONG!"
    private fun loadMergeChime(sp: SoundPool): Int = try {
        val sr = 44100
        val f1 = 659.25f   // E5
        val f2 = 987.77f   // B5  (perfect 5th above)
        val noteMs   = 110                         // each note 110ms
        val overlapMs = 25                         // 25ms overlap between notes
        val n    = sr * noteMs / 1000
        val lap  = sr * overlapMs / 1000
        val total = n + n - lap + sr * 40 / 1000   // a little tail room
        val pcm  = ShortArray(total)

        fun writeMariNote(startSample: Int, freq: Float, amp: Double) {
            val atkSamp = (sr * 0.003).toInt()      // 3ms attack
            for (i in 0 until n) {
                val idx = startSample + i
                if (idx >= pcm.size) break
                val env = when {
                    i < atkSamp          -> i.toDouble() / atkSamp
                    i < (n * 0.35).toInt()-> 1.0
                    else                 -> ((n - i).toDouble() / (n * 0.65)).coerceAtLeast(0.0)
                }
                val t  = i.toDouble() / sr
                // Marimba harmonic recipe:
                val v  = (sin(2 * PI * freq * t)         * 0.55 +   // fundamental
                          sin(2 * PI * freq * 4 * t)     * 0.30 +   // 4th harmonic (key!)
                          sin(2 * PI * freq * 2 * t)     * 0.10 +   // 2nd harmonic
                          sin(2 * PI * freq * 3 * t)     * 0.05) * env * amp
                val sample = (v * Short.MAX_VALUE).toInt()
                // Mix (sum + clamp)
                pcm[idx] = (pcm[idx].toInt() + sample).coerceIn(-32767, 32767).toShort()
            }
        }

        writeMariNote(0,   f1, 0.52)          // first note E5
        writeMariNote(n - lap, f2, 0.52)      // second note B5 (slightly overlapping)

        val f = File(ctx.cacheDir, "merge_chime.wav")
        f.writeBytes(wav(pcm, sr))
        sp.load(f.absolutePath, 1)
    } catch (_: Exception) { 0 }

    // ── PCM SFX tone synthesis ────────────────────────────────────
    private fun loadTone(sp: SoundPool, freq: Float, ms: Int, amp: Float): Int = try {
        val sr = 44100; val n = sr * ms / 1000
        val pcm = ShortArray(n) { i ->
            val env = when {
                i < n * 0.04 -> i / (n * 0.04)
                i > n * 0.35 -> ((n - i) / (n * 0.65)).coerceAtLeast(0.0)
                else         -> 1.0
            }
            (sin(2 * PI * i * freq / sr) * env * amp * Short.MAX_VALUE).toInt().toShort()
        }
        val f = File(ctx.cacheDir, "t${freq.toInt()}_$ms.wav")
        f.writeBytes(wav(pcm, sr))
        sp.load(f.absolutePath, 1)
    } catch (_: Exception) { 0 }

    // ── Warm bell chord: C major triad (C5→E5→G5→C6) staggered ───
    // Real bell timbre uses: fundamental + 2.756x partial + octave
    // Notes arrive in sequence like wind chimes — warm, rewarding, not jarring
    private fun loadChime(sp: SoundPool): Int = try {
        val sr = 44100
        val totalMs = 900                // 900ms — long enough to feel rewarding
        val n = sr * totalMs / 1000
        val pcm = ShortArray(n)

        data class BellNote(val freq: Float, val delayMs: Int, val amp: Double)
        val notes = listOf(
            BellNote(523.25f,   0, 0.38),   // C5  — root
            BellNote(659.25f,  70, 0.32),   // E5  — major 3rd, arrives 70ms later
            BellNote(783.99f, 140, 0.28),   // G5  — 5th, 140ms
            BellNote(1046.50f,230, 0.36),   // C6  — octave sparkle, 230ms
        )

        for (note in notes) {
            val start = sr * note.delayMs / 1000
            for (i in 0 until (n - start)) {
                val idx = start + i
                if (idx >= n) break
                // Exponential decay envelope (bell rings out naturally)
                val env = Math.exp(-i.toDouble() / (sr * 0.32))
                val t   = i.toDouble() / sr
                // Bell harmonic recipe:
                val v   = (sin(2 * PI * note.freq * t)           * 1.00 +   // fundamental
                           sin(2 * PI * note.freq * 2.756 * t)   * 0.38 +   // bell partial
                           sin(2 * PI * note.freq * 2.0 * t)     * 0.18 +   // octave
                           sin(2 * PI * note.freq * 5.404 * t)   * 0.08     // upper bell partial
                          ) * env * note.amp
                val sample = (v * Short.MAX_VALUE).toInt()
                pcm[idx] = (pcm[idx].toInt() + sample).coerceIn(-32767, 32767).toShort()
            }
        }

        val f = File(ctx.cacheDir, "celeb_bell.wav")
        f.writeBytes(wav(pcm, sr))
        sp.load(f.absolutePath, 1)
    } catch (_: Exception) { 0 }

    private fun wav(pcm: ShortArray, sr: Int): ByteArray {
        val o = ByteArrayOutputStream()
        fun i32(v: Int) = o.write(byteArrayOf(v.toByte(), (v shr 8).toByte(), (v shr 16).toByte(), (v shr 24).toByte()))
        fun i16(v: Int) = o.write(byteArrayOf(v.toByte(), (v shr 8).toByte()))
        o.write("RIFF".toByteArray()); i32(36 + pcm.size * 2); o.write("WAVEfmt ".toByteArray())
        i32(16); i16(1); i16(1); i32(sr); i32(sr * 2); i16(2); i16(16)
        o.write("data".toByteArray()); i32(pcm.size * 2); for (s in pcm) i16(s.toInt())
        return o.toByteArray()
    }
}
