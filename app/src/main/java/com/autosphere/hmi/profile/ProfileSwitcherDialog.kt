package com.autosphere.hmi.profile

import android.app.Dialog
import android.os.Bundle
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.autosphere.domain.profile.DriverProfileId
import com.autosphere.hmi.shell.ShellViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class ProfileSwitcherDialog : DialogFragment() {
    private val shellViewModel: ShellViewModel by activityViewModels()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val labels = arrayOf(
            getString(com.autosphere.design.R.string.profile_driver_a),
            getString(com.autosphere.design.R.string.profile_driver_b),
            getString(com.autosphere.design.R.string.profile_valet),
        )
        val ids = arrayOf(DriverProfileId.DRIVER_A, DriverProfileId.DRIVER_B, DriverProfileId.VALET)

        return MaterialAlertDialogBuilder(requireContext())
            .setTitle(com.autosphere.design.R.string.profile_switcher_title)
            .setItems(labels) { _, which ->
                shellViewModel.switchProfile(ids[which])
            }
            .setNegativeButton(com.autosphere.design.R.string.action_close, null)
            .create()
    }
}
