package com.allever.daymatter.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.allever.daymatter.R
import com.allever.daymatter.data.Matter
import com.allever.daymatter.databinding.ItemReminderBinding
import com.allever.daymatter.util.bounceOnClick
import com.allever.daymatter.util.itemDelay
import com.allever.daymatter.util.slideInUp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class ReminderAdapter(
    private val onEdit: (Matter) -> Unit,
    private val onTurnOff: (Matter) -> Unit
) : ListAdapter<Matter, ReminderAdapter.VH>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemReminderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding, onEdit, onTurnOff)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position), position)

    class VH(
        val binding: ItemReminderBinding,
        private val onEdit: (Matter) -> Unit,
        private val onTurnOff: (Matter) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: Matter, position: Int) {
            val ctx = binding.root.context
            binding.tvTitle.text = item.title

            val daysLabel = if (item.remindDaysBefore == 0) "当天" else "提前 ${item.remindDaysBefore} 天"
            binding.tvConfig.text = ctx.getString(
                R.string.remind_item_summary, daysLabel, item.remindHour, item.remindMinute
            )

            val trigger = item.nextReminderTriggerAt()
            binding.tvNext.text = if (trigger == null) {
                ctx.getString(R.string.remind_no_trigger)
            } else {
                val dt = Instant.ofEpochMilli(trigger).atZone(ZoneId.systemDefault()).toLocalDateTime()
                ctx.getString(R.string.remind_next_trigger, FORMATTER.format(dt))
            }

            binding.card.bounceOnClick { onEdit(item) }
            binding.btnOff.bounceOnClick { onTurnOff(item) }
            binding.card.slideInUp(delay = itemDelay(position))
        }
    }

    private object Diff : DiffUtil.ItemCallback<Matter>() {
        override fun areItemsTheSame(a: Matter, b: Matter) = a.id == b.id
        override fun areContentsTheSame(a: Matter, b: Matter) = a == b
    }

    private companion object {
        val FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    }
}
