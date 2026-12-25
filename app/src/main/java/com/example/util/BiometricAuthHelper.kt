package com.example.util

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

import com.example.i18n.AppI18n

object BiometricAuthHelper {

    private const val ALLOWED_AUTHENTICATORS =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

    fun canAuthenticate(context: Context): Int =
        BiometricManager.from(context).canAuthenticate(ALLOWED_AUTHENTICATORS)

    fun availabilityLabel(context: Context): String = when (canAuthenticate(context)) {
        BiometricManager.BIOMETRIC_SUCCESS ->
            AppI18n.get("Disponível neste dispositivo (Impressão digital / Rosto / PIN do aparelho)")
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
            AppI18n.get("Nenhuma biometria ou bloqueio de ecrã configurado nas Definições do Android.")
        BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
            AppI18n.get("Sensor biométrico temporariamente indisponível.")
        else ->
            AppI18n.get("Autenticação biométrica indisponível neste dispositivo.")
    }

    fun autenticarBiometria(
        context: Context,
        title: String = AppI18n.get("Autenticação Biométrica"),
        subtitle: String = AppI18n.get("Confirme a sua identidade para continuar"),
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val activity = context.findFragmentActivity()
        if (activity == null) {
            onError(AppI18n.get("Não foi possível iniciar o leitor biométrico neste ecrã."))
            return
        }

        val status = canAuthenticate(activity)
        if (status != BiometricManager.BIOMETRIC_SUCCESS) {
            onError(availabilityLabel(activity))
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    val msg = if (errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_CANCELED
                    ) {
                        AppI18n.get("Autenticação cancelada.")
                    } else {
                        errString.toString()
                    }
                    onError(msg)
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    // Prompt stays open for retry; no hard failure needed here
                }
            },
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(ALLOWED_AUTHENTICATORS)
            .build()

        prompt.authenticate(promptInfo)
    }

    private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
        is FragmentActivity -> this
        is ContextWrapper -> baseContext.findFragmentActivity()
        else -> null
    }
}
