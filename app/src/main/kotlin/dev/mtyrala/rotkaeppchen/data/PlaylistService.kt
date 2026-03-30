package dev.mtyrala.rotkaeppchen.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xml.sax.InputSource
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Extracts video entries from a YouTube playlist via the public RSS feed.
 * Limited to the most recent ~15 videos per playlist.
 */
object PlaylistService {

    suspend fun fetchVideos(playlistId: String): List<VideoEntry> = withContext(Dispatchers.IO) {
        val conn = URL("https://www.youtube.com/feeds/videos.xml?playlist_id=$playlistId")
            .openConnection() as HttpURLConnection
        conn.setRequestProperty("Accept-Language", "en-US,en;q=0.9")
        val xml = conn.inputStream.bufferedReader().readText()

        val doc = DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(InputSource(StringReader(xml)))

        val entryNodes = doc.getElementsByTagName("entry")
        val entries = mutableListOf<VideoEntry>()
        for (i in 0 until entryNodes.length) {
            val children = entryNodes.item(i).childNodes
            var videoId: String? = null
            var title = "Untitled"
            for (j in 0 until children.length) {
                val child = children.item(j)
                when (child.nodeName) {
                    "yt:videoId" -> videoId = child.textContent
                    "title" -> title = child.textContent
                }
            }
            if (videoId != null) {
                entries.add(VideoEntry(videoId, title, "https://i.ytimg.com/vi/$videoId/mqdefault.jpg"))
            }
        }
        entries
    }
}
