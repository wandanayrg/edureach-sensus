package lk.kdu.ac.mc.edureachcensus.models // Package declaration for model classes

import androidx.room.Entity // Import for Room entity annotation
import androidx.room.PrimaryKey // Import for Room primary key annotation

@Entity(tableName = "surveys") // Marks this class as a database table named 'surveys'
data class SurveyModel( // Defines the data model for a survey entry
    @PrimaryKey(autoGenerate = true) // Sets 'id' as the auto-incrementing primary key
    val id: Long = 0, // Unique identifier for each survey record
    val userId: String? = null, // Stores the ID of the user who created this record
    val childName: String, // The name of the child being surveyed
    val childAge: Float, // The age of the child in years
    val reasonNotInSchool: String, // The primary reason the child is not attending school
    val reasonOther: String = "", // Additional details if 'Other' was selected as a reason
    val district: String, // The administrative district where the child lives
    val guardianName: String, // The name of the child's parent or guardian
    val guardianPhone: String, // Contact phone number for the guardian
    val guardianConsent: Boolean, // Flag indicating if the guardian provided consent
    val photoPath: String? = null, // The absolute path to the locally stored photo file
    val audioPath: String? = null, // The absolute path to the locally stored audio file
    val photoUrl: String? = null, // The public URL for the uploaded photo on Supabase
    val audioUrl: String? = null, // The public URL for the uploaded audio on Supabase
    val interviewNotes: String = "", // General observations and notes from the interview
    val timestamp: Long = System.currentTimeMillis(), // Record creation time in milliseconds
    val synced: Boolean = false, // Status flag indicating if data is synced to cloud
    val firebaseId: String? = null, // The document ID assigned by Firebase Firestore
    val isDraft: Boolean = false // Flag identifying if this record is a temporary draft
) // End of SurveyModel data class

object Constants { // Singleton object for storing shared constant values
    val DISTRICTS = listOf( // A list of all administrative districts in Sri Lanka
        "Ampara", "Anuradhapura", "Badulla", "Batticaloa", "Colombo",
        "Galle", "Gampaha", "Hambantota", "Jaffna", "Kalutara",
        "Kandy", "Kegalle", "Kilinochchi", "Kurunegala", "Mannar",
        "Matale", "Matara", "Monaragala", "Mullaitivu", "Nuwara Eliya",
        "Polonnaruwa", "Puttalam", "Ratnapura", "Trincomalee", "Vavuniya"
    ) // End of districts list
} // End of Constants object
