package com.allever.daymatter.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.allever.daymatter.data.Sort
import com.allever.daymatter.databinding.ItemSortBinding
import com.allever.daymatter.util.bounceOnClick
import com.allever.daymatter.util.itemDelay
import com.allever.daymatter.util.slideInUp

class SortAdapter(
    private val onEdit: (Sort) -> Unit,
    private val onDelete: (Sort) -> Unit
) : ListAdapter<Sort, SortAdapter.VH>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemSortBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding, onEdit, onDelete)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position), position)

    class VH(
        val binding: ItemSortBinding,
        private val onEdit: (Sort) -> Unit,
        private val onDelete: (Sort) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: Sort, position: Int) {
            binding.tvName.text = item.name
            binding.tvCount.text = "默认分类"
            binding.btnEdit.isEnabled = !item.isDefault
            binding.btnDelete.isEnabled = !item.isDefault
            binding.btnEdit.alpha = if (item.isDefault) 0.3f else 1f
            binding.btnDelete.alpha = if (item.isDefault) 0.3f else 1f

            binding.btnEdit.bounceOnClick { onEdit(item) }
            binding.btnDelete.bounceOnClick { onDelete(item) }
            binding.card.slideInUp(delay = itemDelay(position))
        }
    }

    private object Diff : DiffUtil.ItemCallback<Sort>() {
        override fun areItemsTheSame(a: Sort, b: Sort) = a.id == b.id
        override fun areContentsTheSame(a: Sort, b: Sort) = a == b
    }
}
