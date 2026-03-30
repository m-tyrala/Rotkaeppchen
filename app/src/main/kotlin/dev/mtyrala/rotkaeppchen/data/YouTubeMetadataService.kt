package dev.mtyrala.rotkaeppchen.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder

object YouTubeMetadataService {

    /**
     * Fetches video title and thumbnail via YouTube's public oEmbed endpoint.
     * No API key required.
     */
    suspend fun fetch(videoId: String): VideoEntry? = withContext(Dispatchers.IO) {
        runCatching {
            val videoUrl = URLEncoder.encode(
                "https://www.youtube.com/watch?v=$videoId", "UTF-8"
            )
            val url = "https://www.youtube.com/oembed?url=$videoUrl&format=json"
            val response = URL(url).readText()
            val json = JSONObject(response)
            VideoEntry(
                videoId = videoId,
                title = json.getString("title"),
                thumbnailUrl = json.getString("thumbnail_url"),
            )
        }.getOrNull()
    }
}
