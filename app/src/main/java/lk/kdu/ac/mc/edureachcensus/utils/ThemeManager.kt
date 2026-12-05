package lk.kdu.ac.mc.edureachcensus.utils // Package for utility classes

import android.app.Activity // Import for Activity class to apply themes
import lk.kdu.ac.mc.edureachcensus.R // Import project resources

/**
 * Utility object to manage the visual theme of the application.
 */
object ThemeManager {
    /**
     * Applies the application's default theme to the provided activity.
     * This should be called before super.onCreate(savedInstanceState).
     */
    fun applyTheme(activity: Activity) {
        // Set the theme resource to the activity
        activity.setTheme(R.style.Theme_EduReachCensus)
    }
}
