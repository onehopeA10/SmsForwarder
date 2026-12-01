package cn.ppps.forwarder.utils

import android.content.Context
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.google.gson.Gson
import cn.ppps.forwarder.entity.MsgInfo
import cn.ppps.forwarder.workers.SendWorker

object SmsForwardDispatcher {

    private const val DEDUP_WINDOW_MS = 30_000L
    private val recent = LinkedHashMap<String, Long>()
    private val lock = Any()

    fun enqueue(context: Context, msgInfo: MsgInfo): Boolean {
        if (SettingUtils.enablePureClientMode) return false
        if (!SettingUtils.enableSms) return false
        if (msgInfo.from.isBlank() && msgInfo.content.isBlank()) return false

        val key = msgInfo.from.trim() + "\n" + msgInfo.content.trim()
        val now = System.currentTimeMillis()
        synchronized(lock) {
            val iterator = recent.entries.iterator()
            while (iterator.hasNext()) {
                if (now - iterator.next().value > DEDUP_WINDOW_MS) iterator.remove()
            }
            if (recent.containsKey(key)) return false
            recent[key] = now
        }

        val request = OneTimeWorkRequestBuilder<SendWorker>().setInputData(
            workDataOf(Worker.SEND_MSG_INFO to Gson().toJson(msgInfo))
        ).build()
        WorkManager.getInstance(context).enqueue(request)
        return true
    }
}
