package lk.kdu.ac.mc.edureachcensus.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import lk.kdu.ac.mc.edureachcensus.R
import lk.kdu.ac.mc.edureachcensus.adapters.SurveyAdapter
import lk.kdu.ac.mc.edureachcensus.databinding.ActivityMainBinding
import lk.kdu.ac.mc.edureachcensus.models.SurveyModel
import lk.kdu.ac.mc.edureachcensus.repository.EduReachRepository
import lk.kdu.ac.mc.edureachcensus.utils.NetworkUtils
import lk.kdu.ac.mc.edureachcensus.utils.ThemeManager
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var repository: EduReachRepository
    private lateinit var adapter: SurveyAdapter
    private lateinit var sharedPreferences: SharedPreferences

    companion object {
        private const val EDIT_SURVEY_REQUEST = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applyTheme(this)
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = EduReachRepository(this)
        sharedPreferences = getSharedPreferences("user_prefs", MODE_PRIVATE)

        setupToolbar()
        setupRecyclerView()
        setupClickListeners()
        loadStatistics()
        loadRecentSurveys()
        checkNetwork()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "EduReach Census"
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_profile -> {
                startActivity(Intent(this, ProfileActivity::class.java))
                return true
            }
            R.id.action_logout -> {
                showLogoutDialog()
                return true
            }
        }
        return super.onOptionsItemSelected(item)
    }

    private fun showLogoutDialog() {
        AlertDialog.Builder(this)
            .setTitle("Logout")
            .setMessage("Are you sure you want to logout?")
            .setPositiveButton("Yes") { _, _ ->
                sharedPreferences.edit()
                    .remove("is_logged_in")
                    .remove("current_user_email")
                    .apply()
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
            .setNegativeButton("No", null)
            .show()
    }

    private fun setupRecyclerView() {
        adapter = SurveyAdapter(
            onItemClick = { survey -> showSurveyDetails(survey) },
            onSyncClick = { survey -> syncSingleSurvey(survey) }
        )
        binding.recyclerViewRecent.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewRecent.adapter = adapter
    }

    private fun setupClickListeners() {
        binding.fabNewSurvey.setOnClickListener {
            startActivity(Intent(this, SurveyActivity::class.java))
        }

        binding.btnSync.setOnClickListener {
            syncData()
        }

        binding.btnViewData.setOnClickListener {
            startActivity(Intent(this, ViewDataActivity::class.java))
        }
    }

    private fun loadStatistics() {
        lifecycleScope.launch {
            try {
                val totalCount = repository.getSurveyCount()
                val pendingCount = repository.getUnsyncedCount()

                binding.tvTotalCount.text = totalCount.toString()
                binding.tvPendingCount.text = pendingCount.toString()

                binding.btnSync.text = if (pendingCount > 0) "SYNC NOW ($pendingCount)" else "SYNC NOW"

                if (pendingCount > 0) {
                    binding.btnSync.setBackgroundColor(getColor(android.R.color.holo_orange_dark))
                } else {
                    binding.btnSync.setBackgroundColor(getColor(R.color.purple_500))
                }

                Log.d("MainActivity", "Statistics - Total: $totalCount, Pending: $pendingCount")
            } catch (e: Exception) {
                Log.e("MainActivity", "Error loading statistics: ${e.message}")
                binding.tvTotalCount.text = "0"
                binding.tvPendingCount.text = "0"
            }
        }
    }

    private fun loadRecentSurveys() {
        lifecycleScope.launch {
            try {
                repository.getAllSurveys().collect { surveys ->
                    val nonDraftSurveys = surveys.filter { !it.isDraft }
                    val recentSurveys = nonDraftSurveys.take(3)
                    adapter.submitList(recentSurveys)

                    if (nonDraftSurveys.isEmpty()) {
                        binding.layoutEmpty.visibility = View.VISIBLE
                        binding.recyclerViewRecent.visibility = View.GONE
                    } else {
                        binding.layoutEmpty.visibility = View.GONE
                        binding.recyclerViewRecent.visibility = View.VISIBLE
                    }

                    Log.d("MainActivity", "Loaded ${recentSurveys.size} recent surveys")
                }
            } catch (e: Exception) {
                Log.e("MainActivity", "Error loading recent surveys: ${e.message}")
            }
        }
    }

    private fun checkNetwork() {
        if (!NetworkUtils.isNetworkAvailable(this)) {
            Snackbar.make(binding.root, "No internet connection. Working in offline mode.", Snackbar.LENGTH_LONG).show()
        }
    }

    private fun syncData() {
        lifecycleScope.launch {
            val pendingCount = repository.getUnsyncedCount()
            if (pendingCount == 0) {
                Snackbar.make(binding.root, "No pending surveys to sync", Snackbar.LENGTH_SHORT).show()
                return@launch
            }

            if (!NetworkUtils.isNetworkAvailable(this@MainActivity)) {
                Snackbar.make(binding.root, "No internet connection. Will sync when online.", Snackbar.LENGTH_LONG).show()
                return@launch
            }

            binding.btnSync.isEnabled = false
            binding.progressBar.visibility = View.VISIBLE

            try {
                Log.d("MainActivity", "Starting sync of $pendingCount surveys")
                val syncedCount = repository.syncAllSurveys().size

                binding.btnSync.isEnabled = true
                binding.progressBar.visibility = View.GONE

                val message = when (syncedCount) {
                    0 -> "No surveys could be synced"
                    1 -> "Successfully synced 1 survey"
                    else -> "Successfully synced $syncedCount surveys"
                }

                Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
                loadStatistics()
                loadRecentSurveys()

            } catch (e: Exception) {
                binding.btnSync.isEnabled = true
                binding.progressBar.visibility = View.GONE
                Snackbar.make(binding.root, "Sync failed: ${e.message}", Snackbar.LENGTH_LONG).show()
                Log.e("MainActivity", "Sync error: ${e.message}", e)
            }
        }
    }

    private fun syncSingleSurvey(survey: SurveyModel) {
        if (survey.synced) {
            Toast.makeText(this, "Survey already synced", Toast.LENGTH_SHORT).show()
            return
        }

        if (!NetworkUtils.isNetworkAvailable(this)) {
            Toast.makeText(this, "No internet connection", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            try {
                Toast.makeText(this@MainActivity, "Syncing ${survey.childName}...", Toast.LENGTH_SHORT).show()
                Log.d("MainActivity", "Starting single sync for survey ID: ${survey.id}")

                val syncedSurvey = repository.syncSurveyToFirebase(survey)

                if (syncedSurvey.synced) {
                    Toast.makeText(this@MainActivity, "✅ ${survey.childName} synced successfully!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@MainActivity, "⚠️ Partially synced. Check media upload.", Toast.LENGTH_LONG).show()
                }

                loadStatistics()
                loadRecentSurveys()

            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Sync failed: ${e.message}", Toast.LENGTH_LONG).show()
                Log.e("MainActivity", "Single sync error: ${e.message}", e)
            }
        }
    }

    private fun showSurveyDetails(survey: SurveyModel) {
        val message = buildString {
            append("👤 Name: ${survey.childName}\n")
            append("📅 Age: ${survey.childAge}\n")
            append("📍 District: ${survey.district}\n")
            append("❌ Reason: ${formatReason(survey.reasonNotInSchool)}\n")
            if (survey.reasonOther.isNotEmpty()) append("📝 Other: ${survey.reasonOther}\n")
            append("👨‍👩‍👧 Guardian: ${survey.guardianName}\n")
            append("📞 Phone: ${survey.guardianPhone}\n")
            append("✅ Consent: ${if (survey.guardianConsent) "Yes" else "No"}\n")

            if (!survey.photoPath.isNullOrEmpty() || !survey.photoUrl.isNullOrEmpty()) {
                append("📷 Photo: ${if (survey.photoUrl != null) "✓ Uploaded" else "Local only"}\n")
            }
            if (!survey.audioPath.isNullOrEmpty() || !survey.audioUrl.isNullOrEmpty()) {
                append("🎤 Audio: ${if (survey.audioUrl != null) "✓ Uploaded" else "Local only"}\n")
            }

            append("\n🔄 Status: ${if (survey.synced) "✓ Synced to cloud" else "⏳ Pending sync"}\n")
        }

        AlertDialog.Builder(this)
            .setTitle("Survey Details")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .setNeutralButton("Edit") { _, _ -> editSurvey(survey) }
            .setNegativeButton("Delete") { _, _ -> confirmDelete(survey) }
            .show()
    }

    private fun formatReason(reason: String): String = when (reason) {
        "cost" -> "Cost"
        "distance" -> "Distance"
        "disability" -> "Disability"
        "marriage" -> "Early marriage"
        "work" -> "Child labor"
        "conflict" -> "Conflict"
        else -> "Other"
    }

    private fun editSurvey(survey: SurveyModel) {
        val intent = Intent(this, EditSurveyActivity::class.java).apply {
            putExtra("survey_id", survey.id)
        }
        startActivityForResult(intent, EDIT_SURVEY_REQUEST)
    }

    private fun confirmDelete(survey: SurveyModel) {
        AlertDialog.Builder(this)
            .setTitle("Delete Survey")
            .setMessage("Delete ${survey.childName}'s record?")
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    try {
                        repository.deleteSurvey(survey)
                        Toast.makeText(this@MainActivity, "✓ Deleted", Toast.LENGTH_SHORT).show()
                        loadStatistics()
                        loadRecentSurveys()
                    } catch (e: Exception) {
                        Toast.makeText(this@MainActivity, "Delete failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == EDIT_SURVEY_REQUEST && resultCode == RESULT_OK) {
            loadStatistics()
            loadRecentSurveys()
        }
    }

    override fun onResume() {
        super.onResume()
        loadStatistics()
        loadRecentSurveys()
    }
}