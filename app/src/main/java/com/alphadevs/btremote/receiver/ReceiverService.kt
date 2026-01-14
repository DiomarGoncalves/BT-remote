package com.alphadevs.btremote.receiver
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.view.KeyEvent
import androidx.core.app.NotificationCompat
import com.alphadevs.btremote.R
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.UUID
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket

/**
 * Receptor (para rodar na multimídia):
 * - Fica aguardando conexão Bluetooth RFCOMM (SPP) usando um UUID fixo
 * - Recebe comandos em texto (uma linha por comando) e executa ações:
 *   VOL_UP, VOL_DOWN, PLAY_PAUSE, NEXT, PREV, SEEK_FWD, SEEK_BACK
 */
class ReceiverService : Service() {

    companion object {
        // UUID fixo: deve ser o mesmo no transmissor
        val APP_UUID: UUID = UUID.fromString("6f1baf0a-3b66-4d2c-9b9f-5f0d0b5f1a01")
        private const val CHANNEL_ID = "btremote_receiver"
        private const val NOTIF_ID = 1
    }

    private var server: BluetoothServerSocket? = null
    private var acceptThread: Thread? = null

    override fun onCreate() {
        super.onCreate()
        startForeground(NOTIF_ID, buildNotif(getString(R.string.receiver_running)))
        startAcceptLoop()
    }

    override fun onDestroy() {
        acceptThread?.interrupt()
        try { server?.close() } catch (_: Exception) {}
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotif(text: String): Notification {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "BT Remote Receiver",
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(ch)
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_foreground)
            .setContentTitle("BT Remote")
            .setContentText(text)
            .setOngoing(true)
            .build()
    }

    private fun startAcceptLoop() {
        val adapter = BluetoothAdapter.getDefaultAdapter() ?: return

        acceptThread = Thread {
            try {
                server = adapter.listenUsingRfcommWithServiceRecord("BTRemote", APP_UUID)
                while (!Thread.currentThread().isInterrupted) {
                    val socket = server?.accept() ?: continue
                    handleClient(socket)
                }
            } catch (_: Exception) {
                // ignore
            }
        }.apply { start() }
    }

    private fun handleClient(socket: BluetoothSocket) {
        Thread {
            try {
                val reader = BufferedReader(InputStreamReader(socket.inputStream))
                var line: String?
                while (true) {
                    line = reader.readLine() ?: break
                    onCommand(line.trim())
                }
            } catch (_: Exception) {
                // ignore
            } finally {
                try { socket.close() } catch (_: Exception) {}
            }
        }.start()
    }

    private fun onCommand(cmd: String) {
        when (cmd) {
            "VOL_UP" -> volumeUp()
            "VOL_DOWN" -> volumeDown()
            "PLAY_PAUSE" -> mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            "NEXT" -> mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
            "PREV" -> mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            "SEEK_FWD" -> mediaKey(KeyEvent.KEYCODE_MEDIA_FAST_FORWARD)
            "SEEK_BACK" -> mediaKey(KeyEvent.KEYCODE_MEDIA_REWIND)
        }
    }

    private fun audio(): AudioManager =
        getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private fun volumeUp() {
        audio().adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_RAISE,
            AudioManager.FLAG_SHOW_UI
        )
    }

    private fun volumeDown() {
        audio().adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_LOWER,
            AudioManager.FLAG_SHOW_UI
        )
    }

    private fun mediaKey(keyCode: Int) {
        val now = System.currentTimeMillis()
        val down = KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0)
        val up = KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0)
        audio().dispatchMediaKeyEvent(down)
        audio().dispatchMediaKeyEvent(up)
    }
}
