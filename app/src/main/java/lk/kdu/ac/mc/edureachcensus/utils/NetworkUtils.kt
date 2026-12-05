package lk.kdu.ac.mc.edureachcensus.utils // Package for general utility classes

import android.content.Context // Import for accessing system services
import android.net.ConnectivityManager // Import for managing network connections
import android.net.NetworkCapabilities // Import for checking network transport types

/**
 * Singleton object providing network-related utility functions.
 */
object NetworkUtils {
    /**
     * Checks if the device is currently connected to the internet.
     */
    fun isNetworkAvailable(context: Context): Boolean {
        // Get the system connectivity manager service
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        // Get the currently active default network
        val network = cm.activeNetwork ?: return false // Return false if no network is active
        // Get the capabilities for the active network
        val capabilities = cm.getNetworkCapabilities(network) ?: return false // Return false if capabilities cannot be determined
        // Check if the network has either WiFi or Cellular transport capabilities
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
    }
}
