package dev.mtyrala.rotkaeppchen.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL

object YouTubeMetadataService {

    suspend fun fetch(videoId: String, apiKey: String): VideoEntry? = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://www.googleapis.com/youtube/v3/videos" +
                "?part=snippet&id=$videoId&key=$apiKey"
            val response = URL(url).readText()
            val json = JSONObject(response)
            val items = json.getJSONArray("items")
            if (items.length() == 0) return@withContext null
            val snippet = items.getJSONObject(0).getJSONObject("snippet")
            val title = snippet.getString("title")
            val thumbnailUrl = snippet
                .getJSONObject("thumbnails")
                .getJSONObject("medium")
                .getString("url")
            VideoEntry(videoId = videoId, title = title, thumbnailUrl = thumbnailUrl)
        }.getOrNull()
    }
}
