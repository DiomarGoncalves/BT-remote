package com.alphadevs.btremote.transmitter
import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.alphadevs.btremote.databinding.ActivityTransmitterBinding
import com.alphadevs.btremote.receiver.ReceiverService
import java.io.OutputStream

/**
 * Transmissor (para rodar no celular controle):
 * - Lista dispositivos pareados
 * - Conecta ao receptor (UUID fixo)
 * - Envia comandos em texto (uma linha por comando)
 */
class TransmitterActivity : AppCompatActivity() {

    private lateinit var b: ActivityTransmitterBinding
    private val btAdapter: BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()

    private var socket: BluetoothSocket? = null
    private var out: OutputStream? = null

    private var devices: List<BluetoothDevice> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTransmitterBinding.inflate(layoutInflater)
        setContentView(b.root)

        if (btAdapter == null) {
            Toast.makeText(this, "Bluetooth não disponível", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        loadPairedDevices()

        b.btnConnect.setOnClickListener { connectSelected() }

        // Volume
        b.btnVolUp.setOnClickListener { send("VOL_UP") }
        b.btnVolDown.setOnClickListener { send("VOL_DOWN") }

        // Seek
        b.btnSeekBack.setOnClickListener { send("SEEK_BACK") }
        b.btnSeekFwd.setOnClickListener { send("SEEK_FWD") }

        // Media
        b.btnPlayPause.setOnClickListener { send("PLAY_PAUSE") }
        b.btnNext.setOnClickListener { send("NEXT") }
        b.btnPrev.setOnClickListener { send("PREV") }
    }

    private fun loadPairedDevices() {
        if (!hasConnectPerm()) return

        val bonded = btAdapter!!.bondedDevices.toList()
        devices = bonded

        val names = bonded.map { "${it.name ?: "Sem nome"}\n${it.address}" }
        b.spDevices.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, names)
    }

    private fun connectSelected() {
        if (!hasConnectPerm()) return

        val idx = b.spDevices.selectedItemPosition
        if (idx !in devices.indices) return

        val device = devices[idx]
        b.txtStatus.text = "Status: conectando em ${device.name ?: device.address}..."

        try {
            socket?.close()
            socket = device.createRfcommSocketToServiceRecord(ReceiverService.APP_UUID)
            socket!!.connect()
            out = socket!!.outputStream

            b.txtStatus.text = "Status: conectado em ${device.name ?: device.address}"
            Toast.makeText(this, "Conectado!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            b.txtStatus.text = "Status: falha ao conectar"
            Toast.makeText(this, "Falha ao conectar: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun send(cmd: String) {
        try {
            out?.write((cmd + "\n").toByteArray())
            out?.flush()
        } catch (_: Exception) {
            Toast.makeText(this, "Não conectado", Toast.LENGTH_SHORT).show()
        }
    }

    private fun hasConnectPerm(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val ok = ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
            if (!ok) Toast.makeText(this, "Permita BLUETOOTH_CONNECT para listar/conectar.", Toast.LENGTH_SHORT).show()
            return ok
        }
        return true
    }

    override fun onDestroy() {
        try { socket?.close() } catch (_: Exception) {}
        super.onDestroy()
    }
}
