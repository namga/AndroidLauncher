package com.example.launcher

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.launcher.databinding.ItemAppBinding

class AppAdapter(
    private val onLaunch: (AppItem) -> Unit,
    private val onLongPress: (AppItem) -> Unit,
) : RecyclerView.Adapter<AppAdapter.VH>() {

    private var items: List<AppItem> = emptyList()
    private var pinned: Set<String> = emptySet()
    private var textColor: Int = android.graphics.Color.WHITE
    private var accentColor: Int = android.graphics.Color.YELLOW
    private var compactMinimal: Boolean = false
    private var showPinnedMarkInCompact: Boolean = false

    fun submit(
        newItems: List<AppItem>,
        pinnedPackages: Set<String>,
        primaryTextColor: Int,
        favoriteColor: Int,
        useCompactMinimalStyle: Boolean,
        showPinnedMarkInCompact: Boolean = false,
    ) {
        items = newItems
        pinned = pinnedPackages
        textColor = primaryTextColor
        accentColor = favoriteColor
        compactMinimal = useCompactMinimalStyle
        this.showPinnedMarkInCompact = showPinnedMarkInCompact
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemAppBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val app = items[position]
        val isPinned = pinned.contains(app.packageName)
        holder.binding.label.text = app.label
        holder.binding.label.setTextColor(textColor)
        holder.binding.label.alpha = if (isPinned) 1f else 0.82f
        holder.binding.icon.setImageDrawable(app.icon)
        val density = holder.itemView.resources.displayMetrics.density
        holder.binding.appRow.minimumHeight = ((if (compactMinimal) 42 else 58) * density).toInt()
        holder.binding.icon.layoutParams = holder.binding.icon.layoutParams.apply {
            width = ((if (compactMinimal) 22 else 34) * density).toInt()
            height = ((if (compactMinimal) 22 else 34) * density).toInt()
        }
        holder.binding.label.textSize = if (compactMinimal) 15f else 17f
        if (compactMinimal) holder.binding.icon.setColorFilter(textColor, android.graphics.PorterDuff.Mode.SRC_IN)
        else holder.binding.icon.clearColorFilter()
        holder.binding.pinMark.setTextColor(accentColor)
        holder.binding.pinMark.visibility =
            if (isPinned && (!compactMinimal || showPinnedMarkInCompact)) View.VISIBLE else View.GONE
        holder.binding.appRow.setOnClickListener { onLaunch(app) }
        holder.binding.appRow.setOnLongClickListener { onLongPress(app); true }
    }

    override fun getItemCount() = items.size

    fun itemAt(position: Int): AppItem? = items.getOrNull(position)

    fun positionForLetter(letter: Char): Int? {
        val unpinnedPositions = items.indices.filter { index ->
            items[index].packageName !in pinned
        }
        val searchPositions = if (unpinnedPositions.isNotEmpty()) unpinnedPositions else items.indices.toList()
        val target = letter.uppercaseChar()

        if (target == '#') {
            return searchPositions.firstOrNull { index ->
                val initial = items[index].label.firstOrNull()?.uppercaseChar() ?: '#'
                !initial.isLetterOrDigit()
            }
        }

        return searchPositions.firstOrNull { index ->
            val initial = items[index].label.firstOrNull()?.uppercaseChar() ?: '#'
            initial.isLetter() && initial >= target
        } ?: searchPositions.lastOrNull()
    }

    class VH(val binding: ItemAppBinding) : RecyclerView.ViewHolder(binding.root)
}
