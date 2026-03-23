package dev.mtyrala.rotkaeppchen

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import dev.mtyrala.rotkaeppchen.data.VideoEntry

class WhitelistAdapter(
    private val items: List<VideoEntry>,
    private val onRemove: (videoId: String) -> Unit,
) : RecyclerView.Adapter<WhitelistAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val thumbnail: ImageView = view.findViewById(R.id.thumbnail)
        val title: TextView = view.findViewById(R.id.title)
        val removeButton: ImageButton = view.findViewById(R.id.btn_remove)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_whitelist, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val entry = items[position]
        holder.title.text = entry.title
        holder.thumbnail.load(entry.thumbnailUrl)
        holder.removeButton.setOnClickListener { onRemove(entry.videoId) }
    }

    override fun getItemCount() = items.size
}
