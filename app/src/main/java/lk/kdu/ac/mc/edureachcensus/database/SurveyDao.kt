package lk.kdu.ac.mc.edureachcensus.database // Package for database-related interfaces

import androidx.room.* // Import Room annotations for database operations
import kotlinx.coroutines.flow.Flow // Import Flow for reactive data streams
import lk.kdu.ac.mc.edureachcensus.models.SurveyModel // Import the survey data model

/**
 * Data Access Object (DAO) for the surveys table.
 * Defines the methods for interacting with the database.
 */
@Dao // Marks this interface as a Room Data Access Object
interface SurveyDao {
    // Query to retrieve all surveys for a specific user, ordered by timestamp (newest first)
    @Query("SELECT * FROM surveys WHERE isDraft = 0 AND userId = :userId ORDER BY timestamp DESC")
    fun getAllSurveys(userId: String): Flow<List<SurveyModel>>

    // Query to retrieve all drafts for a specific user
    @Query("SELECT * FROM surveys WHERE isDraft = 1 AND userId = :userId ORDER BY timestamp DESC")
    fun getAllDrafts(userId: String): Flow<List<SurveyModel>>

    // Query to retrieve surveys that haven't been synced to the server yet
    @Query("SELECT * FROM surveys WHERE synced = 0 AND isDraft = 0 ORDER BY timestamp ASC")
    suspend fun getUnsyncedSurveys(): List<SurveyModel>

    // Method to insert a new survey into the database
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurvey(survey: SurveyModel): Long

    // Method to update an existing survey in the database
    @Update
    suspend fun updateSurvey(survey: SurveyModel)

    // Method to delete a survey from the database
    @Delete
    suspend fun deleteSurvey(survey: SurveyModel)

    // Query to find a specific survey by its unique ID
    @Query("SELECT * FROM surveys WHERE id = :id")
    suspend fun getSurveyById(id: Long): SurveyModel?

    @Query("SELECT * FROM surveys WHERE isDraft = 1 AND userId = :userId LIMIT 1")
    suspend fun getLatestDraft(userId: String): SurveyModel?

    // Query to get the total number of survey records for a user
    @Query("SELECT COUNT(*) FROM surveys WHERE isDraft = 0 AND userId = :userId")
    suspend fun getSurveyCount(userId: String): Int

    // Query to get the count of surveys that are pending synchronization for a user
    @Query("SELECT COUNT(*) FROM surveys WHERE synced = 0 AND isDraft = 0 AND userId = :userId")
    suspend fun getUnsyncedCount(userId: String): Int
    
    @Query("DELETE FROM surveys WHERE isDraft = 1 AND userId = :userId")
    suspend fun deleteAllDrafts(userId: String)
}
