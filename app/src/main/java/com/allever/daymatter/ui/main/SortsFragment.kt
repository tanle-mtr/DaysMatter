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
import androidx.recyclerview.widget.LinearLayoutManager
import com.allever.daymatter.databinding.FragmentSortsBinding
import com.allever.daymatter.ui.adapter.SortAdapter
import com.allever.daymatter.util.bounceOnClick
import com.allever.daymatter.viewmodel.MainViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class SortsFragment : Fragment() {

    private var _binding: FragmentSortsBinding? = null
    private val binding get() = _binding!!
    private val vm: MainViewModel by activityViewModels()
    private lateinit var adapter: SortAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSortsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = SortAdapter(
            onEdit = { sort -> showEditDialog(sort) },
            onDelete = { sort -> confirmDelete(sort) }
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.sorts.collect { adapter.submitList(it) }
            }
        }

        binding.btnAddSort.bounceOnClick { showAddDialog() }
    }

    private fun showAddDialog() {
        val input = TextInputEditText(requireContext()).apply { hint = getString(com.allever.daymatter.R.string.sort_name_hint) }
        val padding = resources.getDimensionPixelSize(com.allever.daymatter.R.dimen.spacing_md)
        input.setPadding(padding, padding / 2, padding, padding / 2)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(com.allever.daymatter.R.string.add_sort)
            .setView(input)
            .setNegativeButton(com.allever.daymatter.R.string.cancel, null)
            .setPositiveButton(com.allever.daymatter.R.string.save, null)
            .show().apply {
                getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                    val name = input.text?.toString()?.trim().orEmpty()
                    if (name.isEmpty()) {
                        input.error = getString(com.allever.daymatter.R.string.title_required)
                    } else {
                        vm.addSort(name)
                        dismiss()
                    }
                }
            }
    }

    private fun showEditDialog(sort: com.allever.daymatter.data.Sort) {
        if (sort.isDefault) {
            com.google.android.material.snackbar.Snackbar.make(
                binding.root, com.allever.daymatter.R.string.default_sort_cannot_edit,
                com.google.android.material.snackbar.Snackbar.LENGTH_SHORT
            ).show()
            return
        }
        val input = TextInputEditText(requireContext()).apply { setText(sort.name) }
        val padding = resources.getDimensionPixelSize(com.allever.daymatter.R.dimen.spacing_md)
        input.setPadding(padding, padding / 2, padding, padding / 2)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(com.allever.daymatter.R.string.sort_manage)
            .setView(input)
            .setNegativeButton(com.allever.daymatter.R.string.cancel, null)
            .setPositiveButton(com.allever.daymatter.R.string.save) { _, _ ->
                val name = input.text?.toString()?.trim().orEmpty()
                if (name.isNotEmpty()) vm.renameSort(sort, name)
            }.show()
    }

    private fun confirmDelete(sort: com.allever.daymatter.data.Sort) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(com.allever.daymatter.R.string.delete)
            .setMessage(getString(com.allever.daymatter.R.string.delete_confirm, sort.name))
            .setNegativeButton(com.allever.daymatter.R.string.cancel, null)
            .setPositiveButton(com.allever.daymatter.R.string.delete, null)
            .show().apply {
                getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                    vm.deleteSort(sort) { ok ->
                        if (!ok) {
                            com.google.android.material.snackbar.Snackbar.make(
                                binding.root, com.allever.daymatter.R.string.sort_has_matters,
                                com.google.android.material.snackbar.Snackbar.LENGTH_SHORT
                            ).show()
                        }
                        dismiss()
                    }
                }
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
