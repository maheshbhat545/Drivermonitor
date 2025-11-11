package com.bosch.drivermonitor

import io.socket.client.IO
import io.socket.client.Socket
import org.json.JSONObject
import java.net.URISyntaxException

class SocketManager(private val jetsonUrl: String) {

    private var socket: Socket? = null
    var onConnected: (() -> Unit)? = null
    var onDisconnected: (() -> Unit)? = null
    var onConnectionError: (() -> Unit)? = null
    var onPredictionReceived: ((prediction: Int, confidence: Double) -> Unit)? = null

    fun connect() {
        try {
            socket = IO.socket(jetsonUrl)

            socket?.on(Socket.EVENT_CONNECT) {
                onConnected?.invoke()
                // Join the dashboard group
                socket?.emit("join", "dashboard-group")
            }

            socket?.on("update-client") { args ->
                if (args.isNotEmpty()) {
                    val data = args[0] as JSONObject
                    try {
                        val prediction = data.getInt("prediction")
                        val confidence = data.getDouble("confidence")
                        onPredictionReceived?.invoke(prediction, confidence)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }

            socket?.on(Socket.EVENT_CONNECT_ERROR) {
                onConnectionError?.invoke()
            }

            socket?.on(Socket.EVENT_DISCONNECT) {
                onDisconnected?.invoke()
            }

            socket?.connect()

        } catch (e: URISyntaxException) {
            e.printStackTrace()
            onConnectionError?.invoke()
        }
    }

    fun disconnect() {
        socket?.disconnect()
        socket?.off()
    }

    fun isConnected(): Boolean {
        return socket?.connected() ?: false
    }
}