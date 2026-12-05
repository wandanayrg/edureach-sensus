package lk.kdu.ac.mc.edureachcensus.activities // Package declaration for activities

import android.content.Context // Import for application context
import android.os.Bundle // Import for activity state bundle
import android.widget.Button // Import for Button widget
import android.widget.EditText // Import for EditText widget
import android.widget.Toast // Import for showing toast messages
import androidx.appcompat.app.AppCompatActivity // Import for base activity class
import lk.kdu.ac.mc.edureachcensus.R // Import project resources
import lk.kdu.ac.mc.edureachcensus.utils.ThemeManager // Import theme management utility

/**
 * Activity for registering a new user account locally.
 */
class RegisterActivity : AppCompatActivity() { // Define RegisterActivity class

    override fun onCreate(savedInstanceState: Bundle?) { // Called when activity is created
        ThemeManager.applyTheme(this) // Apply the chosen application theme
        super.onCreate(savedInstanceState) // Call superclass onCreate
        setContentView(R.layout.activity_register) // Set the layout for this activity

        val btnBack = findViewById<Button>(R.id.btnBack) // Find the back button by ID
        val etName = findViewById<EditText>(R.id.etName) // Find the name input field
        val etEmail = findViewById<EditText>(R.id.etEmail) // Find the email input field
        val etPassword = findViewById<EditText>(R.id.etPassword) // Find the password input field
        val etConfirmPassword = findViewById<EditText>(R.id.etConfirmPassword) // Find the confirm password field
        val btnRegister = findViewById<Button>(R.id.btnRegister) // Find the register button

        btnBack.setOnClickListener { finish() } // Set listener to close activity on back click

        btnRegister.setOnClickListener { // Set listener for register button click
            val name = etName.text.toString().trim() // Get and trim name input
            val email = etEmail.text.toString().trim() // Get and trim email input
            val password = etPassword.text.toString().trim() // Get and trim password input
            val confirmPassword = etConfirmPassword.text.toString().trim() // Get and trim confirm password

            if (name.isEmpty()) { // Check if name is empty
                Toast.makeText(this, "Name is required", Toast.LENGTH_SHORT).show() // Show error toast
                return@setOnClickListener // Exit listener
            } // End of name check
            if (email.isEmpty()) { // Check if email is empty
                Toast.makeText(this, "Email is required", Toast.LENGTH_SHORT).show() // Show error toast
                return@setOnClickListener // Exit listener
            } // End of email check
            if (password.isEmpty()) { // Check if password is empty
                Toast.makeText(this, "Password is required", Toast.LENGTH_SHORT).show() // Show error toast
                return@setOnClickListener // Exit listener
            } // End of password check
            if (password.length < 6) { // Check if password is too short
                Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show() // Show error
                return@setOnClickListener // Exit listener
            } // End of length check
            if (password != confirmPassword) { // Check if passwords match
                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show() // Show error toast
                return@setOnClickListener // Exit listener
            } // End of match check

            // Save credentials to SharedPreferences for local authentication
            val sharedPreferences = getSharedPreferences("user_prefs", Context.MODE_PRIVATE) // Open preferences
            val editor = sharedPreferences.edit() // Get preference editor
            editor.putString("reg_email", email) // Save registered email
            editor.putString("reg_password", password) // Save registered password
            editor.putString("user_name", name) // Save user name
            editor.apply() // Apply changes to preferences

            Toast.makeText(this, "Registration successful! Please login.", Toast.LENGTH_LONG).show() // Show success
            finish() // Close registration screen
        } // End of register listener
    } // End of onCreate
} // End of RegisterActivity class
