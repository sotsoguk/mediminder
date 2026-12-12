package uk.sotsog.medireminder.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object BiometricLockManager {

  private const val AUTHENTICATORS =
    BiometricManager.Authenticators.BIOMETRIC_STRONG or
      BiometricManager.Authenticators.BIOMETRIC_WEAK or
      BiometricManager.Authenticators.DEVICE_CREDENTIAL

  fun canAuthenticate(context: Context): Boolean {
    val result = BiometricManager.from(context).canAuthenticate(AUTHENTICATORS)
    return result == BiometricManager.BIOMETRIC_SUCCESS
  }

  fun authenticate(
    activity: FragmentActivity,
    title: String = "MediMinder entsperren",
    subtitle: String = "Mit Fingerabdruck, Gesicht oder Geräte-PIN bestätigen",
    onSuccess: () -> Unit,
    onFailure: (String) -> Unit = {}
  ) {
    val executor = ContextCompat.getMainExecutor(activity)
    val prompt = BiometricPrompt(
      activity,
      executor,
      object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
          onSuccess()
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
          onFailure(errString.toString())
        }

        override fun onAuthenticationFailed() {
          onFailure("Authentifizierung fehlgeschlagen")
        }
      }
    )

    val info = BiometricPrompt.PromptInfo.Builder()
      .setTitle(title)
      .setSubtitle(subtitle)
      .setAllowedAuthenticators(AUTHENTICATORS)
      .build()

    prompt.authenticate(info)
  }
}
