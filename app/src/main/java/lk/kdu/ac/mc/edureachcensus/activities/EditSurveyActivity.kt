package lk.kdu.ac.mc.edureachcensus.activities

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import kotlinx.coroutines.launch
import lk.kdu.ac.mc.edureachcensus.R
import lk.kdu.ac.mc.edureachcensus.models.Constants
import lk.kdu.ac.mc.edureachcensus.repository.EduReachRepository
import lk.kdu.ac.mc.edureachcensus.utils.ThemeManager
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class EditSurveyActivity : AppCompatActivity() {

    private lateinit var repository: EduReachRepository
    private var surveyId: Long = 0
    private var originalPhotoPath: String? = null
    private var originalAudioPath: String? = null
    private var originalUserId: String? = null

    private var newPhotoFile: File? = null
    private var newAudioFile: File? = null

    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var isRecording = false
    private var isPlaying = false

    private lateinit var etChildName: EditText
    private lateinit var etChildAge: EditText
    private lateinit var radioGroupReason: RadioGroup
    private lateinit var etReasonOther: EditText
    private lateinit var spinnerDistrict: Spinner
    private lateinit var etGuardianName: EditText
    private lateinit var etGuardianPhone: EditText
    private lateinit var etInterviewNotes: EditText
    private lateinit var ivPhotoPreview: ImageView
    private lateinit var btnTakePhoto: Button
    private lateinit var btnPickImage: Button
    private lateinit var btnRemovePhoto: Button
    private lateinit var btnRecordAudio: Button
    private lateinit var btnPlayAudio: Button
    private lateinit var btnStopAudio: Button
    private lateinit var btnRemoveAudio: Button

    companion object {
        private const val REQUEST_ALL_PERMISSIONS = 101
    }

    private val takePictureLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            newPhotoFile?.let { file ->
                if (file.exists()) {
                    loadPhotoPreview(file)
                    btnTakePhoto.text = "CHANGE PHOTO"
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
                    val bitmap = BitmapFactory.decodeStream(inputStream)
                    newPhotoFile = saveBitmapToFile(bitmap)
                    loadPhotoPreview(newPhotoFile!!)
                    btnTakePhoto.text = "CHANGE PHOTO"
                } catch (e: Exception) {
                    e.printStackTrace()
                    Toast.makeText(this, "Error selecting image", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applyTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_survey)

        repository = EduReachRepository(this)
        initViews()

        if (savedInstanceState != null) {
            surveyId = savedInstanceState.getLong("surveyId")
            originalPhotoPath = savedInstanceState.getString("originalPhotoPath")
            originalAudioPath = savedInstanceState.getString("originalAudioPath")
            originalUserId = savedInstanceState.getString("originalUserId")
            savedInstanceState.getString("newPhotoPath")?.let { newPhotoFile = File(it) }
            savedInstanceState.getString("newAudioPath")?.let { newAudioFile = File(it) }
            loadFieldDataFromBundle(savedInstanceState)
        } else {
            loadExistingData()
        }

        setupButtons()
        checkPermissions()
        restoreViewState()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong("surveyId", surveyId)
        outState.putString("originalPhotoPath", originalPhotoPath)
        outState.putString("originalAudioPath", originalAudioPath)
        outState.putString("originalUserId", originalUserId)
        outState.putString("newPhotoPath", newPhotoFile?.absolutePath)
        outState.putString("newAudioPath", newAudioFile?.absolutePath)

        outState.putString("childName", etChildName.text.toString())
        outState.putString("childAge", etChildAge.text.toString())
        outState.putInt("reasonId", radioGroupReason.checkedRadioButtonId)
        outState.putString("reasonOther", etReasonOther.text.toString())
        outState.putInt("districtPos", spinnerDistrict.selectedItemPosition)
        outState.putString("guardianName", etGuardianName.text.toString())
        outState.putString("guardianPhone", etGuardianPhone.text.toString())
        outState.putString("notes", etInterviewNotes.text.toString())
    }

    private fun loadFieldDataFromBundle(bundle: Bundle) {
        etChildName.setText(bundle.getString("childName"))
        etChildAge.setText(bundle.getString("childAge"))
        radioGroupReason.check(bundle.getInt("reasonId"))
        etReasonOther.setText(bundle.getString("reasonOther"))
        spinnerDistrict.setSelection(bundle.getInt("districtPos"))
        etGuardianName.setText(bundle.getString("guardianName"))
        etGuardianPhone.setText(bundle.getString("guardianPhone"))
        etInterviewNotes.setText(bundle.getString("notes"))
    }

    private fun restoreViewState() {
        if (radioGroupReason.checkedRadioButtonId == R.id.radio_other) {
            etReasonOther.visibility = View.VISIBLE
        }

        val photoPathToUse = newPhotoFile?.absolutePath ?: originalPhotoPath
        if (!photoPathToUse.isNullOrEmpty()) {
            val file = File(photoPathToUse)
            if (file.exists()) {
                loadPhotoPreview(file)
                btnTakePhoto.text = "CHANGE PHOTO"
            }
        }

        if (newAudioFile != null || !originalAudioPath.isNullOrEmpty()) {
            btnPlayAudio.isEnabled = true
            btnRecordAudio.text = "CHANGE AUDIO"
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

    private fun initViews() {
        etChildName = findViewById(R.id.etChildName)
        etChildAge = findViewById(R.id.etChildAge)
        radioGroupReason = findViewById(R.id.radioGroupReason)
        etReasonOther = findViewById(R.id.etReasonOther)
        spinnerDistrict = findViewById(R.id.spinnerDistrict)
        etGuardianName = findViewById(R.id.etGuardianName)
        etGuardianPhone = findViewById(R.id.etGuardianPhone)
        etInterviewNotes = findViewById(R.id.etInterviewNotes)
        ivPhotoPreview = findViewById(R.id.ivPhotoPreview)
        btnTakePhoto = findViewById(R.id.btnTakePhoto)
        btnPickImage = findViewById(R.id.btnPickImage)
        btnRemovePhoto = findViewById(R.id.btnRemovePhoto)
        btnRecordAudio = findViewById(R.id.btnRecordAudio)
        btnPlayAudio = findViewById(R.id.btnPlayAudio)
        btnStopAudio = findViewById(R.id.btnStopAudio)
        btnRemoveAudio = findViewById(R.id.btnRemoveAudio)

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, Constants.DISTRICTS)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerDistrict.adapter = adapter
        spinnerDistrict.setBackgroundColor(android.graphics.Color.WHITE)

        radioGroupReason.setOnCheckedChangeListener { _, checkedId ->
            etReasonOther.visibility = if (checkedId == R.id.radio_other) View.VISIBLE else View.GONE
        }
    }

    private fun loadExistingData() {
        surveyId = intent.getLongExtra("survey_id", 0)
        lifecycleScope.launch {
            repository.getSurveyById(surveyId)?.let { s ->
                runOnUiThread {
                    etChildName.setText(s.childName)
                    etChildAge.setText(s.childAge.toString())
                    when (s.reasonNotInSchool) {
                        "cost" -> radioGroupReason.check(R.id.radio_cost)
                        "distance" -> radioGroupReason.check(R.id.radio_distance)
                        "disability" -> radioGroupReason.check(R.id.radio_disability)
                        "marriage" -> radioGroupReason.check(R.id.radio_marriage)
                        "work" -> radioGroupReason.check(R.id.radio_work)
                        "conflict" -> radioGroupReason.check(R.id.radio_conflict)
                        "other" -> {
                            radioGroupReason.check(R.id.radio_other)
                            etReasonOther.setText(s.reasonOther)
                            etReasonOther.visibility = View.VISIBLE
                        }
                    }
                    val districtPosition = Constants.DISTRICTS.indexOf(s.district)
                    if (districtPosition >= 0) spinnerDistrict.setSelection(districtPosition)
                    etGuardianName.setText(s.guardianName)
                    etGuardianPhone.setText(s.guardianPhone)
                    etInterviewNotes.setText(s.interviewNotes)
                    originalPhotoPath = s.photoPath
                    originalAudioPath = s.audioPath
                    originalUserId = s.userId
                    restoreViewState()
                }
            }
        }
    }

    private fun setupButtons() {
        btnTakePhoto.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
                dispatchTakePictureIntent()
            else
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), REQUEST_ALL_PERMISSIONS)
        }

        btnPickImage.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            pickImageLauncher.launch(intent)
        }

        btnRemovePhoto.setOnClickListener {
            ivPhotoPreview.visibility = View.GONE
            ivPhotoPreview.setImageBitmap(null)
            newPhotoFile = null
            originalPhotoPath = null
            btnTakePhoto.text = "TAKE PHOTO"
            Toast.makeText(this, "Photo removed", Toast.LENGTH_SHORT).show()
        }

        btnRecordAudio.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_ALL_PERMISSIONS)
            else if (isRecording) stopRecording()
            else startRecording()
        }

        btnPlayAudio.setOnClickListener {
            val path = newAudioFile?.absolutePath ?: originalAudioPath
            if (!path.isNullOrEmpty() && File(path).exists()) {
                if (isPlaying) stopPlayback() else playAudio(path)
            } else {
                Toast.makeText(this, "No audio recording found", Toast.LENGTH_SHORT).show()
            }
        }

        btnStopAudio.setOnClickListener { stopPlayback() }

        btnRemoveAudio.setOnClickListener {
            newAudioFile = null
            originalAudioPath = null
            btnPlayAudio.isEnabled = false
            btnStopAudio.isEnabled = false
            btnRecordAudio.text = "RECORD AUDIO"
            Toast.makeText(this, "Audio removed", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnSave).setOnClickListener { saveChanges() }
        findViewById<Button>(R.id.btnCancel).setOnClickListener { finish() }
    }

    private fun dispatchTakePictureIntent() {
        try {
            val takePictureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            newPhotoFile = createImageFile()
            val photoURI = FileProvider.getUriForFile(this, "${packageName}.fileprovider", newPhotoFile!!)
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
        ivPhotoPreview.visibility = View.VISIBLE
        Glide.with(this)
            .load(file)
            .placeholder(android.R.drawable.ic_menu_camera)
            .into(ivPhotoPreview)
    }

    private fun createImageFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val imageFileName = "JPEG_${timeStamp}_"
        val storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        storageDir?.mkdirs()
        return File.createTempFile(imageFileName, ".jpg", storageDir)
    }

    private fun saveBitmapToFile(bitmap: Bitmap): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        storageDir?.mkdirs()
        val file = File(storageDir, "JPEG_${timeStamp}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        return file
    }

    private fun startRecording() {
        try {
            newAudioFile = createAudioFile()
            Log.d("Audio", "Creating audio file at: ${newAudioFile?.absolutePath}")

            mediaRecorder = MediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setOutputFile(newAudioFile?.absolutePath)

                try {
                    prepare()
                    start()
                    this@EditSurveyActivity.isRecording = true
                    btnRecordAudio.text = "STOP"
                    btnRecordAudio.setBackgroundColor(ContextCompat.getColor(this@EditSurveyActivity, android.R.color.holo_red_dark))
                    btnPlayAudio.isEnabled = false
                    Toast.makeText(this@EditSurveyActivity, "Recording...", Toast.LENGTH_SHORT).show()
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
                setOutputFile(newAudioFile?.absolutePath)
                prepare()
                start()
                isRecording = true
                btnRecordAudio.text = "STOP"
                Toast.makeText(this@EditSurveyActivity, "Recording...", Toast.LENGTH_SHORT).show()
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
                    Log.d("Audio", "Recording stopped. File size: ${newAudioFile?.length() ?: 0} bytes")
                } catch (e: Exception) {
                    Log.e("Audio", "Error stopping recorder: ${e.message}")
                }
            }
            mediaRecorder = null
            isRecording = false
            btnRecordAudio.text = "RECORD AUDIO"
            btnRecordAudio.setBackgroundColor(ContextCompat.getColor(this, R.color.purple_500))
            btnPlayAudio.isEnabled = true

            if (newAudioFile != null && newAudioFile!!.exists()) {
                val sizeKB = newAudioFile!!.length() / 1024
                Log.d("Audio", "✅ Audio file saved: ${newAudioFile!!.absolutePath}, Size: $sizeKB KB")
                Toast.makeText(this, "Recording saved ($sizeKB KB)", Toast.LENGTH_SHORT).show()
            } else {
                Log.e("Audio", "❌ Audio file was not created!")
                Toast.makeText(this, "Error: Audio file not saved", Toast.LENGTH_SHORT).show()
            }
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

    private fun playAudio(audioPath: String) {
        try {
            if (mediaPlayer != null) {
                mediaPlayer?.release()
                mediaPlayer = null
            }

            mediaPlayer = MediaPlayer().apply {
                try {
                    setDataSource(audioPath)
                    prepare()
                    start()
                    this@EditSurveyActivity.isPlaying = true
                    btnPlayAudio.text = "PAUSE"
                    btnStopAudio.isEnabled = true
                    setOnCompletionListener { stopPlayback() }
                    setOnErrorListener { _, what, extra ->
                        Log.e("Audio", "Playback error: what=$what, extra=$extra")
                        Toast.makeText(this@EditSurveyActivity, "Playback error", Toast.LENGTH_SHORT).show()
                        stopPlayback()
                        false
                    }
                    Log.d("Audio", "Playing audio: $audioPath")
                } catch (e: Exception) {
                    Log.e("Audio", "Playback failed", e)
                    Toast.makeText(this@EditSurveyActivity, "Cannot play this audio format", Toast.LENGTH_SHORT).show()
                }
            }
        } catch (e: Exception) {
            Log.e("Audio", "Playback failed", e)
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
            btnPlayAudio.text = "PLAY"
            btnStopAudio.isEnabled = false
        } catch (e: Exception) {
            Log.e("Audio", "Stop playback error: ${e.message}")
        }
    }

    private fun saveChanges() {
        val childName = etChildName.text.toString().trim()
        val childAge = etChildAge.text.toString().trim().toFloatOrNull()
        val selectedReason = getSelectedReason()
        val reasonOther = if (selectedReason == "other") etReasonOther.text.toString().trim() else ""
        val district = spinnerDistrict.selectedItem.toString()
        val guardianName = etGuardianName.text.toString().trim()
        val guardianPhone = etGuardianPhone.text.toString().trim()
        val interviewNotes = etInterviewNotes.text.toString().trim()

        val finalPhotoPath = newPhotoFile?.absolutePath ?: originalPhotoPath
        val finalAudioPath = newAudioFile?.absolutePath ?: originalAudioPath

        if (childName.isEmpty() || childAge == null || childAge <= 0 || childAge > 18 || selectedReason.isEmpty() ||
            (selectedReason == "other" && reasonOther.isEmpty()) || guardianName.isEmpty() || guardianPhone.length < 10) {
            Toast.makeText(this, "Please fill all required fields correctly", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            try {
                repository.getSurveyById(surveyId)?.let { existingSurvey ->
                    val photoChanged = finalPhotoPath != existingSurvey.photoPath
                    val audioChanged = finalAudioPath != existingSurvey.audioPath

                    val updatedSurvey = existingSurvey.copy(
                        childName = childName,
                        childAge = childAge,
                        reasonNotInSchool = selectedReason,
                        reasonOther = reasonOther,
                        district = district,
                        guardianName = guardianName,
                        guardianPhone = guardianPhone,
                        interviewNotes = interviewNotes,
                        photoPath = finalPhotoPath,
                        audioPath = finalAudioPath,
                        userId = existingSurvey.userId,
                        photoUrl = if (photoChanged) null else existingSurvey.photoUrl,
                        audioUrl = if (audioChanged) null else existingSurvey.audioUrl,
                        synced = false
                    )

                    repository.updateSurvey(updatedSurvey)
                    Toast.makeText(this@EditSurveyActivity, "✅ Survey updated successfully", Toast.LENGTH_SHORT).show()
                    setResult(RESULT_OK)
                    finish()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this@EditSurveyActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun getSelectedReason(): String = when (radioGroupReason.checkedRadioButtonId) {
        R.id.radio_cost -> "cost"
        R.id.radio_distance -> "distance"
        R.id.radio_disability -> "disability"
        R.id.radio_marriage -> "marriage"
        R.id.radio_work -> "work"
        R.id.radio_conflict -> "conflict"
        R.id.radio_other -> "other"
        else -> ""
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isRecording) stopRecording()
        if (isPlaying) stopPlayback()
        mediaRecorder?.release()
        mediaPlayer?.release()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_ALL_PERMISSIONS && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED)
            dispatchTakePictureIntent()
    }
}