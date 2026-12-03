package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.AuthScreen
import com.example.ui.ClipAppScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.configureAppCheck
import com.example.viewmodel.AuthViewModel
import com.example.viewmodel.ClipViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            FirebaseApp.initializeApp(this)
            configureAppCheck(this, intent)
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Init error", e)
        }
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                var initError by remember { mutableStateOf<String?>(null) }
                var currentUser by remember { mutableStateOf<com.google.firebase.auth.FirebaseUser?>(null) }
                var isLocalMode by remember { mutableStateOf(false) }

                LaunchedEffect(Unit) {
                    try {
                        currentUser = Firebase.auth.currentUser
                    } catch (e: Exception) {
                        initError = e.localizedMessage
                    }
                }

                DisposableEffect(Unit) {
                    val authListener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { auth ->
                        currentUser = auth.currentUser
                    }
                    try {
                        Firebase.auth.addAuthStateListener(authListener)
                    } catch (e: Exception) {
                        // ignore
                    }
                    onDispose {
                        try {
                            Firebase.auth.removeAuthStateListener(authListener)
                        } catch (e: Exception) {
                            // ignore
                        }
                    }
                }

                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                    if (initError != null) {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Iniciando ClipSync", style = MaterialTheme.typography.titleLarge)
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(onClick = { initError = null; isLocalMode = true }) {
                                    Text("Entrar a la aplicación")
                                }
                            }
                        }
                    } else {
                        val user = currentUser
                        if (user == null && !isLocalMode) {
                            AuthScreen(
                                authViewModel = authViewModel,
                                onContinueOffline = { isLocalMode = true }
                            )
                        } else {
                            val activeUid = user?.uid ?: "local_user"
                            key(activeUid) {
                                val clipViewModel = remember(activeUid) { ClipViewModel(applicationContext, activeUid) }
                                ClipAppScreen(
                                    clipViewModel = clipViewModel,
                                    onSignOut = {
                                        isLocalMode = false
                                        authViewModel.signOut()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
