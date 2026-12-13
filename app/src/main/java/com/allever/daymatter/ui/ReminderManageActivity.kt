package com.allever.daymatter.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.allever.daymatter.R
import com.allever.daymatter.data.Matter
import com.allever.daymatter.data.Repository
import com.allever.daymatter.data.Sort
import com.allever.daymatter.databinding.ActivityReminderManageBinding
import com.allever.daymatter.ui.adapter.ReminderAdapter
import com.allever.daymatter.util.bounceOnClick
import com.allever.daymatter.viewmodel.MainViewModel
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class ReminderManageActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReminderManageBinding
    private val vm: MainViewModel by lazy { ViewModelProvider(this)[MainViewModel::class.java] }
    private lateinit var adapter: ReminderAdapter

    private var allReminded: List<Matter> = emptyList()
    private var currentSortId: Int = Repository.ALL_SORT
    private var chipsBuilt = false

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, ReminderManageActivity::class.java))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReminderManageBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        adapter = ReminderAdapter(
            onEdit = { EditMatterActivity.start(this, it.id) },
            onTurnOff = { confirmTurnOff(it) }
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.remindedMatters.collect { list ->
                        allReminded = list
                        applyFilter()
                    }
                }
                launch {
                    vm.sorts.collect { sorts -> buildFilterChips(sorts) }
                }
            }
        }

        binding.btnResync.bounceOnClick {
            vm.rescheduleAll {
                Snackbar.make(binding.root, R.string.remind_resynced, Snackbar.LENGTH_SHORT).show()
            }
        }
    }

    private fun buildFilterChips(sorts: List<Sort>) {
        if (chipsBuilt) return
        chipsBuilt = true
        // 「全部」+ 各分类
        val entries = listOf(Repository.ALL_SORT to getString(R.string.all_sort)) +
            sorts.map { it.id to it.name }
        entries.forEachIndexed { index, (sortId, label) ->
            val chip = Chip(this).apply {
                text = label
                isCheckable = true
                id = android.view.View.generateViewId()
            }
            binding.filterChips.addView(chip)
            if (index == 0) binding.filterChips.check(chip.id)
            chip.setOnCheckedChangeListener { _, checked ->
                if (checked) {
                    currentSortId = sortId
                    applyFilter()
                }
            }
        }
    }

    private fun applyFilter() {
        val shown = if (currentSortId == Repository.ALL_SORT) {
            allReminded
        } else {
            allReminded.filter { it.sortId == currentSortId }
        }
        adapter.submitList(shown)
        binding.emptyState.visibility = if (shown.isEmpty()) View.VISIBLE else View.GONE
        binding.recyclerView.visibility = if (shown.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun confirmTurnOff(matter: Matter) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.remind_turn_off)
            .setMessage(getString(R.string.remind_turn_off_confirm, matter.title))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.ok, null)
            .show().apply {
                getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                    vm.turnOffReminder(matter)
                    dismiss()
                }
            }
    }
}
