package com.sifat.appgate

import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

data class AppEntry(
    val packageName: String,
    val label: String,
    val icon: Drawable,
    var isGated: Boolean,
)

class AppListAdapter(
    private val onToggle: (AppEntry, Boolean) -> Unit,
) : ListAdapter<AppEntry, AppListAdapter.AppViewHolder>(DIFF_CALLBACK) {

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<AppEntry>() {
            override fun areItemsTheSame(oldItem: AppEntry, newItem: AppEntry): Boolean {
                return oldItem.packageName == newItem.packageName
            }

            override fun areContentsTheSame(oldItem: AppEntry, newItem: AppEntry): Boolean {
                return oldItem.label == newItem.label && oldItem.isGated == newItem.isGated
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false)
        return AppViewHolder(view)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class AppViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val iconView: ImageView = itemView.findViewById(R.id.appIcon)
        private val nameView: TextView = itemView.findViewById(R.id.appName)
        private val toggle: SwitchCompat = itemView.findViewById(R.id.appToggle)

        private val thumbColors = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(
                ContextCompat.getColor(itemView.context, R.color.switch_thumb_on),
                ContextCompat.getColor(itemView.context, R.color.switch_thumb_off),
            ),
        )
        private val trackColors = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(
                ContextCompat.getColor(itemView.context, R.color.switch_track_on),
                ContextCompat.getColor(itemView.context, R.color.switch_track_off),
            ),
        )

        fun bind(entry: AppEntry) {
            iconView.setImageDrawable(entry.icon)
            nameView.text = entry.label

            toggle.thumbTintList = thumbColors
            toggle.trackTintList = trackColors

            toggle.setOnCheckedChangeListener(null)
            toggle.isChecked = entry.isGated
            toggle.setOnCheckedChangeListener { _, isChecked ->
                entry.isGated = isChecked
                onToggle(entry, isChecked)
            }
            itemView.setOnClickListener {
                toggle.toggle()
            }
        }
    }
}
