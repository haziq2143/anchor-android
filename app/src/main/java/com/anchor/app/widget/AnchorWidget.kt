package com.anchor.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.anchor.app.AnchorApplication
import com.anchor.app.MainActivity
import com.anchor.app.data.local.LockoutMode
import com.anchor.app.ui.screens.LockoutActivity

class AnchorWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as AnchorApplication
        val settings = app.lockoutManager.getSettings()
        val elapsedMs = (System.currentTimeMillis() - settings.streakStartMillis).coerceAtLeast(0L)
        val days = elapsedMs / 86_400_000L
        val hours = (elapsedMs % 86_400_000L) / 3_600_000L
        val dzikirSessions = runCatching { app.database.dzikirLogDao().getAll().size }.getOrDefault(0)

        provideContent {
            WidgetContent(context = context, days = days, hours = hours, dzikirSessions = dzikirSessions)
        }
    }

    @Composable
    private fun WidgetContent(context: Context, days: Long, hours: Long, dzikirSessions: Int) {
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(Color(0xFFFFFFFF)))
                .cornerRadius(16.dp)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(Intent(context, MainActivity::class.java)))
            ) {
                Text(
                    text = "ANCHOR · ${dzikirSessions}× DZIKIR",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF52626A)),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
                Text(
                    text = "${days}h ${hours}j bersih",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF2A8C7A)),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            Spacer(GlanceModifier.width(10.dp))
            Box(
                modifier = GlanceModifier
                    .background(ColorProvider(Color(0xFFC94A4A)))
                    .cornerRadius(12.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .clickable(actionRunCallback<TriggerSosAction>()),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "SOS",
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

class TriggerSosAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val app = context.applicationContext as AnchorApplication
        val mins = app.lockoutManager.getSettings().lockoutDurationMinutes
        val until = System.currentTimeMillis() + mins * 60_000L
        app.lockoutManager.startSosLockout(mins, mode = LockoutMode.SOS)
        val intent = Intent(context, LockoutActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(LockoutActivity.EXTRA_LOCKOUT_UNTIL, until)
            putExtra(LockoutActivity.EXTRA_LOCKOUT_MODE, LockoutMode.SOS)
        }
        context.startActivity(intent)
    }
}

class AnchorWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AnchorWidget()
}
