package com.library.manager

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import java.io.ByteArrayOutputStream
import java.util.UUID

class AddWorkActivity : AppCompatActivity() {
    private lateinit var db: FirebaseFirestore
    private lateinit var storage: FirebaseStorage
    private var selectedBitmap: Bitmap? = null
    private var existingImageUrl: String = ""
    private var editWorkId: String? = null

    companion object {
        const val PICK_IMAGE = 1001
        const val CAPTURE_IMAGE = 1002
        const val CAMERA_PERMISSION = 2001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_work)

        db = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()

        val etTitle = findViewById<EditText>(R.id.etTitle)
        val etAuthor = findViewById<EditText>(R.id.etAuthor)
        val etDescription = findViewById<EditText>(R.id.etDescription)
        val spinnerCategory = findViewById<Spinner>(R.id.spinnerCategory)
        val btnSave = findViewById<Button>(R.id.btnSave)
        val btnPickImage = findViewById<Button>(R.id.btnPickImage)
        val btnCamera = findViewById<Button>(R.id.btnCamera)
        val ivPreview = findViewById<ImageView>(R.id.ivPreview)

        val categories = arrayOf("작품 유형", "그림", "만들기", "글쓰기")
        val spinnerAdapter = object : ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, categories) {
            override fun isEnabled(position: Int) = position != 0
            override fun getView(position: Int, convertView: android.view.View?, parent: android.view.ViewGroup): android.view.View {
                val view = super.getView(position, convertView, parent)
                val tv = view.findViewById<android.widget.TextView>(android.R.id.text1)
                tv.setTextColor(if (position == 0) 0xFF9E9E9E.toInt() else 0xFF212121.toInt())
                return view
            }
            override fun getDropDownView(position: Int, convertView: android.view.View?, parent: android.view.ViewGroup): android.view.View {
                val view = super.getDropDownView(position, convertView, parent)
                val tv = view.findViewById<android.widget.TextView>(android.R.id.text1)
                tv.setTextColor(if (position == 0) 0xFF9E9E9E.toInt() else 0xFFFFFFFF.toInt())
                tv.setBackgroundColor(0xFF1565C0.toInt())
                return view
            }
        }
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCategory.adapter = spinnerAdapter

        editWorkId = intent.getStringExtra("workId")
        if (editWorkId != null) {
            etTitle.setText(intent.getStringExtra("title") ?: "")
            etAuthor.setText(intent.getStringExtra("author") ?: "")
            etDescription.setText(intent.getStringExtra("description") ?: "")
            val cat = intent.getStringExtra("category") ?: "그림"
            val idx = categories.indexOf(cat)
            spinnerCategory.setSelection(if (idx >= 0) idx else 1)
            btnSave.text = "수정하기"

            existingImageUrl = intent.getStringExtra("imageUrl") ?: ""
            if (existingImageUrl.isNotEmpty()) {
                if (existingImageUrl.contains("base64,")) {
                    try {
                        val base64 = existingImageUrl.substringAfter("base64,")
                        val bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT)
                        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        ivPreview.setImageBitmap(bitmap)
                    } catch (e: Exception) { }
                } else {
                    com.bumptech.glide.Glide.with(this).load(existingImageUrl).into(ivPreview)
                }
            }
        }

        btnPickImage.setOnClickListener {
            val i = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            startActivityForResult(i, PICK_IMAGE)
        }

        btnCamera.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                    arrayOf(Manifest.permission.CAMERA), CAMERA_PERMISSION)
            } else {
                openCamera()
            }
        }

        btnSave.setOnClickListener {
            val title = etTitle.text.toString().trim()
            val author = etAuthor.text.toString().trim()
            val description = etDescription.text.toString().trim()
            val category = spinnerCategory.selectedItem.toString()

            if (title.isEmpty() || author.isEmpty()) {
                Toast.makeText(this, "제목과 작가명을 입력하세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (spinnerCategory.selectedItemPosition == 0) {
                Toast.makeText(this, "작품 유형을 선택하세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnSave.isEnabled = false
            btnSave.text = "저장 중..."

            if (selectedBitmap != null) {
                uploadImageAndSave(title, author, category, description, selectedBitmap!!)
            } else {
                saveToFirestore(title, author, category, description, existingImageUrl)
            }
        }
    }

    private fun uploadImageAndSave(title: String, author: String, category: String, description: String, bitmap: Bitmap) {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
        val bytes = stream.toByteArray()

        val fileName = "works/${UUID.randomUUID()}.jpg"
        val ref = storage.reference.child(fileName)

        ref.putBytes(bytes)
            .addOnSuccessListener {
                ref.downloadUrl.addOnSuccessListener { uri ->
                    saveToFirestore(title, author, category, description, uri.toString())
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "이미지 업로드 실패: ${e.message}", Toast.LENGTH_SHORT).show()
                findViewById<Button>(R.id.btnSave).isEnabled = true
                findViewById<Button>(R.id.btnSave).text = if (editWorkId != null) "수정하기" else "등록하기"
            }
    }

    private fun saveToFirestore(title: String, author: String, category: String, description: String, imageUrl: String) {
        val data = hashMapOf(
            "title" to title,
            "author" to author,
            "category" to category,
            "description" to description,
            "imageUrl" to imageUrl
        )

        if (editWorkId != null) {
            db.collection("works").document(editWorkId!!).update(data as Map<String, Any>)
                .addOnSuccessListener {
                    Toast.makeText(this, "수정 완료!", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "수정 실패: ${e.message}", Toast.LENGTH_SHORT).show()
                    findViewById<Button>(R.id.btnSave).isEnabled = true
                    findViewById<Button>(R.id.btnSave).text = "수정하기"
                }
        } else {
            db.collection("works").add(data)
                .addOnSuccessListener {
                    Toast.makeText(this, "등록 완료!", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "등록 실패: ${e.message}", Toast.LENGTH_SHORT).show()
                    findViewById<Button>(R.id.btnSave).isEnabled = true
                    findViewById<Button>(R.id.btnSave).text = "등록하기"
                }
        }
    }

    private var cameraImageUri: android.net.Uri? = null

    private fun openCamera() {
        val values = android.content.ContentValues().apply {
            put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "work_${System.currentTimeMillis()}.jpg")
            put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        }
        cameraImageUri = contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        val i = Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
        i.putExtra(android.provider.MediaStore.EXTRA_OUTPUT, cameraImageUri)
        startActivityForResult(i, CAPTURE_IMAGE)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == CAMERA_PERMISSION && grantResults.isNotEmpty()
            && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            openCamera()
        } else {
            Toast.makeText(this, "카메라 권한이 필요합니다.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != Activity.RESULT_OK) return
        val ivPreview = findViewById<ImageView>(R.id.ivPreview)

        when (requestCode) {
            PICK_IMAGE -> {
                val uri: Uri? = data?.data
                uri?.let {
                    val bitmap = MediaStore.Images.Media.getBitmap(contentResolver, it)
                    selectedBitmap = compressBitmap(bitmap)
                    ivPreview.setImageBitmap(selectedBitmap)
                }
            }
            CAPTURE_IMAGE -> {
                cameraImageUri?.let { uri ->
                    val bitmap = android.provider.MediaStore.Images.Media.getBitmap(contentResolver, uri)
                    selectedBitmap = compressBitmap(bitmap)
                    ivPreview.setImageBitmap(selectedBitmap)
                }
            }
        }
    }

    private fun compressBitmap(bitmap: Bitmap): Bitmap {
        val max = 2000
        var w = bitmap.width
        var h = bitmap.height
        if (w > max) { h = h * max / w; w = max }
        if (h > max) { w = w * max / h; h = max }
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }
}
