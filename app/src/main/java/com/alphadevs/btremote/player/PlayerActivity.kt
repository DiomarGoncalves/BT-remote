package com.alphadevs.btremote.player
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.documentfile.provider.DocumentFile
import androidx.preference.PreferenceManager
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.alphadevs.btremote.databinding.ActivityPlayerBinding

class PlayerActivity : AppCompatActivity() {

    private lateinit var b: ActivityPlayerBinding
    private var player: ExoPlayer? = null

    private val prefs by lazy { PreferenceManager.getDefaultSharedPreferences(this) }
    private val KEY_FOLDER_URI = "player_folder_uri"

    private var tracks: List<Track> = emptyList()
    private var currentIndex: Int = -1

    private val pickFolderLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data ?: return@registerForActivityResult
        val uri = data.data ?: return@registerForActivityResult

        val flags = data.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        contentResolver.takePersistableUriPermission(uri, flags)

        prefs.edit().putString(KEY_FOLDER_URI, uri.toString()).apply()
        loadFromFolder(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityPlayerBinding.inflate(layoutInflater)
        setContentView(b.root)

        player = ExoPlayer.Builder(this).build()

        b.btnPickFolder.setOnClickListener { openFolderPicker() }

        b.btnPlayPause.setOnClickListener {
            val p = player ?: return@setOnClickListener
            if (p.isPlaying) p.pause() else p.play()
        }
        b.btnNext.setOnClickListener { playIndex(currentIndex + 1) }
        b.btnPrev.setOnClickListener { playIndex(currentIndex - 1) }

        b.btnSeekFwd.setOnClickListener { seekBy(10_000) }
        b.btnSeekBack.setOnClickListener { seekBy(-10_000) }

        prefs.getString(KEY_FOLDER_URI, null)?.let {
            runCatching { loadFromFolder(Uri.parse(it)) }
        }
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }

    private fun openFolderPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        pickFolderLauncher.launch(intent)
    }

    private fun loadFromFolder(folderUri: Uri) {
        b.txtFolder.text = folderUri.toString()

        val folder = DocumentFile.fromTreeUri(this, folderUri)
        if (folder == null || !folder.isDirectory) {
            Toast.makeText(this, "Pasta inválida.", Toast.LENGTH_SHORT).show()
            return
        }

        val audioFiles = folder.listFiles()
            .filter { it.isFile && isAudio(it) }
            .sortedBy { it.name?.lowercase() ?: "" }

        tracks = audioFiles.map { Track(it.name ?: "Sem nome", it.uri) }

        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, tracks.map { it.name })
        b.listTracks.adapter = adapter
        b.listTracks.setOnItemClickListener { _, _, position, _ ->
            playIndex(position)
        }

        if (tracks.isEmpty()) {
            Toast.makeText(this, "Nenhuma música encontrada na pasta.", Toast.LENGTH_SHORT).show()
            b.txtTrack.text = "-"
        } else if (currentIndex == -1) {
            playIndex(0)
        }
    }

    private fun isAudio(file: DocumentFile): Boolean {
        val name = file.name?.lowercase() ?: return false
        return name.endsWith(".mp3") || name.endsWith(".wav") || name.endsWith(".m4a") ||
               name.endsWith(".aac") || name.endsWith(".ogg") || name.endsWith(".flac")
    }

    private fun playIndex(index: Int) {
        if (tracks.isEmpty()) return

        val safe = when {
            index < 0 -> 0
            index >= tracks.size -> tracks.size - 1
            else -> index
        }
        currentIndex = safe

        val t = tracks[safe]
        b.txtTrack.text = t.name

        val p = player ?: return
        p.setMediaItem(MediaItem.fromUri(t.uri))
        p.prepare()
        p.play()
    }

    private fun seekBy(deltaMs: Long) {
        val p = player ?: return
        val pos = p.currentPosition + deltaMs
        p.seekTo(pos.coerceAtLeast(0))
    }

    data class Track(val name: String, val uri: Uri)
}
