package uk.sotsog.medireminder.wearsync

import android.content.Context
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import uk.sotsog.medireminder.shared.WearReminderAlert
import uk.sotsog.medireminder.shared.WearSyncPaths
import uk.sotsog.medireminder.shared.WearSyncSnapshot

class PhoneWearSyncManager(private val context: Context) {

  private val json = Json { ignoreUnknownKeys = true }

  suspend fun pushSnapshot(snapshot: WearSyncSnapshot): Boolean {
    return runCatching {
      val payload = json.encodeToString(snapshot)
      val request = PutDataMapRequest.create(WearSyncPaths.DATA_SNAPSHOT_PATH).apply {
        dataMap.putString(WearSyncPaths.KEY_SNAPSHOT_JSON, payload)
        dataMap.putLong(WearSyncPaths.KEY_TIMESTAMP, System.currentTimeMillis())
      }.asPutDataRequest().setUrgent()

      Wearable.getDataClient(context).putDataItem(request).await()
      true
    }.getOrDefault(false)
  }

  suspend fun sendReminderAlert(alert: WearReminderAlert): Boolean {
    return runCatching {
      val nodes = Wearable.getNodeClient(context).connectedNodes.await()
      if (nodes.isEmpty()) return false
      val bytes = json.encodeToString(alert).toByteArray(Charsets.UTF_8)
      val messageClient = Wearable.getMessageClient(context)
      nodes.forEach { node ->
        messageClient.sendMessage(node.id, WearSyncPaths.MSG_TRIGGER_REMINDER, bytes).await()
      }
      true
    }.getOrDefault(false)
  }
}
