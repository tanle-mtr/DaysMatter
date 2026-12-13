package com.allever.daymatter.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.allever.daymatter.R
import com.allever.daymatter.data.Prefs
import com.allever.daymatter.databinding.FragmentSettingsBinding
import com.allever.daymatter.ui.ReminderManageActivity
import com.allever.daymatter.util.bounceOnClick
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private lateinit var prefs: Prefs

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = Prefs(requireContext())

        val checkedId = when (prefs.themeMode) {
            Prefs.THEME_LIGHT -> R.id.rbLight
            Prefs.THEME_DARK -> R.id.rbDark
            else -> R.id.rbSystem
        }
        binding.themeGroup.check(checkedId)

        binding.themeGroup.setOnCheckedChangeListener { _, id ->
            val mode = when (id) {
                R.id.rbLight -> Prefs.THEME_LIGHT
                R.id.rbDark -> Prefs.THEME_DARK
                else -> Prefs.THEME_SYSTEM
            }
            prefs.themeMode = mode
        }

        binding.cardRemindManage.bounceOnClick { ReminderManageActivity.start(requireContext()) }
        binding.cardAbout.bounceOnClick { showAbout() }
    }

    private fun showAbout() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.about_title)
            .setMessage(
                "${getString(R.string.about_version)}\n\n${getString(R.string.about_desc)}\n\n${getString(R.string.about_author)}"
            )
            .setPositiveButton(R.string.ok, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
