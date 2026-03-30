package dev.mtyrala.rotkaeppchen

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.mtyrala.rotkaeppchen.data.VideoEntry
import dev.mtyrala.rotkaeppchen.data.WhitelistRepository
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private val repo by lazy { WhitelistRepository(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val recyclerView = findViewById<RecyclerView>(R.id.recycler_view)
        recyclerView.layoutManager = LinearLayoutManager(this)

        lifecycleScope.launch {
            val videos = SessionShuffle.shuffle(repo.getAll())
            recyclerView.adapter = VideoAdapter(videos, ::onVideoSelected)
        }
    }

    private fun onVideoSelected(entry: VideoEntry) {
        val intent = Intent(this, PlayerActivity::class.java).apply {
            putExtra(PlayerActivity.EXTRA_VIDEO_ID, entry.videoId)
        }
        startActivity(intent)
    }

    // Kid cannot navigate back to parent config via the back button
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() = Unit
}
