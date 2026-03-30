package dev.mtyrala.rotkaeppchen

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity

/**
 * Full-screen WebView that walks the user through YouTube sign-in.
 *
 * After sign-in completes (detected by landing on youtube.com), the Premium session
 * cookies are flushed to [CookieManager] and the activity finishes with [RESULT_OK].
 * The player's WebView shares the same [CookieManager], so subsequent playback is ad-free.
 */
class WebSignInActivity : AppCompatActivity() {

    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.setSupportZoom(true)
            // Remove the "; wv" WebView marker from the default UA — Google blocks sign-in
            // when it detects an embedded WebView.
            settings.userAgentString = settings.userAgentString.replace("; wv", "")

            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    if (url != null && isYouTubeLanding(url)) {
                        CookieManager.getInstance().flush()
                        setResult(RESULT_OK)
                        finish()
                    }
                }
            }
        }

        setContentView(webView)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    setResult(RESULT_CANCELED)
                    finish()
                }
            }
        })

        webView.loadUrl(SIGN_IN_URL)
    }

    override fun onDestroy() {
        webView.destroy()
        super.onDestroy()
    }

    private fun isYouTubeLanding(url: String): Boolean =
        (url.startsWith("https://www.youtube.com/") || url.startsWith("https://m.youtube.com/")) &&
            !url.contains("accounts.google") &&
            !url.contains("/signin")

    companion object {
        private const val SIGN_IN_URL = "https://www.youtube.com/signin?next=/"
    }
}
