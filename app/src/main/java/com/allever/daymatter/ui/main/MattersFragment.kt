package com.allever.daymatter.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.allever.daymatter.data.Matter
import com.allever.daymatter.data.Repository
import com.allever.daymatter.databinding.FragmentMattersBinding
import com.allever.daymatter.ui.EditMatterActivity
import com.allever.daymatter.ui.adapter.MatterAdapter
import com.allever.daymatter.util.pressSpring
import com.allever.daymatter.viewmodel.MainViewModel
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class MattersFragment : Fragment() {

    private var _binding: FragmentMattersBinding? = null
    private val binding get() = _binding!!
    private val vm: MainViewModel by activityViewModels()
    private lateinit var adapter: MatterAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentMattersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = MatterAdapter { matter -> EditMatterActivity.start(requireContext(), matter.id) }
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter
        binding.recyclerView.itemAnimator = androidx.recyclerview.widget.DefaultItemAnimator().apply {
            addDuration = 320
            removeDuration = 220
        }

        // 左右滑动删除 + 撤销
        val touchHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(
            0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(
                rv: RecyclerView, vh: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder
            ) = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return
                val deleted: Matter = adapter.currentList[position]
                vm.deleteMatter(deleted)
                Snackbar.make(binding.root, "已删除「${deleted.title}」", Snackbar.LENGTH_LONG)
                    .setAction("撤销") { vm.restoreMatter(deleted) }
                    .show()
            }
        })
        touchHelper.attachToRecyclerView(binding.recyclerView)

        val sortId = Repository.get(requireContext()).prefs.currentSortId
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.mattersFlow(sortId).collect { list ->
                        adapter.submitList(list) {
                            binding.emptyState.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                            binding.recyclerView.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
                        }
                        adapter.disableEntryAnimation()
                    }
                }
                launch {
                    vm.sorts.collect { sorts -> adapter.submitSorts(sorts) }
                }
            }
        }

        binding.emptyState.pressSpring()
        binding.emptyState.setOnClickListener { EditMatterActivity.start(requireContext()) }
        binding.swipeRefresh.setOnRefreshListener {
            binding.swipeRefresh.postDelayed({ binding.swipeRefresh.isRefreshing = false }, 500)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
