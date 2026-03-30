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
import android.app.AlertDialog
import android.content.Context

class MainActivity : Activity() {

    // UI Elements
    private lateinit var connectionStatus: TextView
    private lateinit var predictionText: TextView
    private lateinit var confidenceText: TextView
    private lateinit var reconnectButton: Button
    private lateinit var confidenceProgress: ProgressBar
    private lateinit var settingsButton: ImageView

    // Socket Manager
    private lateinit var socketManager: SocketManager
    private val DEFAULT_URL = "http://192.168.208.124:3003"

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
        // ScrollView wrapper
        val scrollView = ScrollView(this).apply {
            setBackgroundColor(Color.WHITE)
            isFillViewport = true // Ensures content fills viewport if smaller than screen
        }

        // Main container
        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(30, 10, 30, 10)
            gravity = Gravity.CENTER_HORIZONTAL
        }

        // Logo
        val logoHeight = (80 * resources.displayMetrics.density).toInt()

        val logoView = ImageView(this).apply {
            setImageResource(R.drawable.bosch_logo)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                logoHeight // use DP-scaled height
            ).apply {
                setMargins(0, 0, 0, 0)
            }
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        mainLayout.addView(logoView)

        // Connection Status 
        connectionStatus = TextView(this).apply {
            text = "Connecting..."
            textSize = 18f
            setTextColor(Color.parseColor("#FF9800"))
            gravity = Gravity.CENTER
            setPadding(0, 5, 0, 5)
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

        // Confidence Progress Bar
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
            textSize = 20f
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

        // Settings icon
        settingsButton = ImageView(this).apply {
            setImageResource(android.R.drawable.ic_menu_preferences)
            layoutParams = LinearLayout.LayoutParams(120, 120).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setMargins(0, 40, 0, 0)
            }
            setPadding(20, 20, 20, 20)
            setOnClickListener {
                showSettingsDialog()
            }
        }
        mainLayout.addView(settingsButton)

        val gradientDrawable = android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                android.graphics.Color.parseColor("#FFFFFF"), // top - white
                android.graphics.Color.parseColor("#F6F7F9")  // bottom - light grayish tint
            )
        )
        gradientDrawable.cornerRadius = 0f
        mainLayout.background = gradientDrawable

        // Add main layout to scroll view
        scrollView.addView(mainLayout)

        // Set the scroll view as content view
        setContentView(scrollView)
    }

    private fun setupSocketManager() {
        val jetsonUrl = getSavedUrl()
        socketManager = SocketManager(jetsonUrl)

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

    // Settings dialog to change IP
    private fun showSettingsDialog() {
        val currentUrl = getSavedUrl()
        val input = EditText(this).apply {
            setText(currentUrl)
            hint = "Enter Jetson Server URL"
            setPadding(20, 20, 20, 20)
        }

        AlertDialog.Builder(this)
            .setTitle("Server Settings")
            .setMessage("Change Jetson socket server URL")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val newUrl = input.text.toString().trim()
                if (newUrl.isNotEmpty()) {
                    saveUrl(newUrl)
                    socketManager.disconnect()
                    socketManager = SocketManager(newUrl)
                    setupSocketManager()
                    socketManager.connect()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // Save and retrieve URL from SharedPreferences
    private fun saveUrl(url: String) {
        getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("jetson_url", url)
            .apply()
    }

    private fun getSavedUrl(): String {
        return getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .getString("jetson_url", DEFAULT_URL) ?: DEFAULT_URL
    }

    override fun onDestroy() {
        super.onDestroy()
        socketManager.disconnect()
    }
}