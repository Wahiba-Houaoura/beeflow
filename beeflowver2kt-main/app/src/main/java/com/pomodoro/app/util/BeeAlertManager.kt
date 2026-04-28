package com.pomodoro.app.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.*
import androidx.core.app.NotificationCompat
import com.pomodoro.app.R
import com.pomodoro.app.ui.MainActivity

/**
 * Centralized bee-themed alert manager.
 * Vibration loops like an alarm until stopBuzzAlarm() is called.
 */
object BeeAlertManager {

    const val CHANNEL_COMPLETE_ID      = "pomodoro_complete_channel"
    const val NOTIFICATION_COMPLETE_ID = 2

    /**
     * Pattern joué en boucle infinie (REPEAT_FROM = 0).
     * Format : [délai, vibration, pause, vibration, pause, …]
     */
    private val BUZZ_PATTERN = longArrayOf(0, 500, 300, 500, 300, 800, 500)

    // Répéter depuis l'index 0 = boucle infinie comme une vraie alarme
    private const val REPEAT_FROM = 0

    // Référence au vibrator actif pour l'arrêter sur commande
    private var activeVibrator: Vibrator? = null

    // ── Canal de notification ────────────────────────────────────────────────

    fun createCompletionChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val audioAttr = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                CHANNEL_COMPLETE_ID,
                "Session Complete 🐝",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifies when a session ends"
                enableVibration(true)
                vibrationPattern = BUZZ_PATTERN
                setSound(null, audioAttr)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }

            context.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    // ── Vibration alarme en boucle ───────────────────────────────────────────

    /**
     * Démarre la vibration en boucle infinie.
     * Ne s'arrête QUE quand stopBuzzAlarm() est appelé.
     */
    fun startBuzzAlarm(context: Context) {
        val vibrator = getVibrator(context) ?: return
        activeVibrator = vibrator

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(BUZZ_PATTERN, REPEAT_FROM))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(BUZZ_PATTERN, REPEAT_FROM)
        }
    }

    /**
     * Arrête la vibration. Appeler quand l'utilisateur tape le bouton du dialog.
     */
    fun stopBuzzAlarm() {
        activeVibrator?.cancel()
        activeVibrator = null
    }

    // ── Notification background ──────────────────────────────────────────────

    fun showCompletionNotification(context: Context, isFocusSession: Boolean) {
        val title = if (isFocusSession) "Session focus terminée ! 🐝" else "Pause terminée ! 🐝"

        val contentIntent = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_COMPLETE_ID)
            .setSmallIcon(R.drawable.ic_bee_notify)
            .setContentTitle(title)
            .setContentText("Let\u2019s bezzzzz \uD83D\uDC1D")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Let\u2019s bezzzzz \uD83D\uDC1D\nAppuie pour continuer !")
            )
            .setColor(0xFFE7992C.toInt())
            .setColorized(true)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVibrate(BUZZ_PATTERN)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()

        context.getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_COMPLETE_ID, notification)
    }

    // ── Helper ───────────────────────────────────────────────────────────────

    private fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)
                ?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}