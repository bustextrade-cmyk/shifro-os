package com.shifro.os.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.shifro.os.R
import com.shifro.os.databinding.ActivityMainBinding
import com.shifro.os.vpn.ShifroVpnService
import com.shifro.os.vpn.SubscriptionParser

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val prefs by lazy { getSharedPreferences("shifro", MODE_PRIVATE) }

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val on = intent?.getBooleanExtra(ShifroVpnService.EXTRA_ON, false) == true
            renderVpn(on)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.inputSub.setText(prefs.getString(KEY_SUB, "").orEmpty())
        refreshMeta()
        renderVpn(ShifroVpnService.isRunning)

        binding.btnSave.setOnClickListener { saveSub() }
        binding.btnVpn.setOnClickListener { toggleVpn() }
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter(ShifroVpnService.ACTION_STATE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(stateReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(stateReceiver, filter)
        }
    }

    override fun onStop() {
        unregisterReceiver(stateReceiver)
        super.onStop()
    }

    private fun saveSub(): Boolean {
        val raw = binding.inputSub.text?.toString().orEmpty()
        val profile = SubscriptionParser.parse(raw)
        if (profile == null) {
            Toast.makeText(this, "Нужна vless:// или https-подписка", Toast.LENGTH_SHORT).show()
            return false
        }
        prefs.edit().putString(KEY_SUB, profile.raw).apply()
        refreshMeta()
        Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show()
        return true
    }

    private fun refreshMeta() {
        val profile = SubscriptionParser.parse(binding.inputSub.text?.toString().orEmpty())
        binding.metaHost.text = if (profile != null) {
            "Узел: ${profile.host}:${profile.port} · ${profile.name}"
        } else {
            "Узел: —"
        }
    }

    private fun toggleVpn() {
        if (ShifroVpnService.isRunning) {
            startService(Intent(this, ShifroVpnService::class.java).setAction(ShifroVpnService.ACTION_STOP))
            renderVpn(false)
            return
        }
        if (!saveSub()) return
        val prep = VpnService.prepare(this)
        if (prep != null) {
            startActivityForResult(prep, REQ_VPN)
        } else {
            startVpn()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_VPN && resultCode == RESULT_OK) startVpn()
    }

    private fun startVpn() {
        val raw = prefs.getString(KEY_SUB, "").orEmpty()
        val intent = Intent(this, ShifroVpnService::class.java).putExtra(ShifroVpnService.EXTRA_SUB, raw)
        ContextCompat.startForegroundService(this, intent)
        renderVpn(true)
        Toast.makeText(this, "VPN: интерфейс поднят (движок — каркас)", Toast.LENGTH_LONG).show()
    }

    private fun renderVpn(on: Boolean) {
        binding.btnVpn.text = getString(if (on) R.string.disconnect else R.string.connect)
        binding.btnVpn.backgroundTintList = ContextCompat.getColorStateList(
            this, if (on) R.color.ok else R.color.accent
        )
        binding.pillStatus.text = getString(if (on) R.string.status_on else R.string.status_off)
        binding.pillStatus.setBackgroundResource(if (on) R.drawable.bg_pill_on else R.drawable.bg_pill)
        binding.pillStatus.setTextColor(
            ContextCompat.getColor(this, if (on) R.color.ok else R.color.muted)
        )
    }

    companion object {
        private const val KEY_SUB = "subscription"
        private const val REQ_VPN = 1001
    }
}
