package com.allever.daymatter.ui

import android.Manifest
import android.app.Activity
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.allever.daymatter.R
import com.allever.daymatter.data.Matter
import com.allever.daymatter.data.RepeatType
import com.allever.daymatter.databinding.ActivityEditMatterBinding
import com.allever.daymatter.util.bounceOnClick
import com.allever.daymatter.util.parseDate
import com.allever.daymatter.util.repeatTypeName
import com.allever.daymatter.viewmodel.MainViewModel
import java.util.Locale
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class EditMatterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditMatterBinding
    private val vm: MainViewModel by lazy { ViewModelProvider(this)[MainViewModel::class.java] }
    private var matterId: Int = -1
    private var existing: Matter? = null
    private var targetDate: LocalDate = LocalDate.now().plusDays(1)
    private var selectedSortId: Int = 0
    private var selectedRepeat: Int = RepeatType.NONE
    private var sortIdToName: Map<Int, String> = emptyMap()

    // 提醒设置
    private var remindDaysIndex = 0
    private var remindHour = 9
    private var remindMinute = 0
    private var remindVibrate = true
    private var remindRingtoneUri: String = ""
    private val remindDaysValues: IntArray by lazy {
        resources.getIntArray(R.array.remind_days_values)
    }

    private val pickRingtone = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(
                    RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java
                )
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            remindRingtoneUri = uri?.toString().orEmpty()
            // 通过系统选择器拿到的是 media store / 系统铃声 URI，这里不额外持久化权限，
            // 系统铃声 Uri（content://settings/system）本身长期有效。
            updateRingtoneText()
        }
    }

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val msg = if (granted) R.string.remind_permission_granted else R.string.remind_permission_denied
        Snackbar.make(binding.root, msg, Snackbar.LENGTH_SHORT).show()
    }

    companion object {
        private const val EXTRA_ID = "matter_id"
        const val RESULT_SAVED = 2001
        const val RESULT_DELETED = 2002

        fun start(context: Context, id: Int = -1) {
            val intent = Intent(context, EditMatterActivity::class.java).putExtra(EXTRA_ID, id)
            if (context is Activity) {
                context.startActivityForResult(intent, 100)
            } else {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditMatterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        matterId = intent.getIntExtra(EXTRA_ID, -1)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        setupDropdowns()
        setupDateField()
        setupRemind()
        setupActions()
    }

    private fun setupDropdowns() {
        // 重复类型
        val repeats = resources.getStringArray(R.array.repeat_types)
        binding.actvRepeat.setAdapter(ArrayAdapter(this, android.R.layout.simple_list_item_1, repeats))
        binding.actvRepeat.setText(repeats[0], false)
        binding.actvRepeat.setOnItemClickListener { _, _, pos, _ ->
            selectedRepeat = pos
        }

        // 分类：一次性加载，避免 Flow 与详情加载的竞态
        lifecycleScope.launch {
            val sorts = vm.getSortsOnce()
            sortIdToName = sorts.associate { it.id to it.name }
            val names = sorts.map { it.name }.toTypedArray()
            binding.actvSort.setAdapter(ArrayAdapter(this@EditMatterActivity, android.R.layout.simple_list_item_1, names))
            binding.actvSort.setOnItemClickListener { _, _, pos, _ -> selectedSortId = sorts[pos].id }

            // 详情加载后再填充已保存的值；否则默认选中第一个分类
            if (matterId != -1) {
                val item = vm.getMatter(matterId)
                if (item != null) {
                    existing = item
                    applyExisting(item, sorts)
                }
            } else {
                selectedSortId = sorts.firstOrNull()?.id ?: 0
                binding.actvSort.setText(sorts.firstOrNull()?.name ?: "", false)
            }
        }
    }

    private fun applyExisting(item: com.allever.daymatter.data.Matter, sorts: List<com.allever.daymatter.data.Sort>) {
        binding.toolbar.title = getString(R.string.edit_matter)
        binding.etTitle.setText(item.title)
        binding.etNote.setText(item.note)
        targetDate = parseDate(item.targetDate)
        updateDateText()
        selectedSortId = item.sortId
        selectedRepeat = item.repeatType
        binding.actvSort.setText(sorts.firstOrNull { it.id == item.sortId }?.name ?: "", false)
        binding.actvRepeat.setText(repeatTypeName(item.repeatType), false)
        binding.switchPinned.isChecked = item.pinned

        // 提醒设置回填
        binding.switchRemind.isChecked = item.remindEnabled
        remindDaysIndex = remindDaysValues.indexOf(item.remindDaysBefore).let { if (it >= 0) it else 0 }
        remindHour = item.remindHour
        remindMinute = item.remindMinute
        remindVibrate = item.remindVibrate
        remindRingtoneUri = item.remindRingtoneUri
        val options = resources.getStringArray(R.array.remind_days_options)
        binding.actvRemindDays.setText(options[remindDaysIndex], false)
        binding.switchVibrate.isChecked = remindVibrate
        updateRemindTimeText()
        updateRingtoneText()
        binding.remindOptions.visibility = if (item.remindEnabled) View.VISIBLE else View.GONE

        binding.btnDelete.visibility = View.VISIBLE
    }

    private fun setupDateField() {
        updateDateText()
        binding.etDate.setOnClickListener {
            val picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.target_date)
                .setSelection(targetDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())
                .build()
            picker.addOnPositiveButtonClickListener { ms ->
                targetDate = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()
                updateDateText()
            }
            picker.show(supportFragmentManager, "datePicker")
        }
    }

    private fun updateDateText() {
        binding.etDate.setText(targetDate.toString())
    }

    private fun setupRemind() {
        val options = resources.getStringArray(R.array.remind_days_options)
        binding.actvRemindDays.setAdapter(ArrayAdapter(this, android.R.layout.simple_list_item_1, options))
        binding.actvRemindDays.setText(options[0], false)
        binding.actvRemindDays.setOnItemClickListener { _, _, pos, _ -> remindDaysIndex = pos }

        updateRemindTimeText()
        binding.btnRemindTime.bounceOnClick { showTimePicker() }

        binding.switchVibrate.isChecked = remindVibrate
        binding.switchVibrate.setOnCheckedChangeListener { _, checked -> remindVibrate = checked }

        updateRingtoneText()
        binding.btnRingtone.bounceOnClick { pickRingtone() }

        // 开关控制选项区显隐（带淡入淡出）
        binding.switchRemind.setOnCheckedChangeListener { _, checked ->
            if (checked) requestNotifPermissionIfNeeded()
            binding.remindOptions.animate().cancel()
            if (checked) {
                binding.remindOptions.visibility = View.VISIBLE
                binding.remindOptions.alpha = 0f
                binding.remindOptions.translationY = 12f
                binding.remindOptions.animate().alpha(1f).translationY(0f).setDuration(240L).start()
            } else {
                binding.remindOptions.animate().alpha(0f).setDuration(160L).withEndAction {
                    binding.remindOptions.visibility = View.GONE
                }.start()
            }
        }
    }

    private fun showTimePicker() {
        TimePickerDialog(
            this,
            { _, hour, minute ->
                remindHour = hour
                remindMinute = minute
                updateRemindTimeText()
            },
            remindHour, remindMinute, true
        ).show()
    }

    private fun updateRemindTimeText() {
        binding.btnRemindTime.text = String.format(
            Locale.getDefault(), "%02d:%02d", remindHour, remindMinute
        )
    }

    private fun updateRingtoneText() {
        binding.btnRingtone.text = if (remindRingtoneUri.isBlank()) {
            getString(R.string.remind_ringtone_default)
        } else {
            runCatching {
                val uri = Uri.parse(remindRingtoneUri)
                RingtoneManager.getRingtone(this, uri)?.getTitle(this)
            }.getOrNull() ?: getString(R.string.remind_ringtone)
        }
    }

    private fun pickRingtone() {
        val existing = if (remindRingtoneUri.isBlank()) {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        } else {
            runCatching { Uri.parse(remindRingtoneUri) }.getOrNull()
        }
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, getString(R.string.remind_ringtone_picker_title))
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
        }
        pickRingtone.launch(intent)
    }

    private fun requestNotifPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun setupActions() {
        binding.btnSave.bounceOnClick { save() }
        binding.btnDelete.bounceOnClick { confirmDelete() }
    }

    private fun save() {
        val title = binding.etTitle.text?.toString()?.trim().orEmpty()
        if (title.isEmpty()) {
            binding.etTitle.error = getString(R.string.title_required)
            return
        }
        val note = binding.etNote.text?.toString()?.trim().orEmpty()
        val matter = Matter(
            id = if (matterId == -1) 0 else matterId,
            title = title,
            targetDate = targetDate.toString(),
            sortId = selectedSortId,
            pinned = binding.switchPinned.isChecked,
            repeatType = selectedRepeat,
            note = note,
            remindEnabled = binding.switchRemind.isChecked,
            remindDaysBefore = remindDaysValues.getOrElse(remindDaysIndex) { 0 },
            remindHour = remindHour,
            remindMinute = remindMinute,
            remindVibrate = binding.switchVibrate.isChecked,
            remindRingtoneUri = remindRingtoneUri,
            updatedAt = System.currentTimeMillis()
        )
        if (matterId == -1) vm.addMatter(matter) else vm.updateMatter(matter)
        setResult(RESULT_SAVED)
        Snackbar.make(binding.root, R.string.saved, Snackbar.LENGTH_SHORT).show()
        binding.root.animate().alpha(0f).setDuration(180L).withEndAction { finish() }.start()
    }

    private fun confirmDelete() {
        val item = existing ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete)
            .setMessage(getString(R.string.delete_confirm, item.title))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete, null)
            .show().apply {
                getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                    vm.deleteMatter(item)
                    setResult(RESULT_DELETED)
                    dismiss()
                    finish()
                }
            }
    }
}
