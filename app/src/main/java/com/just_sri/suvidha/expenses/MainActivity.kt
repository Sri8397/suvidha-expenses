package com.just_sri.suvidha.expenses

import com.just_sri.suvidha.expenses.notification.AlertStore
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.just_sri.suvidha.expenses.data.ExpenseDatabase
import com.just_sri.suvidha.expenses.domain.InviteLink
import com.just_sri.suvidha.expenses.notification.NotificationService
import com.just_sri.suvidha.expenses.sync.PeerSplitService
import com.just_sri.suvidha.expenses.ui.*
import com.just_sri.suvidha.expenses.ui.components.ConfirmDialog
import com.just_sri.suvidha.expenses.ui.components.PrimaryButton
import com.just_sri.suvidha.expenses.ui.components.SuvidhaTheme
import com.just_sri.suvidha.expenses.ui.theme.Canvas
import com.just_sri.suvidha.expenses.ui.theme.Danger
import com.just_sri.suvidha.expenses.ui.theme.ColorStyle
import com.just_sri.suvidha.expenses.ui.theme.ThemePreference
import com.just_sri.suvidha.expenses.util.InstallReferrerReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var destination by mutableStateOf("home")
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission result handled */ }

    private var invite by mutableStateOf<InviteLink.Invite?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent); setIntent(intent); destination = routeFor(intent)
        InviteLink.parse(intent.dataString)?.let { invite = it }
    }
    override fun onStart() {
        super.onStart()
        AlertStore.isAppVisible = true
    }

    override fun onStop() {
        AlertStore.isAppVisible = false
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        destination = routeFor(intent)
        if (savedInstanceState == null) {
            invite = InviteLink.parse(intent.dataString)
            if (invite == null) InstallReferrerReader.readOnce(this) { found -> runOnUiThread { invite = found } }
        }
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT))
        NotificationService.ensureChannels(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        setContent {
            var database by remember { mutableStateOf<ExpenseDatabase?>(null) }
            var failed by remember { mutableStateOf(false) }
            var reset by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()
            fun open(fresh: Boolean = false) {
                failed = false
                scope.launch {
                    try { database = withContext(Dispatchers.IO) {
                        if (fresh) PeerSplitService.protocolMutex.withLock { ExpenseDatabase.deleteAndCreateFresh(this@MainActivity) }
                        else ExpenseDatabase.get(this@MainActivity)
                    } }
                    catch (_: Exception) { failed = true }
                }
            }
            LaunchedEffect(Unit) { open() }
            val db = database
            val model: AppViewModel? = if (db != null) {
                viewModel(factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T = AppViewModel(application, db) as T
                })
            } else null
            val themePref = model?.themePreference ?: remember {
                ThemePreference.from(getSharedPreferences("expense_settings", MODE_PRIVATE).getString("theme_preference", "SYSTEM"))
            }
            val isDark = when (themePref) {
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }
            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT) else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
                    navigationBarStyle = if (isDark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT) else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                )
                onDispose {}
            }
            // Read the saved style before the database opens, so the loading screen already uses it.
            val savedColorStyle: ColorStyle = remember {
                ColorStyle.from(getSharedPreferences("expense_settings", MODE_PRIVATE).getString("color_style", null))
            }
            SuvidhaTheme(themePref = themePref, colorStyle = model?.colorStyle ?: savedColorStyle) {
                if (model != null) {
                    val startRoute: String = if (destination == "home" && !model.isOnboardingComplete) "landing" else destination
                    SuvidhaApp(model, startRoute, invite) { invite = null }
                } else Surface(Modifier.fillMaxSize(), color = Canvas) {
                    Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        if (!failed) { CircularProgressIndicator(); Spacer(Modifier.height(18.dp)); Text("Opening Suvidha…") }
                        else {
                            Text("Couldn’t open your data")
                            Spacer(Modifier.height(12.dp))
                            Text("Retry to keep your existing data. You can reset only if you want to start over.")
                            Spacer(Modifier.height(20.dp))
                            PrimaryButton("Retry", { open() })
                            TextButton({ reset = true }) { Text("Reset local data", color = Danger) }
                        }
                    }
                }
                if (reset) ConfirmDialog("Delete local data?", "This permanently removes this device’s data. A backup is required to recover it.", "Delete and start over", { reset = false }, { reset = false; open(true) })
            }
        }
    }
    private fun routeFor(intent: Intent?): String {
        val target: String? = intent?.getStringExtra("navigate_to")
        if (target?.startsWith("friend-chat/") == true) return target
        return when (target) {
            "shared_groups", "groups" -> "chats"
            "backup" -> "backup"
            "expenses" -> "month"
            "friends" -> "chats"
            else -> "home"
        }
    }
}
