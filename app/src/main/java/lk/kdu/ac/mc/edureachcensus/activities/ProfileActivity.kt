package lk.kdu.ac.mc.edureachcensus.activities // Package declaration for activities

import android.app.Activity // Import for Activity base features
import android.content.Context // Import for application context
import android.content.Intent // Import for navigating between screens
import android.content.SharedPreferences // Import for local data storage
import android.content.res.ColorStateList // Import for dynamically changing colors
import android.net.Uri // Import for handling Uniform Resource Identifiers
import android.os.Bundle // Import for activity state management
import android.provider.MediaStore // Import for system media content access
import android.widget.Button // Import for Button UI widget
import android.widget.ImageView // Import for displaying images
import android.widget.TextView // Import for displaying text
import androidx.activity.result.contract.ActivityResultContracts // Import for modern activity results
import androidx.appcompat.app.AlertDialog // Import for showing confirmation dialogs
import androidx.appcompat.app.AppCompatActivity // Import for modern activity base class
import androidx.core.content.ContextCompat // Import for safe color/resource access
import com.bumptech.glide.Glide // Import for efficient image loading
import lk.kdu.ac.mc.edureachcensus.R // Import project resource identifiers
import lk.kdu.ac.mc.edureachcensus.utils.ThemeManager // Import custom theme manager utility

class ProfileActivity : AppCompatActivity() { // Define ProfileActivity class

    private lateinit var sharedPreferences: SharedPreferences // Declare SharedPreferences instance
    private lateinit var ivProfilePhoto: ImageView // Declare profile image view

    // Register a launcher for picking an image from the device storage
    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) { // Check if user successfully picked an image
            val imageUri: Uri? = result.data?.data // Get the URI of the selected image
            if (imageUri != null) { // If URI is not null
                try {
                    // Persist URI permission to access it later even after app restart
                    val takeFlags: Int = Intent.FLAG_GRANT_READ_URI_PERMISSION // Define permission flags
                    contentResolver.takePersistableUriPermission(imageUri, takeFlags) // Request persistent access
                } catch (e: Exception) { // Handle security exceptions
                    e.printStackTrace() // Log the error stack trace
                }

                // Save URI to SharedPreferences for future app sessions
                sharedPreferences.edit().putString("profile_photo_uri", imageUri.toString()).apply() // Save URI string
                // Update the ImageView on the screen
                loadProfilePhoto(imageUri.toString()) // Trigger image loading
            }
        }
    } // End of pickImageLauncher

    override fun onCreate(savedInstanceState: Bundle?) { // Called when activity is starting
        ThemeManager.applyTheme(this) // Apply the user-selected application theme
        super.onCreate(savedInstanceState) // Call parent onCreate
        setContentView(R.layout.activity_profile) // Set the UI layout for this activity

        sharedPreferences = getSharedPreferences("user_prefs", Context.MODE_PRIVATE) // Initialize preferences

        val btnBack = findViewById<Button>(R.id.btnBack) // Find the back button UI element
        val tvName = findViewById<TextView>(R.id.tvProfileName) // Find the name text view
        val tvEmail = findViewById<TextView>(R.id.tvProfileEmail) // Find the email text view
        val btnLogout = findViewById<Button>(R.id.btnLogout) // Find the logout button
        ivProfilePhoto = findViewById(R.id.ivProfilePhoto) // Find the profile image view

        // Load user data from SharedPreferences storage
        val name = sharedPreferences.getString("user_name", "N/A") // Get saved name or default to N/A
        val email = sharedPreferences.getString("reg_email", "N/A") // Get saved email or default to N/A
        val photoUri = sharedPreferences.getString("profile_photo_uri", null) // Get saved photo URI string

        tvName.text = name // Set name to text view
        tvEmail.text = email // Set email to text view
        
        // Load the profile photo into the ImageView
        loadProfilePhoto(photoUri) // Initial photo load call

        ivProfilePhoto.setOnClickListener { // Set click listener on the profile image
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply { // Intent for picking a document
                addCategory(Intent.CATEGORY_OPENABLE) // Filter for openable files
                type = "image/*" // Restrict to image file types
            }
            pickImageLauncher.launch(intent) // Launch the image picker
        } // End of photo click listener

        btnBack.setOnClickListener { finish() } // Close activity when back button is clicked

        btnLogout.setOnClickListener { // Set click listener for the logout button
            AlertDialog.Builder(this) // Create a confirmation dialog
                .setTitle("Logout") // Set dialog title
                .setMessage("Are you sure you want to logout?") // Set confirmation message
                .setPositiveButton("Yes") { _, _ -> // Handle "Yes" click
                    sharedPreferences.edit().remove("is_logged_in").apply() // Clear login status flag
                    val intent = Intent(this, LoginActivity::class.java) // Create intent for LoginActivity
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK // Clear backstack
                    startActivity(intent) // Navigate to login screen
                    finish() // Close profile screen
                }
                .setNegativeButton("No", null) // Do nothing if user clicks "No"
                .show() // Display the dialog to the user
        } // End of logout click listener
    } // End of onCreate

    private fun loadProfilePhoto(uriString: String?) { // Helper to load and format profile image
        if (!uriString.isNullOrEmpty()) { // If a valid URI string exists
            // Remove tint when loading a real photo to show original colors
            ivProfilePhoto.imageTintList = null // Clear dynamic tinting
            Glide.with(this) // Use Glide for image processing
                .load(Uri.parse(uriString)) // Parse string to URI and load
                .placeholder(R.drawable.ic_person) // Show default icon while loading
                .error(R.drawable.ic_person) // Show default icon if loading fails
                .circleCrop() // Apply circular cropping effect
                .into(ivProfilePhoto) // Display the result in the ImageView
        } else { // If no URI is available
            // Apply a specific color tint for the default placeholder icon
            ivProfilePhoto.setImageResource(R.drawable.ic_person) // Set default person drawable
            ivProfilePhoto.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.purple_500)) // Apply tint
        }
    } // End of loadProfilePhoto
} // End of ProfileActivity class
