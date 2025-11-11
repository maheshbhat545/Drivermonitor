package com.bosch.drivermonitor

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.app.Activity
import android.animation.ObjectAnimator
import android.widget.ProgressBar
import android.widget.*
import android.widget.ImageView

class MainActivity : Activity() {

    // UI Elements
    private lateinit var connectionStatus: TextView
    private lateinit var predictionText: TextView
    private lateinit var confidenceText: TextView
    private lateinit var reconnectButton: Button
    private lateinit var confidenceProgress: ProgressBar

    // Socket Manager
    private lateinit var socketManager: SocketManager
    private val JETSON_URL = "http://192.168.208.124:3003"

    // Classification labels
    private val classifications = arrayOf("Safe", "Texting", "Call", "Distracted", "Drinking")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Create UI programmatically
        createUI()

        // Initialize Socket Manager
        setupSocketManager()

        // Connect to Jetson
        socketManager.connect()
    }

    private fun createUI() {
        // Main container
        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 50, 50, 50)
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.WHITE)
        }

        // Logo
        val logoView = ImageView(this).apply {
            setImageResource(R.drawable.bosch_logo)
            layoutParams = LinearLayout.LayoutParams(
                500, // width in pixels
                200  // height in pixels
            ).apply {
                gravity = Gravity.CENTER
                setMargins(0, 0, 0, 40) // spacing below logo
            }
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        mainLayout.addView(logoView)

        // Connection Status
        connectionStatus = TextView(this).apply {
            text = "Connecting..."
            textSize = 18f
            setTextColor(Color.parseColor("#FF9800"))
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 40)
        }
        mainLayout.addView(connectionStatus)

        // Prediction Label
        val predictionLabel = TextView(this).apply {
            text = "Prediction:"
            textSize = 20f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 20, 0, 10)
        }
        mainLayout.addView(predictionLabel)

        // Prediction Value
        predictionText = TextView(this).apply {
            text = "Waiting for data..."
            textSize = 20f
//            setTextColor(Color.parseColor("#4CAF50"))
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, 10, 0, 40)
        }
        mainLayout.addView(predictionText)

        // Confidence Label
        val confidenceLabel = TextView(this).apply {
            text = "Confidence:"
            textSize = 20f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 20, 0, 10)
        }
        mainLayout.addView(confidenceLabel)

        // s Confidence Progress Bar
        confidenceProgress = ProgressBar(
            this,
            null,
            android.R.attr.progressBarStyleHorizontal
        ).apply {
            max = 100
            progress = 0
            isIndeterminate = false
            progressDrawable.setColorFilter(
                Color.parseColor("#2196F3"),
                android.graphics.PorterDuff.Mode.SRC_IN
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                40
            ).apply {
                setMargins(0, 0, 0, 40)
            }
        }
        mainLayout.addView(confidenceProgress)

        // Confidence Value
        confidenceText = TextView(this).apply {
            text = "----%"
            textSize = 32f
            setTextColor(Color.parseColor("#2196F3"))
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, 10, 0, 40)
        }
        mainLayout.addView(confidenceText)

        // Reconnect Button
        reconnectButton = Button(this).apply {
            text = "Reconnect"
            textSize = 16f
            visibility = android.view.View.GONE
            setOnClickListener {
                socketManager.connect()
            }
        }
        mainLayout.addView(reconnectButton)

        // Set the main layout as content view
        setContentView(mainLayout)
    }

    private fun setupSocketManager() {
        socketManager = SocketManager(JETSON_URL)

        socketManager.onConnected = {
            runOnUiThread {
                updateConnectionStatus("Connected", "#4CAF50")
                reconnectButton.visibility = android.view.View.GONE
            }
        }

        socketManager.onDisconnected = {
            runOnUiThread {
                updateConnectionStatus("Disconnected", "#F44336")
                reconnectButton.visibility = android.view.View.VISIBLE
            }
        }

        socketManager.onConnectionError = {
            runOnUiThread {
                updateConnectionStatus("Connection Failed", "#F44336")
                reconnectButton.visibility = android.view.View.VISIBLE
            }
        }

        socketManager.onPredictionReceived = { prediction, confidence ->
            runOnUiThread {
                updatePrediction(prediction, confidence)
            }
        }
    }


    private fun updatePrediction(prediction: Int, confidence: Double) {
        val classificationName = classifications.getOrNull(prediction) ?: "Unknown"

        predictionText.text = classificationName
        confidenceText.text = String.format("%.2f%%", confidence)

        // Animate confidence bar smoothly
        ObjectAnimator.ofInt(confidenceProgress, "progress", confidenceProgress.progress, confidence.toInt()).apply {
            duration = 500 // half-second animation
            start()
        }

        // Update color dynamically
        val color = when (prediction) {
            0 -> "#4CAF50" // Safe - Green
            1 -> "#FF9800" // Texting - Orange
            2 -> "#FF5722" // Call - Deep Orange
            3 -> "#F44336" // Distracted - Red
            else -> "#2196F3" // Default - Blue
        }

        predictionText.setTextColor(Color.parseColor(color))
        confidenceProgress.progressDrawable.setColorFilter(
            Color.parseColor(color),
            android.graphics.PorterDuff.Mode.SRC_IN
        )
    }


    private fun updateConnectionStatus(status: String, colorHex: String) {
        connectionStatus.text = status
        connectionStatus.setTextColor(Color.parseColor(colorHex))
    }

    override fun onDestroy() {
        super.onDestroy()
        socketManager.disconnect()
    }
}