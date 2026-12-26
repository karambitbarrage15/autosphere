package com.autosphere.hmi.soundstage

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
import com.autosphere.audio.EqPreset
import com.autosphere.domain.profile.SoundStagePreset
import com.autosphere.hmi.databinding.FragmentSoundStageBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.Locale

@AndroidEntryPoint
class SoundStageFragment : Fragment() {
    private var _binding: FragmentSoundStageBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SoundStageViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSoundStageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.soundStagePad.onFocusChanged = { x, y -> viewModel.updateFocus(x, y) }
        binding.btnStageAll.setOnClickListener { viewModel.applyStagePreset(SoundStagePreset.ALL_SEATS) }
        binding.btnStageDriver.setOnClickListener { viewModel.applyStagePreset(SoundStagePreset.DRIVER_FOCUS) }
        binding.btnStageRear.setOnClickListener { viewModel.applyStagePreset(SoundStagePreset.REAR_LOUNGE) }
        binding.btnStageStudio.setOnClickListener { viewModel.applyStagePreset(SoundStagePreset.STUDIO_REF) }

        binding.btnEqRef.setOnClickListener { viewModel.selectEqPreset(EqPreset.REFERENCE) }
        binding.btnEqVocal.setOnClickListener { viewModel.selectEqPreset(EqPreset.VOCAL_CLARITY) }
        binding.btnEqConcert.setOnClickListener { viewModel.selectEqPreset(EqPreset.CONCERT_HALL) }
        binding.btnEqBass.setOnClickListener { viewModel.selectEqPreset(EqPreset.DEEP_BASS) }
        binding.btnEqPodcast.setOnClickListener { viewModel.selectEqPreset(EqPreset.PODCAST) }
        binding.btnPreviewChime.setOnClickListener { viewModel.previewBrandChime() }

        binding.seekSdvc.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) viewModel.setSdvcSensitivity(progress / 100.0)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    val enabled = !state.editingLocked
                    binding.soundStagePad.setInteractionEnabled(enabled)
                    binding.soundStagePad.setFocusNormalized(state.profile.focusX, state.profile.focusY)
                    binding.seekSdvc.isEnabled = enabled
                    binding.seekSdvc.progress = (state.profile.sdvcSensitivity * 100).toInt()
                    state.matrix?.let { m ->
                        binding.tvSpeakerGains.text = String.format(
                            Locale.US,
                            "FL %+.1f dB   FR %+.1f dB\nRL %+.1f dB   RR %+.1f dB\nSUB %+.1f dB · Bal %.2f",
                            m.frontLeftDb, m.frontRightDb, m.rearLeftDb, m.rearRightDb, m.subwooferDb, m.stereoBalance,
                        )
                    }
                    binding.tvActiveEq.text = "${state.profile.eqPreset.displayName}  ·  ${state.profile.brandIdentity.name.replace('_', ' ')}"
                    binding.tvSdvcReadout.text = String.format(
                        Locale.US,
                        "Boost: +%.1f dB  ·  %s %.0f dBA",
                        state.sdvcBoostDb,
                        getString(com.autosphere.design.R.string.label_noise_floor),
                        state.noiseFloorDba,
                    )
                    listOf(
                        binding.btnEqRef, binding.btnEqVocal, binding.btnEqConcert,
                        binding.btnEqBass, binding.btnEqPodcast,
                    ).forEach { it.isEnabled = enabled }
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
