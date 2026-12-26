package com.autosphere.hmi.voice

import android.app.Dialog
import android.os.Bundle
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.autosphere.hmi.databinding.DialogVoicePromptBinding
import com.autosphere.hmi.shell.ShellViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class VoicePromptDialog : DialogFragment() {
    private val shellViewModel: ShellViewModel by activityViewModels()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogVoicePromptBinding.inflate(layoutInflater)
        binding.voiceWaveView.startPulse()

        val commands = mapOf(
            binding.btnCmdTemp to getString(com.autosphere.design.R.string.voice_cmd_temp),
            binding.btnCmdDefrost to getString(com.autosphere.design.R.string.voice_cmd_defrost),
            binding.btnCmdBrand to getString(com.autosphere.design.R.string.voice_cmd_brand),
            binding.btnCmdNext to getString(com.autosphere.design.R.string.voice_cmd_next),
        )
        commands.forEach { (button, phrase) ->
            button.setOnClickListener {
                shellViewModel.executeVoicePhrase(phrase)
                dismiss()
            }
        }

        return MaterialAlertDialogBuilder(requireContext())
            .setTitle(com.autosphere.design.R.string.title_voice_demo)
            .setView(binding.root)
            .setNegativeButton(com.autosphere.design.R.string.action_close, null)
            .create()
    }
}
