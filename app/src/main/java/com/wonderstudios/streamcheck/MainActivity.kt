package com.wonderstudios.streamcheck

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.AudioFormat
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.*
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.graphics.Typeface
import androidx.activity.ComponentActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import kotlin.math.log10
import kotlin.math.sqrt

class MainActivity : ComponentActivity() {
    private val bg = Color.rgb(10, 15, 26)
    private val panel = Color.rgb(20, 29, 45)
    private val accent = Color.rgb(62, 220, 177)
    private val muted = Color.rgb(148, 163, 184)
    private lateinit var meter: TextView
    private lateinit var meterBar: ProgressBar
    private lateinit var micButton: Button
    private var recorder: AudioRecord? = null
    private var monitoring = false
    private val handler = Handler(Looper.getMainLooper())
    private val sampleRate = 44100
    @Volatile private var audioThread: Thread? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        buildDashboard()
    }

    private fun buildDashboard() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 18)
            setBackgroundColor(bg)
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)

        content.addView(label("WONDER STUDIOS  /  STREAMING TOOLS", 11, accent, true))
        content.addView(space(10))
        content.addView(label("StreamCheck", 32, Color.WHITE, true))
        content.addView(label("Your streaming command centre", 14, muted))
        content.addView(space(22))

        val status = card()
        status.addView(label("SYSTEM OVERVIEW", 11, accent, true))
        status.addView(space(10))
        status.addView(label("●  ANDROID CONTROL CENTRE", 16, Color.WHITE, true))
        status.addView(label("This device is ready for local monitoring.", 13, muted))
        status.addView(space(8))
        status.addView(label("iPhone companion     Not paired", 14, Color.WHITE))
        status.addView(label("Windows control      Not paired", 14, Color.WHITE))
        status.addView(label("Live broadcast       Offline", 14, Color.WHITE))
        content.addView(status)
        content.addView(space(16))

        val audio = card()
        audio.addView(label("AUDIO STUDIO", 11, accent, true))
        audio.addView(space(8))
        audio.addView(label("Microphone loudness", 20, Color.WHITE, true))
        audio.addView(label("Monitoring starts only when you tap the button.", 13, muted))
        audio.addView(space(12))
        meter = label("— dB", 26, Color.WHITE, true)
        audio.addView(meter)
        meterBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            progressTintList = android.content.res.ColorStateList.valueOf(accent)
        }
        audio.addView(meterBar, LinearLayout.LayoutParams(-1, 12))
        audio.addView(space(12))
        micButton = Button(this).apply {
            text = "START MIC MONITOR"
            setTextColor(bg)
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent))
            setOnClickListener { toggleMic() }
        }
        audio.addView(micButton)
        content.addView(audio)
        content.addView(space(16))

        val roadmap = card()
        roadmap.addView(label("CONTROL MODULES", 11, accent, true))
        roadmap.addView(space(10))
        listOf(
            "Camera studio" to "Preview and camera status",
            "Device manager" to "Pairing and device health",
            "Network lab" to "Connection quality and latency",
            "Stream simulator" to "Test layouts without going live",
            "Reports" to "Session and audio summaries"
        ).forEach { (title, subtitle) ->
            roadmap.addView(label(title, 16, Color.WHITE, true))
            roadmap.addView(label(subtitle, 12, muted))
            roadmap.addView(space(10))
        }
        content.addView(roadmap)
        content.addView(space(20))
        content.addView(label("WONDER STREAMCHECK  •  VERSION 0.1.0", 10, muted, true))

        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(18, 18, 18, 18)
        setBackgroundColor(panel)
        elevation = 2f
        layoutParams = LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private fun label(text: String, size: Int, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            this.text = text
            textSize = size.toFloat()
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun space(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, height)
    }

    private fun toggleMic() {
        if (monitoring) {
            stopMic()
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 41)
            return
        }
        startMic()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        if (requestCode == 41 && results.firstOrNull() == PackageManager.PERMISSION_GRANTED) startMic()
    }

    private fun startMic() {
        val min = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (min <= 0) {
            meter.text = "Microphone unavailable"
            return
        }
        try {
            recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC, sampleRate,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, min * 2
            )
            if (recorder?.state != AudioRecord.STATE_INITIALIZED) {
                recorder?.release()
                recorder = null
                meter.text = "Microphone unavailable"
                return
            }
            recorder?.startRecording()
            monitoring = true
            micButton.text = "STOP MIC MONITOR"
            audioThread = Thread({ readAudioLoop() }, "WonderStreamCheck-Audio").apply { start() }
        } catch (_: SecurityException) {
            meter.text = "Microphone permission required"
        } catch (_: Exception) {
            meter.text = "Could not start microphone"
            stopMic()
        }
    }

    private fun readAudioLoop() {
        val data = ShortArray(1024)
        while (monitoring) {
            val source = recorder ?: break
            val count = try { source.read(data, 0, data.size) } catch (_: Exception) { -1 }
            if (count > 0) {
                var sum = 0.0
                for (i in 0 until count) {
                    val value = data[i].toDouble()
                    sum += value * value
                }
                val rms = sqrt(sum / count)
                val db = if (rms > 0) 20.0 * log10(rms / 32767.0) else -90.0
                val level = (((db + 60.0) / 60.0) * 100).toInt().coerceIn(0, 100)
                handler.post {
                    if (monitoring) {
                        meter.text = "%.1f dBFS".format(db)
                        meterBar.progress = level
                    }
                }
            } else if (count < 0) {
                handler.post { if (monitoring) meter.text = "Microphone read error" }
                break
            }
        }
    }

    private fun stopMic() {
        monitoring = false
        handler.removeCallbacksAndMessages(null)
        audioThread = null
        try { recorder?.stop() } catch (_: Exception) { }
        recorder?.release()
        recorder = null
        if (::micButton.isInitialized) micButton.text = "START MIC MONITOR"
        if (::meter.isInitialized) meter.text = "— dB"
        if (::meterBar.isInitialized) meterBar.progress = 0
    }

    override fun onDestroy() {
        stopMic()
        super.onDestroy()
    }
}
