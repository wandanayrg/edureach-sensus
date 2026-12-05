// Package declaration - organizes the code in the repository layer
package lk.kdu.ac.mc.edureachcensus.repository

// Import for Android Context (app environment and resources)
import android.content.Context
// Import for logging debug messages and errors
import android.util.Log
// Import for Firebase Firestore (cloud NoSQL database)
import com.google.firebase.firestore.FirebaseFirestore
// Import for Supabase storage operations (file storage)
import io.github.jan.supabase.storage.storage
// Import for coroutine dispatchers (IO, Main, Default threads)
import kotlinx.coroutines.Dispatchers
// Import for Flow - reactive streams for database observations
import kotlinx.coroutines.flow.Flow
// Import for converting callback-based async operations to coroutines
import kotlinx.coroutines.tasks.await
// Import for switching coroutine contexts
import kotlinx.coroutines.withContext
// Import for Supabase client instance from Application class
import lk.kdu.ac.mc.edureachcensus.EduReachApplication
// Import for Room database access
import lk.kdu.ac.mc.edureachcensus.database.EduReachDatabase
// Import for Survey data model class
import lk.kdu.ac.mc.edureachcensus.models.SurveyModel
// Import for File operations (reading, writing, deleting)
import java.io.File

/**
 * Repository class - Manages data operations between local database and cloud services
 * Handles:
 * - Local Room database operations
 * - Firebase Firestore sync
 * - Supabase Storage for media files (images/audio)
 * - User session management
 *
 * @param context Android application context for database and preferences access
 */
class EduReachRepository(private val context: Context) {

    // Name of the storage bucket for images in Supabase (must exist in Supabase dashboard)
    private val IMAGE_BUCKET = "images"

    // Name of the storage bucket for audio files in Supabase (must exist in Supabase dashboard)
    private val AUDIO_BUCKET = "audio"

    // Initialize Room database instance
    private val database = EduReachDatabase.getDatabase(context)

    // Get Data Access Object for survey operations
    private val surveyDao = database.surveyDao()

    // Get Firebase Firestore instance for cloud data storage
    private val firestore = FirebaseFirestore.getInstance()

    // Get Supabase storage instance for media file storage
    private val storage = EduReachApplication.supabase.storage

    // Get SharedPreferences for storing user session data
    private val sharedPreferences = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)

    /**
     * Get the current logged-in user's ID from SharedPreferences
     * Priority: current_user_email > reg_email > demo@edureach.com (default)
     *
     * @return User ID (email) or default demo account
     */
    private fun getCurrentUserId(): String? {
        // Try to get the actively logged-in user's email first
        val email = sharedPreferences.getString("current_user_email", null)
        if (email != null) return email

        // Fallback to registered email from registration
        return sharedPreferences.getString("reg_email", "demo@edureach.com")
    }

    /**
     * Uploads an image file to Supabase Storage
     * Uses IO dispatcher for file operations (not blocking main thread)
     *
     * @param file The image file to upload
     * @return Public URL of uploaded image, or null if upload failed
     */
    suspend fun uploadImage(file: File): String? = withContext(Dispatchers.IO) {
        try {
            // Check if the file physically exists on device storage
            if (!file.exists()) {
                Log.e("Supabase", "❌ Image file does not exist: ${file.absolutePath}")
                return@withContext null
            }

            // Create unique filename with timestamp to avoid collisions
            val fileName = "img_${System.currentTimeMillis()}_${file.name.replace(" ", "_")}"

            // Get reference to the 'images' bucket in Supabase
            val bucket = storage.from(IMAGE_BUCKET)

            // Log upload attempt details for debugging
            Log.d("Supabase", "========== IMAGE UPLOAD ==========")
            Log.d("Supabase", "File: ${file.absolutePath}")      // Full file path
            Log.d("Supabase", "Size: ${file.length()} bytes (${file.length() / 1024} KB)")  // File size
            Log.d("Supabase", "Bucket: $IMAGE_BUCKET")            // Target bucket name
            Log.d("Supabase", "FileName: $fileName")              // New filename

            // Read the entire file into a byte array
            val fileBytes = file.readBytes()
            Log.d("Supabase", "Bytes read: ${fileBytes.size}")    // Confirm bytes read

            // Upload to Supabase Storage
            // path: destination path in bucket
            // data: file content as byte array
            // upsert: true = overwrite if file exists
            bucket.upload(
                path = fileName,
                data = fileBytes,
                upsert = true
            )

            // Get the public access URL for the uploaded file
            val url = bucket.publicUrl(fileName)
            Log.d("Supabase", "✅ Image URL: $url")
            Log.d("Supabase", "==================================")

            // Return the URL for storing in database
            return@withContext url

        } catch (e: Exception) {
            // Log error with full stack trace for debugging
            Log.e("Supabase", "❌ Image upload failed: ${e.message}")
            e.printStackTrace()
            return@withContext null  // Return null to indicate failure
        }
    }

    /**
     * Uploads an audio file to Supabase Storage
     * Supports various audio formats (m4a, 3gp, mp3)
     *
     * @param file The audio file to upload
     * @return Public URL of uploaded audio, or null if upload failed
     */
    suspend fun uploadAudio(file: File): String? = withContext(Dispatchers.IO) {
        try {
            // Verify audio file exists on device
            if (!file.exists()) {
                Log.e("Supabase", "❌ Audio file does not exist: ${file.absolutePath}")
                return@withContext null
            }

            // Create unique filename with timestamp
            val fileName = "aud_${System.currentTimeMillis()}_${file.name.replace(" ", "_")}"

            // Get reference to the 'audio' bucket
            val bucket = storage.from(AUDIO_BUCKET)

            // Log detailed upload information
            Log.d("Supabase", "========== AUDIO UPLOAD ==========")
            Log.d("Supabase", "File: ${file.absolutePath}")
            Log.d("Supabase", "Size: ${file.length()} bytes (${file.length() / 1024} KB)")
            Log.d("Supabase", "Extension: ${file.extension}")    // Log file format (.m4a, .3gp, etc.)
            Log.d("Supabase", "Bucket: $AUDIO_BUCKET")
            Log.d("Supabase", "FileName: $fileName")

            // Read audio file into byte array
            val fileBytes = file.readBytes()
            Log.d("Supabase", "Bytes read: ${fileBytes.size}")

            // Upload to Supabase Storage
            bucket.upload(
                path = fileName,
                data = fileBytes,
                upsert = true
            )

            // Get public URL for accessing the audio file
            val url = bucket.publicUrl(fileName)
            Log.d("Supabase", "✅ Audio URL: $url")
            Log.d("Supabase", "==================================")

            return@withContext url

        } catch (e: Exception) {
            Log.e("Supabase", "❌ Audio upload failed: ${e.message}")
            e.printStackTrace()
            return@withContext null
        }
    }

    /**
     * Synchronizes a single survey to both Supabase (media) and Firebase (data)
     * This is the core sync function that handles:
     * 1. Uploading photo to Supabase if not already uploaded
     * 2. Uploading audio to Supabase if not already uploaded
     * 3. Saving survey data to Firebase Firestore
     * 4. Updating local database with sync status and remote URLs
     *
     * @param survey The survey to synchronize
     * @return Updated survey with sync status and remote URLs
     */
    suspend fun syncSurveyToFirebase(survey: SurveyModel): SurveyModel = withContext(Dispatchers.IO) {
        // Log sync start with survey details
        Log.d("Sync", "========== SYNC START ==========")
        Log.d("Sync", "Survey ID: ${survey.id}, Child: ${survey.childName}")

        // Get existing remote URLs (null if not uploaded yet)
        var remotePhotoUrl = survey.photoUrl
        var remoteAudioUrl = survey.audioUrl

        // ==================== UPLOAD PHOTO IF NEEDED ====================
        // Check if survey has a local photo path
        if (!survey.photoPath.isNullOrEmpty()) {
            // Get File object from path string
            val photoFile = File(survey.photoPath)
            Log.d("Sync", "Photo path: ${survey.photoPath}")
            Log.d("Sync", "Photo exists: ${photoFile.exists()}, Size: ${if(photoFile.exists()) photoFile.length() else 0}")

            // Upload only if file exists on disk AND no remote URL yet
            if (photoFile.exists() && remotePhotoUrl == null) {
                Log.d("Sync", "📤 Uploading photo...")
                remotePhotoUrl = uploadImage(photoFile)  // Call upload function
                if (remotePhotoUrl != null) {
                    Log.d("Sync", "✅ Photo uploaded: $remotePhotoUrl")
                } else {
                    Log.e("Sync", "❌ Photo upload FAILED!")
                }
            }
        }

        // ==================== UPLOAD AUDIO IF NEEDED ====================
        // Check if survey has a local audio path
        if (!survey.audioPath.isNullOrEmpty()) {
            // Get File object from path string
            val audioFile = File(survey.audioPath)
            Log.d("Sync", "Audio path: ${survey.audioPath}")
            Log.d("Sync", "Audio exists: ${audioFile.exists()}, Size: ${if(audioFile.exists()) audioFile.length() else 0}")

            // Upload only if file exists AND no remote URL yet
            if (audioFile.exists() && remoteAudioUrl == null) {
                Log.d("Sync", "📤 Uploading audio...")
                remoteAudioUrl = uploadAudio(audioFile)  // Call upload function
                if (remoteAudioUrl != null) {
                    Log.d("Sync", "✅ Audio uploaded: $remoteAudioUrl")
                } else {
                    Log.e("Sync", "❌ Audio upload FAILED!")
                }
            }
        }

        // ==================== PREPARE FIRESTORE DATA ====================
        // Get current user ID for ownership
        val currentUserId = getCurrentUserId()

        // Create map of data to save to Firestore
        // Keys match Firestore document fields
        val surveyData = mutableMapOf<String, Any?>(
            "userId" to (survey.userId ?: currentUserId),      // User who created this survey
            "childName" to survey.childName,                    // Child's name
            "childAge" to survey.childAge,                      // Child's age
            "reasonNotInSchool" to survey.reasonNotInSchool,   // Primary reason
            "reasonOther" to survey.reasonOther,               // Custom reason if "Other"
            "district" to survey.district,                      // Geographic district
            "guardianName" to survey.guardianName,              // Guardian's full name
            "guardianPhone" to survey.guardianPhone,            // Guardian's phone number
            "guardianConsent" to survey.guardianConsent,        // Consent flag
            "interviewNotes" to survey.interviewNotes,          // Additional notes
            "timestamp" to survey.timestamp,                    // Creation timestamp
            "photoUrl" to remotePhotoUrl,                       // Supabase image URL
            "audioUrl" to remoteAudioUrl,                       // Supabase audio URL
            "syncedAt" to System.currentTimeMillis()            // Sync timestamp
        )

        // ==================== SAVE TO FIRESTORE ====================
        // Determine if we need to create new document or update existing
        val docId = if (!survey.firebaseId.isNullOrEmpty()) {
            // Update existing Firestore document
            Log.d("Sync", "Updating existing Firestore document: ${survey.firebaseId}")
            firestore.collection("surveys").document(survey.firebaseId!!).set(surveyData).await()
            survey.firebaseId!!  // Return existing ID
        } else {
            // Create new Firestore document
            Log.d("Sync", "Creating new Firestore document")
            val docRef = firestore.collection("surveys").add(surveyData).await()
            docRef.id  // Return newly generated ID
        }

        Log.d("Sync", "✅ Firestore saved with ID: $docId")

        // ==================== DETERMINE SYNC STATUS ====================
        // Check if survey has media files
        val hasPhoto = !survey.photoPath.isNullOrEmpty()
        val hasAudio = !survey.audioPath.isNullOrEmpty()

        // Check if media uploads succeeded
        val photoUploaded = !hasPhoto || remotePhotoUrl != null
        val audioUploaded = !hasAudio || remoteAudioUrl != null

        // Survey is fully synced if ALL existing media uploaded successfully
        val fullySynced = photoUploaded && audioUploaded

        // Log sync result summary
        Log.d("Sync", "========== SYNC RESULT ==========")
        Log.d("Sync", "Has Photo: $hasPhoto → Uploaded: ${remotePhotoUrl != null}")
        Log.d("Sync", "Has Audio: $hasAudio → Uploaded: ${remoteAudioUrl != null}")
        Log.d("Sync", "Fully Synced: $fullySynced")
        Log.d("Sync", "================================")

        // ==================== UPDATE LOCAL DATABASE ====================
        // Create updated survey object with sync results
        val syncedSurvey = survey.copy(
            synced = fullySynced,           // Set sync flag
            firebaseId = docId,             // Store Firestore document ID
            photoUrl = remotePhotoUrl,      // Store remote photo URL
            audioUrl = remoteAudioUrl       // Store remote audio URL
        )

        // Save updated survey to local database
        surveyDao.updateSurvey(syncedSurvey)
        Log.d("Sync", "========== SYNC COMPLETE ==========")

        // Return synced survey for caller to use
        syncedSurvey
    }

    /**
     * Get all surveys as a reactive Flow
     * Flow automatically updates when database changes
     * Only returns non-draft surveys for the current user
     *
     * @return Flow emitting list of surveys
     */
    fun getAllSurveys(): Flow<List<SurveyModel>> = surveyDao.getAllSurveys(getCurrentUserId() ?: "")

    /**
     * Insert a new survey into local database
     * Automatically adds current user ID if not present
     *
     * @param survey Survey to insert
     * @return Generated ID of inserted survey
     */
    suspend fun insertSurvey(survey: SurveyModel): Long = withContext(Dispatchers.IO) {
        // Add user ID if not already set
        val surveyWithUser = if (survey.userId == null) survey.copy(userId = getCurrentUserId()) else survey
        surveyDao.insertSurvey(surveyWithUser)
    }

    /**
     * Update an existing survey in local database
     *
     * @param survey Survey with updated data
     */
    suspend fun updateSurvey(survey: SurveyModel) = withContext(Dispatchers.IO) {
        surveyDao.updateSurvey(survey)
    }

    /**
     * Get survey by its unique ID
     *
     * @param id Survey ID to search for
     * @return Survey if found, null otherwise
     */
    suspend fun getSurveyById(id: Long): SurveyModel? = withContext(Dispatchers.IO) {
        surveyDao.getSurveyById(id)
    }

    /**
     * Delete all draft surveys for current user
     * Drafts are temporary unsaved surveys
     */
    suspend fun deleteAllDrafts() = withContext(Dispatchers.IO) {
        surveyDao.deleteAllDrafts(getCurrentUserId() ?: "")
    }

    /**
     * Get the most recent draft survey for current user
     * Used to resume incomplete surveys
     *
     * @return Latest draft or null if no drafts exist
     */
    suspend fun getLatestDraft(): SurveyModel? = withContext(Dispatchers.IO) {
        surveyDao.getLatestDraft(getCurrentUserId() ?: "")
    }

    /**
     * Get total count of submitted surveys (non-drafts)
     *
     * @return Number of surveys for current user
     */
    suspend fun getSurveyCount(): Int = withContext(Dispatchers.IO) {
        surveyDao.getSurveyCount(getCurrentUserId() ?: "")
    }

    /**
     * Get count of surveys that need synchronization
     *
     * @return Number of unsynced surveys
     */
    suspend fun getUnsyncedCount(): Int = withContext(Dispatchers.IO) {
        surveyDao.getUnsyncedCount(getCurrentUserId() ?: "")
    }

    /**
     * Delete a survey and its associated media files
     * Deletes both database record and local files
     *
     * @param survey Survey to delete
     */
    suspend fun deleteSurvey(survey: SurveyModel) = withContext(Dispatchers.IO) {
        // Delete local photo file if exists
        survey.photoPath?.let { File(it).delete() }

        // Delete local audio file if exists
        survey.audioPath?.let { File(it).delete() }

        // Delete database record
        surveyDao.deleteSurvey(survey)
    }

    /**
     * Sync all unsynced surveys to the cloud
     * Processes each unsynced survey and returns successfully synced ones
     * Continues even if individual surveys fail
     *
     * @return List of successfully synced surveys
     */
    suspend fun syncAllSurveys(): List<SurveyModel> = withContext(Dispatchers.IO) {
        // Get all surveys that need syncing (synced = false, isDraft = false)
        val unsynced = surveyDao.getUnsyncedSurveys()
        Log.d("Sync", "Found ${unsynced.size} unsynced surveys")

        // Track successfully synced results
        val syncedResults = mutableListOf<SurveyModel>()

        // Process each survey one by one
        unsynced.forEachIndexed { index, survey ->
            try {
                Log.d("Sync", "Syncing survey ${index + 1}/${unsynced.size}: ID ${survey.id}")

                // Attempt to sync individual survey
                val syncedSurvey = syncSurveyToFirebase(survey)

                // Add to results regardless of partial sync status
                syncedResults.add(syncedSurvey)
            } catch (e: Exception) {
                // Log error but continue with next survey
                Log.e("Sync", "❌ Failed to sync survey ${survey.id}: ${e.message}", e)
            }
        }

        // Log final summary
        Log.d("Sync", "Sync complete. Synced: ${syncedResults.size}/${unsynced.size}")

        // Return results (may include partially synced surveys)
        syncedResults
    }
}