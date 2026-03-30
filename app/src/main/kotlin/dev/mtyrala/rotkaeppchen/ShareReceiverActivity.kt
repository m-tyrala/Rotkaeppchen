package dev.mtyrala.rotkaeppchen

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import dev.mtyrala.rotkaeppchen.data.PlaylistService
import dev.mtyrala.rotkaeppchen.data.WhitelistRepository
import dev.mtyrala.rotkaeppchen.data.YouTubeMetadataService
import kotlinx.coroutines.launch

class ShareReceiverActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val url = intent.getStringExtra(Intent.EXTRA_TEXT)
        if (url == null) {
            finish()
            return
        }

        val videoId = extractVideoId(url)
        val playlistId = extractPlaylistId(url)

        when {
            videoId == null && playlistId != null -> importPlaylist(playlistId)
            videoId != null -> importSingleVideo(videoId)
            else -> {
                toast("Not a YouTube video or playlist URL")
                finish()
            }
        }
    }

    private fun importSingleVideo(videoId: String) {
        val repo = WhitelistRepository(this)
        lifecycleScope.launch {
            if (repo.contains(videoId)) {
                toast("Already in whitelist")
                finish()
                return@launch
            }
            val entry = YouTubeMetadataService.fetch(videoId)
            if (entry == null) {
                toast("Could not fetch video info")
                finish()
                return@launch
            }
            repo.add(entry)
            toast("Added: ${entry.title}")
            finish()
        }
    }

    private fun importPlaylist(playlistId: String) {
        val repo = WhitelistRepository(this)
        lifecycleScope.launch {
            toast("Fetching playlist…")
            val videos = PlaylistService.fetchVideos(playlistId)
            if (videos.isEmpty()) {
                toast("Could not fetch playlist or playlist is empty")
                finish()
                return@launch
            }
            val existing = repo.getAll().map { it.videoId }.toSet()
            val newVideos = videos.filter { it.videoId !in existing }
            if (newVideos.isEmpty()) {
                toast("All ${videos.size} videos already in whitelist")
                finish()
                return@launch
            }
            for (entry in newVideos) {
                repo.add(entry)
            }
            toast("Added ${newVideos.size} of ${videos.size} videos")
            finish()
        }
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}

fun extractVideoId(url: String): String? {
    val patterns = listOf(
        Regex("""youtu\.be/([A-Za-z0-9_-]{11})"""),
        Regex("""[?&]v=([A-Za-z0-9_-]{11})"""),
        Regex("""shorts/([A-Za-z0-9_-]{11})"""),
    )
    return patterns.firstNotNullOfOrNull { it.find(url)?.groupValues?.get(1) }
}

fun extractPlaylistId(url: String): String? {
    val pattern = Regex("""[?&]list=([A-Za-z0-9_-]+)""")
    return pattern.find(url)?.groupValues?.get(1)
}
