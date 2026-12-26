package com.autosphere.hmi.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.autosphere.hmi.R
import com.autosphere.hmi.databinding.FragmentDashboardBinding
import com.autosphere.hmi.shell.UnitFormatter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.Locale

@AndroidEntryPoint
class DashboardFragment : Fragment() {
    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private val viewModel: DashboardViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnDashPlayPause.setOnClickListener { viewModel.togglePlayPause() }
        binding.btnDashNext.setOnClickListener { viewModel.nextTrack() }
        binding.btnDashTempMinus.setOnClickListener { viewModel.adjustDriverTemp(-0.5) }
        binding.btnDashTempPlus.setOnClickListener { viewModel.adjustDriverTemp(0.5) }

        binding.cardSoundShortcut.setOnClickListener { findNavController().navigate(R.id.soundStageFragment) }
        binding.cardVehicleShortcut.setOnClickListener { findNavController().navigate(R.id.vehicleFragment) }
        binding.cardClimateShortcut.setOnClickListener { findNavController().navigate(R.id.climateFragment) }
        binding.cardMediaShortcut.setOnClickListener { findNavController().navigate(R.id.mediaFragment) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    val units = state.profile.units
                    binding.speedGaugeView.setState(
                        speedDisplayValue = UnitFormatter.speedValue(state.vehicle.speedKmh, units),
                        maxValue = UnitFormatter.speedMax(units),
                        unit = UnitFormatter.speedUnitLabel(units),
                        gear = state.vehicle.gear.name.first().toString(),
                    )
                    binding.tvBatteryPct.text = "${state.vehicle.batterySocPct}%"
                    binding.progressBattery.progress = state.vehicle.batterySocPct
                    binding.tvRangeValue.text = UnitFormatter.formatDistanceKm(state.vehicle.estimatedRangeKm, units)
                    binding.tvMotorTempValue.text = UnitFormatter.formatTemp(state.vehicle.motorTempC, units)
                    binding.tvDashTemp.text = UnitFormatter.formatTemp(state.climate.driverTempC, units)
                    binding.tvDashTrackTitle.text = state.playback.currentTrack?.title
                        ?: getString(com.autosphere.design.R.string.label_now_playing)
                    binding.tvDashTrackMeta.text = String.format(
                        Locale.US,
                        "SDVC +%.1f dB · %.0f dBA",
                        state.playback.sdvcBoostDb,
                        state.playback.estimatedNoiseDba,
                    )
                    binding.btnDashPlayPause.text = if (state.playback.isPlaying) "Pause" else "Play"
                    val minPsi = listOf(
                        state.vehicle.tirePressures.frontLeftPsi,
                        state.vehicle.tirePressures.frontRightPsi,
                        state.vehicle.tirePressures.rearLeftPsi,
                        state.vehicle.tirePressures.rearRightPsi,
                    ).min()
                    binding.tvDashTpms.text = String.format(Locale.US, "Min %.1f PSI", minPsi)
                    binding.tvDashAlertStatus.text = if (state.vehicle.activeAlerts.isEmpty()) {
                        getString(com.autosphere.design.R.string.status_all_normal)
                    } else {
                        "${state.vehicle.activeAlerts.size} Active Warning(s)"
                    }
                    binding.tvDashBrand.text = state.profile.brandIdentity.name.replace('_', ' ')
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
