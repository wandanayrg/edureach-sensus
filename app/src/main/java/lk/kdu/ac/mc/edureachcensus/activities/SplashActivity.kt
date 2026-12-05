package lk.kdu.ac.mc.edureachcensus.activities // Package declaration for activities

import android.content.Intent // Import for navigating between activities via Intents
import android.os.Bundle // Import Bundle for activity state management
import android.os.Handler // Import Handler for scheduling delayed tasks
import android.os.Looper // Import Looper to specify the main thread for the Handler
import androidx.appcompat.app.AppCompatActivity // Import AppCompatActivity as the base class for this screen
import lk.kdu.ac.mc.edureachcensus.R // Import project resource IDs (layout, theme, etc.)
import lk.kdu.ac.mc.edureachcensus.utils.ThemeManager // Import custom theme manager utility

/**
 * Splash screen activity that displays an entry logo/animation.
 */
class SplashActivity : AppCompatActivity() { // Define SplashActivity class
    // Called when the activity is starting
    override fun onCreate(savedInstanceState: Bundle?) { // Override onCreate method
        // Apply the custom application theme using our utility class
        ThemeManager.applyTheme(this) // Apply theme before super.onCreate
        // Call the superclass implementation of onCreate
        super.onCreate(savedInstanceState) // Call parent onCreate
        // Set the visual content of this activity to activity_splash.xml
        setContentView(R.layout.activity_splash) // Set layout file

        // Create a Handler for the main thread's message queue
        Handler(Looper.getMainLooper()).postDelayed({ // Delay execution on main thread
            // Create an intent to transition from this activity to LoginActivity
            val intent = Intent(this, LoginActivity::class.java) // Create intent for Login
            // Start the LoginActivity
            startActivity(intent) // Launch login screen
            // Close SplashActivity so the user cannot navigate back to it
            finish() // Terminate splash activity
        }, 2500) // Delay of 2500 milliseconds (2.5 seconds)
    } // End of onCreate
} // End of SplashActivity class
