package lk.kdu.ac.mc.edureachcensus.activities

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import kotlinx.coroutines.launch
import lk.kdu.ac.mc.edureachcensus.R
import lk.kdu.ac.mc.edureachcensus.databinding.ActivitySurveyBinding
import lk.kdu.ac.mc.edureachcensus.models.Constants
import lk.kdu.ac.mc.edureachcensus.models.SurveyModel
import lk.kdu.ac.mc.edureachcensus.repository.EduReachRepository
import lk.kdu.ac.mc.edureachcensus.utils.ThemeManager
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class SurveyActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySurveyBinding
    private lateinit var repository: EduReachRepository

    private var currentPage = 0
    private var selectedReason = ""
    private var childName = ""
    private var childAge = 0f
    private var reasonOther = ""
    private var selectedDistrict = ""
    private var guardianName = ""
    private var guardianPhone = ""
    private var guardianConsent = false
    private var interviewNotes = ""

    private var photoFile: File? = null
    private var audioFile: File? = null

    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var isRecording = false
    private var isPlaying = false

    private var currentDraftId: Long = 0

    companion object {
        private const val REQUEST_ALL_PERMISSIONS = 101
    }

    private val takePictureLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            photoFile?.let { file ->
                if (file.exists()) {
                    loadPhotoPreview(file)
                    binding.page2.btnTakePhoto.text = "RETAKE"
                    autoSaveDraft()
                    Log.d("Camera", "Photo saved: ${file.absolutePath}, Size: ${file.length()} bytes")
                }
            }
        }
    }

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val selectedImageUri = result.data?.data
            selectedImageUri?.let { uri ->
                try {
                    val inputStream = contentResolver.openInputStream(uri)
                    photoFile = createImageFile()
                    val outputStream = FileOutputStream(photoFile)
                    inputStream?.use { input ->
                        outputStream.use { output ->
                            input.copyTo(output)
                        }
                    }
                    loadPhotoPreview(photoFile!!)
                    binding.page2.btnTakePhoto.text = "RETAKE"
                    autoSaveDraft()
                    Log.d("Gallery", "Image saved: ${photoFile?.absolutePath}")
                } catch (e: Exception) {
                    Log.e("Gallery", "Error selecting image", e)
                    Toast.makeText(this, "Error selecting image", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applyTheme(this)
        super.onCreate(savedInstanceState)
        binding = ActivitySurveyBinding.inflate(layoutInflater)
        setContentView(binding.root)
        repository = EduReachRepository(this)

        if (savedInstanceState != null) {
            restoreFromBundle(savedInstanceState)
        } else {
            checkForDraft()
        }

        checkPermissions()
        setupUI()
        restoreViewState()
    }

    private fun restoreFromBundle(bundle: Bundle) {
        currentPage = bundle.getInt("currentPage", 0)
        selectedReason = bundle.getString("selectedReason", "")
        selectedDistrict = bundle.getString("selectedDistrict", "")
        childName = bundle.getString("childName", "")
        childAge = bundle.getFloat("childAge", 0f)
        reasonOther = bundle.getString("reasonOther", "")
        guardianName = bundle.getString("guardianName", "")
        guardianPhone = bundle.getString("guardianPhone", "")
        guardianConsent = bundle.getBoolean("guardianConsent", false)
        interviewNotes = bundle.getString("interviewNotes", "")
        currentDraftId = bundle.getLong("currentDraftId", 0)

        bundle.getString("photoPath")?.let { photoFile = File(it) }
        bundle.getString("audioPath")?.let { audioFile = File(it) }

        binding.page1.etChildName.setText(childName)
        if (childAge > 0) binding.page1.etChildAge.setText(childAge.toString())
        binding.page1.etReasonOther.setText(reasonOther)
        binding.page3.etGuardianName.setText(guardianName)
        binding.page3.etGuardianPhone.setText(guardianPhone)
        binding.page3.cbConsent.isChecked = guardianConsent
        binding.page4.etInterviewNotes.setText(interviewNotes)
    }

    private fun checkForDraft() {
        lifecycleScope.launch {
            val draft = repository.getLatestDraft()
            if (draft != null) {
                showResumeDraftDialog(draft)
            }
        }
    }

    private fun showResumeDraftDialog(draft: SurveyModel) {
        AlertDialog.Builder(this)
            .setTitle("Resume Draft?")
            .setMessage("You have an unsaved survey for ${if(draft.childName.isEmpty()) "an unnamed child" else draft.childName}. Would you like to resume?")
            .setPositiveButton("Resume") { _, _ ->
                applyDraft(draft)
            }
            .setNegativeButton("Discard") { _, _ ->
                lifecycleScope.launch { repository.deleteAllDrafts() }
            }
            .show()
    }

    private fun applyDraft(draft: SurveyModel) {
        currentDraftId = draft.id
        childName = draft.childName
        childAge = draft.childAge
        selectedReason = draft.reasonNotInSchool
        reasonOther = draft.reasonOther
        selectedDistrict = draft.district
        guardianName = draft.guardianName
        guardianPhone = draft.guardianPhone
        guardianConsent = draft.guardianConsent
        interviewNotes = draft.interviewNotes
        draft.photoPath?.let { photoFile = File(it) }
        draft.audioPath?.let { audioFile = File(it) }

        binding.page1.etChildName.setText(childName)
        if (childAge > 0) binding.page1.etChildAge.setText(childAge.toString())
        binding.page1.etReasonOther.setText(reasonOther)
        binding.page3.etGuardianName.setText(guardianName)
        binding.page3.etGuardianPhone.setText(guardianPhone)
        binding.page3.cbConsent.isChecked = guardianConsent
        binding.page4.etInterviewNotes.setText(interviewNotes)

        when (selectedReason) {
            "cost" -> binding.page1.radioGroupReason.check(R.id.radio_cost)
            "distance" -> binding.page1.radioGroupReason.check(R.id.radio_distance)
            "disability" -> binding.page1.radioGroupReason.check(R.id.radio_disability)
            "marriage" -> binding.page1.radioGroupReason.check(R.id.radio_marriage)
            "work" -> binding.page1.radioGroupReason.check(R.id.radio_work)
            "conflict" -> binding.page1.radioGroupReason.check(R.id.radio_conflict)
            "other" -> binding.page1.radioGroupReason.check(R.id.radio_other)
        }

        val pos = Constants.DISTRICTS.indexOf(selectedDistrict)
        if (pos >= 0) binding.page2.spinnerDistrict.setSelection(pos)

        restoreViewState()
    }

    private fun autoSaveDraft() {
        val draft = SurveyModel(
            id = currentDraftId,
            childName = binding.page1.etChildName.text.toString(),
            childAge = binding.page1.etChildAge.text.toString().toFloatOrNull() ?: 0f,
            reasonNotInSchool = selectedReason,
            reasonOther = binding.page1.etReasonOther.text.toString(),
            district = selectedDistrict,
            guardianName = binding.page3.etGuardianName.text.toString(),
            guardianPhone = binding.page3.etGuardianPhone.text.toString(),
            guardianConsent = binding.page3.cbConsent.isChecked,
            photoPath = photoFile?.absolutePath,
            audioPath = audioFile?.absolutePath,
            interviewNotes = binding.page4.etInterviewNotes.text.toString(),
            isDraft = true
        )

        lifecycleScope.launch {
            val id = repository.insertSurvey(draft)
            if (currentDraftId == 0L) currentDraftId = id
            Log.d("SurveyActivity", "Draft auto-saved: ID=$currentDraftId")
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("currentPage", currentPage)
        outState.putString("selectedReason", selectedReason)
        outState.putString("selectedDistrict", selectedDistrict)
        outState.putString("childName", binding.page1.etChildName.text.toString())
        outState.putFloat("childAge", binding.page1.etChildAge.text.toString().toFloatOrNull() ?: 0f)
        outState.putString("reasonOther", binding.page1.etReasonOther.text.toString())
        outState.putString("guardianName", binding.page3.etGuardianName.text.toString())
        outState.putString("guardianPhone", binding.page3.etGuardianPhone.text.toString())
        outState.putBoolean("guardianConsent", binding.page3.cbConsent.isChecked)
        outState.putString("interviewNotes", binding.page4.etInterviewNotes.text.toString())
        outState.putString("photoPath", photoFile?.absolutePath)
        outState.putString("audioPath", audioFile?.absolutePath)
        outState.putLong("currentDraftId", currentDraftId)
    }

    override fun onPause() {
        super.onPause()
        autoSaveDraft()
    }

    private fun restoreViewState() {
        if (selectedReason == "other") {
            binding.page1.etReasonOther.visibility = View.VISIBLE
        }

        photoFile?.let {
            if (it.exists()) {
                loadPhotoPreview(it)
                binding.page2.btnTakePhoto.text = "RETAKE"
            }
        }

        if (audioFile != null && audioFile!!.exists()) {
            binding.page2.btnPlayAudio.isEnabled = true
            Log.d("SurveyActivity", "Audio file exists: ${audioFile!!.absolutePath}, Size: ${audioFile!!.length()} bytes")
        }
    }

    private fun checkPermissions() {
        val permissions = arrayOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        )
        val listPermissionsNeeded = mutableListOf<String>()
        for (p in permissions) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                listPermissionsNeeded.add(p)
            }
        }
        if (listPermissionsNeeded.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, listPermissionsNeeded.toTypedArray(), REQUEST_ALL_PERMISSIONS)
        }
    }

    private fun setupUI() {
        setupDistrictSpinner()
        setupReasonGroup()
        setupPhotoButtons()
        setupAudioButtons()
        setupNavigation()
        showPage(currentPage)
    }

    private fun setupDistrictSpinner() {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, Constants.DISTRICTS)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.page2.spinnerDistrict.adapter = adapter

        if (selectedDistrict.isNotEmpty()) {
            val pos = Constants.DISTRICTS.indexOf(selectedDistrict)
            if (pos >= 0) binding.page2.spinnerDistrict.setSelection(pos)
        } else if (Constants.DISTRICTS.isNotEmpty()) {
            selectedDistrict = Constants.DISTRICTS[0]
        }

        binding.page2.spinnerDistrict.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedDistrict = Constants.DISTRICTS[position]
                autoSaveDraft()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setupReasonGroup() {
        binding.page1.radioGroupReason.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.radio_cost -> { selectedReason = "cost"; binding.page1.etReasonOther.visibility = View.GONE }
                R.id.radio_distance -> { selectedReason = "distance"; binding.page1.etReasonOther.visibility = View.GONE }
                R.id.radio_disability -> { selectedReason = "disability"; binding.page1.etReasonOther.visibility = View.GONE }
                R.id.radio_marriage -> { selectedReason = "marriage"; binding.page1.etReasonOther.visibility = View.GONE }
                R.id.radio_work -> { selectedReason = "work"; binding.page1.etReasonOther.visibility = View.GONE }
                R.id.radio_conflict -> { selectedReason = "conflict"; binding.page1.etReasonOther.visibility = View.GONE }
                R.id.radio_other -> { selectedReason = "other"; binding.page1.etReasonOther.visibility = View.VISIBLE }
                else -> selectedReason = ""
            }
            autoSaveDraft()
        }
    }

    private fun setupPhotoButtons() {
        binding.page2.btnTakePhoto.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                dispatchTakePictureIntent()
            } else {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), REQUEST_ALL_PERMISSIONS)
            }
        }

        binding.page2.btnPickImage.setOnClickListener {
            val galleryIntent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            pickImageLauncher.launch(galleryIntent)
        }
    }

    private fun dispatchTakePictureIntent() {
        try {
            val takePictureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            photoFile = createImageFile()
            val photoURI = FileProvider.getUriForFile(this, "${packageName}.fileprovider", photoFile!!)
            takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI)
            takePictureIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            takePictureLauncher.launch(takePictureIntent)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Camera error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadPhotoPreview(file: File?) {
        if (file == null || !file.exists()) return
        binding.page2.ivPhotoPreview.visibility = View.VISIBLE
        Glide.with(this)
            .load(file)
            .placeholder(android.R.drawable.ic_menu_camera)
            .into(binding.page2.ivPhotoPreview)
    }

    private fun createImageFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val imageFileName = "JPEG_${timeStamp}_"
        val storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        storageDir?.mkdirs()
        return File.createTempFile(imageFileName, ".jpg", storageDir)
    }

    private fun setupAudioButtons() {
        binding.page2.btnRecordAudio.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_ALL_PERMISSIONS)
            else if (isRecording) stopRecording()
            else startRecording()
        }

        binding.page2.btnPlayAudio.setOnClickListener {
            if (audioFile != null && audioFile!!.exists()) {
                if (isPlaying) stopPlayback()
                else playAudio()
            } else {
                Toast.makeText(this, "No recording found", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startRecording() {
        try {
            audioFile = createAudioFile()
            Log.d("Audio", "Creating audio file at: ${audioFile?.absolutePath}")

            mediaRecorder = MediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setOutputFile(audioFile?.absolutePath)

                try {
                    prepare()
                    start()
                    this@SurveyActivity.isRecording = true
                    binding.page2.btnRecordAudio.text = "STOP"
                    binding.page2.btnPlayAudio.isEnabled = false
                    Toast.makeText(this@SurveyActivity, "Recording...", Toast.LENGTH_SHORT).show()
                    Log.d("Audio", "Recording started successfully")
                } catch (e: Exception) {
                    Log.e("Audio", "Failed to start recording: ${e.message}")
                    startRecording3GPFallback()
                }
            }
        } catch (e: Exception) {
            Log.e("Audio", "Failed to create recorder: ${e.message}")
            Toast.makeText(this, "Record failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun startRecording3GPFallback() {
        try {
            mediaRecorder = MediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
                setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
                setOutputFile(audioFile?.absolutePath)
                prepare()
                start()
                isRecording = true
                binding.page2.btnRecordAudio.text = "STOP"
                Toast.makeText(this@SurveyActivity, "Recording...", Toast.LENGTH_SHORT).show()
                Log.d("Audio", "3GP recording started as fallback")
            }
        } catch (e: Exception) {
            Log.e("Audio", "3GP recorder also failed: ${e.message}")
        }
    }

    private fun stopRecording() {
        try {
            mediaRecorder?.apply {
                try {
                    stop()
                    release()
                    Log.d("Audio", "Recording stopped. File size: ${audioFile?.length() ?: 0} bytes")
                } catch (e: Exception) {
                    Log.e("Audio", "Error stopping recorder: ${e.message}")
                }
            }
            mediaRecorder = null
            isRecording = false
            binding.page2.btnRecordAudio.text = "RECORD"
            binding.page2.btnPlayAudio.isEnabled = true

            if (audioFile != null && audioFile!!.exists()) {
                val sizeKB = audioFile!!.length() / 1024
                Log.d("Audio", "✅ Audio file saved: ${audioFile!!.absolutePath}, Size: $sizeKB KB")
                Toast.makeText(this, "Recording saved ($sizeKB KB)", Toast.LENGTH_SHORT).show()
            } else {
                Log.e("Audio", "❌ Audio file was not created!")
                Toast.makeText(this, "Error: Audio file not saved", Toast.LENGTH_SHORT).show()
            }

            autoSaveDraft()
        } catch (e: Exception) {
            Log.e("Audio", "Error in stopRecording: ${e.message}")
        }
    }

    private fun createAudioFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir = getExternalFilesDir(Environment.DIRECTORY_MUSIC)
        storageDir?.mkdirs()
        val fileName = "AUDIO_${timeStamp}.m4a"
        val file = File(storageDir, fileName)
        Log.d("Audio", "Created audio file: ${file.absolutePath}")
        return file
    }

    private fun playAudio() {
        try {
            val audioPath = audioFile?.absolutePath
            if (audioPath.isNullOrEmpty()) {
                Toast.makeText(this, "No audio file found", Toast.LENGTH_SHORT).show()
                return
            }

            val file = File(audioPath)
            if (!file.exists()) {
                Toast.makeText(this, "Audio file not found", Toast.LENGTH_SHORT).show()
                return
            }

            if (mediaPlayer != null) {
                mediaPlayer?.release()
                mediaPlayer = null
            }

            mediaPlayer = MediaPlayer().apply {
                try {
                    setDataSource(audioPath)
                    prepare()
                    start()
                    this@SurveyActivity.isPlaying = true
                    binding.page2.btnPlayAudio.text = "PAUSE"
                    setOnCompletionListener { stopPlayback() }
                    setOnErrorListener { _, what, extra ->
                        Log.e("Audio", "Playback error: what=$what, extra=$extra")
                        Toast.makeText(this@SurveyActivity, "Playback error", Toast.LENGTH_SHORT).show()
                        stopPlayback()
                        false
                    }
                    Log.d("Audio", "Playing audio: $audioPath")
                } catch (e: Exception) {
                    Log.e("Audio", "Playback failed", e)
                    Toast.makeText(this@SurveyActivity, "Cannot play this audio format", Toast.LENGTH_SHORT).show()
                }
            }
        } catch (e: Exception) {
            Log.e("Audio", "Play failed", e)
            Toast.makeText(this, "Play failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopPlayback() {
        try {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
            mediaPlayer = null
            isPlaying = false
            binding.page2.btnPlayAudio.text = "PLAY"
        } catch (e: Exception) {
            Log.e("Audio", "Stop playback error: ${e.message}")
        }
    }

    private fun setupNavigation() {
        binding.btnNext.setOnClickListener {
            if (validateCurrentPage()) {
                if (currentPage < 3) {
                    currentPage++
                    showPage(currentPage)
                    autoSaveDraft()
                } else {
                    submitSurvey()
                }
            }
        }

        binding.btnPrevious.setOnClickListener {
            if (currentPage > 0) {
                currentPage--
                showPage(currentPage)
                autoSaveDraft()
            }
        }

        binding.btnBack.setOnClickListener { finish() }
    }

    private fun showPage(page: Int) {
        binding.page1.root.visibility = View.GONE
        binding.page2.root.visibility = View.GONE
        binding.page3.root.visibility = View.GONE
        binding.page4.root.visibility = View.GONE

        when (page) {
            0 -> binding.page1.root.visibility = View.VISIBLE
            1 -> binding.page2.root.visibility = View.VISIBLE
            2 -> binding.page3.root.visibility = View.VISIBLE
            3 -> binding.page4.root.visibility = View.VISIBLE
        }

        binding.btnPrevious.isEnabled = page > 0
        binding.btnNext.text = if (page == 3) "SUBMIT" else "NEXT"

        val progress = ((page + 1) / 4f) * 100
        binding.progressBar.progress = progress.toInt()
        binding.tvProgress.text = "Page ${page + 1} of 4"
    }

    private fun validateCurrentPage(): Boolean {
        return when (currentPage) {
            0 -> validateChildInfoPage()
            1 -> true
            2 -> validateGuardianPage()
            else -> true
        }
    }

    private fun validateChildInfoPage(): Boolean {
        val name = binding.page1.etChildName.text.toString().trim()
        val age = binding.page1.etChildAge.text.toString().trim()

        if (name.isEmpty()) {
            binding.page1.etChildName.error = "Required"
            return false
        }
        if (age.isEmpty()) {
            binding.page1.etChildAge.error = "Required"
            return false
        }
        val ageValue = age.toFloatOrNull()
        if (ageValue == null || ageValue < 4 || ageValue > 17) {
            binding.page1.etChildAge.error = "Age between 4-16"
            return false
        }

        childName = name
        childAge = ageValue

        if (selectedReason.isEmpty()) {
            Toast.makeText(this, "Select a reason", Toast.LENGTH_SHORT).show()
            return false
        }
        if (selectedReason == "other") {
            val otherText = binding.page1.etReasonOther.text.toString().trim()
            if (otherText.isEmpty()) {
                binding.page1.etReasonOther.error = "Specify reason"
                return false
            }
            reasonOther = otherText
        }
        return true
    }

    private fun validateGuardianPage(): Boolean {
        val name = binding.page3.etGuardianName.text.toString().trim()
        val phone = binding.page3.etGuardianPhone.text.toString().trim()

        if (name.isEmpty()) {
            binding.page3.etGuardianName.error = "Required"
            return false
        }
        if (phone.isEmpty()) {
            binding.page3.etGuardianPhone.error = "Required"
            return false
        }
        if (phone.length < 10) {
            binding.page3.etGuardianPhone.error = "Invalid phone number"
            return false
        }
        if (!binding.page3.cbConsent.isChecked) {
            Toast.makeText(this, "Consent required", Toast.LENGTH_SHORT).show()
            return false
        }

        guardianName = name
        guardianPhone = phone
        guardianConsent = true
        interviewNotes = binding.page4.etInterviewNotes.text.toString().trim()
        return true
    }

    private fun submitSurvey() {
        val survey = SurveyModel(
            childName = childName,
            childAge = childAge,
            reasonNotInSchool = selectedReason,
            reasonOther = reasonOther,
            district = selectedDistrict,
            guardianName = guardianName,
            guardianPhone = guardianPhone,
            guardianConsent = guardianConsent,
            photoPath = photoFile?.absolutePath,
            audioPath = audioFile?.absolutePath,
            interviewNotes = interviewNotes,
            timestamp = System.currentTimeMillis(),
            synced = false,
            isDraft = false
        )

        binding.btnNext.isEnabled = false
        lifecycleScope.launch {
            try {
                repository.deleteAllDrafts()
                repository.insertSurvey(survey)
                Log.d("SurveyActivity", "Survey submitted successfully")
                Toast.makeText(this@SurveyActivity, "✅ Survey Saved!", Toast.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                Log.e("SurveyActivity", "Save failed: ${e.message}", e)
                Toast.makeText(this@SurveyActivity, "Save failed: ${e.message}", Toast.LENGTH_SHORT).show()
                binding.btnNext.isEnabled = true
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isRecording) stopRecording()
        if (isPlaying) stopPlayback()
        mediaRecorder?.release()
        mediaPlayer?.release()
    }
}