package cn.ppps.forwarder.utils

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.content.ContextCompat

object ForegroundServiceCompat {

    fun start(context: Context, intent: Intent) {
        ContextCompat.startForegroundService(context, intent)
    }

    fun startForeground(service: Service, id: Int, notification: Notification, serviceType: Int) {
        when {
            Build.VERSION.SDK_INT >= 34 -> service.startForeground(id, notification, serviceType)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                val type = if (serviceType == ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MANIFEST
                } else {
                    serviceType
                }
                service.startForeground(id, notification, type)
            }
            else -> service.startForeground(id, notification)
        }
    }
}
