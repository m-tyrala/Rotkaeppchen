package dev.mtyrala.rotkaeppchen

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebView
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.abs
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.pierfrancescosoffritti.androidyoutubeplayer.core.customui.DefaultPlayerUiController
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.utils.loadOrCueVideo
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import dev.mtyrala.rotkaeppchen.data.VideoEntry
import dev.mtyrala.rotkaeppchen.data.WhitelistRepository
import kotlinx.coroutines.launch

class PlayerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_VIDEO_ID = "extra_video_id"
        private const val CAROUSEL_HIDE_DELAY_MS = 4000L
        private const val CAROUSEL_LOCKOUT_SECONDS = 60f

        private const val PAUSE_OVERLAY_JS = """
            setInterval(function(){
                var el=document.querySelector('.ytp-pause-overlay-container');
                if(el) el.style.display='none';
            },500);
        """
    }

    private lateinit var youTubePlayerView: YouTubePlayerView
    private lateinit var carousel: RecyclerView
    private var youTubePlayer: YouTubePlayer? = null
    private var entries: List<VideoEntry> = emptyList()
    private var currentIndex = 0
    private val hideHandler = Handler(Looper.getMainLooper())
    private val hideRunnable = Runnable { carousel.visibility = View.GONE }
    private var touchDownX = 0f
    private var touchDownY = 0f
    private var currentVideoElapsed = 0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        setContentView(R.layout.activity_player)

        val startVideoId = intent.getStringExtra(EXTRA_VIDEO_ID) ?: run { finish(); return }

        youTubePlayerView = findViewById(R.id.youtube_player_view)
        carousel = findViewById(R.id.carousel)
        lifecycle.addObserver(youTubePlayerView)
        youTubePlayerView.enableAutomaticInitialization = false

        carousel.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        carousel.visibility = View.GONE
        carousel.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState != RecyclerView.SCROLL_STATE_IDLE) scheduleAutoHide()
            }
        })

        lifecycleScope.launch {
            entries = SessionShuffle.shuffle(WhitelistRepository(this@PlayerActivity).getAll())
            currentIndex = entries.indexOfFirst { it.videoId == startVideoId }.coerceAtLeast(0)
            setupCarousel()
            initPlayer(startVideoId)
        }
    }

    // ── Tap detection (Activity-level, before the WebView consumes events) ──

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        when (ev.action) {
            MotionEvent.ACTION_DOWN -> {
                touchDownX = ev.rawX
                touchDownY = ev.rawY
            }
            MotionEvent.ACTION_UP -> {
                val slop = ViewConfiguration.get(this).scaledTouchSlop
                if (abs(ev.rawX - touchDownX) < slop && abs(ev.rawY - touchDownY) < slop
                    && !isTouchOnView(ev, carousel)
                ) {
                    toggleCarousel()
                }
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun isTouchOnView(ev: MotionEvent, view: View): Boolean {
        if (view.visibility != View.VISIBLE) return false
        val loc = IntArray(2)
        view.getLocationOnScreen(loc)
        return ev.rawX >= loc[0] && ev.rawX <= loc[0] + view.width
            && ev.rawY >= loc[1] && ev.rawY <= loc[1] + view.height
    }

    // ── Player ────────────────────────────────────────────────────────────────

    private fun initPlayer(startVideoId: String) {
        val options = IFramePlayerOptions.Builder(applicationContext)
            .controls(0)
            .rel(0)
            .ivLoadPolicy(3)
            .ccLoadPolicy(0)
            .build()

        youTubePlayerView.initialize(object : AbstractYouTubePlayerListener() {
            override fun onReady(youTubePlayer: YouTubePlayer) {
                this@PlayerActivity.youTubePlayer = youTubePlayer

                val uiController = DefaultPlayerUiController(youTubePlayerView, youTubePlayer)
                uiController.showYouTubeButton(false)
                uiController.showFullscreenButton(false)
                youTubePlayerView.setCustomPlayerUi(uiController.rootView)

                youTubePlayer.loadOrCueVideo(lifecycle, startVideoId, 0f)

                findWebView(youTubePlayerView)?.let { wv ->
                    CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true)
                    wv.evaluateJavascript(PAUSE_OVERLAY_JS, null)
                }
            }

            override fun onCurrentSecond(youTubePlayer: YouTubePlayer, second: Float) {
                currentVideoElapsed = second
            }

            override fun onStateChange(
                youTubePlayer: YouTubePlayer,
                state: PlayerConstants.PlayerState,
            ) {
                if (state == PlayerConstants.PlayerState.ENDED) {
                    advanceToNext()
                }
            }
        }, options)
    }

    private fun playVideo(index: Int) {
        if (index !in entries.indices) return
        currentIndex = index
        currentVideoElapsed = 0f
        youTubePlayer?.loadVideo(entries[index].videoId, 0f)
        updateCarouselHighlight()
        carousel.smoothScrollToPosition(index)
        scheduleAutoHide()
    }

    private fun advanceToNext() {
        if (entries.isEmpty()) return
        playVideo((currentIndex + 1) % entries.size)
    }

    // ── Carousel visibility ─────────────────────────────────────────────────

    private fun toggleCarousel() {
        if (carousel.visibility == View.VISIBLE) {
            carousel.visibility = View.GONE
            hideHandler.removeCallbacks(hideRunnable)
        } else {
            // Don't show carousel during the first minute of a video
            if (currentVideoElapsed < CAROUSEL_LOCKOUT_SECONDS) return
            carousel.visibility = View.VISIBLE
            carousel.scrollToPosition(currentIndex)
            scheduleAutoHide()
        }
    }

    private fun scheduleAutoHide() {
        hideHandler.removeCallbacks(hideRunnable)
        hideHandler.postDelayed(hideRunnable, CAROUSEL_HIDE_DELAY_MS)
    }

    // ── Carousel ──────────────────────────────────────────────────────────────

    private fun setupCarousel() {
        carousel.adapter = CarouselAdapter(entries, currentIndex) { index -> playVideo(index) }
        carousel.scrollToPosition(currentIndex)
    }

    private fun updateCarouselHighlight() {
        (carousel.adapter as? CarouselAdapter)?.setActiveIndex(currentIndex)
    }

    // ── Utilities ─────────────────────────────────────────────────────────────

    private fun findWebView(group: ViewGroup): WebView? {
        for (i in 0 until group.childCount) {
            val child = group.getChildAt(i)
            if (child is WebView) return child
            if (child is ViewGroup) findWebView(child)?.let { return it }
        }
        return null
    }

    // ── Carousel adapter ──────────────────────────────────────────────────────

    private class CarouselAdapter(
        private val items: List<VideoEntry>,
        private var activeIndex: Int,
        private val onItemClick: (Int) -> Unit,
    ) : RecyclerView.Adapter<CarouselAdapter.VH>() {

        class VH(view: View) : RecyclerView.ViewHolder(view) {
            val thumbnail: ImageView = view.findViewById(R.id.carousel_thumbnail)
            val title: TextView = view.findViewById(R.id.carousel_title)
        }

        fun setActiveIndex(index: Int) {
            val prev = activeIndex
            activeIndex = index
            notifyItemChanged(prev)
            notifyItemChanged(index)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_carousel, parent, false)
            return VH(view)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val entry = items[position]
            holder.thumbnail.load(entry.thumbnailUrl)
            holder.title.text = entry.title
            val isActive = position == activeIndex
            holder.itemView.alpha = if (isActive) 1.0f else 0.5f
            holder.thumbnail.setBackgroundResource(
                if (isActive) R.drawable.carousel_active_border else 0
            )
            holder.thumbnail.setPadding(if (isActive) 3 else 0, if (isActive) 3 else 0,
                if (isActive) 3 else 0, if (isActive) 3 else 0)
            holder.itemView.setOnClickListener { onItemClick(position) }
        }

        override fun getItemCount() = items.size
    }
}
