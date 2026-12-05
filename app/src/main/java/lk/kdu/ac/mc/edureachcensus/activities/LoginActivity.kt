package lk.kdu.ac.mc.edureachcensus.activities

// Import Intent for navigation to other activities
import android.content.Intent
// Import SharedPreferences for local session storage
import android.content.SharedPreferences
// Import Bundle for activity state handling
import android.os.Bundle
// Import UI widgets used in the login layout
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
// Import AppCompatActivity as the base class for this activity
import androidx.appcompat.app.AppCompatActivity
// Import local project resources
import lk.kdu.ac.mc.edureachcensus.R
// Import custom theme manager utility
import lk.kdu.ac.mc.edureachcensus.utils.ThemeManager

/**
 * Activity that handles user authentication.
 */
class LoginActivity : AppCompatActivity() {

    // Late-initialized variable for SharedPreferences access
    private lateinit var sharedPreferences: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply the custom theme before calling super.onCreate
        ThemeManager.applyTheme(this)
        // Call the parent class's onCreate method
        super.onCreate(savedInstanceState)
        // Inflate the activity_login layout
        setContentView(R.layout.activity_login)

        // Initialize SharedPreferences with private mode (only this app can access)
        sharedPreferences = getSharedPreferences("user_prefs", MODE_PRIVATE)

        // Find UI elements by their IDs defined in XML
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val btnRegister = findViewById<Button>(R.id.btnRegister)

        // Check the 'is_logged_in' flag in SharedPreferences
        if (sharedPreferences.getBoolean("is_logged_in", false)) {
            // If already logged in, skip login screen and go to MainActivity
            startActivity(Intent(this, MainActivity::class.java))
            // Terminate LoginActivity so user can't go back to it
            finish()
            // Exit onCreate early
            return
        }

        // Set click listener for the LOGIN button
        btnLogin.setOnClickListener {
            // Get email and password text and remove leading/trailing whitespace
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            // Validate that input fields are not empty
            if (email.isEmpty() || password.isEmpty()) {
                // Show warning message if fields are empty
                Toast.makeText(this, "Please enter email and password", Toast.LENGTH_SHORT).show()
                // Stop further execution for this click
                return@setOnClickListener
            }

            // Retrieve registered credentials from SharedPreferences
            val registeredEmail = sharedPreferences.getString("reg_email", null)
            val registeredPassword = sharedPreferences.getString("reg_password", null)

            // Simple credential check (demo or registered user)
            val isDemoUser = email == "demo@edureach.com" && password == "demo123"
            val isRegisteredUser = registeredEmail != null && email == registeredEmail && password == registeredPassword

            if (isDemoUser || isRegisteredUser) {
                // Set the login flag to true in local storage
                sharedPreferences.edit()
                    .putBoolean("is_logged_in", true)
                    .putString("current_user_email", email) // Store the actual logged in email
                    .apply()
                // Show success feedback
                Toast.makeText(this, "Login successful!", Toast.LENGTH_SHORT).show()
                // Navigate to the main application dashboard
                startActivity(Intent(this, MainActivity::class.java))
                // Close the login screen
                finish()
            } else {
                // Inform user about invalid credentials
                Toast.makeText(this, "Invalid credentials! Please try again.", Toast.LENGTH_LONG).show()
            }
        }

        // Set click listener for the registration navigation button
        btnRegister.setOnClickListener {
            // Start the RegisterActivity
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }
}
