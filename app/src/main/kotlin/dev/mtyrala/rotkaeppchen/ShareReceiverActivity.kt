package dev.mtyrala.rotkaeppchen

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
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
        if (videoId == null) {
            toast("Not a YouTube video URL")
            finish()
            return
        }

        val repo = WhitelistRepository(this)

        lifecycleScope.launch {
            if (repo.contains(videoId)) {
                toast("Already in whitelist")
                finish()
                return@launch
            }

            val entry = YouTubeMetadataService.fetch(videoId, BuildConfig.YOUTUBE_API_KEY)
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
