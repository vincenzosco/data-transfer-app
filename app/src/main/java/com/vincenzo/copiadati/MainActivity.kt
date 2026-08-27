package com.vincenzo.copiadati

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vincenzo.copiadati.ui.AppViewModel
import com.vincenzo.copiadati.ui.LocalStrings
import com.vincenzo.copiadati.ui.Permissions
import com.vincenzo.copiadati.ui.Screen
import com.vincenzo.copiadati.ui.screens.ConnectMode
import com.vincenzo.copiadati.ui.screens.ConnectScreen
import com.vincenzo.copiadati.ui.screens.HomeScreen
import com.vincenzo.copiadati.ui.screens.ReceivedScreen
import com.vincenzo.copiadati.ui.screens.SelectContentScreen
import com.vincenzo.copiadati.ui.screens.TransferScreen
import com.vincenzo.copiadati.ui.screens.UsbConnectScreen
import com.vincenzo.copiadati.ui.screens.UsbSelectScreen
import com.vincenzo.copiadati.ui.theme.CopiaDatiTheme

class MainActivity : ComponentActivity() {
    /**
     * Takes the user to the system "All files access" page (MANAGE_EXTERNAL_STORAGE),
     * never to the folder picker. On Android 12+ it opens the app-specific page;
     * on Android 11 the global page, which is more reliable (the app-specific one
     * may show a folder selection flow instead of the toggle).
     */
    private fun requestAllFilesAccess(
        launcher: ManagedActivityResultLauncher<Intent, ActivityResult>,
    ) {
        if (Environment.isExternalStorageManager()) return
        val packageUri = Uri.parse("package:$packageName")
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, packageUri))
            }
            add(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            // Last resort: the app's "Files and media" settings page.
            add(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri))
        }
        val target = candidates.firstOrNull { it.resolveActivity(packageManager) != null } ?: return
        launcher.launch(target)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CopiaDatiTheme {
                val vm: AppViewModel = viewModel()
                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) {
                    vm.refreshPermissions()
                }
                val allFilesLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult()
                ) {
                    vm.refreshAllFilesAccess()
                }
                LaunchedEffect(Unit) { vm.refreshPermissions() }

                val strings = vm.strings
                CompositionLocalProvider(LocalStrings provides strings) {
                    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                        AppRoot(
                            vm = vm,
                            modifier = Modifier.padding(innerPadding),
                            onRequestPermissions = {
                                permissionLauncher.launch(Permissions.needed().toTypedArray())
                            },
                            onRequestAllFilesAccess = { requestAllFilesAccess(allFilesLauncher) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRoot(
    vm: AppViewModel,
    modifier: Modifier = Modifier,
    onRequestPermissions: () -> Unit,
    onRequestAllFilesAccess: () -> Unit,
) {
    val sms by vm.receivedSms.collectAsState(initial = emptyList())
    val calls by vm.receivedCalls.collectAsState(initial = emptyList())

    AnimatedContent(
        targetState = vm.screen,
        modifier = modifier,
        transitionSpec = {
            fadeIn(androidx.compose.animation.core.tween(220)) togetherWith
                fadeOut(androidx.compose.animation.core.tween(160))
        },
        label = "screen",
    ) { screen ->
        when (screen) {
            Screen.Home -> HomeScreen(vm, sms.size, calls.size, onRequestPermissions)
            Screen.ConnectSend -> ConnectScreen(vm, ConnectMode.SEND)
            Screen.ConnectReceive -> ConnectScreen(vm, ConnectMode.RECEIVE)
            Screen.SelectContent -> SelectContentScreen(vm, onRequestAllFilesAccess)
            Screen.UsbSelect -> UsbSelectScreen(vm)
            Screen.Transfer -> TransferScreen(vm)
            Screen.Received -> ReceivedScreen(vm, sms, calls)
            Screen.UsbConnect -> UsbConnectScreen(vm)
        }
    }
}
