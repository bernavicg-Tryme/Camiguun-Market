package ph.camiguin.market.push

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import ph.camiguin.market.MainActivity
import ph.camiguin.market.R
import ph.camiguin.market.data.NotificationSettings
import ph.camiguin.market.data.Repos

class MarketMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid != null && NotificationSettings.isEnabled(applicationContext)) {
            Repos.push.saveToken(uid, token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        // The user turned chat notifications off in the app (Ako tab).
        if (!NotificationSettings.isEnabled(this)) return
        val chatId = message.data["chatId"] ?: return
        val title = message.data["senderName"]?.takeIf { it.isNotBlank() } ?: "Bag-ong mensahe"
        val body = message.data["text"] ?: ""

        createChannel(this)

        // Android 13+ needs the user's permission before a notification can show.
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        // Tapping the notification opens the chat room directly.
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("camiguinmarket://chat/$chatId"),
            this,
            MainActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pending = PendingIntent.getActivity(
            this,
            chatId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pending)
            .build()

        try {
            NotificationManagerCompat.from(this).notify(chatId.hashCode(), notification)
        } catch (_: SecurityException) {
            // Permission was removed while the app was open. Nothing to show.
        }
    }

    companion object {
        const val CHANNEL_ID = "chat_messages"

        fun createChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Mga Mensahe",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Mga bag-ong mensahe sa chat."
            }
            manager.createNotificationChannel(channel)
        }
    }
}
