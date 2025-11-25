package com.blurenciel.atr

import android.content.Context
import android.content.Intent
import android.hardware.input.InputManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.InputDevice
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

class SettingsActivity : AppCompatActivity() {

    private lateinit var btnConnectWifi: MaterialButton
    private lateinit var btnStart: MaterialButton
    private lateinit var tvTelloName: TextView

    private lateinit var inputManager: InputManager
    private var gamepadConnected = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        btnConnectWifi = findViewById(R.id.btnConnectWifi)
        btnStart = findViewById(R.id.btnStart)
        tvTelloName = findViewById(R.id.tvTelloName)

        btnConnectWifi.setOnClickListener { openWifiSettings() }

        btnStart.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
        }

        inputManager = getSystemService(Context.INPUT_SERVICE) as InputManager
        inputManager.registerInputDeviceListener(object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) {
                checkGamepad()
            }

            override fun onInputDeviceChanged(deviceId: Int) {
                checkGamepad()
            }

            override fun onInputDeviceRemoved(deviceId: Int) {
                checkGamepad()
            }
        }, null)

        // Initially grey out start button
        btnStart.isEnabled = false
        btnStart.alpha = 0.5f
    }

    override fun onResume() {
        super.onResume()
        checkTelloConnection()
        checkGamepad()
    }

    private fun openWifiSettings() {
        startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
    }

    private fun checkTelloConnection() {
        val ssid = getCurrentSsid()
        if (ssid != null && ssid.startsWith("TELLO")) {
            tvTelloName.visibility = View.VISIBLE
            tvTelloName.text = "Connected: $ssid"
            Toast.makeText(this, "Connected to $ssid!", Toast.LENGTH_SHORT).show()
        } else {
            tvTelloName.visibility = View.GONE
            Toast.makeText(this, "Please connect to a Tello Wi‑Fi network", Toast.LENGTH_SHORT).show()
        }
        // Disable start if Tello not connected
        updateStartButtonState()
    }

    private fun getCurrentSsid(): String? {
        if (Build.FINGERPRINT.contains("generic")) return "Tello_Emulator"

        val connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val isWifiConnected = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val network = connectivityManager.activeNetwork ?: return null
            val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return null
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        } else true

        if (!isWifiConnected) return null

        val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        var ssid = wifiManager.connectionInfo?.ssid ?: return null
        if (ssid.startsWith("\"") && ssid.endsWith("\"")) ssid = ssid.substring(1, ssid.length - 1)
        return ssid
    }

    private fun checkGamepad() {
        gamepadConnected = false
        val deviceIds = inputManager.inputDeviceIds
        for (id in deviceIds) {
            val device = inputManager.getInputDevice(id)
            if (device != null && isGamepad(device)) {
                gamepadConnected = true
                break
            }
        }
        updateStartButtonState()
    }

    private fun isGamepad(device: InputDevice): Boolean {
        val sources = device.sources
        return ((sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
                || (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK)
    }

    private fun updateStartButtonState() {
        val ssid = getCurrentSsid()
        val telloConnected = ssid != null && ssid.startsWith("TELLO")

        if (telloConnected && gamepadConnected) {
            btnStart.isEnabled = true
            btnStart.alpha = 1.0f
        } else {
            btnStart.isEnabled = false
            btnStart.alpha = 0.5f
        }
    }
}
