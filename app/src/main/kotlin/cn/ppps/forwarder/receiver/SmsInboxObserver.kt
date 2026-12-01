package cn.ppps.forwarder.receiver

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import cn.ppps.forwarder.App
import cn.ppps.forwarder.entity.MsgInfo
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.PhoneUtils
import cn.ppps.forwarder.utils.SettingUtils
import cn.ppps.forwarder.utils.SmsForwardDispatcher
import java.util.Date

class SmsInboxObserver(private val context: Context) : ContentObserver(Handler(Looper.getMainLooper())) {

    private val TAG: String = SmsInboxObserver::class.java.simpleName

    override fun onChange(selfChange: Boolean) {
        onChange(selfChange, null)
    }

    override fun onChange(selfChange: Boolean, uri: Uri?) {
        if (SettingUtils.enablePureClientMode || !SettingUtils.enableSms) return
        try {
            val cursor = context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                arrayOf(
                    Telephony.Sms.ADDRESS,
                    Telephony.Sms.BODY,
                    Telephony.Sms.DATE,
                    Telephony.Sms.SUBSCRIPTION_ID
                ),
                null,
                null,
                Telephony.Sms.DATE + " DESC LIMIT 1"
            ) ?: return

            cursor.use {
                if (!it.moveToFirst()) return
                val from = it.getString(0) ?: ""
                val body = it.getString(1) ?: ""
                val date = it.getLong(2)
                val subscription = if (it.isNull(3)) -1 else it.getInt(3)
                if (System.currentTimeMillis() - date > 60_000L) return

                var simSlot = -1
                if (SettingUtils.subidSim1 > 0 || SettingUtils.subidSim2 > 0) {
                    simSlot = if (subscription == SettingUtils.subidSim1) 0 else if (subscription == SettingUtils.subidSim2) 1 else -1
                } else {
                    if (App.SimInfoList.isEmpty()) {
                        App.SimInfoList = PhoneUtils.getSimMultiInfo()
                    }
                    for (simInfo in App.SimInfoList.values) {
                        if (simInfo.mSubscriptionId == subscription) {
                            simSlot = simInfo.mSimSlotIndex
                            break
                        }
                    }
                }
                val simInfo = when (simSlot) {
                    0 -> "SIM1_" + SettingUtils.extraSim1
                    1 -> "SIM2_" + SettingUtils.extraSim2
                    else -> ""
                }
                val msgInfo = MsgInfo("sms", from, body, Date(date), simInfo, simSlot, subscription)
                Log.d(TAG, "inbox sms = $msgInfo")
                SmsForwardDispatcher.enqueue(context, msgInfo)
            }
        } catch (e: Exception) {
            Log.e(TAG, "inbox observe failed: ${e.message}")
        }
    }

    companion object {
        @Volatile
        private var instance: SmsInboxObserver? = null

        fun register(context: Context) {
            if (instance != null) return
            synchronized(this) {
                if (instance != null) return
                val observer = SmsInboxObserver(context.applicationContext)
                context.applicationContext.contentResolver.registerContentObserver(
                    Telephony.Sms.Inbox.CONTENT_URI,
                    true,
                    observer
                )
                instance = observer
                Log.d("SmsInboxObserver", "registered")
            }
        }
    }
}
