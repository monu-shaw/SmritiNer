package com.sih26003.smriti.ui.reminders

import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import com.sih26003.smriti.data.alarm.*

@Composable
fun ReminderPermissions() {
    val context = LocalContext.current
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var version by remember { mutableIntStateOf(0) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) version++ }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val requestNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { version++ }
    val notifications = remember(context, version) { context.getSystemService(NotificationManager::class.java).areNotificationsEnabled() }
    val exact = remember(context, version) { ReminderAlarmScheduler(context).exactAllowed() }
    val fullScreen = remember(context, version) { ReminderNotifications.fullScreenAllowed(context) }
    fun settings(action: String) {
        try { context.startActivity(Intent(action, Uri.parse("package:${context.packageName}"))) }
        catch (_: android.content.ActivityNotFoundException) { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))) }
    }
    Card {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!exact && Build.VERSION.SDK_INT >= 31) Button(onClick = { settings(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM) }, modifier = Modifier.heightIn(min = 72.dp)) { Text("Enable exact alarms") }
            if (!notifications) Button(onClick = {
                if (Build.VERSION.SDK_INT >= 33) requestNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                else settings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            }, modifier = Modifier.heightIn(min = 72.dp)) { Text("Enable alarm notifications") }
            if (!fullScreen && Build.VERSION.SDK_INT >= 34) Button(onClick = { settings(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT) }, modifier = Modifier.heightIn(min = 72.dp)) { Text("Allow lock-screen alarms") }
        }
    }
}
