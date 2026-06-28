package com.example.esp32chat

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Minimal TCP client for talking to an ESP32 running as a SoftAP + TCP server.
 *
 * Messages are line-delimited (terminated with '\n') in both directions, which
 * matches the companion Arduino sketch's `client.println(...)` / `readStringUntil('\n')`.
 *
 * All callbacks fire on a background (IO) thread — the UI layer is responsible for
 * marshalling them onto the main thread (see MainActivity's runOnUiThread wrappers).
 */
class Esp32Client(private val appContext: Context) {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var socket: Socket? = null
    private var writer: BufferedWriter? = null
    private var readJob: Job? = null

    @Volatile
    var isConnected = false
        private set

    fun connect(
        ip: String,
        port: Int,
        onStatus: (String) -> Unit,
        onMessage: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        scope.launch {
            try {
                onStatus("Connecting to $ip:$port…")

                // The ESP32's SoftAP has no internet, so Android may otherwise route
                // socket traffic over mobile data. Pin the socket to the Wi-Fi network.
                val wifiNetwork = findWifiNetwork()
                val s = wifiNetwork?.socketFactory?.createSocket() ?: Socket()
                s.connect(InetSocketAddress(ip, port), CONNECT_TIMEOUT_MS)

                socket = s
                writer = BufferedWriter(OutputStreamWriter(s.getOutputStream(), Charsets.UTF_8))
                isConnected = true
                onStatus("Connected to $ip:$port")

                readJob = scope.launch {
                    try {
                        val reader = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.UTF_8))
                        while (isActive) {
                            val line = reader.readLine() ?: break
                            onMessage(line)
                        }
                    } catch (e: Exception) {
                        if (isConnected) onError("Read error: ${e.message}")
                    } finally {
                        if (isConnected) {
                            isConnected = false
                            onStatus("Disconnected")
                        }
                    }
                }
            } catch (e: Exception) {
                isConnected = false
                onError("Connect failed: ${e.message}")
                onStatus("Disconnected")
            }
        }
    }

    fun send(message: String, onError: (String) -> Unit) {
        scope.launch {
            try {
                val w = writer
                if (w == null) {
                    onError("Not connected")
                    return@launch
                }
                w.write(message)
                w.write("\n")
                w.flush()
            } catch (e: Exception) {
                onError("Send error: ${e.message}")
            }
        }
    }

    fun disconnect() {
        isConnected = false
        readJob?.cancel()
        readJob = null
        try {
            socket?.close()
        } catch (_: Exception) {
        }
        socket = null
        writer = null
    }

    /** Returns the active Wi-Fi [Network], or null if Wi-Fi isn't connected. */
    private fun findWifiNetwork(): Network? {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return cm.allNetworks.firstOrNull { network ->
            cm.getNetworkCapabilities(network)
                ?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 8000
    }
}
