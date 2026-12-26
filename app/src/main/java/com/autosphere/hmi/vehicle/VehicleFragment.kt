package com.autosphere.hmi.vehicle

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.autosphere.domain.vehicle.DriveGear
import com.autosphere.hmi.databinding.FragmentVehicleBinding
import com.autosphere.hmi.shell.UnitFormatter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@AndroidEntryPoint
class VehicleFragment : Fragment() {
    private var _binding: FragmentVehicleBinding? = null
    private val binding get() = _binding!!
    private val viewModel: VehicleViewModel by viewModels()
    private lateinit var alertAdapter: AlertLogAdapter
    private lateinit var canAdapter: CanSignalAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentVehicleBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        alertAdapter = AlertLogAdapter { id -> viewModel.acknowledgeAlert(id) }
        binding.rvAlerts.layoutManager = LinearLayoutManager(requireContext())
        binding.rvAlerts.adapter = alertAdapter

        canAdapter = CanSignalAdapter()
        binding.rvCanFrames.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCanFrames.adapter = canAdapter

        binding.btnGearP.setOnClickListener { viewModel.overrideGear(DriveGear.PARK) }
        binding.btnGearR.setOnClickListener { viewModel.overrideGear(DriveGear.REVERSE) }
        binding.btnGearN.setOnClickListener { viewModel.overrideGear(DriveGear.NEUTRAL) }
        binding.btnGearD.setOnClickListener { viewModel.overrideGear(DriveGear.DRIVE) }

        binding.btnToggleDoorFl.setOnClickListener { viewModel.toggleDoor("FL") }
        binding.btnToggleCan.setOnClickListener {
            val showing = binding.canPanel.visibility == View.VISIBLE
            binding.canPanel.visibility = if (showing) View.GONE else View.VISIBLE
        }
        binding.btnReplayTrace.setOnClickListener { viewModel.replayLastTrace() }
        binding.btnExportCsv.setOnClickListener { exportCsv() }

        binding.seekSpeedOverride.setOnSeekBarChangeListener(simpleSeek { viewModel.overrideSpeed(it.toDouble()) })
        binding.seekFlTire.setOnSeekBarChangeListener(simpleSeek { viewModel.overrideFlTirePsi(18.0 + it * 0.22) })
        binding.seekMotorTemp.setOnSeekBarChangeListener(simpleSeek { viewModel.overrideMotorTemp(40.0 + it * 0.8) })

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    val s = state.status
                    binding.tvVehSummary.text = String.format(
                        Locale.US,
                        "%s · SOC %d%% · SOH %d%% · %s · Motor %s",
                        UnitFormatter.formatSpeed(s.speedKmh, state.units),
                        s.batterySocPct,
                        s.batteryHealthPct,
                        UnitFormatter.formatDistanceKm(s.estimatedRangeKm, state.units),
                        UnitFormatter.formatTemp(s.motorTempC, state.units),
                    )
                    binding.tvTpmsMatrix.text = String.format(
                        Locale.US,
                        "FL %.1f PSI   FR %.1f PSI\nRL %.1f PSI   RR %.1f PSI",
                        s.tirePressures.frontLeftPsi, s.tirePressures.frontRightPsi,
                        s.tirePressures.rearLeftPsi, s.tirePressures.rearRightPsi,
                    )
                    binding.btnToggleDoorFl.text = if (s.doorStates.frontLeftOpen) "FL Door: OPEN" else "FL Door: CLOSED"
                    binding.btnToggleDoorFl.isEnabled = !state.doorToggleLocked
                    binding.sparklineView.setSeries(
                        state.readings.map { it.speedKmh.toFloat() },
                        state.readings.map { it.motorTempC.toFloat() },
                    )
                    alertAdapter.submitList(state.alerts)
                    canAdapter.submitList(s.canFrames)
                }
            }
        }
    }

    private fun exportCsv() {
        viewLifecycleOwner.lifecycleScope.launch {
            val exportDir = File(requireContext().cacheDir, "exports")
            viewModel.exportAlertsCsv(exportDir)
                .onSuccess { file ->
                    val uri = FileProvider.getUriForFile(
                        requireContext(),
                        "${requireContext().packageName}.fileprovider",
                        file,
                    )
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    startActivity(Intent.createChooser(intent, getString(com.autosphere.design.R.string.csv_share_title)))
                }
                .onFailure {
                    Toast.makeText(requireContext(), com.autosphere.design.R.string.csv_export_failed, Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun simpleSeek(onChange: (Int) -> Unit) = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
            if (fromUser) onChange(progress)
        }
        override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
        override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
