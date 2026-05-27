package com.library.manager

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore

class AuthorsActivity : AppCompatActivity() {
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        db = FirebaseFirestore.getInstance()

        val listView = ListView(this)
        setContentView(listView)

        db.collection("works").get()
            .addOnSuccessListener { snap ->
                val authors = snap.documents
                    .mapNotNull { it.getString("author") }
                    .distinct()
                    .sorted()

                val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, authors)
                listView.adapter = adapter

                listView.setOnItemClickListener { _, _, position, _ ->
                    val author = authors[position]
                    val intent = android.content.Intent(this, AuthorWorksActivity::class.java)
                    intent.putExtra("author", author)
                    startActivity(intent)
                }

                listView.setOnItemLongClickListener { _, _, position, _ ->
                    val author = authors[position]
                    androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("$author 작가 삭제")
                        .setMessage("모든 작품이 삭제됩니다. 계속할까요?")
                        .setPositiveButton("삭제") { _, _ ->
                            deleteAuthor(author)
                        }
                        .setNegativeButton("취소", null)
                        .show()
                    true
                }
            }
    }

    private fun deleteAuthor(author: String) {
        db.collection("works")
            .whereEqualTo("author", author)
            .get()
            .addOnSuccessListener { snap ->
                val batch = db.batch()
                snap.documents.forEach { batch.delete(it.reference) }
                batch.commit().addOnSuccessListener {
                    Toast.makeText(this, "$author 작가 삭제 완료!", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
    }
}