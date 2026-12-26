package com.autosphere.hmi.climate

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.autosphere.hmi.databinding.FragmentClimateBinding
import com.autosphere.hmi.shell.UnitFormatter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ClimateFragment : Fragment() {
    private var _binding: FragmentClimateBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ClimateViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentClimateBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnDriverMinus.setOnClickListener { viewModel.adjustDriver(-0.5) }
        binding.btnDriverPlus.setOnClickListener { viewModel.adjustDriver(0.5) }
        binding.btnPassMinus.setOnClickListener { viewModel.adjustPassenger(-0.5) }
        binding.btnPassPlus.setOnClickListener { viewModel.adjustPassenger(0.5) }
        binding.btnSync.setOnClickListener { viewModel.toggleSync() }
        binding.btnAc.setOnClickListener { viewModel.toggleAc() }
        binding.btnAuto.setOnClickListener { viewModel.toggleAuto() }
        binding.btnRecirc.setOnClickListener { viewModel.toggleRecirc() }
        binding.btnFrontDefrost.setOnClickListener { viewModel.toggleFrontDefrost() }
        binding.btnRearDefrost.setOnClickListener { viewModel.toggleRearDefrost() }
        binding.btnSeatDriver.setOnClickListener { viewModel.cycleDriverSeatHeat() }
        binding.btnSeatPass.setOnClickListener { viewModel.cyclePassengerSeatHeat() }

        binding.seekFanSpeed.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) viewModel.setFanSpeed(progress)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    val c = state.climate
                    binding.tvDriverTemp.text = UnitFormatter.formatTemp(c.driverTempC, state.units)
                    binding.tvPassTemp.text = UnitFormatter.formatTemp(c.passengerTempC, state.units)
                    binding.tvFanValue.text = "${getString(com.autosphere.design.R.string.label_fan_speed)}: ${c.fanSpeed} / 7"
                    binding.seekFanSpeed.progress = c.fanSpeed

                    binding.btnSync.alpha = if (c.syncZones) 1f else 0.45f
                    binding.btnAc.alpha = if (c.acEnabled) 1f else 0.45f
                    binding.btnAuto.alpha = if (c.autoMode) 1f else 0.45f
                    binding.btnRecirc.alpha = if (c.recirculationEnabled) 1f else 0.45f
                    binding.btnFrontDefrost.alpha = if (c.frontDefrostEnabled) 1f else 0.45f
                    binding.btnRearDefrost.alpha = if (c.rearDefrostEnabled) 1f else 0.45f

                    binding.btnSeatDriver.text = "${getString(com.autosphere.design.R.string.label_seat_driver)}: ${c.driverSeatHeat.name}"
                    binding.btnSeatPass.text = "${getString(com.autosphere.design.R.string.label_seat_pass)}: ${c.passengerSeatHeat.name}"
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
