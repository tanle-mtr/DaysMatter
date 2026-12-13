package com.allever.daymatter.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.animation.OvershootInterpolator
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.allever.daymatter.R
import com.allever.daymatter.databinding.ActivityMainBinding
import com.allever.daymatter.ui.main.CalcFragment
import com.allever.daymatter.ui.main.MattersFragment
import com.allever.daymatter.ui.main.SettingsFragment
import com.allever.daymatter.ui.main.SortsFragment
import com.allever.daymatter.util.rotateTo
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.snackbar.Snackbar

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var fabExpanded = false

    private val requestNotifPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Snackbar.make(binding.root, R.string.remind_permission_denied, Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        setupViewPager()
        setupBottomNav()
        setupFab()
        requestNotificationPermission()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun setupViewPager() {
        binding.viewPager.adapter = object : FragmentStateAdapter(this) {
            private val fragments = listOf(
                MattersFragment(),
                SortsFragment(),
                CalcFragment(),
                SettingsFragment()
            )
            override fun getItemCount() = fragments.size
            override fun createFragment(position: Int): Fragment = fragments[position]
        }

        // 禁用 swipe 以避免与底部手势冲突时的误触，保留点击切换的丝滑感
        binding.viewPager.isUserInputEnabled = true
        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                binding.bottomNav.menu.getItem(position).isChecked = true
                updateTitle(position)
                updateFabVisibility(position)
            }
        })
        binding.viewPager.setCurrentItem(0, false)
    }

    private fun setupBottomNav() {
        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_matters -> binding.viewPager.setCurrentItem(0, true)
                R.id.nav_sorts -> binding.viewPager.setCurrentItem(1, true)
                R.id.nav_calc -> binding.viewPager.setCurrentItem(2, true)
                R.id.nav_settings -> binding.viewPager.setCurrentItem(3, true)
            }
            true
        }
        // 底部导航的轻微弹性入场
        binding.bottomNav.translationY = 80f
        binding.bottomNav.alpha = 0f
        binding.bottomNav.animate().translationY(0f).alpha(1f)
            .setStartDelay(120L).setDuration(420L)
            .setInterpolator(OvershootInterpolator(1.1f)).start()
    }

    private fun setupFab() {
        binding.fabAdd.slideInFab()
        binding.fabAdd.setOnClickListener {
            // 旋转 + 缩放的丝滑反馈
            fabExpanded = !fabExpanded
            binding.fabAdd.rotateTo(if (fabExpanded) 45f else 0f)
            binding.fabAdd.animate().scaleX(0.88f).scaleY(0.88f).setDuration(90L)
                .withEndAction {
                    binding.fabAdd.animate().scaleX(1f).scaleY(1f).setDuration(240L)
                        .setInterpolator(OvershootInterpolator(2f)).start()
                }.start()
            EditMatterActivity.start(this)
        }
    }

    private fun updateTitle(position: Int) {
        binding.toolbar.title = when (position) {
            0 -> getString(R.string.app_name)
            1 -> getString(R.string.tab_sorts)
            2 -> getString(R.string.tab_calc)
            else -> getString(R.string.tab_settings)
        }
    }

    private fun updateFabVisibility(position: Int) {
        if (position == 0) {
            binding.fabAdd.show()
            if (binding.fabAdd.scaleX == 0f) binding.fabAdd.slideInFab()
        } else {
            binding.fabAdd.hide()
        }
    }

    private fun com.google.android.material.floatingactionbutton.FloatingActionButton.slideInFab() {
        alpha = 0f
        scaleX = 0f
        scaleY = 0f
        animate().alpha(1f).scaleX(1f).scaleY(1f)
            .setStartDelay(220L).setDuration(420L)
            .setInterpolator(OvershootInterpolator(1.6f)).start()
    }
}
