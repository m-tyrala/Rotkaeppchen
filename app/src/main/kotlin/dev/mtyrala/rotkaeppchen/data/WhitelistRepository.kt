package dev.mtyrala.rotkaeppchen.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class WhitelistRepository(private val context: Context) {

    private val file get() = context.getFileStreamPath("whitelist.json")

    suspend fun getAll(): List<VideoEntry> = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext emptyList()
        val json = file.readText()
        val array = JSONArray(json)
        List(array.length()) { i ->
            val obj = array.getJSONObject(i)
            VideoEntry(
                videoId = obj.getString("videoId"),
                title = obj.getString("title"),
                thumbnailUrl = obj.getString("thumbnailUrl"),
            )
        }
    }

    suspend fun add(entry: VideoEntry) = withContext(Dispatchers.IO) {
        val list = getAll().toMutableList()
        list.add(entry)
        write(list)
    }

    suspend fun remove(videoId: String) = withContext(Dispatchers.IO) {
        val list = getAll().filter { it.videoId != videoId }
        write(list)
    }

    suspend fun contains(videoId: String): Boolean =
        getAll().any { it.videoId == videoId }

    private fun write(entries: List<VideoEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(JSONObject().apply {
                put("videoId", entry.videoId)
                put("title", entry.title)
                put("thumbnailUrl", entry.thumbnailUrl)
            })
        }
        file.writeText(array.toString())
    }
}
