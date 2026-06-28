package com.example.esp32chat

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** RecyclerView adapter that renders chat bubbles (sent / received / system). */
class MessageAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val items = mutableListOf<Message>()
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    fun add(message: Message) {
        items.add(message)
        notifyItemInserted(items.size - 1)
    }

    val size: Int get() = items.size

    override fun getItemViewType(position: Int): Int = items[position].type.ordinal

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (MessageType.entries[viewType]) {
            MessageType.SENT ->
                BubbleViewHolder(inflater.inflate(R.layout.item_message_sent, parent, false))
            MessageType.RECEIVED ->
                BubbleViewHolder(inflater.inflate(R.layout.item_message_received, parent, false))
            MessageType.SYSTEM ->
                SystemViewHolder(inflater.inflate(R.layout.item_message_system, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val message = items[position]
        when (holder) {
            is BubbleViewHolder -> {
                holder.messageText.text = message.text
                holder.timeText.text = timeFormat.format(Date(message.timestamp))
            }
            is SystemViewHolder -> holder.text.text = message.text
        }
    }

    override fun getItemCount(): Int = items.size

    class BubbleViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val messageText: TextView = view.findViewById(R.id.messageText)
        val timeText: TextView = view.findViewById(R.id.timeText)
    }

    class SystemViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val text: TextView = view as TextView
    }
}
