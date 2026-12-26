package com.autosphere.hmi.media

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
import androidx.recyclerview.widget.LinearLayoutManager
import com.autosphere.hmi.databinding.FragmentMediaBinding
import com.autosphere.hmi.shell.UnitFormatter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.Locale

@AndroidEntryPoint
class MediaFragment : Fragment() {
    private var _binding: FragmentMediaBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MediaViewModel by viewModels()
    private lateinit var adapter: TrackQueueAdapter
    private var userSeeking = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentMediaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = TrackQueueAdapter { index -> viewModel.selectTrack(index) }
        binding.rvTrackQueue.layoutManager = LinearLayoutManager(requireContext())
        binding.rvTrackQueue.adapter = adapter

        binding.btnMediaPlayPause.setOnClickListener { viewModel.togglePlayPause() }
        binding.btnMediaPrev.setOnClickListener { viewModel.previousTrack() }
        binding.btnMediaNext.setOnClickListener { viewModel.nextTrack() }

        binding.seekMediaProgress.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) = Unit
            override fun onStartTrackingTouch(seekBar: SeekBar?) { userSeeking = true }
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                userSeeking = false
                viewModel.seekTo(seekBar?.progress?.toLong() ?: 0L)
            }
        })

        binding.seekMediaVolume.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) viewModel.setVolume(progress / 100f)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    val snap = state.snapshot
                    binding.tvMediaTitle.text = snap.currentTrack?.title ?: getString(com.autosphere.design.R.string.label_now_playing)
                    binding.tvMediaArtist.text = snap.currentTrack?.artist.orEmpty()
                    binding.tvMediaRoute.text = if (snap.routeState.bluetoothConnected) {
                        "${snap.routeState.deviceName} · ${snap.routeState.codecLabel}"
                    } else {
                        getString(com.autosphere.design.R.string.bt_disconnected)
                    }
                    binding.tvMediaFocusStatus.text = if (snap.duckingAttenuationDb < 0.0) {
                        String.format(Locale.US, "Focus: %s (Ducked %.0f dB)", snap.activeFocusOwner, snap.duckingAttenuationDb)
                    } else {
                        String.format(Locale.US, "Focus: %s · SDVC +%.1f dB", snap.activeFocusOwner, snap.sdvcBoostDb)
                    }
                    binding.btnMediaPlayPause.text = if (snap.isPlaying) "Pause" else "Play"
                    binding.tvPosition.text = UnitFormatter.formatDuration(snap.positionMs)
                    binding.tvDuration.text = UnitFormatter.formatDuration(snap.durationMs)
                    if (!userSeeking) {
                        binding.seekMediaProgress.max = snap.durationMs.toInt().coerceAtLeast(1)
                        binding.seekMediaProgress.progress = snap.positionMs.toInt()
                    }
                    binding.seekMediaVolume.progress = (snap.userVolume * 100).toInt()

                    binding.rvTrackQueue.isEnabled = !state.playlistScrollLocked
                    binding.rvTrackQueue.alpha = if (state.playlistScrollLocked) 0.45f else 1f
                    adapter.activeTrackId = snap.currentTrack?.id
                    adapter.submitList(state.tracks)
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
