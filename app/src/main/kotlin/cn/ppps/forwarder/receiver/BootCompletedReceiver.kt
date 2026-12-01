package cn.ppps.forwarder.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import cn.ppps.forwarder.service.ForegroundService
import cn.ppps.forwarder.service.HttpServerService
import cn.ppps.forwarder.service.LocationService
import cn.ppps.forwarder.utils.ACTION_START
import cn.ppps.forwarder.utils.ForegroundServiceCompat
import cn.ppps.forwarder.utils.HttpServerUtils
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.SettingUtils

@Suppress("PrivatePropertyName")
class BootCompletedReceiver : BroadcastReceiver() {

    private val TAG: String = BootCompletedReceiver::class.java.simpleName

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED && intent?.action != Intent.ACTION_LOCKED_BOOT_COMPLETED) return
        if (SettingUtils.enablePureClientMode) return

        try {
            Log.d(TAG, "开机启动前台服务")
            val foregroundServiceIntent = Intent(context, ForegroundService::class.java)
            foregroundServiceIntent.action = ACTION_START
            ForegroundServiceCompat.start(context, foregroundServiceIntent)

            if (HttpServerUtils.enableServerAutorun && (HttpServerUtils.safetyMeasures != 1 || HttpServerUtils.isSignKeyConfigured())) {
                context.startService(Intent(context, HttpServerService::class.java))
            }

            if (SettingUtils.enableLocation) {
                val locationServiceIntent = Intent(context, LocationService::class.java)
                locationServiceIntent.action = ACTION_START
                ForegroundServiceCompat.start(context, locationServiceIntent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(TAG, "开机启动失败:${e.message}")
        }
    }
}
