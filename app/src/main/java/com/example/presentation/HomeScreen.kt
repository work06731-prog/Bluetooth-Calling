package com.example.presentation
import com.example.presentation.components.ActiveCallScreen
import com.example.presentation.components.IncomingCallDialog

import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.service.bluetooth.BluetoothDeviceDomain
import com.example.service.bluetooth.ConnectionState
import com.example.service.call.CallForegroundService

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(viewModel: AppViewModel, onSettingsClick: () -> Unit) {
    val snackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.toastMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val scannedDevices by viewModel.scannedDevices.collectAsStateWithLifecycle()
    val pairedDevices by viewModel.pairedDevices.collectAsStateWithLifecycle()
    val connectedDevice by viewModel.connectedDevice.collectAsStateWithLifecycle()
    val incomingRequest by viewModel.incomingCallRequest.collectAsStateWithLifecycle()
    val isCallActive by viewModel.isCallActive.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val callHistory by viewModel.callHistory.collectAsStateWithLifecycle()
    
    val callDurationSeconds by viewModel.callDurationSeconds.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()
    val isSpeakerphoneOn by viewModel.isSpeakerphoneOn.collectAsStateWithLifecycle()
    
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.initializeBluetooth()
        val serviceIntent = android.content.Intent(context, com.example.service.call.CallForegroundService::class.java)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }
    }

    
    val isBluetoothEnabled by viewModel.isBluetoothEnabled.collectAsStateWithLifecycle()

    var ringtone by remember { mutableStateOf<android.media.Ringtone?>(null) }
    val vibrator = context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? android.os.Vibrator
    
    LaunchedEffect(incomingRequest, isCallActive) {
        if (incomingRequest != null && !isCallActive) {
            if (ringtone == null) {
                try {
                    val uri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_RINGTONE)
                    ringtone = android.media.RingtoneManager.getRingtone(context, uri)
                    ringtone?.play()
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                        vibrator?.vibrate(android.os.VibrationEffect.createWaveform(longArrayOf(0, 1000, 1000), 0))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator?.vibrate(longArrayOf(0, 1000, 1000), 0)
                    }
                } catch (e: Exception) {
                    // Ignore ringtone errors
                }
            }
        } else {
            ringtone?.stop()
            vibrator?.cancel()
            ringtone = null
        }
    }

    var isDiscovering by remember { mutableStateOf(false) }
    
    val enableBluetoothLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            viewModel.startDiscovery()
            isDiscovering = true
        } else {
            isDiscovering = false
        }
    }
    
    val enableBluetoothForConnectLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { }

    Scaffold(
        snackbarHost = { androidx.compose.material3.SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { 
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("BlueCall", fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                actions = {
                    IconButton(onClick = onSettingsClick) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            
            if (isCallActive && connectedDevice != null) {
                ActiveCallScreen(
                    device = connectedDevice!!,
                    callDurationSeconds = callDurationSeconds,
                    isMuted = isMuted,
                    isSpeakerphoneOn = isSpeakerphoneOn,
                    onToggleMute = { viewModel.toggleMute() },
                    onToggleSpeakerphone = { viewModel.toggleSpeakerphone() },
                    onEndCall = { viewModel.endCall() }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        ConnectionStatusCard(state = connectionState, connectedDevice = connectedDevice, isBluetoothEnabled = isBluetoothEnabled)
                    }

                    if (favorites.isNotEmpty()) {
                        item {
                            Text("Favorites", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                        }
                        items(favorites) { fav ->
                            DeviceItemCard(
                                name = fav.deviceName, 
                                address = fav.deviceAddress, 
                                isFavorite = true,
                                onFavoriteToggle = { 
                                    viewModel.toggleFavorite(BluetoothDeviceDomain(fav.deviceName, fav.deviceAddress, true)) 
                                },
                                onClick = { 
                                    if (!isBluetoothEnabled) {
                                        enableBluetoothForConnectLauncher.launch(Intent(android.bluetooth.BluetoothAdapter.ACTION_REQUEST_ENABLE))
                                    } else {
                                        viewModel.connectToDevice(fav.deviceAddress) 
                                    }
                                }
                            )
                        }
                    }

                    if (callHistory.isNotEmpty()) {
                        item {
                            Text("Recent Calls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                        }
                        items(callHistory) { call ->
                            val isFav = favorites.any { it.deviceAddress == call.deviceAddress }
                            DeviceItemCard(
                                name = call.deviceName, 
                                address = "Duration: ${call.durationSeconds}s", 
                                isFavorite = isFav,
                                onFavoriteToggle = { viewModel.toggleFavorite(BluetoothDeviceDomain(call.deviceName, call.deviceAddress, true)) },
                                onClick = { 
                                    if (!isBluetoothEnabled) {
                                        enableBluetoothForConnectLauncher.launch(Intent(android.bluetooth.BluetoothAdapter.ACTION_REQUEST_ENABLE))
                                    } else {
                                        viewModel.connectToDevice(call.deviceAddress) 
                                    }
                                }
                            )
                        }
                    }



                    if (pairedDevices.isNotEmpty()) {
                        item {
                            Text("Paired Devices", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                        }
                        items(pairedDevices) { device ->
                            val isFav = favorites.any { it.deviceAddress == device.address }
                            DeviceItemCard(
                                name = device.name, 
                                address = device.address, 
                                isFavorite = isFav,
                                onFavoriteToggle = { viewModel.toggleFavorite(device) },
                                onClick = { 
                                    if (!isBluetoothEnabled) {
                                        enableBluetoothForConnectLauncher.launch(Intent(android.bluetooth.BluetoothAdapter.ACTION_REQUEST_ENABLE))
                                    } else {
                                        viewModel.connectToDevice(device.address) 
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Incoming Call Dialog Overlay
            if (incomingRequest != null && !isCallActive) {
                IncomingCallDialog(
                    device = incomingRequest!!,
                    onAccept = { viewModel.acceptCall() },
                    onReject = { viewModel.rejectCall() }
                )
            }
        }
    }
}

@Composable
fun ConnectionStatusCard(state: ConnectionState, connectedDevice: BluetoothDeviceDomain?, isBluetoothEnabled: Boolean) {
    val bgColor = MaterialTheme.colorScheme.primaryContainer
    val borderColor = MaterialTheme.colorScheme.outline
    
    val text = if (!isBluetoothEnabled) {
        "Bluetooth Disabled"
    } else {
        when (state) {
            ConnectionState.CONNECTED -> "Connected to ${connectedDevice?.name}"
            ConnectionState.CONNECTING -> "Connecting..."
            ConnectionState.LISTENING -> "Waiting for calls..."
            ConnectionState.DISCONNECTED -> "Bluetooth Ready"
        }
    }

    val subtext = if (!isBluetoothEnabled) {
        "Turn on Bluetooth to start"
    } else {
        when (state) {
            ConnectionState.CONNECTED -> "Active Connection"
            ConnectionState.CONNECTING -> "Establishing connection"
            ConnectionState.LISTENING -> "Ready to pair"
            ConnectionState.DISCONNECTED -> "No active connection"
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(20.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("SYSTEM STATUS", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary, letterSpacing = 1.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                Text(subtext, fontSize = 14.sp, color = MaterialTheme.colorScheme.secondary)
            }
            Box(
                modifier = Modifier
                    .size(48.dp, 24.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .padding(4.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(modifier = Modifier.size(16.dp).background(Color.White, CircleShape))
            }
        }
    }
}

@Composable
fun DeviceItemCard(
    name: String, 
    address: String, 
    isFavorite: Boolean,
    onFavoriteToggle: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onBackground)
                Text(address, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onFavoriteToggle) {
                Icon(
                    if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, 
                    contentDescription = "Favorite",
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

