package de.beamertimer

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import android.content.Intent
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

class MainActivity : Activity() {

    private val requestCode = 1001
    private var selectedMinutes = 60

    private val permissionListener =
        Shizuku.OnRequestPermissionResultListener { code, result ->
            if (code == requestCode &&
                result == PackageManager.PERMISSION_GRANTED) {
                startTimer()
            } else {
                Toast.makeText(this, "Shizuku-Berechtigung fehlt", Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Shizuku.addRequestPermissionResultListener(permissionListener)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 24, 28, 24)
        }

        val title = TextView(this).apply {
            text = "Beamer Timer"
            textSize = 30f
            gravity = Gravity.CENTER
        }
        layout.addView(title)

        val info = TextView(this).apply {
            text = "Wie lange möchtest du noch schauen?"
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 16)
        }
        layout.addView(info)

        val presets = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        listOf(30, 60, 90, 120, 180).forEach { minutes ->
            val button = Button(this).apply {
                text = if (minutes < 60) "${minutes}m"
                else "${minutes / 60}h"
                setOnClickListener {
                    selectedMinutes = minutes
                    Toast.makeText(
                        this@MainActivity,
                        "Timer: $text",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            presets.addView(button)
        }
        layout.addView(presets)

        val hours = EditText(this).apply {
            hint = "Stunden"
            inputType = 2
            gravity = Gravity.CENTER
        }
        val minutes = EditText(this).apply {
            hint = "Minuten"
            inputType = 2
            gravity = Gravity.CENTER
        }

        layout.addView(hours)
        layout.addView(minutes)

        val customButton = Button(this).apply {
            text = "Eigene Zeit übernehmen"
            setOnClickListener {
                val h = hours.text.toString().toIntOrNull() ?: 0
                val m = minutes.text.toString().toIntOrNull() ?: 0
                if (h * 60 + m > 0) {
                    selectedMinutes = h * 60 + m
                    Toast.makeText(
                        this@MainActivity,
                        "Eigene Zeit übernommen",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        this@MainActivity,
                        "Bitte eine gültige Zeit eingeben",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
        layout.addView(customButton)

        val start = Button(this).apply {
            text = "TIMER STARTEN"
            textSize = 20f
            setOnClickListener { checkShizuku() }
        }
        layout.addView(start)

        setContentView(layout)
    }

    private fun checkShizuku() {
        if (!Shizuku.pingBinder()) {
            Toast.makeText(this, "Bitte zuerst Shizuku starten", Toast.LENGTH_LONG).show()
            return
        }

        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            startTimer()
        } else {
            Shizuku.requestPermission(requestCode)
        }
    }

    private fun startTimer() {
        val intent = Intent(this, TimerService::class.java).apply {
            putExtra("duration", selectedMinutes * 60)
        }
        startService(intent)
        Toast.makeText(this, "Timer gestartet", Toast.LENGTH_LONG).show()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        super.onDestroy()
    }
}
