package com.allever.daymatter.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.allever.daymatter.R
import com.allever.daymatter.databinding.FragmentCalcBinding
import com.google.android.material.datepicker.MaterialDatePicker
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

class CalcFragment : Fragment() {

    private var _binding: FragmentCalcBinding? = null
    private val binding get() = _binding!!
    private var start: LocalDate? = null
    private var end: LocalDate? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCalcBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.etStart.setOnClickListener { pickDate(true) }
        binding.etEnd.setOnClickListener { pickDate(false) }
        binding.cbIncludeEnd.setOnCheckedChangeListener { _, _ -> updateResult() }
    }

    private fun pickDate(isStart: Boolean) {
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(if (isStart) R.string.calc_start else R.string.calc_end)
            .build()
        picker.addOnPositiveButtonClickListener { ms ->
            val date = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()
            if (isStart) {
                start = date
                binding.etStart.setText(date.toString())
            } else {
                end = date
                binding.etEnd.setText(date.toString())
            }
            updateResult()
        }
        picker.show(parentFragmentManager, "datePicker")
    }

    private fun updateResult() {
        val s = start
        val e = end
        if (s == null || e == null) {
            binding.tvResult.text = getString(R.string.calc_result_hint)
            return
        }
        var days = ChronoUnit.DAYS.between(s, e).toInt()
        if (binding.cbIncludeEnd.isChecked) days += 1
        val months = ChronoUnit.MONTHS.between(s, e).toInt()
        val years = ChronoUnit.YEARS.between(s, e).toInt()
        binding.tvResult.text = getString(R.string.calc_result, days, months, years)
        binding.tvResult.alpha = 0.5f
        binding.tvResult.animate().alpha(1f).setDuration(280L).start()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
