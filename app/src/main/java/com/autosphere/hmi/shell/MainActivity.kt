package com.autosphere.hmi.shell

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import com.autosphere.design.theme.BrandThemeApplier
import com.autosphere.diagnostics.AlertSeverity
import com.autosphere.domain.profile.BrandIdentity
import com.autosphere.domain.profile.DriverProfileId
import com.autosphere.hmi.R
import com.autosphere.hmi.databinding.ActivityMainBinding
import com.autosphere.hmi.profile.ProfileSwitcherDialog
import com.autosphere.hmi.voice.VoicePromptDialog
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: ShellViewModel by viewModels()
    private lateinit var navController: NavController
    private var appliedBrand: BrandIdentity? = null
    private var appliedLocale: String? = null

    private val clockFmt = DateTimeFormatter.ofPattern("HH:mm")
    private val dateFmt = DateTimeFormatter.ofPattern("EEE, d MMM")

    override fun onCreate(savedInstanceState: Bundle?) {
        val cachedBrand = getSharedPreferences("as_boot_theme", MODE_PRIVATE)
            .getString("brand", BrandIdentity.STUDIO_GOLD.id)
        val bootIdentity = BrandIdentity.entries.firstOrNull { it.id == cachedBrand } ?: BrandIdentity.STUDIO_GOLD
        appliedBrand = bootIdentity
        setTheme(BrandThemeApplier.themeResFor(bootIdentity))
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navHost = supportFragmentManager.findFragmentById(R.id.navHostFragment) as NavHostFragment
        navController = navHost.navController

        bindNavigationControls()
        bindTopBarAndDockControls()
        startClock()
        observeShellState()
    }

    private fun bindNavigationControls() {
        val destButtons = mapOf(
            R.id.dashboardFragment to binding.navHome,
            R.id.mediaFragment to binding.navMedia,
            R.id.soundStageFragment to binding.navSound,
            R.id.vehicleFragment to binding.navVehicle,
            R.id.climateFragment to binding.navClimate,
            R.id.settingsFragment to binding.navSettings,
        )
        destButtons.forEach { (destId, button) ->
            button.setOnClickListener {
                if (navController.currentDestination?.id != destId) {
                    navController.navigate(destId)
                }
            }
        }
        navController.addOnDestinationChangedListener { _, destination, _ ->
            destButtons.forEach { (destId, button) ->
                button.isSelected = (destId == destination.id)
            }
        }
    }

    private fun bindTopBarAndDockControls() {
        binding.chipScenario.setOnClickListener { viewModel.cycleScenario() }
        binding.chipBluetooth.setOnClickListener { viewModel.toggleBluetooth() }
        binding.chipProfile.setOnClickListener {
            ProfileSwitcherDialog().show(supportFragmentManager, "profile_switcher")
        }
        binding.btnVoiceAssist.setOnClickListener {
            VoicePromptDialog().show(supportFragmentManager, "voice_prompt")
        }
        binding.btnDockPlayPause.setOnClickListener { viewModel.togglePlayPause() }
        binding.btnDockNext.setOnClickListener { viewModel.nextTrack() }
        binding.btnDockTempMinus.setOnClickListener { viewModel.adjustDriverTemp(-0.5) }
        binding.btnDockTempPlus.setOnClickListener { viewModel.adjustDriverTemp(0.5) }
        binding.btnAlertBadge.setOnClickListener { navController.navigate(R.id.vehicleFragment) }
        binding.btnReverseShiftPark.setOnClickListener { viewModel.shiftToPark() }
    }

    private fun startClock() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    val now = LocalDateTime.now()
                    binding.tvClock.text = clockFmt.format(now)
                    binding.tvDate.text = dateFmt.format(now)
                    delay(15_000L)
                }
            }
        }
    }

    private fun observeShellState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    maybeApplyBrandAndLocale(state.profile.brandIdentity, state.profile.localeTag)

                    binding.tvOutsideTemp.text = UnitFormatter.formatTemp(
                        state.vehicle.outsideTempC,
                        state.profile.units,
                    )
                    binding.chipScenario.setText(resIdByName(state.vehicle.scenario.labelKey))
                    binding.chipBluetooth.setText(
                        if (state.playback.routeState.bluetoothConnected) com.autosphere.design.R.string.bt_connected
                        else com.autosphere.design.R.string.bt_disconnected,
                    )
                    binding.chipProfile.setText(
                        when (state.profile.id) {
                            DriverProfileId.DRIVER_A -> com.autosphere.design.R.string.profile_driver_a
                            DriverProfileId.DRIVER_B -> com.autosphere.design.R.string.profile_driver_b
                            DriverProfileId.VALET -> com.autosphere.design.R.string.profile_valet
                        },
                    )
                    binding.tvDockTrackTitle.text = state.playback.currentTrack?.title ?: getString(com.autosphere.design.R.string.label_now_playing)
                    binding.tvDockTrackArtist.text = if (state.playback.duckingAttenuationDb < 0.0) {
                        "Ducked ${state.playback.duckingAttenuationDb} dB · ${state.playback.activeFocusOwner}"
                    } else {
                        state.playback.currentTrack?.artist ?: ""
                    }
                    binding.btnDockPlayPause.text = if (state.playback.isPlaying) "II" else "▶"
                    binding.tvDockDriverTemp.text = UnitFormatter.formatTemp(state.climate.driverTempC, state.profile.units)

                    val alertCount = state.vehicle.activeAlerts.size
                    binding.btnAlertBadge.text = if (alertCount > 0) "⚠ $alertCount" else "✓"

                    bindAlertBanner(state)
                    bindReverseOverlay(state)
                }
            }
        }
    }

    private fun bindAlertBanner(state: ShellUiState) {
        val alert = state.topAlert
        val lockoutReason = state.restriction.reasonKey
        when {
            alert != null -> {
                binding.bannerContainer.visibility = View.VISIBLE
                val bg = if (alert.severity == AlertSeverity.CRITICAL) {
                    com.autosphere.design.R.color.as_status_critical_bg
                } else {
                    com.autosphere.design.R.color.as_status_caution_bg
                }
                binding.bannerContainer.setBackgroundResource(bg)
                binding.tvBannerText.setText(resIdByName(alert.messageKey))
            }
            lockoutReason != null && !state.restriction.showReverseOverlay -> {
                binding.bannerContainer.visibility = View.VISIBLE
                binding.bannerContainer.setBackgroundResource(com.autosphere.design.R.color.as_surface_elevated_dark)
                binding.tvBannerText.setText(resIdByName(lockoutReason))
            }
            else -> binding.bannerContainer.visibility = View.GONE
        }
    }

    private fun bindReverseOverlay(state: ShellUiState) {
        val show = state.restriction.showReverseOverlay
        binding.reverseOverlay.visibility = if (show) View.VISIBLE else View.GONE
        if (show) {
            binding.parkSensorArcView.setDistanceCm(state.vehicle.reverseDistanceCm)
        }
    }

    private fun maybeApplyBrandAndLocale(brand: BrandIdentity, localeTag: String) {
        if (appliedBrand != null && appliedBrand != brand) {
            getSharedPreferences("as_boot_theme", MODE_PRIVATE).edit().putString("brand", brand.id).apply()
            appliedBrand = brand
            recreate()
            return
        }
        if (appliedLocale == null) {
            appliedLocale = localeTag
        } else if (appliedLocale != localeTag) {
            appliedLocale = localeTag
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(localeTag))
        }
    }

    private fun resIdByName(key: String): Int {
        val id = resources.getIdentifier(key, "string", packageName)
        return if (id != 0) id else com.autosphere.design.R.string.status_all_normal
    }
}
