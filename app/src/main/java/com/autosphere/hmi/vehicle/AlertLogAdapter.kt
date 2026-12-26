package com.autosphere.hmi.vehicle

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.autosphere.domain.vehicle.LoggedVehicleAlert
import com.autosphere.hmi.databinding.ItemAlertBinding
import java.util.Locale

class AlertLogAdapter(
    private val onAcknowledge: (Long) -> Unit,
) : ListAdapter<LoggedVehicleAlert, AlertLogAdapter.AlertViewHolder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AlertViewHolder {
        val binding = ItemAlertBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AlertViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AlertViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class AlertViewHolder(private val binding: ItemAlertBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(alert: LoggedVehicleAlert) {
            binding.tvAlertCode.text = "${alert.severityName} · ${alert.code}"
            binding.tvAlertDetail.text = String.format(
                Locale.US,
                "Measured %.1f (Threshold %.1f)",
                alert.measuredValue,
                alert.thresholdValue,
            )
            binding.btnAck.isEnabled = !alert.acknowledged
            binding.btnAck.text = if (alert.acknowledged) "✓" else binding.root.context.getString(com.autosphere.design.R.string.action_acknowledge)
            binding.btnAck.setOnClickListener { onAcknowledge(alert.id) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<LoggedVehicleAlert>() {
        override fun areItemsTheSame(oldItem: LoggedVehicleAlert, newItem: LoggedVehicleAlert) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: LoggedVehicleAlert, newItem: LoggedVehicleAlert) = oldItem == newItem
    }
}
