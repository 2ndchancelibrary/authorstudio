package com.library.manager

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : AppCompatActivity() {
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var recyclerView: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        recyclerView = findViewById(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            auth.signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        findViewById<Button>(R.id.btnTabAdd).setOnClickListener {
            startActivity(Intent(this, AddWorkActivity::class.java))
        }

        findViewById<Button>(R.id.btnTabList).setOnClickListener {
            loadWorks()
        }

        findViewById<Button>(R.id.btnTabAuthors).setOnClickListener {
            startActivity(Intent(this, AuthorsActivity::class.java))
        }

        loadWorks()
    }

    override fun onResume() {
        super.onResume()
        loadWorks()
    }

    private fun loadWorks() {
        db.collection("works").get()
            .addOnSuccessListener { snap ->
                val works = snap.documents.mapNotNull { doc ->
                    val title = doc.getString("title") ?: return@mapNotNull null
                    val author = doc.getString("author") ?: return@mapNotNull null
                    val category = doc.getString("category") ?: ""
                    val description = doc.getString("description") ?: ""
                    val imageUrl = doc.getString("imageUrl") ?: ""
                    Work(doc.id, title, author, category, description, imageUrl)
                }
                recyclerView.adapter = WorkAdapter(works) { work ->
                    val intent = Intent(this, AddWorkActivity::class.java)
                    intent.putExtra("workId", work.id)
                    intent.putExtra("title", work.title)
                    intent.putExtra("author", work.author)
                    intent.putExtra("category", work.category)
                    intent.putExtra("description", work.description)
                    intent.putExtra("imageUrl", work.imageUrl)
                    startActivity(intent)
                }
            }
    }
}

data class Work(
    val id: String,
    val title: String,
    val author: String,
    val category: String,
    val description: String,
    val imageUrl: String
)