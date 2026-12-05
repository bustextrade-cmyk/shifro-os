package com.shifro.os.ui

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.shifro.os.R
import com.shifro.os.databinding.ActivityHomeBinding
import com.shifro.os.vpn.ShifroVpnService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Домашний экран «Шифро.ОС» — заранее под Android TV / X96Q.
 * Можно назначить лаунчером по умолчанию после установки APK.
 */
class HomeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityHomeBinding
    private val handler = Handler(Looper.getMainLooper())
    private val clockTick = object : Runnable {
        override fun run() {
            binding.homeClock.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            handler.postDelayed(this, 15_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tileVpn.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
        }
        binding.tileYoutube.setOnClickListener { openYoutube() }
        binding.tileApps.setOnClickListener { openAppDrawer() }
        binding.tileSettings.setOnClickListener {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    override fun onResume() {
        super.onResume()
        binding.tileVpnStatus.text = getString(
            if (ShifroVpnService.isRunning) R.string.status_on else R.string.status_off
        )
        handler.removeCallbacks(clockTick)
        clockTick.run()
    }

    override fun onPause() {
        handler.removeCallbacks(clockTick)
        super.onPause()
    }

    private fun openYoutube() {
        val yt = packageManager.getLaunchIntentForPackage("com.google.android.youtube.tv")
            ?: packageManager.getLaunchIntentForPackage("com.google.android.youtube")
            ?: packageManager.getLaunchIntentForPackage("com.teamsmart.videomanager.tv")
        if (yt != null) {
            startActivity(yt)
            return
        }
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com")))
        } catch (_: Exception) {
            Toast.makeText(this, R.string.toast_no_youtube, Toast.LENGTH_SHORT).show()
        }
    }

    private fun openAppDrawer() {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        Toast.makeText(
            this,
            getString(R.string.toast_apps_count, apps.size),
            Toast.LENGTH_SHORT
        ).show()
        // Открываем системный список приложений, если есть
        val leanback = Intent(Intent.ACTION_ALL_APPS)
        if (leanback.resolveActivity(packageManager) != null) {
            startActivity(leanback)
        }
    }
}
