package com.example.hideappsguide

import android.content.Context
import android.os.Build
import com.example.data.local.PrivateAppEntity
import com.example.security.AppHideManager
import com.example.security.AppLockerHelper
import com.example.security.DevicePrivacyReport

/**
 * Identificadores internos oficiales del módulo hide_apps_guide.
 */
object HideAppsGuideIds {
    const val SCREEN_GUIDE = "hide_apps_guide"
    const val HEADER = "hide_apps_guide_header"
    const val DIALOG_HOW_TO_HIDE = "hide_apps_dialog_how_to_hide"
    const val HOW_IT_WORKS = "hide_apps_how_it_works"
    const val ADD_HIDDEN = "hide_apps_add_hidden"
    const val HIDE_SUCCESS = "hide_apps_hide_success"
}

enum class GuideStepAction {
    OPEN_ADD_APP,
    OPEN_PERMISSIONS_WIZARD,
    OPEN_HOW_TO_HIDE_DIALOG,
    OPEN_PRIVATE_SPACE_OR_SECURITY,
    SCROLL_TO_APPS_LIST
}

data class HideAppsGuideStep(
    val stepNumber: Int,
    val title: String,
    val summary: String,
    val detail: String,
    val actionLabel: String,
    val actionType: GuideStepAction
)

data class DeviceCompatibilitySnapshot(
    val report: DevicePrivacyReport,
    val hasUsageStatsPermission: Boolean,
    val hasOverlayPermission: Boolean,
    val supportsBiometric: Boolean,
    val isAndroid10OrHigher: Boolean,
    val isAndroid14OrHigher: Boolean,
    val manufacturerAdvice: String
) {
    val hasAllAppLockPermissions: Boolean
        get() = hasUsageStatsPermission && hasOverlayPermission

    companion object {
        fun collect(
            context: Context,
            appHideManager: AppHideManager,
            biometricSupported: Boolean
        ): DeviceCompatibilitySnapshot {
            val report = appHideManager.getDevicePrivacyReport()
            val advice = when {
                report.isSamsungDevice ->
                    "Samsung detectado (One UI / Android ${report.androidRelease}): compatible con bloqueo por contraseña desde el inicio y con Carpeta Segura de Knox para ocultar iconos del lanzador."
                report.supportsNativeAndroidPrivateSpace ->
                    "${report.manufacturer} con Android ${report.androidRelease}: compatible con bloqueo por contraseña desde el inicio y con el Espacio privado nativo de Android."
                report.systemHideCapabilities.isProfileOwner ->
                    "Perfil de trabajo activo en ${report.manufacturer}: puede gestionar la visibilidad dentro del perfil administrado."
                else ->
                    "${report.manufacturer} (Android ${report.androidRelease}): Android estándar restringe ocultar apps externas sin perfil de trabajo o propietario de dispositivo; puedes protegerlas con contraseña/biometría, Web Apps aisladas o perfil privado del sistema."
            }
            return DeviceCompatibilitySnapshot(
                report = report,
                hasUsageStatsPermission = AppLockerHelper.hasUsageStatsPermission(context),
                hasOverlayPermission = AppLockerHelper.hasOverlayPermission(context),
                supportsBiometric = biometricSupported,
                isAndroid10OrHigher = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q,
                isAndroid14OrHigher = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
                manufacturerAdvice = advice
            )
        }
    }
}

sealed interface PendingAuthorizationAction {
    val app: PrivateAppEntity

    data class EnablePasswordLock(override val app: PrivateAppEntity) : PendingAuthorizationAction
    data class AttemptSystemHide(override val app: PrivateAppEntity) : PendingAuthorizationAction
    data class RegisterOnly(override val app: PrivateAppEntity) : PendingAuthorizationAction
    data class RestoreAndRemove(override val app: PrivateAppEntity) : PendingAuthorizationAction
}

object HideAppsGuideContent {
    fun buildGuideSteps(snapshot: DeviceCompatibilitySnapshot): List<HideAppsGuideStep> {
        val androidVer = snapshot.report.androidRelease
        return listOf(
            HideAppsGuideStep(
                stepNumber = 1,
                title = "Cómo seleccionar una aplicación",
                summary = "Elige cualquier app instalada o crea una Web App aislada.",
                detail = "Toca \"Agregar aplicación\", selecciona una app instalada del teléfono o una Web App privada. Android registra únicamente las apps que autorices sin modificar ni desinstalar ninguna otra aplicación.",
                actionLabel = "Agregar aplicación",
                actionType = GuideStepAction.OPEN_ADD_APP
            ),
            HideAppsGuideStep(
                stepNumber = 2,
                title = "Cómo conceder los permisos necesarios",
                summary = "Autoriza Acceso de uso y Mostrar sobre otras apps.",
                detail = if (snapshot.hasAllAppLockPermissions) {
                    "Tus permisos de sistema ya están concedidos en Android $androidVer. Si instalaste mediante APK en Android 13+, recuerda que \"Permitir ajustes restringidos\" desde Info de la app desbloquea el interruptor."
                } else {
                    "Para proteger apps al abrirse desde la pantalla principal en Android $androidVer, concede Acceso de uso y Mostrar sobre otras apps (en Android 13/14+ habilita primero \"Permitir ajustes restringidos\" desde Info de la app)."
                },
                actionLabel = if (snapshot.hasAllAppLockPermissions) "Ver estado de permisos" else "Conceder permisos",
                actionType = GuideStepAction.OPEN_PERMISSIONS_WIZARD
            ),
            HideAppsGuideStep(
                stepNumber = 3,
                title = "Cómo activar la protección",
                summary = "Configura contraseña numérica, biometría y bloqueo automático.",
                detail = "Activa una contraseña o PIN numérico (almacenado con hash PBKDF2 y cifrado AES-256 sin texto plano), habilita huella digital si tu equipo la admite y revisa las alternativas reales de ocultación compatibles con tu fabricante.",
                actionLabel = "Ver cómo ocultar y proteger",
                actionType = GuideStepAction.OPEN_HOW_TO_HIDE_DIALOG
            ),
            HideAppsGuideStep(
                stepNumber = 4,
                title = "Cómo acceder al espacio privado",
                summary = "Ingresa tu PIN numérico en la calculadora o usa tu huella.",
                detail = if (snapshot.report.supportsNativeAndroidPrivateSpace) {
                    "Dentro de Calculator escribe tu PIN en la calculadora y pulsa \"=\" para abrir tu espacio privado. Además, Android $androidVer incluye Espacio privado nativo en Ajustes de seguridad."
                } else {
                    "Escribe tu PIN numérico en la calculadora y presiona \"=\", o confirma con biometría. Al salir o apagar la pantalla el bloqueo automático vuelve a proteger tus apps."
                },
                actionLabel = "Opciones nativas de seguridad",
                actionType = GuideStepAction.OPEN_PRIVATE_SPACE_OR_SECURITY
            ),
            HideAppsGuideStep(
                stepNumber = 5,
                title = "Cómo restaurar una aplicación",
                summary = "Revierte la protección o quita la app con tu autorización.",
                detail = "En la lista de Aplicaciones privadas pulsa \"Administrar\" junto a la aplicación. Antes de cambiar permisos, quitar el bloqueo o restaurar su visibilidad, la app solicitará tu confirmación explícita.",
                actionLabel = "Ir a Aplicaciones privadas",
                actionType = GuideStepAction.SCROLL_TO_APPS_LIST
            )
        )
    }
}
