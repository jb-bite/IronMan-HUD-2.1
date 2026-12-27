package com.jarvis.arhud

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {
    // PASTE YOUR FREE GOOGLE AI STUDIO KEY INSIDE THE QUOTES BELOW:
    private val apiKey = "PASTE_YOUR_GEMINI_API_KEY_HERE"

    private lateinit var previewView: PreviewView
    private lateinit var infoBox: TextView
    private lateinit var tts: TextToSpeech
    private var speechRecognizer: SpeechRecognizer? = null

    private val scannerAI by lazy {
        GenerativeModel(modelName = "gemini-2.5-flash", apiKey = apiKey)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)

        val root = FrameLayout(this)
        previewView = PreviewView(this)
        root.addView(previewView)
        root.addView(HudOverlayView(this))

        infoBox = TextView(this).apply {
            text = "[SYSTEM READY] Point crosshair at any object and tap SCAN."
            setTextColor(Color.parseColor("#00F0FF"))
            setBackgroundColor(Color.parseColor("#AA04141C"))
            setPadding(32, 24, 32, 24)
            textSize = 15f
            typeface = Typeface.MONOSPACE
        }

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val scanBtn = Button(this).apply {
            text = "SCAN TARGET"
            setBackgroundColor(Color.parseColor("#0088AA"))
            setTextColor(Color.WHITE)
            setOnClickListener { scanCrosshairTarget() }
        }

        val jarvisBtn = Button(this).apply {
            text = "ASK J.A.R.V.I.S."
            setBackgroundColor(Color.parseColor("#B8860B"))
            setTextColor(Color.WHITE)
            setOnClickListener { startVoiceCommand() }
        }

        btnRow.addView(scanBtn)
        btnRow.addView(jarvisBtn)

        val bottomPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 16, 32, 48)
            addView(infoBox)
            addView(btnRow)
        }

        val params = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM
        )
        root.addView(bottomPanel, params)
        setContentView(root)

        if (allPermissionsGranted()) startCamera()
        else ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO), 10)
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview)
        }, ContextCompat.getMainExecutor(this))
    }

    private fun scanCrosshairTarget() {
        val fullBmp = previewView.bitmap ?: return
        // Crop center region around the crosshair
        val cropSize = (minOf(fullBmp.width, fullBmp.height) * 0.45f).toInt()
        val left = (fullBmp.width - cropSize) / 2
        val top = (fullBmp.height - cropSize) / 2
        val targetCrop = Bitmap.createBitmap(fullBmp, left, top, cropSize, cropSize)

        infoBox.text = "[SCANNER AI] Analyzing target signature..."
        lifecycleScope.launch {
            try {
                val response = scannerAI.generateContent(content {
                    image(targetCrop)
                    text("You are an Iron Man suit tactical scanner and J.A.R.V.I.S. Identify the exact object in the center of this crosshair in 2 short sentences: give its name, material/type, and one quick tactical fact.")
                })
                val reply = response.text ?: "Unable to lock onto target."
                infoBox.text = "[SCAN COMPLETE]\n$reply"
                speak(reply)
            } catch (e: Exception) {
                infoBox.text = "[ERROR] Check internet or API key: ${e.localizedMessage}"
            }
        }
    }

    private fun startVoiceCommand() {
        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
            speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { infoBox.text = "[J.A.R.V.I.S.] Listening..." }
                override fun onResults(results: Bundle?) {
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: return
                    infoBox.text = "[YOU] $spoken\n[J.A.R.V.I.S.] Processing..."
                    askJarvisWithCamera(spoken)
                }
                override fun onError(error: Int) { infoBox.text = "[J.A.R.V.I.S.] Voice timeout. Tap again." }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        }
        speechRecognizer?.startListening(intent)
    }

    private fun askJarvisWithCamera(question: String) {
        val frame = previewView.bitmap
        lifecycleScope.launch {
            try {
                val response = scannerAI.generateContent(content {
                    if (frame != null) image(frame)
                    text("You are J.A.R.V.I.S., Tony Stark's AI assistant. Address the user politely as 'Sir' or 'Boss' and answer this in 2 concise sentences using what you see in the camera if relevant: $question")
                })
                val reply = response.text ?: "At your service."
                infoBox.text = "[J.A.R.V.I.S.] $reply"
                speak(reply)
            } catch (e: Exception) {
                infoBox.text = "[J.A.R.V.I.S. OFFLINE] ${e.localizedMessage}"
            }
        }
    }

    private fun speak(text: String) {
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis_speech")
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale.UK
            tts.setPitch(0.9f)
        }
    }

    private fun allPermissionsGranted() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (allPermissionsGranted()) startCamera()
    }
}
