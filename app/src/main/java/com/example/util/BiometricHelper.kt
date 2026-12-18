package com.example.util

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object BiometricHelper {
  private const val AUTHENTICATORS =
    BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK

  fun isAvailable(context: Context): Boolean {
    return try {
      BiometricManager.from(context).canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS
    } catch (_: Throwable) {
      false
    }
  }

  fun authenticate(
    activity: FragmentActivity,
    onSuccess: () -> Unit,
    onFallbackPin: () -> Unit,
    onError: (String) -> Unit,
  ) {
    val executor = ContextCompat.getMainExecutor(activity)
    val callback = object : BiometricPrompt.AuthenticationCallback() {
      override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
        super.onAuthenticationSucceeded(result)
        onSuccess()
      }

      override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
        super.onAuthenticationError(errorCode, errString)
        if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
          errorCode == BiometricPrompt.ERROR_USER_CANCELED
        ) {
          onFallbackPin()
        } else {
          onError(errString.toString())
        }
      }
    }

    val prompt = BiometricPrompt(activity, executor, callback)
    val info = BiometricPrompt.PromptInfo.Builder()
      .setTitle("Buka Dompetku")
      .setSubtitle("Gunakan sidik jari atau biometrik perangkat")
      .setNegativeButtonText("Gunakan PIN")
      .setAllowedAuthenticators(AUTHENTICATORS)
      .setConfirmationRequired(false)
      .build()

    prompt.authenticate(info)
  }
}
