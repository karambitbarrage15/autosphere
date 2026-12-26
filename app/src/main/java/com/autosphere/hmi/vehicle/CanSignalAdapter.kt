package com.autosphere.hmi.vehicle

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.autosphere.diagnostics.CanSignalFrame
import com.autosphere.hmi.databinding.ItemCanSignalBinding

class CanSignalAdapter : ListAdapter<CanSignalFrame, CanSignalAdapter.CanViewHolder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CanViewHolder {
        val binding = ItemCanSignalBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CanViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CanViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class CanViewHolder(private val binding: ItemCanSignalBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(frame: CanSignalFrame) {
            binding.tvCanId.text = frame.arbitrationIdHex
            binding.tvCanName.text = frame.signalName
            binding.tvCanValue.text = "${frame.formattedValue} ${frame.unit}"
            binding.tvCanHex.text = "[${frame.hexPayload}] · ${frame.updateHz} Hz"
        }
    }

    private object Diff : DiffUtil.ItemCallback<CanSignalFrame>() {
        override fun areItemsTheSame(oldItem: CanSignalFrame, newItem: CanSignalFrame) =
            oldItem.arbitrationId == newItem.arbitrationId

        override fun areContentsTheSame(oldItem: CanSignalFrame, newItem: CanSignalFrame) =
            oldItem.hexPayload == newItem.hexPayload && oldItem.formattedValue == newItem.formattedValue
    }
}
