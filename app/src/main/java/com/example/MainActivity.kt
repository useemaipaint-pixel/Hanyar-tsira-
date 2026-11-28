package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.local.PreferencesRepository
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.i18n.stringsForLanguage
import com.example.notifications.LocalNotificationHelper
import com.example.ui.admin.AdminAppScaffold
import com.example.ui.auth.AuthScreen
import com.example.ui.theme.HanyarTsiraTheme
import com.example.ui.user.UserAppScaffold
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.UserViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

enum class AppWorkspaceMode {
    USER, ADMIN
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        LocalNotificationHelper.ensureChannel(this)

        setContent {
            val context = LocalContext.current
            val appContext = context.applicationContext
            val scope = rememberCoroutineScope()
            val credentialManager = remember(context) { CredentialManager.create(context) }
            val prefsRepo = remember(appContext) { PreferencesRepository(appContext) }
            val prefs by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = UserPreferences())

            val currentUser by Firebase.auth.authStateFlow()
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            val darkTheme = when (prefs.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            val currentLang = prefs.language
            val strings = remember(currentLang) { stringsForLanguage(currentLang) }

            CompositionLocalProvider(
                LocalStrings provides strings,
                LocalAppLanguage provides currentLang,
                LocalLayoutDirection provides currentLang.layoutDirection,
            ) {
                HanyarTsiraTheme(
                    darkTheme = darkTheme,
                    isArabic = currentLang == AppLanguage.ARABIC,
                ) {
                    val signedInUser: FirebaseUser? = currentUser
                    if (signedInUser == null) {
                        AuthScreen(
                            onAuthSuccess = {},
                            onLanguageChange = { lang ->
                                scope.launch { prefsRepo.setLanguage(lang) }
                            },
                        )
                    } else {
                        val uid = signedInUser.uid
                        key(uid) {
                            var mode by remember(uid) { mutableStateOf(AppWorkspaceMode.USER) }

                            val userVm: UserViewModel = viewModel(
                                key = "user_vm_$uid",
                                factory = object : ViewModelProvider.Factory {
                                    @Suppress("UNCHECKED_CAST")
                                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                        return UserViewModel.create(appContext, signedInUser) as T
                                    }
                                },
                            )

                            val adminVm: AdminViewModel = viewModel(
                                key = "admin_vm_$uid",
                                factory = object : ViewModelProvider.Factory {
                                    @Suppress("UNCHECKED_CAST")
                                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                        return AdminViewModel.create(appContext, uid) as T
                                    }
                                },
                            )

                            // Clear notification alert history tracker on user session change
                            LaunchedEffect(uid) {
                                mode = AppWorkspaceMode.USER
                            }

                            when (mode) {
                                AppWorkspaceMode.USER -> {
                                    UserAppScaffold(
                                        currentUser = signedInUser,
                                        viewModel = userVm,
                                        onOpenAdminPanel = { mode = AppWorkspaceMode.ADMIN },
                                        onSignOut = {
                                            adminVm.lockAdminPanel()
                                            signOutUser(credentialManager, scope)
                                        },
                                    )
                                }
                                AppWorkspaceMode.ADMIN -> {
                                    AdminAppScaffold(
                                        currentUser = signedInUser,
                                        viewModel = adminVm,
                                        onSwitchToUserApp = { mode = AppWorkspaceMode.USER },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
