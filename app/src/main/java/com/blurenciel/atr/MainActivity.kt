package com.blurenciel.atr

import android.content.res.ColorStateList
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketException
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private lateinit var fabModeToggle: FloatingActionButton
    private lateinit var tvBattery: TextView

    private val overlayHandler = Handler(Looper.getMainLooper())
    private val overlayFadeRunnable = Runnable {
        tvBattery.animate().alpha(0.5f).setDuration(300).start()
    }

    private var currentModeIsFpv = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                )
        setContentView(R.layout.activity_main)

        tvBattery = findViewById(R.id.tvBattery)
        tvBattery.alpha = 0.5f
        tvBattery.setOnClickListener { showOverlayOpaqueTemporarily() }

        fabModeToggle = findViewById(R.id.fabModeToggle)
        updateFabAppearance()
        fabModeToggle.setOnClickListener {
            currentModeIsFpv = !currentModeIsFpv
            updateFabAppearance()
        }

        sendTelloCommand("command")
        sendTelloCommand("streamon")
    }

    override fun onDestroy() {
        super.onDestroy()
        sendTelloCommand("streamoff")
    }

    private fun showOverlayOpaqueTemporarily() {
        overlayHandler.removeCallbacks(overlayFadeRunnable)
        tvBattery.animate().alpha(1f).setDuration(150).withEndAction {
            overlayHandler.postDelayed(overlayFadeRunnable, 3000)
        }.start()
    }

    private fun updateFabAppearance() {
        val tintColor = if (currentModeIsFpv) {
            ContextCompat.getColor(this, R.color.mode_fpv_red)
        } else {
            ContextCompat.getColor(this, R.color.mode_normal_green)
        }
        ViewCompat.setBackgroundTintList(
            fabModeToggle,
            ColorStateList.valueOf(tintColor)
        )
    }

    private fun sendTelloCommand(cmd: String) {
        thread {
            try {
                val socket = DatagramSocket()
                val data = cmd.toByteArray()
                val packet = DatagramPacket(
                    data,
                    data.size,
                    InetAddress.getByName("192.168.10.1"),
                    8889
                )
                socket.send(packet)
                socket.close()
            } catch (e: SocketException) {
                e.printStackTrace()
            }
        }
    }
}