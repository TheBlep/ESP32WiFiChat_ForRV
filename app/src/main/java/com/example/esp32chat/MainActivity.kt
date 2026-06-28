package com.example.esp32chat

import android.content.res.ColorStateList
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.esp32chat.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var client: Esp32Client
    private val adapter = MessageAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        client = Esp32Client(applicationContext)

        binding.chatList.layoutManager = LinearLayoutManager(this).apply { stackFromEnd = true }
        binding.chatList.adapter = adapter

        binding.connectButton.setOnClickListener {
            if (client.isConnected) {
                client.disconnect()
                setStatus("Disconnected", StatusLevel.OFF)
            } else {
                val ip = binding.ipInput.text.toString().trim()
                val port = binding.portInput.text.toString().trim().toIntOrNull() ?: 3333
                if (ip.isEmpty()) {
                    addSystem("Please enter the ESP32 IP address")
                    return@setOnClickListener
                }
                setStatus("Connecting…", StatusLevel.PENDING)
                client.connect(
                    ip = ip,
                    port = port,
                    onStatus = { s -> runOnUiThread { onClientStatus(s) } },
                    onMessage = { m -> runOnUiThread { addMessage(m, MessageType.RECEIVED) } },
                    onError = { e -> runOnUiThread { addSystem("⚠ $e") } },
                )
            }
        }

        binding.sendButton.setOnClickListener {
            val msg = binding.messageInput.text.toString().trim()
            if (msg.isEmpty()) return@setOnClickListener
            if (!client.isConnected) {
                addSystem("Not connected")
                return@setOnClickListener
            }
            client.send(msg) { e -> runOnUiThread { addSystem("⚠ $e") } }
            addMessage(msg, MessageType.SENT)
            binding.messageInput.text.clear()
        }
    }

    private fun onClientStatus(status: String) {
        val level = when {
            client.isConnected -> StatusLevel.ON
            status.startsWith("Connecting") -> StatusLevel.PENDING
            else -> StatusLevel.OFF
        }
        setStatus(status, level)
        if (level != StatusLevel.PENDING) addSystem(status)
    }

    private enum class StatusLevel { ON, OFF, PENDING }

    private fun setStatus(text: String, level: StatusLevel) {
        binding.statusText.text = text
        val dotColor = when (level) {
            StatusLevel.ON -> R.color.status_connected
            StatusLevel.PENDING -> R.color.status_connecting
            StatusLevel.OFF -> R.color.status_disconnected
        }
        binding.statusDot.backgroundTintList =
            ColorStateList.valueOf(ContextCompat.getColor(this, dotColor))

        val connected = level == StatusLevel.ON
        binding.connectButton.text = if (connected) "Disconnect" else "Connect"
        binding.connectButton.backgroundTintList = ColorStateList.valueOf(
            ContextCompat.getColor(this, if (connected) R.color.disconnect_red else R.color.brand_primary)
        )
    }

    private fun addMessage(text: String, type: MessageType) {
        adapter.add(Message(text, type))
        binding.chatList.scrollToPosition(adapter.size - 1)
    }

    private fun addSystem(text: String) = addMessage(text, MessageType.SYSTEM)

    override fun onDestroy() {
        super.onDestroy()
        client.disconnect()
    }
}
