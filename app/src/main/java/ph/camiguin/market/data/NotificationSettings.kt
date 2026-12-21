package ph.camiguin.market.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

/** In-app switch for chat notifications. The switch value is saved on this phone. */
object NotificationSettings {
    private const val PREFS = "settings"
    private const val KEY_CHAT = "chat_notifications"

    fun isEnabled(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_CHAT, true)

    /** Turn chat notifications on or off. Off removes the push token, so no notification is sent. */
    fun setEnabled(context: Context, enabled: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_CHAT, enabled).apply()
        if (enabled) {
            Repos.push.syncToken()
        } else {
            val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
            FirebaseFirestore.getInstance().collection("users").document(uid)
                .update("fcmToken", FieldValue.delete())
        }
    }

    /** True when the phone itself allows this app to show notifications. */
    fun systemAllows(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** Open the phone's notification settings for this app. */
    fun openSystemSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            )
        }
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}
