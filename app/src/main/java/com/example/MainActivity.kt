package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.StockLensAiService
import com.example.ai.StockLensLiveVoiceService
import com.example.ai.configureAppCheck
import com.example.data.StockLensRepository
import com.example.data.local.StockLensDatabase
import com.example.data.remote.FirestoreSyncRepository
import com.example.ui.StockLensApp
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.StockLensTheme
import com.example.ui.viewmodel.StockLensViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            StockLensTheme {
                StockLensAuthGate()
            }
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
private fun StockLensAuthGate() {
    val authFlow = remember { Firebase.auth.authStateFlow() }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen()
    } else {
        key(user.uid) {
            AuthenticatedStoreHost(user = user)
        }
    }
}

@Composable
private fun AuthenticatedStoreHost(user: FirebaseUser) {
    val appContext = LocalContext.current.applicationContext
    val databaseId = remember(appContext) {
        appContext.getString(R.string.firestore_database_id)
    }
    val viewModel: StockLensViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val firestore = FirebaseFirestore.getInstance(databaseId)
                val dao = StockLensDatabase.getInstance(appContext).dao()
                val remote = FirestoreSyncRepository(firestore, user.uid)
                val repository = StockLensRepository(dao, remote)
                StockLensViewModel(
                    repository = repository,
                    aiService = StockLensAiService(),
                    voiceService = StockLensLiveVoiceService(),
                    appContext = appContext,
                    currentUserId = user.uid,
                    ownerDisplayName = user.displayName ?: "Store Owner",
                    ownerEmail = user.email ?: ""
                )
            }
        }
    )
    StockLensApp(viewModel = viewModel)
}
