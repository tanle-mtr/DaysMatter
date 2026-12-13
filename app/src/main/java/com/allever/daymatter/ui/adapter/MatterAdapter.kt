package com.allever.daymatter.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.allever.daymatter.R
import com.allever.daymatter.data.Matter
import com.allever.daymatter.data.RepeatType
import com.allever.daymatter.data.Sort
import com.allever.daymatter.databinding.ItemMatterBinding
import com.allever.daymatter.util.animateNumber
import com.allever.daymatter.util.daysLeft
import com.allever.daymatter.util.itemDelay
import com.allever.daymatter.util.parseDate
import com.allever.daymatter.util.pressSpring
import com.allever.daymatter.util.slideInUp
import com.allever.daymatter.util.toDisplayDate

class MatterAdapter(
    private val onItemClick: (Matter) -> Unit
) : ListAdapter<Matter, MatterAdapter.VH>(Diff) {

    private var sortNames: Map<Int, String> = emptyMap()
    private var animateFirstAppearance = true

    fun submitSorts(sorts: List<Sort>) {
        sortNames = sorts.associate { it.id to it.name }
        notifyItemRangeChanged(0, itemCount)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemMatterBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position), sortNames, animateFirstAppearance, position, onItemClick)
    }

    override fun onViewDetachedFromWindow(holder: VH) {
        super.onViewDetachedFromWindow(holder)
        holder.binding.card.clearAnimation()
        holder.binding.card.alpha = 1f
        holder.binding.card.translationY = 0f
    }

    fun disableEntryAnimation() { animateFirstAppearance = false }

    class VH(val binding: ItemMatterBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(
            item: Matter,
            sortNames: Map<Int, String>,
            animate: Boolean,
            position: Int,
            onItemClick: (Matter) -> Unit
        ) {
            val ctx = binding.root.context
            val left = item.daysLeft()

            binding.tvTitle.text = item.title
            binding.tvDate.text = parseDate(item.targetDate).toDisplayDate()

            // 分类 Chip
            val name = sortNames[item.sortId] ?: ctx.getString(R.string.all_sort)
            binding.chipSort.text = if (item.repeatType != RepeatType.NONE)
                "$name · ${repeatShort(item.repeatType)}" else name

            // 天数与状态色
            val colorRes = when {
                left == 0 -> R.color.state_today
                left < 0 -> R.color.state_past
                else -> R.color.state_upcoming
            }
            val color = androidx.core.content.ContextCompat.getColor(ctx, colorRes)
            binding.tvDays.setTextColor(color)

            if (left == 0) {
                binding.tvDays.text = "0"
                binding.tvDaysLabel.text = ctx.getString(R.string.days_today)
            } else {
                binding.tvDaysLabel.text = ctx.getString(R.string.days_suffix)
                if (animate) binding.tvDays.animateNumber(kotlin.math.abs(left), delayFor(position))
                else binding.tvDays.text = kotlin.math.abs(left).toString()
            }

            binding.tvTitle.contentDescription = if (left >= 0)
                "${ctx.getString(R.string.label_upcoming)}${item.title}还有${left}天"
            else
                "${item.title}已经过去${-left}天"

            binding.ivPin.visibility = if (item.pinned) android.view.View.VISIBLE else android.view.View.GONE

            binding.card.pressSpring()
            binding.card.setOnClickListener { onItemClick(item) }

            if (animate) binding.card.slideInUp(delay = itemDelay(position))
        }

        private fun repeatShort(type: Int) = when (type) {
            RepeatType.WEEKLY -> "每周"
            RepeatType.MONTHLY -> "每月"
            RepeatType.YEARLY -> "每年"
            else -> ""
        }.let { if (it.isEmpty()) it else " · $it" }

        private fun delayFor(position: Int) = itemDelay(position, 20L, 240L)
    }

    private object Diff : DiffUtil.ItemCallback<Matter>() {
        override fun areItemsTheSame(a: Matter, b: Matter) = a.id == b.id
        override fun areContentsTheSame(a: Matter, b: Matter) = a == b
    }
}
