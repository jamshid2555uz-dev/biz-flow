package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.BizFlowFirestoreProvider
import com.example.data.BizFlowRepository
import com.example.data.LanguagePreferences
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.localization.stringsFor
import com.example.ui.BizFlowMainGate
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.BizFlowTheme
import com.example.ui.viewmodel.BizFlowViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BizFlowTheme {
                BizFlowRoot()
            }
        }
    }
}

@Composable
fun BizFlowRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val languagePrefs = remember(context) { LanguagePreferences(context.applicationContext) }
    val currentLanguage by languagePrefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.UZ)

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    CompositionLocalProvider(LocalStrings provides stringsFor(currentLanguage)) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                currentLanguage = currentLanguage,
                onSelectLanguage = { lang ->
                    scope.launch { languagePrefs.setLanguage(lang) }
                },
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                }
            )
        } else {
            val uid = user.uid
            key(uid) {
                val vm: BizFlowViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val db = BizFlowFirestoreProvider.getInstance(app)
                            val netMonitor = com.example.data.NetworkMonitor(app)
                            BizFlowViewModel(
                                repository = BizFlowRepository(
                                    db = db,
                                    isOnline = { netMonitor.isCurrentlyOnline() }
                                ),
                                languagePrefs = LanguagePreferences(app),
                                currentUserId = uid,
                                networkMonitor = netMonitor
                            )
                        }
                    }
                )
                BizFlowMainGate(
                    viewModel = vm,
                    currentLanguage = currentLanguage,
                    onSelectLanguage = { lang ->
                        scope.launch { languagePrefs.setLanguage(lang) }
                    }
                )
            }
        }
    }
}
