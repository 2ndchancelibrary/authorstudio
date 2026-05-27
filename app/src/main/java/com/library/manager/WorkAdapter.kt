package com.library.manager

import android.graphics.BitmapFactory
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class WorkAdapter(
    private val works: List<Work>,
    private val onClick: (Work) -> Unit
) : RecyclerView.Adapter<WorkAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitle: TextView = view.findViewById(R.id.tvTitle)
        val tvAuthor: TextView = view.findViewById(R.id.tvAuthor)
        val tvCategory: TextView = view.findViewById(R.id.tvCategory)
        val ivWorkImage: ImageView = view.findViewById(R.id.ivWorkImage)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_work, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val work = works[position]
        holder.tvTitle.text = work.title
        holder.tvAuthor.text = "작가: ${work.author}"
        holder.tvCategory.text = work.category.ifEmpty { "기타" }

        when {
            work.imageUrl.startsWith("https://") -> {
                Glide.with(holder.itemView.context)
                    .load(work.imageUrl)
                    .into(holder.ivWorkImage)
            }
            work.imageUrl.contains("base64,") -> {
                try {
                    val base64 = work.imageUrl.substringAfter("base64,")
                    val bytes = Base64.decode(base64, Base64.DEFAULT)
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    holder.ivWorkImage.setImageBitmap(bitmap)
                } catch (e: Exception) {
                    holder.ivWorkImage.setImageResource(android.R.drawable.ic_menu_gallery)
                }
            }
            else -> holder.ivWorkImage.setImageResource(android.R.drawable.ic_menu_gallery)
        }

        holder.itemView.setOnClickListener { onClick(work) }
    }

    override fun getItemCount() = works.size
}
