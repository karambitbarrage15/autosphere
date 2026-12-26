package com.autosphere.hmi.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.autosphere.domain.profile.BrandIdentity
import com.autosphere.hmi.databinding.FragmentSettingsBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class SettingsFragment : Fragment() {
    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SettingsViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnBrandGold.setOnClickListener { viewModel.selectBrand(BrandIdentity.STUDIO_GOLD) }
        binding.btnBrandCrimson.setOnClickListener { viewModel.selectBrand(BrandIdentity.SPORT_CRIMSON) }
        binding.btnBrandIce.setOnClickListener { viewModel.selectBrand(BrandIdentity.ELECTRIC_ICE) }

        binding.btnUnitMetric.setOnClickListener { viewModel.selectMetric() }
        binding.btnUnitImperial.setOnClickListener { viewModel.selectImperial() }
        binding.btnLangEn.setOnClickListener { viewModel.setLocale("en") }
        binding.btnLangDe.setOnClickListener { viewModel.setLocale("de") }

        binding.switchDriveLockout.setOnCheckedChangeListener { _, checked ->
            viewModel.setDriveLockout(checked)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    val enabled = !state.brandLocked
                    listOf(binding.btnBrandGold, binding.btnBrandCrimson, binding.btnBrandIce).forEach {
                        it.isEnabled = enabled
                    }
                    binding.tvActiveBrand.text = state.profile.brandIdentity.name.replace('_', ' ')
                    if (binding.switchDriveLockout.isChecked != state.lockoutEnabled) {
                        binding.switchDriveLockout.isChecked = state.lockoutEnabled
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
