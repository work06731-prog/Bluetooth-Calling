package com.example.presentation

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
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val scannedDevices by viewModel.scannedDevices.collectAsStateWithLifecycle()
    val pairedDevices by viewModel.pairedDevices.collectAsStateWithLifecycle()
    val connectedDevice by viewModel.connectedDevice.collectAsStateWithLifecycle()
    val incomingRequest by viewModel.incomingCallRequest.collectAsStateWithLifecycle()
    val isCallActive by viewModel.isCallActive.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val callHistory by viewModel.callHistory.collectAsStateWithLifecycle()
    
    val callDurationSeconds by viewModel.callDurationSeconds.collectAsStateWithLifecycle()
    
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.initializeBluetooth()
    }

    LaunchedEffect(isCallActive) {
        if (isCallActive) {
            val serviceIntent = Intent(context, CallForegroundService::class.java)
            context.startForegroundService(serviceIntent)
        } else {
            val serviceIntent = Intent(context, CallForegroundService::class.java).apply { action = "STOP" }
            context.startService(serviceIntent)
        }
    }
    
    var isDiscovering by remember { mutableStateOf(false) }

    Scaffold(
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
                    IconButton(onClick = { 
                        if (isDiscovering) {
                            viewModel.stopDiscovery()
                        } else {
                            viewModel.startDiscovery()
                        }
                        isDiscovering = !isDiscovering
                    }, modifier = Modifier.background(Color.Transparent, CircleShape)) {
                        Icon(if (isDiscovering) Icons.Default.BluetoothSearching else Icons.Default.Bluetooth, contentDescription = "Scan")
                    }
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
                    onEndCall = { viewModel.endCall() }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        ConnectionStatusCard(state = connectionState, connectedDevice = connectedDevice)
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
                                onClick = { viewModel.connectToDevice(fav.deviceAddress) }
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
                                onClick = { viewModel.connectToDevice(call.deviceAddress) }
                            )
                        }
                    }

                    if (isDiscovering) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) // Dashed border isn't easily possible in compose without canvas, so just a regular border
                            ) {
                                Column(
                                    modifier = Modifier.padding(32.dp).fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier.size(64.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.BluetoothSearching, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text("Searching for devices...", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onBackground)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Make sure BlueCall is open on the other device", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    if (scannedDevices.isNotEmpty()) {
                        item {
                            Text("Discovery", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                        }
                        items(scannedDevices) { device ->
                            val isFav = favorites.any { it.deviceAddress == device.address }
                            DeviceItemCard(
                                name = device.name, 
                                address = device.address, 
                                isFavorite = isFav,
                                onFavoriteToggle = { viewModel.toggleFavorite(device) },
                                onClick = { viewModel.connectToDevice(device.address) }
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
                                onClick = { viewModel.connectToDevice(device.address) }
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
fun ConnectionStatusCard(state: ConnectionState, connectedDevice: BluetoothDeviceDomain?) {
    val bgColor = MaterialTheme.colorScheme.primaryContainer
    val borderColor = MaterialTheme.colorScheme.outline
    
    val text = when (state) {
        ConnectionState.CONNECTED -> "Connected to ${connectedDevice?.name}"
        ConnectionState.CONNECTING -> "Connecting..."
        ConnectionState.LISTENING -> "Waiting for calls..."
        ConnectionState.DISCONNECTED -> "Bluetooth Ready"
    }

    val subtext = when (state) {
        ConnectionState.CONNECTED -> "Active Connection"
        ConnectionState.CONNECTING -> "Establishing connection"
        ConnectionState.LISTENING -> "Ready to pair"
        ConnectionState.DISCONNECTED -> "No active connection"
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

@Composable
fun IncomingCallDialog(device: BluetoothDeviceDomain, onAccept: () -> Unit, onReject: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.padding(32.dp).fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.PhoneInTalk, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(16.dp))
                Text("Incoming Call", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Text(device.name, fontSize = 24.sp, fontWeight = FontWeight.Light)
                Spacer(modifier = Modifier.height(32.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    FloatingActionButton(
                        onClick = onReject,
                        containerColor = Color.Red,
                        contentColor = Color.White
                    ) {
                        Icon(Icons.Default.CallEnd, contentDescription = "Reject")
                    }
                    FloatingActionButton(
                        onClick = onAccept,
                        containerColor = Color(0xFF4CAF50),
                        contentColor = Color.White
                    ) {
                        Icon(Icons.Default.Call, contentDescription = "Accept")
                    }
                }
            }
        }
    }
}

@Composable
fun ActiveCallScreen(device: BluetoothDeviceDomain, callDurationSeconds: Int, onEndCall: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(120.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(device.name, fontSize = 32.sp, fontWeight = FontWeight.Light, color = MaterialTheme.colorScheme.onBackground)
        
        val minutes = callDurationSeconds / 60
        val seconds = callDurationSeconds % 60
        val formattedTime = String.format("%02d:%02d", minutes, seconds)
        Text(formattedTime, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
        
        Spacer(modifier = Modifier.height(64.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            FloatingActionButton(
                onClick = onEndCall,
                containerColor = Color.Red,
                contentColor = Color.White,
                modifier = Modifier.size(72.dp)
            ) {
                Icon(Icons.Default.CallEnd, contentDescription = "End Call", modifier = Modifier.size(36.dp))
            }
        }
    }
}
