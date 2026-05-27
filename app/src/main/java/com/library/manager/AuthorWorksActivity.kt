package com.library.manager

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import java.net.URL

class AuthorWorksActivity : AppCompatActivity() {
    private lateinit var db: FirebaseFirestore
    private var workList: List<Work> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_author_works)

        db = FirebaseFirestore.getInstance()

        val author = intent.getStringExtra("author") ?: ""
        val tvAuthorName = findViewById<TextView>(R.id.tvAuthorName)
        val tvWorkStats = findViewById<TextView>(R.id.tvWorkStats)
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        val btnDownload = findViewById<Button>(R.id.btnDownload)

        tvAuthorName.text = "$author 작가의 작품"
        recyclerView.layoutManager = LinearLayoutManager(this)

        db.collection("works")
            .whereEqualTo("author", author)
            .get()
            .addOnSuccessListener { snap ->
                workList = snap.documents.mapNotNull { doc ->
                    val title = doc.getString("title") ?: return@mapNotNull null
                    val a = doc.getString("author") ?: return@mapNotNull null
                    val category = doc.getString("category") ?: ""
                    val description = doc.getString("description") ?: ""
                    val imageUrl = doc.getString("imageUrl") ?: ""
                    Work(doc.id, title, a, category, description, imageUrl)
                }

                val total = workList.size
                val drawing = workList.count { it.category == "그림" }
                val making = workList.count { it.category == "만들기" }
                val writing = workList.count { it.category == "글쓰기" }
                tvWorkStats.text = "총: ${total}개  그림: ${drawing}개 / 만들기: ${making}개 / 글쓰기: ${writing}개"

                recyclerView.adapter = WorkAdapter(workList) { work ->
                    val i = Intent(this, AddWorkActivity::class.java)
                    i.putExtra("workId", work.id)
                    i.putExtra("title", work.title)
                    i.putExtra("author", work.author)
                    i.putExtra("category", work.category)
                    i.putExtra("description", work.description)
                    i.putExtra("imageUrl", work.imageUrl)
                    startActivity(i)
                }
            }

        btnDownload.setOnClickListener {
            Toast.makeText(this, "저장 중...", Toast.LENGTH_SHORT).show()
            downloadAllImages(author)
        }
    }

    private fun downloadAllImages(author: String) {
        if (workList.isEmpty()) {
            Toast.makeText(this, "저장할 작품이 없습니다.", Toast.LENGTH_SHORT).show()
            return
        }

        Thread {
            var saved = 0
            workList.forEach { work ->
                try {
                    val bitmap: Bitmap? = when {
                        work.imageUrl.startsWith("https://") -> {
                            val input = URL(work.imageUrl).openStream()
                            BitmapFactory.decodeStream(input)
                        }
                        work.imageUrl.contains("base64,") -> {
                            val base64 = work.imageUrl.substringAfter("base64,")
                            val bytes = Base64.decode(base64, Base64.DEFAULT)
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        }
                        else -> null
                    }

                    bitmap?.let {
                        val values = ContentValues().apply {
                            put(MediaStore.Images.Media.DISPLAY_NAME, "${author}_${work.title}.jpg")
                            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                            put(MediaStore.Images.Media.RELATIVE_PATH,
                                Environment.DIRECTORY_PICTURES + "/LibraryManager")
                        }
                        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        uri?.let { u ->
                            contentResolver.openOutputStream(u)?.use { out ->
                                it.compress(Bitmap.CompressFormat.JPEG, 95, out)
                            }
                            saved++
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            runOnUiThread {
                Toast.makeText(this, "${saved}개 이미지를 갤러리에 저장했습니다!", Toast.LENGTH_LONG).show()
            }
        }.start()
    }
}
