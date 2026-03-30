package dev.mtyrala.rotkaeppchen

import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import android.view.View
import android.webkit.CookieManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.mtyrala.rotkaeppchen.data.WhitelistRepository
import kotlinx.coroutines.launch
import java.io.File

class ParentConfigActivity : AppCompatActivity() {

    private val repo by lazy { WhitelistRepository(this) }
    private val prefs by lazy { getSharedPreferences("config", Context.MODE_PRIVATE) }

    private lateinit var btnSignIn: Button
    private lateinit var layoutSignedIn: LinearLayout
    private lateinit var tvAccount: TextView
    private lateinit var btnSignOut: Button
    private lateinit var recyclerView: RecyclerView

    private val signInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            prefs.edit().putBoolean(KEY_SIGNED_IN, true).apply()
            refreshSignInUi()
        }
    }

    private val importLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        lifecycleScope.launch {
            val json = contentResolver.openInputStream(uri)
                ?.bufferedReader()?.readText()
            if (json == null) {
                toast("Could not read file")
                return@launch
            }
            runCatching { repo.mergeFromJson(json) }
                .onSuccess {
                    toast("Imported successfully")
                    refreshList()
                }
                .onFailure { toast("Invalid whitelist file") }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_parent_config)

        recyclerView = findViewById(R.id.recycler_whitelist)
        recyclerView.layoutManager = LinearLayoutManager(this)

        btnSignIn = findViewById(R.id.btn_sign_in)
        layoutSignedIn = findViewById(R.id.layout_signed_in)
        tvAccount = findViewById(R.id.tv_account)
        btnSignOut = findViewById(R.id.btn_sign_out)

        btnSignIn.setOnClickListener {
            signInLauncher.launch(Intent(this, WebSignInActivity::class.java))
        }
        btnSignOut.setOnClickListener { signOut() }
        findViewById<Button>(R.id.btn_hand_to_child).setOnClickListener { handToChild() }
        findViewById<Button>(R.id.btn_export).setOnClickListener { exportWhitelist() }
        findViewById<Button>(R.id.btn_import).setOnClickListener {
            importLauncher.launch("application/json")
        }
        findViewById<Button>(R.id.btn_clear_all).setOnClickListener { confirmClearAll() }

        refreshSignInUi()
        refreshList()
    }

    // ── Sign-in / Sign-out ───────────────────────────────────────────────────

    private fun signOut() {
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        prefs.edit().remove(KEY_SIGNED_IN).apply()
        refreshSignInUi()
    }

    private fun refreshSignInUi() {
        val signedIn = prefs.getBoolean(KEY_SIGNED_IN, false)
        btnSignIn.visibility = if (signedIn) View.GONE else View.VISIBLE
        layoutSignedIn.visibility = if (signedIn) View.VISIBLE else View.GONE
    }

    // ── Export / Import ──────────────────────────────────────────────────────

    private fun exportWhitelist() {
        lifecycleScope.launch {
            val entries = repo.getAll()
            if (entries.isEmpty()) {
                toast("Nothing to export")
                return@launch
            }
            val json = repo.toJson(entries)
            val file = File(cacheDir, "rotkaeppchen_whitelist.json")
            file.writeText(json)
            val uri = FileProvider.getUriForFile(
                this@ParentConfigActivity,
                "${packageName}.fileprovider",
                file,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Export whitelist"))
        }
    }

    // ── Clear all ─────────────────────────────────────────────────────────────

    private fun confirmClearAll() {
        MaterialAlertDialogBuilder(this)
            .setMessage(R.string.clear_all_confirm)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                lifecycleScope.launch {
                    repo.clearAll()
                    refreshList()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    // ── Whitelist ─────────────────────────────────────────────────────────────

    private fun refreshList() {
        lifecycleScope.launch {
            val videos = repo.getAll()
            recyclerView.adapter = WhitelistAdapter(videos) { videoId ->
                lifecycleScope.launch {
                    repo.remove(videoId)
                    refreshList()
                }
            }
        }
    }

    // ── Hand to child ─────────────────────────────────────────────────────────

    private fun handToChild() {
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            },
        )
    }

    private fun toast(msg: String) =
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    companion object {
        private const val KEY_SIGNED_IN = "is_signed_in"
    }
}
