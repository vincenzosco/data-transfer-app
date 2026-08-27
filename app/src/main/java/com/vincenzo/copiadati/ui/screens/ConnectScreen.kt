package com.vincenzo.copiadati.ui.screens

import android.Manifest
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.vincenzo.copiadati.data.PeerDevice
import com.vincenzo.copiadati.ui.AppViewModel
import com.vincenzo.copiadati.ui.Banner
import com.vincenzo.copiadati.ui.EmptyState
import com.vincenzo.copiadati.ui.MonoText
import com.vincenzo.copiadati.ui.PulseDot
import com.vincenzo.copiadati.ui.ScreenHeader
import com.vincenzo.copiadati.ui.SecondaryButton
import com.vincenzo.copiadati.ui.SectionLabel
import com.vincenzo.copiadati.ui.StatusPill
import com.vincenzo.copiadati.ui.TonalIcon
import com.vincenzo.copiadati.ui.LocalStrings
import com.vincenzo.copiadati.ui.PrimaryButton
import com.vincenzo.copiadati.ui.decodeQrCode
import com.vincenzo.copiadati.ui.formatCountdown
import com.vincenzo.copiadati.ui.qrBitmap
import com.vincenzo.copiadati.ui.theme.LocalPairing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class ConnectMode { SEND, RECEIVE }

@Composable
fun ConnectScreen(
    vm: AppViewModel,
    mode: ConnectMode,
    modifier: Modifier = Modifier,
) {
    val t = LocalStrings.current
    BackHandler { vm.goHome() }
    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(
            title = if (mode == ConnectMode.SEND) t.sendData else t.receiveData,
            subtitle = t.directLinkSubtitle,
            onBack = { vm.goHome() },
        )
        when (mode) {
            ConnectMode.SEND -> SendConnectContent(vm)
            ConnectMode.RECEIVE -> ReceiveConnectContent(vm)
        }
    }
}

// ---------------------------------------------------------------- Sending

@Composable
private fun SendConnectContent(vm: AppViewModel) {
    val t = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pairingPeer by remember { mutableStateOf<PeerDevice?>(null) }
    var codeInput by remember { mutableStateOf("") }
    var scanError by remember { mutableStateOf<String?>(null) }
    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingPhotoUri
        pendingPhotoUri = null
        if (ok && uri != null) {
            scope.launch {
                val decoded = withContext(Dispatchers.IO) { decodeQrCode(context, uri) }
                if (decoded != null && decoded.length == 6 && decoded.all { it.isDigit() }) {
                    codeInput = decoded
                } else {
                    scanError = t.qrNotRecognized
                }
            }
        }
    }

    fun launchCameraScan() {
        scanError = null
        val uri = scanPhotoUri(context)
        if (uri != null) {
            pendingPhotoUri = uri
            cameraLauncher.launch(uri)
        } else {
            scanError = t.cameraUnavailable
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraScan()
        } else {
            scanError = t.cameraDenied
        }
    }

    fun startCameraScan() {
        if (vm.isGranted(Manifest.permission.CAMERA)) {
            launchCameraScan()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = t.sendIntro,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))

        vm.networkNotice?.let { notice ->
            Banner(
                icon = Icons.Rounded.Wifi,
                message = notice,
                container = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 14.dp),
            )
        }

        vm.discoveryError?.let { error ->
            Banner(
                icon = Icons.Rounded.ErrorOutline,
                message = error,
                modifier = Modifier.padding(bottom = 14.dp),
            )
        }

        when {
            vm.isConnecting -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(
                                text = t.connecting,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            MonoText(
                                text = t.verifyingCode,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }

            vm.peers.isEmpty() -> {
                Spacer(Modifier.height(28.dp))
                EmptyState(
                    icon = Icons.Rounded.Devices,
                    title = t.zeroDevices,
                    hint = t.zeroDevicesHint,
                    modifier = Modifier.fillMaxWidth(),
                    action = {
                        SecondaryButton(
                            text = t.searchAgain,
                            onClick = { vm.refreshDiscovery() },
                            modifier = Modifier.fillMaxWidth(0.7f),
                        )
                    },
                )
            }

            else -> {
                Text(
                    text = t.devicesFound(vm.peers.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(vm.peers, key = { it.address }) { peer ->
                        PeerCard(peer) {
                            pairingPeer = peer
                            codeInput = ""
                            scanError = null
                        }
                    }
                }
            }
        }
    }

    pairingPeer?.let { peer ->
        AlertDialog(
            onDismissRequest = { pairingPeer = null },
            title = { Text(t.pairingTitle(peer.name)) },
            text = {
                Column {
                    Text(
                        text = t.pairingText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it.filter(Char::isDigit).take(6) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center,
                            letterSpacing = 4.sp,
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        placeholder = {
                            Text(
                                text = "000000",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    textAlign = TextAlign.Center,
                                    letterSpacing = 4.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            )
                        },
                    )
                    scanError?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    SecondaryButton(
                        text = t.scanQr,
                        onClick = ::startCameraScan,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = codeInput.length == 6,
                    onClick = {
                        vm.connectToPeer(peer, codeInput)
                        pairingPeer = null
                    },
                ) {
                    Text(t.connect)
                }
            },
            dismissButton = {
                TextButton(onClick = { pairingPeer = null }) {
                    Text(t.cancel)
                }
            },
        )
    }
}

@Composable
private fun PeerCard(peer: PeerDevice, onClick: () -> Unit) {
    val t = LocalStrings.current
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TonalIcon(
                icon = Icons.Rounded.Smartphone,
                contentDescription = null,
                size = 46.dp,
                iconSize = 22.dp,
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = peer.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(5.dp))
                StatusPill(
                    text = when {
                        peer.isConnected -> t.connected
                        peer.port > 0 -> t.networkPeerLabel
                        else -> t.inRange
                    },
                    color = when {
                        peer.isConnected -> MaterialTheme.colorScheme.tertiary
                        peer.port > 0 -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Text(
                text = t.connect,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

// -------------------------------------------------------------- Receiving

@Composable
private fun ReceiveConnectContent(vm: AppViewModel) {
    val t = LocalStrings.current
    // Live countdown of the pairing code expiry, ticking once per second.
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }
    val remainingSeconds = ((vm.receiveCodeExpiresAt - now) / 1000).coerceAtLeast(0)
    val codeExpired = vm.receiveCode.isBlank() || remainingSeconds == 0L
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(28.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            PulseDot(MaterialTheme.colorScheme.primary, modifier = Modifier.size(9.dp))
            Spacer(Modifier.width(10.dp))
            MonoText(
                text = t.listening,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = t.readyToReceive,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))

        PairingCodeCard(
            code = vm.receiveCode,
            expired = codeExpired,
            remainingSeconds = remainingSeconds,
            onRegenerate = vm::regeneratePairingCode,
        )

        Spacer(Modifier.height(14.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SectionLabel(t.yourDevice)
                Spacer(Modifier.height(6.dp))
                MonoText(
                    text = vm.myDeviceName,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = t.receiveHint,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(16.dp))
        Text(
            text = t.receiveNetworkHint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        vm.discoveryError?.let { error ->
            Spacer(Modifier.height(20.dp))
            Banner(icon = Icons.Rounded.ErrorOutline, message = error)
        }

        Spacer(Modifier.height(24.dp))
        SecondaryButton(
            text = t.cancel,
            onClick = { vm.goHome() },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))
    }
}

/**
 * Card with the pairing code: large digits, a QR code to show the sender and a
 * live countdown. Once expired, the code and QR disappear and the receiver is
 * prompted to generate a new one.
 */
@Composable
private fun PairingCodeCard(
    code: String,
    expired: Boolean,
    remainingSeconds: Long,
    onRegenerate: () -> Unit,
) {
    val t = LocalStrings.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(t.pairingCode)
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = onRegenerate,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = t.newCode,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            if (expired) {
                MonoText(
                    text = t.codeExpired,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = t.codeExpiredHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    text = t.newCode,
                    onClick = onRegenerate,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                val qr = remember(code) {
                    code.takeIf { it.isNotBlank() }?.let { qrBitmap(it, 512) }
                }
                if (qr != null) {
                    val pairing = LocalPairing.current
                    Box(
                        modifier = Modifier
                            .border(1.dp, pairing.copy(alpha = 0.35f), RoundedCornerShape(15.dp))
                            .background(Color.White, RoundedCornerShape(15.dp))
                            .padding(10.dp),
                    ) {
                        Image(
                            bitmap = qr.asImageBitmap(),
                            contentDescription = t.qrDescription,
                            modifier = Modifier.size(168.dp),
                            contentScale = ContentScale.Fit,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                }

                MonoText(
                    text = code.chunked(3).joinToString(" "),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = LocalPairing.current,
                )
                Spacer(Modifier.height(6.dp))
                MonoText(
                    text = t.codeExpiresIn(formatCountdown(remainingSeconds)),
                    fontSize = 12.sp,
                    color = LocalPairing.current,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = t.showCodeHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Create a temporary file for the QR photo and its content URI. */
private fun scanPhotoUri(context: Context): Uri? {
    return try {
        val file = File.createTempFile("qr_scan_", ".jpg", context.cacheDir)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } catch (e: Exception) {
        null
    }
}
