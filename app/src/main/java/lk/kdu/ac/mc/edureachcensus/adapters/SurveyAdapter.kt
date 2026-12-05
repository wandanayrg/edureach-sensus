package lk.kdu.ac.mc.edureachcensus.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import lk.kdu.ac.mc.edureachcensus.databinding.ItemSurveyBinding
import lk.kdu.ac.mc.edureachcensus.models.SurveyModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

/**
 * Adapter for displaying survey records.
 * Supports showing images from local storage or remote URLs.
 */
class SurveyAdapter(
    private val onItemClick: (SurveyModel) -> Unit,
    private val onSyncClick: (SurveyModel) -> Unit
) : ListAdapter<SurveyModel, SurveyAdapter.SurveyViewHolder>(SurveyDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SurveyViewHolder {
        val binding = ItemSurveyBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return SurveyViewHolder(binding, onItemClick, onSyncClick)
    }

    override fun onBindViewHolder(holder: SurveyViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class SurveyViewHolder(
        private val binding: ItemSurveyBinding,
        private val onItemClick: (SurveyModel) -> Unit,
        private val onSyncClick: (SurveyModel) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(survey: SurveyModel) {
            binding.tvChildName.text = survey.childName
            binding.tvChildAge.text = "Age: ${survey.childAge} years"
            binding.tvReason.text = formatReason(survey.reasonNotInSchool)
            binding.tvGuardian.text = "Guardian: ${survey.guardianName}"
            binding.tvTimestamp.text = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(survey.timestamp))

            // Sync Status UI
            if (survey.synced) {
                binding.ivSyncStatus.setImageResource(android.R.drawable.presence_online)
                binding.tvSyncStatus.text = "Synced"
                binding.ivSyncStatus.isEnabled = false
                binding.tvSyncStatus.setOnClickListener(null)
            } else {
                binding.ivSyncStatus.setImageResource(android.R.drawable.presence_offline)
                binding.tvSyncStatus.text = "Tap to Sync"
                binding.tvSyncStatus.setTextColor(binding.root.context.getColor(android.R.color.holo_blue_dark))
                binding.tvSyncStatus.setOnClickListener { onSyncClick(survey) }
                binding.ivSyncStatus.setOnClickListener { onSyncClick(survey) }
            }

            // Media Indicators
            binding.ivPhotoIndicator.visibility = if (!survey.photoPath.isNullOrEmpty() || !survey.photoUrl.isNullOrEmpty()) View.VISIBLE else View.GONE

            // Image Thumbnail (Local or Remote)
            val photoPath = survey.photoPath
            val photoUrl = survey.photoUrl

            if (!photoPath.isNullOrEmpty() && File(photoPath).exists()) {
                binding.ivThumbnail.visibility = View.VISIBLE
                Glide.with(binding.root.context)
                    .load(File(photoPath))
                    .centerCrop()
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .into(binding.ivThumbnail)
            } else if (!photoUrl.isNullOrEmpty()) {
                binding.ivThumbnail.visibility = View.VISIBLE
                Glide.with(binding.root.context)
                    .load(photoUrl)
                    .centerCrop()
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .into(binding.ivThumbnail)
            } else {
                binding.ivThumbnail.visibility = View.GONE
            }

            binding.root.setOnClickListener { onItemClick(survey) }
        }

        private fun formatReason(reason: String): String = when (reason) {
            "cost" -> "Reason: Cost"
            "distance" -> "Reason: Distance"
            "disability" -> "Reason: Disability"
            "marriage" -> "Reason: Early marriage"
            "work" -> "Reason: Child labor"
            "conflict" -> "Reason: Conflict"
            else -> "Reason: Other"
        }
    }

    class SurveyDiffCallback : DiffUtil.ItemCallback<SurveyModel>() {
        override fun areItemsTheSame(oldItem: SurveyModel, newItem: SurveyModel) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: SurveyModel, newItem: SurveyModel) = oldItem == newItem
    }
}
