package dev.mtyrala.rotkaeppchen

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import dev.mtyrala.rotkaeppchen.data.VideoEntry

class VideoAdapter(
    private val items: List<VideoEntry>,
    private val onItemClick: (VideoEntry) -> Unit,
) : RecyclerView.Adapter<VideoAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val thumbnail: ImageView = view.findViewById(R.id.thumbnail)
        val title: TextView = view.findViewById(R.id.title)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_video, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val entry = items[position]
        holder.title.text = entry.title
        holder.thumbnail.load(entry.thumbnailUrl)
        holder.itemView.setOnClickListener { onItemClick(entry) }
    }

    override fun getItemCount() = items.size
}
