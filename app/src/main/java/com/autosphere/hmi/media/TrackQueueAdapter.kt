package com.autosphere.hmi.media

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.autosphere.domain.media.Track
import com.autosphere.hmi.databinding.ItemTrackBinding
import com.autosphere.hmi.shell.UnitFormatter

class TrackQueueAdapter(
    private val onTrackClick: (Int) -> Unit,
) : ListAdapter<Track, TrackQueueAdapter.TrackViewHolder>(Diff) {

    var activeTrackId: String? = null

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TrackViewHolder {
        val binding = ItemTrackBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TrackViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TrackViewHolder, position: Int) {
        holder.bind(getItem(position), position, getItem(position).id == activeTrackId)
    }

    inner class TrackViewHolder(private val binding: ItemTrackBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(track: Track, index: Int, isActive: Boolean) {
            binding.tvTrackTitle.text = if (isActive) "▶  ${track.title}" else track.title
            binding.tvTrackSubtitle.text = "${track.artist} · ${track.genre}"
            binding.tvTrackDuration.text = UnitFormatter.formatDuration(track.durationMs)
            binding.root.setOnClickListener { onTrackClick(index) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<Track>() {
        override fun areItemsTheSame(oldItem: Track, newItem: Track) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Track, newItem: Track) = oldItem == newItem
    }
}
