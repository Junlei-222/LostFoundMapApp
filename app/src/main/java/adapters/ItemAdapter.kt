package com.example.lostfoundmap.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.lostfoundmap.R
import com.example.lostfoundmap.models.TodoItem

class ItemAdapter(private var items: List<TodoItem>) : RecyclerView.Adapter<ItemAdapter.ItemViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ItemViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_row, parent, false)
        return ItemViewHolder(view)
    }

    override fun onBindViewHolder(holder: ItemViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    fun updateList(newList: List<TodoItem>) {
        items = newList
        notifyDataSetChanged()
    }

    class ItemViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val nameTextView: TextView = itemView.findViewById(R.id.nameTextView)
        private val descriptionTextView: TextView = itemView.findViewById(R.id.descriptionTextView)
        private val typeTextView: TextView = itemView.findViewById(R.id.typeTextView)
        private val phoneTextView: TextView = itemView.findViewById(R.id.phoneTextView)
        private val dateTextView: TextView = itemView.findViewById(R.id.dateTextView)
        private val locationTextView: TextView = itemView.findViewById(R.id.locationTextView)

        fun bind(item: TodoItem) {
            nameTextView.text = item.name
            descriptionTextView.text = item.description
            typeTextView.text = if (item.type == "LOST") "🔴 LOST" else "🟢 FOUND"
            phoneTextView.text = "📞 ${item.phone}"
            dateTextView.text = "📅 ${item.date}"
            locationTextView.text = "📍 ${item.location}"
        }
    }
}