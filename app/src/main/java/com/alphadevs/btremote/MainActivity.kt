package com.alphadevs.btremote
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.ActivityCompat
import androidx.preference.PreferenceManager
import com.alphadevs.btremote.databinding.ActivityMainBinding
import com.alphadevs.btremote.player.PlayerActivity
import com.alphadevs.btremote.receiver.ReceiverService
import com.alphadevs.btremote.settings.SettingsActivity
import com.alphadevs.btremote.transmitter.TransmitterActivity

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        applySavedTheme()
        super.onCreate(savedInstanceState)

        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        requestBtPermissionsIfNeeded()

        b.btnReceiver.setOnClickListener {
            val intent = Intent(this, ReceiverService::class.java)
            startForegroundService(intent)
            Toast.makeText(this, "Receptor iniciado. Deixe este app aberto ou em segundo plano.", Toast.LENGTH_SHORT).show()
        }

        b.btnTransmitter.setOnClickListener {
            startActivity(Intent(this, TransmitterActivity::class.java))
        }

        b.btnPlayer.setOnClickListener {
            startActivity(Intent(this, PlayerActivity::class.java))
        }

        b.btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }

    private fun applySavedTheme() {
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        val dark = prefs.getBoolean(SettingsActivity.KEY_DARK_MODE, false)
        AppCompatDelegate.setDefaultNightMode(
            if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    private fun requestBtPermissionsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val perms = arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
            val missing = perms.any {
                ActivityCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
            }
            if (missing) {
                ActivityCompat.requestPermissions(this, perms, 100)
            }
        }
    }
}
