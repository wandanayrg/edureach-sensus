package lk.kdu.ac.mc.edureachcensus.activities

// Import for navigation between activities
import android.content.Intent
// Import for playing audio recordings
import android.media.MediaPlayer
import android.net.Uri
// Import for basic Android activity state handling
import android.os.Bundle
// Import for inflating layout files into View objects
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
// Import for basic Button widget
import android.widget.Button
// Import for showing brief feedback messages
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
// Import for displaying confirmation or detail dialogs
import androidx.appcompat.app.AlertDialog
// Import for base activity class with modern features
import androidx.appcompat.app.AppCompatActivity
// Import for launching coroutines tied to activity lifecycle
import androidx.lifecycle.lifecycleScope
// Import for managing vertical/horizontal list layouts
import androidx.recyclerview.widget.LinearLayoutManager
// Import for Glide image loading
import com.bumptech.glide.Glide
// Import for handling category tabs
import com.google.android.material.tabs.TabLayout
// Import for launching coroutines
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
// Import project resource IDs
import lk.kdu.ac.mc.edureachcensus.R
// Import the list adapter for survey records
import lk.kdu.ac.mc.edureachcensus.adapters.SurveyAdapter
// Import generated binding class for this activity's layout
import lk.kdu.ac.mc.edureachcensus.databinding.ActivityViewDataBinding
// Import generated binding class for the details dialog layout
import lk.kdu.ac.mc.edureachcensus.databinding.DialogSurveyDetailsBinding
// Import the data model for survey records
import lk.kdu.ac.mc.edureachcensus.models.SurveyModel
// Import the data repository for database access
import lk.kdu.ac.mc.edureachcensus.repository.EduReachRepository
// Import utility for theme management
import lk.kdu.ac.mc.edureachcensus.utils.ThemeManager
// Import for file system interactions
import java.io.File
import java.io.FileOutputStream
// Import for formatting dates and times
import java.text.SimpleDateFormat
// Import for date and locale utilities
import java.util.*

/**
 * Activity for viewing, searching, and filtering all collected survey data.
 * Supports manual/selective synchronization.
 */
class ViewDataActivity : AppCompatActivity() {

    // View Binding for accessing UI elements in activity_view_data.xml
    private lateinit var binding: ActivityViewDataBinding
    // Repository for database operations
    private lateinit var repository: EduReachRepository
    // Adapter for the RecyclerView to display survey list
    private lateinit var adapter: SurveyAdapter
    // Cache for all surveys to allow fast filtering/searching
    private var allSurveys = listOf<SurveyModel>()
    // Media player for playing survey audio recordings
    private var mediaPlayer: MediaPlayer? = null

    // Activity Result Launchers for file creation
    private val exportCsvLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let { writeCsvToUri(it) }
    }

    private val exportJsonLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { writeJsonToUri(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply custom theme before creating the activity
        ThemeManager.applyTheme(this)
        // Call parent onCreate
        super.onCreate(savedInstanceState)
        // Inflate layout using View Binding
        binding = ActivityViewDataBinding.inflate(layoutInflater)
        // Set the content view
        setContentView(binding.root)
        // Initialize the repository
        repository = EduReachRepository(this)

        // Configure the toolbar
        setSupportActionBar(binding.toolbar)
        // Enable the back/up button in the toolbar
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        // Finish activity when back button is clicked
        binding.toolbar.setNavigationOnClickListener { finish() }

        // Initialize adapter with click listeners for details view and manual sync
        adapter = SurveyAdapter(
            onItemClick = { survey -> showSurveyDetails(survey) },
            onSyncClick = { survey -> syncSingleSurvey(survey) }
        )
        // Set up RecyclerView with linear layout and the adapter
        binding.recyclerViewData.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewData.adapter = adapter

        // Set up TabLayout for filtering by Sync status
        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            // Apply filter based on selected tab (All, Pending, Synced)
            override fun onTabSelected(tab: TabLayout.Tab?) { filterByTab(tab?.position ?: 0) }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        // Set up SearchView for name, district, and phone search
        binding.searchView.setOnQueryTextListener(object : androidx.appcompat.widget.SearchView.OnQueryTextListener {
            // Filter as the user types or submits
            override fun onQueryTextSubmit(query: String?): Boolean { filterBySearch(query ?: ""); return true }
            override fun onQueryTextChange(newText: String?): Boolean { filterBySearch(newText ?: ""); return true }
        })

        // Initial data fetch from local database
        loadData()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_view_data, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_sync_all -> {
                syncAllPending()
                true
            }
            R.id.action_export_csv -> {
                exportCsvLauncher.launch("EduReach_Export_${System.currentTimeMillis()}.csv")
                true
            }
            R.id.action_export_json -> {
                exportJsonLauncher.launch("EduReach_Export_${System.currentTimeMillis()}.json")
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    // Fetch all records and refresh the UI
    private fun loadData() {
        // Launch coroutine to collect data from Flow
        lifecycleScope.launch {
            repository.getAllSurveys().collect { surveys ->
                // Update the local cache
                allSurveys = surveys
                // Apply the current active filter
                filterByTab(binding.tabLayout.selectedTabPosition)
                // Update the total count text
                binding.tvResultCount.text = if (allSurveys.isEmpty()) "No surveys found" else "${allSurveys.size} total surveys"
            }
        }
    }

    private fun syncSingleSurvey(survey: SurveyModel) {
        if (survey.synced) return
        
        lifecycleScope.launch {
            try {
                Toast.makeText(this@ViewDataActivity, "Syncing ${survey.childName}...", Toast.LENGTH_SHORT).show()
                repository.syncSurveyToFirebase(survey)
                Toast.makeText(this@ViewDataActivity, "Sync successful!", Toast.LENGTH_SHORT).show()
                loadData()
            } catch (e: Exception) {
                Toast.makeText(this@ViewDataActivity, "Sync failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun syncAllPending() {
        val unsynced = allSurveys.filter { !it.synced }
        if (unsynced.isEmpty()) {
            Toast.makeText(this, "No pending surveys to sync", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            Toast.makeText(this@ViewDataActivity, "Syncing ${unsynced.size} surveys...", Toast.LENGTH_SHORT).show()
            val results = repository.syncAllSurveys()
            Toast.makeText(this@ViewDataActivity, "Synced ${results.size} surveys", Toast.LENGTH_SHORT).show()
            loadData()
        }
    }

    // Filter the cached survey list based on the active tab index
    private fun filterByTab(tabPosition: Int) {
        val filtered = when (tabPosition) {
            0 -> allSurveys // "All" tab
            1 -> allSurveys.filter { !it.synced } // "Pending" tab
            2 -> allSurveys.filter { it.synced } // "Synced" tab
            else -> allSurveys
        }
        // Update the list displayed in UI
        adapter.submitList(filtered)
        // Update the search results count label
        binding.tvResultCount.text = when (val count = filtered.size) {
            0 -> "No results"
            1 -> "1 result"
            else -> "$count results"
        }
    }

    // Filter the cached survey list based on text search
    private fun filterBySearch(query: String) {
        // If query is empty, revert to sync-status filtering
        if (query.isEmpty()) { filterByTab(binding.tabLayout.selectedTabPosition); return }
        // Search across multiple fields (Child Name, District, Guardian Name, Phone)
        val filtered = allSurveys.filter {
            it.childName.contains(query, true) || it.district.contains(query, true) ||
                    it.guardianName.contains(query, true) || it.guardianPhone.contains(query, true)
        }
        // Update the list displayed in UI
        adapter.submitList(filtered)
        // Update results count label
        binding.tvResultCount.text = when (val count = filtered.size) {
            0 -> "No results"
            1 -> "1 result"
            else -> "$count results"
        }
    }

    // Show a comprehensive details dialog for a selected survey record
    private fun showSurveyDetails(survey: SurveyModel) {
        // Inflate the dialog layout using View Binding
        val dialogBinding = DialogSurveyDetailsBinding.inflate(LayoutInflater.from(this))
        // Create the AlertDialog
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setPositiveButton("Edit") { _, _ -> editSurvey(survey) } // Action to edit record
            .setNeutralButton("Delete") { d, _ -> confirmDelete(survey, d as AlertDialog) } // Action to delete record
            .setNegativeButton("Close", null) // Dismiss dialog
            .create()

        // Populate basic information fields in the dialog
        dialogBinding.tvChildName.text = "Name: ${survey.childName}"
        dialogBinding.tvChildAge.text = "Age: ${survey.childAge} years"
        dialogBinding.tvDistrict.text = "District: ${survey.district}"
        dialogBinding.tvReason.text = "Reason: ${formatReason(survey.reasonNotInSchool)}"
        // Handle "Other" reason visibility
        if (survey.reasonOther.isNotEmpty()) {
            dialogBinding.tvReasonOther.text = "Other: ${survey.reasonOther}"
            dialogBinding.tvReasonOther.visibility = android.view.View.VISIBLE
        }
        // Populate guardian info
        dialogBinding.tvGuardianName.text = "Name: ${survey.guardianName}"
        dialogBinding.tvGuardianPhone.text = "Phone: ${survey.guardianPhone}"
        dialogBinding.tvConsent.text = "Consent: ${if (survey.guardianConsent) "Yes" else "No"}"
        // Handle interview notes visibility
        if (survey.interviewNotes.isNotEmpty()) {
            dialogBinding.tvInterviewNotesLabel.visibility = android.view.View.VISIBLE
            dialogBinding.tvInterviewNotes.text = survey.interviewNotes
            dialogBinding.tvInterviewNotes.visibility = android.view.View.VISIBLE
        }

        // Handle photo display if path exists and file exists on disk using Glide for memory efficiency
        if (!survey.photoPath.isNullOrEmpty()) {
            val photoFile = File(survey.photoPath)
            if (photoFile.exists()) {
                dialogBinding.tvPhotoLabel.visibility = android.view.View.VISIBLE
                dialogBinding.ivPhoto.visibility = android.view.View.VISIBLE
                Glide.with(this)
                    .load(photoFile)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.stat_notify_error)
                    .into(dialogBinding.ivPhoto)
            }
        }

        // Handle audio playback controls if audio file exists
        if (!survey.audioPath.isNullOrEmpty() && File(survey.audioPath).exists()) {
            dialogBinding.tvAudioLabel.visibility = android.view.View.VISIBLE
            dialogBinding.audioControls.visibility = android.view.View.VISIBLE
            val btnPlay = dialogBinding.btnPlayAudio
            val btnStop = dialogBinding.btnStopAudio
            // Toggle play/pause logic
            btnPlay.setOnClickListener {
                if (mediaPlayer?.isPlaying == true) {
                    mediaPlayer?.pause()
                    btnPlay.text = "PLAY"
                } else {
                    mediaPlayer?.release()
                    mediaPlayer = MediaPlayer().apply {
                        setDataSource(survey.audioPath)
                        prepare()
                        start()
                        btnPlay.text = "PAUSE"
                        setOnCompletionListener { btnPlay.text = "PLAY" }
                    }
                }
            }
            // Stop and release media player
            btnStop.setOnClickListener {
                mediaPlayer?.stop()
                mediaPlayer?.release()
                mediaPlayer = null
                btnPlay.text = "PLAY"
            }
        }

        // Show sync status and record timestamp
        dialogBinding.tvStatus.text = "Status: ${if (survey.synced) "Synced" else "Pending"}"
        dialogBinding.tvTimestamp.text = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date(survey.timestamp))
        // Display the dialog
        dialog.show()
    }

    // Helper to convert internal reason keys to human-readable strings
    private fun formatReason(reason: String): String = when (reason) {
        "cost" -> "Cost (fees, uniforms, books)"
        "distance" -> "Distance to school too far"
        "disability" -> "Disability/Special needs"
        "marriage" -> "Early marriage"
        "work" -> "Child labor/work"
        "conflict" -> "Conflict/Displacement"
        else -> "Other"
    }

    // Launch EditSurveyActivity for the selected survey
    private fun editSurvey(survey: SurveyModel) {
        val intent = Intent(this, EditSurveyActivity::class.java).apply {
            putExtra("survey_id", survey.id)
            // Pass current data as extras (could also be re-fetched in EditActivity)
            putExtra("survey_child_name", survey.childName)
            putExtra("survey_child_age", survey.childAge)
            putExtra("survey_reason", survey.reasonNotInSchool)
            putExtra("survey_reason_other", survey.reasonOther)
            putExtra("survey_district", survey.district)
            putExtra("survey_guardian_name", survey.guardianName)
            putExtra("survey_guardian_phone", survey.guardianPhone)
            putExtra("survey_interview_notes", survey.interviewNotes)
            putExtra("survey_photo_path", survey.photoPath)
            putExtra("survey_audio_path", survey.audioPath)
        }
        // Use forResult to refresh list when returning after an update
        startActivityForResult(intent, 100)
    }

    // Confirm and execute record deletion
    private fun confirmDelete(survey: SurveyModel, dialog: AlertDialog) {
        AlertDialog.Builder(this)
            .setTitle("Delete Survey")
            .setMessage("Delete ${survey.childName}'s record?")
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    // Call repository to delete from database and cleanup media files
                    repository.deleteSurvey(survey)
                    Toast.makeText(this@ViewDataActivity, "Deleted", Toast.LENGTH_SHORT).show()
                    // Reload data to refresh UI
                    loadData()
                    // Dismiss the detail dialog
                    dialog.dismiss()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun writeCsvToUri(uri: Uri) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val csvHeader = "ID,Child Name,Age,District,Reason,Other Reason,Guardian,Phone,Consent,Synced,Timestamp\n"
                    val csvData = StringBuilder(csvHeader)
                    allSurveys.forEach { s ->
                        csvData.append("${s.id},\"${s.childName}\",${s.childAge},\"${s.district}\",\"${s.reasonNotInSchool}\",\"${s.reasonOther}\",\"${s.guardianName}\",\"${s.guardianPhone}\",${s.guardianConsent},${s.synced},${s.timestamp}\n")
                    }
                    contentResolver.openOutputStream(uri)?.use { outputStream ->
                        outputStream.write(csvData.toString().toByteArray())
                    }
                }
                Toast.makeText(this@ViewDataActivity, "CSV Exported Successfully", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@ViewDataActivity, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun writeJsonToUri(uri: Uri) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val jsonArray = JSONArray()
                    allSurveys.forEach { s ->
                        val obj = JSONObject().apply {
                            put("id", s.id)
                            put("childName", s.childName)
                            put("childAge", s.childAge)
                            put("district", s.district)
                            put("reason", s.reasonNotInSchool)
                            put("reasonOther", s.reasonOther)
                            put("guardianName", s.guardianName)
                            put("guardianPhone", s.guardianPhone)
                            put("guardianConsent", s.guardianConsent)
                            put("synced", s.synced)
                            put("timestamp", s.timestamp)
                        }
                        jsonArray.put(obj)
                    }
                    contentResolver.openOutputStream(uri)?.use { outputStream ->
                        outputStream.write(jsonArray.toString(4).toByteArray())
                    }
                }
                Toast.makeText(this@ViewDataActivity, "JSON Exported Successfully", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@ViewDataActivity, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Handle return from EditSurveyActivity
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        // If record was updated successfully, refresh the main data list
        if (requestCode == 100 && resultCode == RESULT_OK) loadData()
    }

    override fun onDestroy() {
        super.onDestroy()
        // Release audio resources when activity is closed
        mediaPlayer?.release()
    }

    // Handle toolbar back button click
    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}
