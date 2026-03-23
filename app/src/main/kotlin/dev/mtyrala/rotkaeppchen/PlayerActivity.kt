package dev.mtyrala.rotkaeppchen

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.utils.loadOrCueVideo
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import com.pierfrancescosoffritti.androidyoutubeplayer.core.customui.DefaultPlayerUiController
import dev.mtyrala.rotkaeppchen.data.WhitelistRepository
import androidx.lifecycle.lifecycleScope
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import kotlinx.coroutines.launch

class PlayerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_VIDEO_ID = "extra_video_id"
    }

    private lateinit var youTubePlayerView: YouTubePlayerView
    private var youTubePlayer: YouTubePlayer? = null
    private var playlist: List<String> = emptyList()
    private var currentIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_player)

        val startVideoId = intent.getStringExtra(EXTRA_VIDEO_ID) ?: run { finish(); return }

        youTubePlayerView = findViewById(R.id.youtube_player_view)
        lifecycle.addObserver(youTubePlayerView)
        youTubePlayerView.enableAutomaticInitialization = false

        lifecycleScope.launch {
            playlist = WhitelistRepository(this@PlayerActivity).getAll().map { it.videoId }
            currentIndex = playlist.indexOf(startVideoId).coerceAtLeast(0)
            initPlayer(startVideoId)
        }
    }

    private fun initPlayer(startVideoId: String) {
        val options = IFramePlayerOptions.Builder(applicationContext)
            .controls(0)        // hide web UI — custom native controls take over
            .rel(0)             // same-channel suggestions only
            .ivLoadPolicy(3)    // hide annotations
            .ccLoadPolicy(0)    // hide captions
            .build()

        youTubePlayerView.initialize(object : AbstractYouTubePlayerListener() {
            override fun onReady(youTubePlayer: YouTubePlayer) {
                this@PlayerActivity.youTubePlayer = youTubePlayer

                val uiController = DefaultPlayerUiController(youTubePlayerView, youTubePlayer)
                uiController.showYouTubeButton(false)
                uiController.showFullscreenButton(false)
                youTubePlayerView.setCustomPlayerUi(uiController.rootView)

                youTubePlayer.loadOrCueVideo(lifecycle, startVideoId, 0f)
            }

            override fun onStateChange(
                youTubePlayer: YouTubePlayer,
                state: PlayerConstants.PlayerState,
            ) {
                if (state == PlayerConstants.PlayerState.ENDED) {
                    advanceToNext(youTubePlayer)
                }
            }
        }, options)
    }

    private fun advanceToNext(player: YouTubePlayer) {
        if (playlist.isEmpty()) return
        currentIndex = (currentIndex + 1) % playlist.size
        player.loadVideo(playlist[currentIndex], 0f)
    }
}
