package app.offline.player

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.offline.player.ui.LocalMusicApp
import app.offline.player.ui.LocalMusicTheme
import app.offline.player.ui.PlayerViewModel
import app.offline.player.ui.ThemeCatalog

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val savedTheme = ThemeCatalog.spec((application as PlayerApp).graph.theme.read())
        window.decorView.setBackgroundColor(savedTheme.background)
        setContent {
            val viewModel: PlayerViewModel = viewModel()
            val themeId by viewModel.themeId.collectAsStateWithLifecycle()
            val picker = rememberLauncherForActivityResult(PersistableOpenTree()) { picked ->
                if (picked == null) return@rememberLauncherForActivityResult
                val readable = picked.flags and (
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                val take = if (readable != 0) readable else Intent.FLAG_GRANT_READ_URI_PERMISSION
                runCatching { contentResolver.takePersistableUriPermission(picked.uri, take) }
                viewModel.addFolder(picked.uri)
            }
            val notifications = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { }
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= 33) {
                    notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            LocalMusicTheme(themeId) {
                LocalMusicApp(viewModel = viewModel, onPickFolder = { picker.launch(null) })
            }
        }
    }
}

data class PickedTree(val uri: Uri, val flags: Int)

class PersistableOpenTree : ActivityResultContract<Uri?, PickedTree?>() {
    override fun createIntent(context: Context, input: Uri?): Intent {
        return Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PREFIX_URI_PERMISSION,
            )
            if (input != null) {
                putExtra(DocumentsContract.EXTRA_INITIAL_URI, input)
            }
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): PickedTree? {
        if (resultCode != Activity.RESULT_OK) return null
        val uri = intent?.data ?: return null
        return PickedTree(uri, intent.flags)
    }
}
