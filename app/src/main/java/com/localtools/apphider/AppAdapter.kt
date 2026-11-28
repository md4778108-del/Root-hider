package com.localtools.apphider

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Switch
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class AppAdapter(
    private var items: MutableList<AppItem>,
    private val onToggle: (AppItem, Boolean) -> Unit
) : RecyclerView.Adapter<AppAdapter.VH>() {

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.appIcon)
        val name: TextView = view.findViewById(R.id.appName)
        val toggle: Switch = view.findViewById(R.id.hideSwitch)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.icon.setImageDrawable(item.icon)
        holder.name.text = item.label

        // পুরনো listener সরিয়ে না দিলে RecyclerView রিসাইকেল করার সময় ভুল item টগল হয়ে যেতে পারে
        holder.toggle.setOnCheckedChangeListener(null)
        holder.toggle.isChecked = item.isHidden
        holder.toggle.setOnCheckedChangeListener { _, isChecked ->
            onToggle(item, isChecked)
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateList(newItems: List<AppItem>) {
        items = newItems.toMutableList()
        notifyDataSetChanged()
    }
}
