package dev.mtyrala.rotkaeppchen

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.mtyrala.rotkaeppchen.data.WhitelistRepository
import kotlinx.coroutines.launch

class ParentConfigActivity : AppCompatActivity() {

    private val repo by lazy { WhitelistRepository(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_parent_config)

        val recyclerView = findViewById<RecyclerView>(R.id.recycler_whitelist)
        recyclerView.layoutManager = LinearLayoutManager(this)

        val handToChildButton = findViewById<Button>(R.id.btn_hand_to_child)
        handToChildButton.setOnClickListener { handToChild() }

        // TODO: wire up Google Sign-In button

        refreshList(recyclerView)
    }

    private fun refreshList(recyclerView: RecyclerView) {
        lifecycleScope.launch {
            val videos = repo.getAll()
            recyclerView.adapter = WhitelistAdapter(videos) { videoId ->
                lifecycleScope.launch {
                    repo.remove(videoId)
                    refreshList(recyclerView)
                }
            }
        }
    }

    private fun handToChild() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
    }
}
