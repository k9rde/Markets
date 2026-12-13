package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.AuthScreen
import com.example.auth.safeFirebaseAuth
import com.example.data.AppLockScope
import com.example.data.AppSettings
import com.example.data.AppThemeMode
import com.example.data.AppUpdateController
import com.example.data.AppUpdateService
import com.example.data.SettingsRepository
import com.example.data.local.GUEST_USER_ID
import com.example.ui.MainAppScaffold
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.AppUpdateDialog
import com.example.ui.screens.LocalGlassOpacity
import com.example.ui.theme.MarketInventoryTheme
import com.google.firebase.auth.FirebaseAuth

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val settingsRepository = remember(context) { SettingsRepository(context.applicationContext) }
            val appSettings by settingsRepository.settingsFlow.collectAsStateWithLifecycle(
                initialValue = AppSettings()
            )
            val useDarkTheme = when (appSettings.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            DisposableEffect(useDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDarkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (useDarkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGlassOpacity provides appSettings.glassOpacity
            ) {
                MarketInventoryTheme(darkTheme = useDarkTheme) {
                    AppContent(
                        settingsRepository = settingsRepository,
                        appSettings = appSettings
                    )
                }
            }
        }
    }
}

@Composable
fun AppContent(
    settingsRepository: SettingsRepository,
    appSettings: AppSettings
) {
    val context = LocalContext.current
    val firebaseAuth = remember(context) { safeFirebaseAuth(context) }
    var currentUser by remember(firebaseAuth) { mutableStateOf(firebaseAuth?.currentUser) }
    var isGuestMode by remember { mutableStateOf(false) }
    var isStartupUnlocked by remember { mutableStateOf(false) }

    LaunchedEffect(appSettings.appLockEnabled) {
        if (!appSettings.appLockEnabled) {
            isStartupUnlocked = false
        }
    }

    DisposableEffect(firebaseAuth) {
        if (firebaseAuth == null) {
            onDispose {}
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
                if (auth.currentUser != null) {
                    isGuestMode = false
                }
            }
            firebaseAuth.addAuthStateListener(listener)
            onDispose { firebaseAuth.removeAuthStateListener(listener) }
        }
    }

    val appUpdateState by AppUpdateController.appUpdateState.collectAsStateWithLifecycle()
    val showUpdateDialog by AppUpdateController.showUpdateDialog.collectAsStateWithLifecycle()

    LaunchedEffect(appSettings.autoCheckUpdates) {
        AppUpdateService.clearCachedUpdates(context)
        if (appSettings.autoCheckUpdates) {
            AppUpdateController.checkForAppUpdate(silent = true)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, appSettings.autoCheckUpdates) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && appSettings.autoCheckUpdates) {
                AppUpdateController.checkForAppUpdate(silent = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    if (appSettings.appLockEnabled &&
        appSettings.lockScope == AppLockScope.APP_STARTUP &&
        !isStartupUnlocked
    ) {
        AppLockScreen(
            storeName = appSettings.storeName,
            pinHash = appSettings.appLockPinHash,
            biometricEnabled = appSettings.biometricEnabled,
            onUnlocked = { isStartupUnlocked = true }
        )
        return
    }

    val user = currentUser
    when {
        user != null -> {
            key(user.uid) {
                MainAppScaffold(
                    currentUserId = user.uid,
                    settingsRepository = settingsRepository,
                    isGuestMode = false,
                    onLockAppStartup = { isStartupUnlocked = false },
                    onMarkStartupUnlocked = { isStartupUnlocked = true }
                )
            }
        }
        isGuestMode -> {
            key(GUEST_USER_ID) {
                MainAppScaffold(
                    currentUserId = GUEST_USER_ID,
                    settingsRepository = settingsRepository,
                    isGuestMode = true,
                    onExitGuest = { isGuestMode = false },
                    onLockAppStartup = { isStartupUnlocked = false },
                    onMarkStartupUnlocked = { isStartupUnlocked = true }
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = {
                    isGuestMode = false
                    currentUser = firebaseAuth?.currentUser
                },
                onContinueAsGuest = {
                    isGuestMode = true
                }
            )
        }
    }

    if (showUpdateDialog) {
        AppUpdateDialog(
            state = appUpdateState,
            onDismiss = AppUpdateController::dismissUpdateDialog,
            onCheckAgain = { AppUpdateController.checkForAppUpdate(silent = false) },
            onStartDownload = { release ->
                AppUpdateController.startDirectApkDownload(context, release)
            },
            onCancelDownload = AppUpdateController::cancelApkDownload,
            onAutoInstallHandled = AppUpdateController::markAutoInstallPromptConsumed
        )
    }
}
