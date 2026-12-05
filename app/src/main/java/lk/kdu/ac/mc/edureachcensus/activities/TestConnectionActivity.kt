package lk.kdu.ac.mc.edureachcensus.activities

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.launch
import lk.kdu.ac.mc.edureachcensus.EduReachApplication
import lk.kdu.ac.mc.edureachcensus.databinding.ActivityTestConnectionBinding

class TestConnectionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTestConnectionBinding
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTestConnectionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnTestFirebaseAuth.setOnClickListener { testFirebase() }
        binding.btnTestSupabaseDB.setOnClickListener { testSupabaseDB() }
        binding.btnTestSupabaseStorage.setOnClickListener { testSupabaseStorage() }
    }

    private fun testFirebase() {
        binding.tvFirebaseResult.text = "Testing..."
        auth.signInAnonymously()
            .addOnSuccessListener {
                binding.tvFirebaseResult.text = "Success: Signed in as ${it.user?.uid}"
            }
            .addOnFailureListener {
                binding.tvFirebaseResult.text = "Error: ${it.message}"
            }
    }

    private fun testSupabaseDB() {
        binding.tvSupabaseDBResult.text = "Testing..."
        lifecycleScope.launch {
            try {
                // Testing by selecting count from surveys table
                val response = EduReachApplication.supabase.postgrest["surveys"].select()
                binding.tvSupabaseDBResult.text = "Success: Connection established"
            } catch (e: Exception) {
                binding.tvSupabaseDBResult.text = "Error: ${e.message}"
            }
        }
    }

    private fun testSupabaseStorage() {
        binding.tvSupabaseStorageResult.text = "Testing..."
        lifecycleScope.launch {
            try {
                // Testing by listing files in the bucket
                val bucket = EduReachApplication.supabase.storage.from("edureachcensus")
                bucket.list()
                binding.tvSupabaseStorageResult.text = "Success: Bucket 'edureachcensus' is accessible"
            } catch (e: Exception) {
                binding.tvSupabaseStorageResult.text = "Error: ${e.message}"
            }
        }
    }
}
