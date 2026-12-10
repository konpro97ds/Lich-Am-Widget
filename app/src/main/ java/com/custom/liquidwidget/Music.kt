package com.custom.liquidwidget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat

/**
 * Bài hát đang phát (Spotify, YouTube Music, Zing MP3, NhacCuaTui...).
 * Đọc qua MediaSession nên cần người dùng bật "Truy cập thông báo" cho ứng dụng một lần.
 */
object MusicState {
    private val handler = Handler(Looper.getMainLooper())
    private var pending: Runnable? = null

    fun hasAccess(context: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    fun controllers(context: Context): List<MediaController> = try {
        val mgr = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        mgr.getActiveSessions(ComponentName(context, MediaListenerService::class.java))
    } catch (_: SecurityException) {
        emptyList()
    }

    /** Ưu tiên phiên đang phát, sau đó tới phiên có thông tin bài hát. */
    fun pick(list: List<MediaController>): MediaController? =
        list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: list.firstOrNull { it.metadata != null }

    /** Ghi trạng thái bài hát hiện tại vào prefs rồi cập nhật các widget (gộp nhiều lần gọi liên tiếp). */
    fun refresh(context: Context) {
        val app = context.applicationContext
        pending?.let { handler.removeCallbacks(it) }
        val r = Runnable {
            val prefs = app.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
            val c = pick(controllers(app))
            val e = prefs.edit()
            if (c == null) {
                e.putString("music_title", "").putString("music_artist", "").putBoolean("music_playing", false)
            } else {
                val m = c.metadata
                val title = m?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
                val artist = (m?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?: m?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)).orEmpty()
                val label = try {
                    app.packageManager.getApplicationLabel(app.packageManager.getApplicationInfo(c.packageName, 0)).toString()
                } catch (_: Exception) { c.packageName }
                e.putString("music_title", title).putString("music_artist", artist).putString("music_pkg", c.packageName)
                    .putString("music_app", label)
                    .putBoolean("music_playing", c.playbackState?.state == PlaybackState.STATE_PLAYING)
            }
            e.apply()
            WidgetUpdater.updateAll(app)
        }
        pending = r
        handler.postDelayed(r, 350)
    }

    fun send(context: Context, cmd: String) {
        val c = pick(controllers(context)) ?: return
        when (cmd) {
            "toggle" -> if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause() else c.transportControls.play()
            "next" -> c.transportControls.skipToNext()
            "prev" -> c.transportControls.skipToPrevious()
        }
        handler.postDelayed({ refresh(context) }, 500)
    }

    /** Mở ứng dụng đang phát nhạc. */
    fun open(context: Context) {
        val c = pick(controllers(context))
        val pi = c?.sessionActivity
        try {
            if (pi != null) { pi.send(); return }
        } catch (_: Exception) { }
        val pkg = c?.packageName ?: context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE).getString("music_pkg", null)
        val launch = pkg?.let { context.packageManager.getLaunchIntentForPackage(it) }
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launch)
        } else {
            Toast.makeText(context, "Chưa có ứng dụng nhạc đang phát", Toast.LENGTH_SHORT).show()
        }
    }
}

class MediaListenerService : NotificationListenerService() {

    private var mgr: MediaSessionManager? = null
    private val callbacks = HashMap<MediaController, MediaController.Callback>()

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { list ->
        attach(list.orEmpty())
    }

    private fun component() = ComponentName(this, MediaListenerService::class.java)

    override fun onListenerConnected() {
        mgr = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        try {
            mgr?.addOnActiveSessionsChangedListener(sessionsListener, component())
            attach(mgr?.getActiveSessions(component()).orEmpty())
        } catch (_: SecurityException) { }
    }

    override fun onListenerDisconnected() {
        detachAll()
        try { mgr?.removeOnActiveSessionsChangedListener(sessionsListener) } catch (_: Exception) { }
    }

    private fun detachAll() {
        for ((c, cb) in callbacks) try { c.unregisterCallback(cb) } catch (_: Exception) { }
        callbacks.clear()
    }

    private fun attach(list: List<MediaController>) {
        detachAll()
        for (c in list) {
            val cb = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) { MusicState.refresh(applicationContext) }
                override fun onMetadataChanged(metadata: MediaMetadata?) { MusicState.refresh(applicationContext) }
                override fun onSessionDestroyed() { MusicState.refresh(applicationContext) }
            }
            try { c.registerCallback(cb); callbacks[c] = cb } catch (_: Exception) { }
        }
        MusicState.refresh(applicationContext)
    }
}

/** Activity trong suốt: mở ứng dụng đang phát nhạc rồi tự đóng (an toàn với giới hạn mở app từ nền). */
class MusicOpenActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MusicState.open(this)
        finish()
    }
}

/** Mọi nút bấm trên widget (làm mới, chuyển tháng, điều khiển nhạc) đi qua đây. */
class ActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val act = intent.getStringExtra("act") ?: return
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        when (act) {
            "refresh" -> {
                Toast.makeText(context, "Đang cập nhật thời tiết...", Toast.LENGTH_SHORT).show()
                androidx.work.WorkManager.getInstance(context)
                    .enqueue(androidx.work.OneTimeWorkRequestBuilder<WeatherWorker>().build())
            }
            "month_prev", "month_next", "month_today" -> {
                if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
                val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
                val cur = prefs.getInt("month_offset_$id", 0)
                val next = when (act) { "month_prev" -> cur - 1; "month_next" -> cur + 1; else -> 0 }.coerceIn(-240, 240)
                prefs.edit().putInt("month_offset_$id", next).apply()
                refreshWidget(context, id)
            }
            "music_toggle" -> MusicState.send(context, "toggle")
            "music_next" -> MusicState.send(context, "next")
            "music_prev" -> MusicState.send(context, "prev")
        }
    }

    companion object {
        fun pending(context: Context, action: String, widgetId: Int): android.app.PendingIntent {
            val i = Intent(context, ActionReceiver::class.java)
                .putExtra("act", action).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            return android.app.PendingIntent.getBroadcast(
                context, ((action.hashCode() * 31 + widgetId) and 0x7fffffff), i,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
        }

        /** Mẫu PendingIntent cho StackView (mỗi nút điền thêm "act" bằng fill-in intent). */
        fun template(context: Context): android.app.PendingIntent = android.app.PendingIntent.getBroadcast(
            context, 9100, Intent(context, ActionReceiver::class.java),
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_MUTABLE
        )

        fun refreshWidget(context: Context, id: Int) {
            val mgr = AppWidgetManager.getInstance(context)
            val cls = mgr.getAppWidgetInfo(id)?.provider?.className ?: return
            val type = WType.values().firstOrNull { it.providerClass.name == cls } ?: return
            if (type == WType.SWIPE) mgr.notifyAppWidgetViewDataChanged(id, R.id.stack)
            else WidgetKit.update(context, mgr, id, type)
        }
    }
}
