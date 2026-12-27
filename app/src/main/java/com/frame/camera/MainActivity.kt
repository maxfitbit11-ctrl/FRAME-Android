package com.frame.camera

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.max

class MainActivity : ComponentActivity() {
    private lateinit var previewView: PreviewView
    private lateinit var guideView: GuideView
    private lateinit var coachText: TextView
    private lateinit var cameraExecutor: ExecutorService
    private var imageCapture: ImageCapture? = null
    private var guidesEnabled = true

    private val cameraPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startCamera()
        else Toast.makeText(this, "Camera permission is needed to use FRAME.", Toast.LENGTH_LONG).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK
        cameraExecutor = Executors.newSingleThreadExecutor()
        buildInterface()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else {
            cameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun buildInterface() {
        val root = FrameLayout(this).apply {
            setBackgroundColor(0xFF101114.toInt())
        }
        previewView = PreviewView(this).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
        root.addView(previewView, FrameLayout.LayoutParams(-1, -1))

        guideView = GuideView(this)
        root.addView(guideView, FrameLayout.LayoutParams(-1, -1))

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(12))
            background = rounded(0xCC101114.toInt(), 18)
        }
        val brand = TextView(this).apply {
            text = "F R A M E"
            textSize = 17f
            letterSpacing = 0.22f
            setTextColor(0xFFE8E8E8.toInt())
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "COMPOSITION STUDIO  /  PIXEL CAMERA"
            textSize = 9f
            letterSpacing = 0.12f
            setTextColor(0xFF278BFF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, dp(5), 0, 0)
        }
        top.addView(brand)
        top.addView(subtitle)
        root.addView(top, FrameLayout.LayoutParams(-1, dp(78), Gravity.TOP).apply {
            setMargins(dp(18), dp(18), dp(18), 0)
        })

        val coachPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = rounded(0xE6101114.toInt(), 16)
        }
        val coachLabel = TextView(this).apply {
            text = "FRAME COACH  •  LIVE"
            textSize = 10f
            letterSpacing = 0.1f
            setTextColor(0xFF278BFF.toInt())
        }
        coachText = TextView(this).apply {
            text = "Analysing the scene…"
            textSize = 14f
            setTextColor(0xFFE8E8E8.toInt())
            setPadding(0, dp(5), 0, 0)
        }
        coachPanel.addView(coachLabel)
        coachPanel.addView(coachText)
        root.addView(coachPanel, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply {
            setMargins(dp(18), 0, dp(18), dp(150))
        })

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(12), dp(12), dp(18))
            background = rounded(0xF2101114.toInt(), 22)
        }
        val guideButton = makeButton("GRID  ON") {
            guidesEnabled = !guidesEnabled
            guideView.guidesVisible = guidesEnabled
            guideView.invalidate()
            (it as Button).text = if (guidesEnabled) "GRID  ON" else "GRID  OFF"
        }
        val shutter = Button(this).apply {
            text = "●"
            textSize = 27f
            setTextColor(0xFF101114.toInt())
            background = rounded(0xFFE8E8E8.toInt(), 100)
            setOnClickListener { takePhoto() }
        }
        val modeButton = makeButton("AUTO") {
            Toast.makeText(this, "Live composition coach is in experimental mode.", Toast.LENGTH_SHORT).show()
        }
        controls.addView(guideButton, LinearLayout.LayoutParams(0, dp(52), 1f).apply {
            setMargins(dp(4), 0, dp(8), 0)
        })
        controls.addView(shutter, LinearLayout.LayoutParams(dp(64), dp(64)))
        controls.addView(modeButton, LinearLayout.LayoutParams(0, dp(52), 1f).apply {
            setMargins(dp(8), 0, dp(4), 0)
        })
        root.addView(controls, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply {
            setMargins(dp(18), 0, dp(18), dp(18))
        })

        setContentView(root)
    }

    private fun makeButton(label: String, action: (View) -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 10f
            letterSpacing = 0.08f
            setTextColor(0xFFE8E8E8.toInt())
            background = rounded(0xFF242832.toInt(), 14)
            setOnClickListener { action(it) }
        }

    private fun rounded(color: Int, radius: Int): android.graphics.drawable.GradientDrawable =
        android.graphics.drawable.GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun startCamera() {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            val provider = providerFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            analysis.setAnalyzer(cameraExecutor) { proxy ->
                try {
                    val result = estimateVisualCentre(proxy)
                    runOnUiThread {
                        coachText.text = result.second
                        guideView.subjectX = result.first.first
                        guideView.subjectY = result.first.second
                        guideView.invalidate()
                    }
                } finally {
                    proxy.close()
                }
            }
            try {
                provider.unbindAll()
                provider.bindToLifecycle(
                    this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture, analysis
                )
            } catch (error: Exception) {
                Toast.makeText(this, "Could not start camera: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    // A lightweight brightness-weighted visual-balance estimate, not AI subject recognition.
    private fun estimateVisualCentre(proxy: androidx.camera.core.ImageProxy): Pair<Pair<Float, Float>, String> {
        val plane = proxy.planes.firstOrNull() ?: return Pair(Pair(0.5f, 0.5f), "Keep your subject clear and check the edges.")
        val buffer = plane.buffer
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride
        val width = proxy.width
        val height = proxy.height
        var totalWeight = 0.0
        var weightedX = 0.0
        var weightedY = 0.0
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val index = y * rowStride + x * pixelStride
                if (index < buffer.limit()) {
                    val luminance = buffer.get(index).toInt() and 0xFF
                    val weight = max(0, luminance - 85).toDouble()
                    totalWeight += weight
                    weightedX += x * weight
                    weightedY += y * weight
                }
                x += 8
            }
            y += 8
        }
        if (totalWeight < 1.0) return Pair(Pair(0.5f, 0.5f), "Try a little more light, then check your framing.")
        val nx = (weightedX / totalWeight / width).toFloat().coerceIn(0f, 1f)
        val ny = (weightedY / totalWeight / height).toFloat().coerceIn(0f, 1f)
        val tip = when {
            nx < 0.40f -> "Visual weight sits left. Try balancing it with space on the right."
            nx > 0.60f -> "Visual weight sits right. Try balancing it with space on the left."
            ny < 0.38f -> "Bright detail is high in frame. Check your headroom."
            ny > 0.65f -> "Bright detail is low in frame. Check the horizon and lower edge."
            else -> "Framing looks balanced. Try placing your subject on a thirds line."
        }
        return Pair(Pair(nx, ny), tip)
    }

    private fun takePhoto() {
        val capture = imageCapture ?: return
        val name = "FRAME_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".jpg"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FRAME")
            }
        }
        val output = ImageCapture.OutputFileOptions.Builder(
            contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
        ).build()
        capture.takePicture(output, ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                    Toast.makeText(this@MainActivity, "Saved to Pictures/FRAME", Toast.LENGTH_SHORT).show()
                }
                override fun onError(error: ImageCaptureException) {
                    Toast.makeText(this@MainActivity, "Photo couldn't be saved: ${error.message}", Toast.LENGTH_LONG).show()
                }
            })
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::cameraExecutor.isInitialized) cameraExecutor.shutdown()
    }
}

private class GuideView(context: android.content.Context) : View(context) {
    var guidesVisible = true
    var subjectX = 0.5f
    var subjectY = 0.5f
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x88E8E8E8.toInt()
        strokeWidth = 1.2f
        style = Paint.Style.STROKE
    }
    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF278BFF.toInt()
        strokeWidth = 2.5f
        style = Paint.Style.STROKE
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF278BFF.toInt()
        style = Paint.Style.FILL
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!guidesVisible) return
        val w = width.toFloat()
        val h = height.toFloat()
        val thirdW = w / 3f
        val thirdH = h / 3f
        for (i in 1..2) {
            canvas.drawLine(thirdW * i, h * 0.12f, thirdW * i, h * 0.88f, gridPaint)
            canvas.drawLine(w * 0.06f, thirdH * i, w * 0.94f, thirdH * i, gridPaint)
        }
        val px = w * subjectX
        val py = h * subjectY
        canvas.drawCircle(px, py, 8f, accentPaint)
        canvas.drawCircle(px, py, 2.5f, dotPaint)
    }
}
