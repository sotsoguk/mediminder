package uk.sotsog.medireminder.wear

import android.content.Context
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import uk.sotsog.medireminder.shared.WearIntakeAction
import uk.sotsog.medireminder.shared.WearSnoozeAction
import uk.sotsog.medireminder.shared.WearSyncPaths

class WearPhoneClient(private val context: Context) {

  private val json = Json { ignoreUnknownKeys = true }
  private val store = WearSnapshotStore(context)

  suspend fun confirmReminderIntake(reminderId: Long, isEarly: Boolean = false): Boolean {
    store.markReminderTakenOptimistically(reminderId)
    val payload = json.encodeToString(
      WearIntakeAction(
        reminderId = reminderId,
        medicationId = null,
        takenAtMillis = System.currentTimeMillis(),
        isEarly = isEarly
      )
    )
    return sendMessageToAllNodes(WearSyncPaths.MSG_CONFIRM_INTAKE, payload.toByteArray(Charsets.UTF_8))
  }

  suspend fun confirmMedicationIntake(
    medicationId: Long,
    reminderId: Long? = null,
    isEarly: Boolean = false
  ): Boolean {
    store.markMedicationTakenOptimistically(medicationId, reminderId)
    val payload = json.encodeToString(
      WearIntakeAction(
        reminderId = reminderId,
        medicationId = medicationId,
        takenAtMillis = System.currentTimeMillis(),
        isEarly = isEarly
      )
    )
    return sendMessageToAllNodes(WearSyncPaths.MSG_CONFIRM_INTAKE, payload.toByteArray(Charsets.UTF_8))
  }

  suspend fun snoozeReminder(reminderId: Long, minutes: Int = 15): Boolean {
    val payload = json.encodeToString(WearSnoozeAction(reminderId, minutes))
    return sendMessageToAllNodes(WearSyncPaths.MSG_SNOOZE_REMINDER, payload.toByteArray(Charsets.UTF_8))
  }

  suspend fun requestSyncFromPhone(): Boolean {
    return sendMessageToAllNodes(WearSyncPaths.MSG_REQUEST_SYNC, ByteArray(0))
  }

  private suspend fun sendMessageToAllNodes(path: String, data: ByteArray): Boolean {
    return runCatching {
      val nodes = Wearable.getNodeClient(context).connectedNodes.await()
      if (nodes.isEmpty()) return false
      val client = Wearable.getMessageClient(context)
      nodes.forEach { node ->
        client.sendMessage(node.id, path, data).await()
      }
      true
    }.getOrDefault(false)
  }
}
