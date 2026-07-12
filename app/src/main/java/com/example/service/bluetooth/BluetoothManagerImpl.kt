package com.example.service.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.*
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException
import java.util.UUID

enum class ConnectionState {
    DISCONNECTED, LISTENING, CONNECTING, CONNECTED
}

data class BluetoothDeviceDomain(
    val name: String,
    val address: String,
    val isPaired: Boolean,
    val rssi: Int = 0
)

@SuppressLint("MissingPermission")
class BluetoothManagerImpl(private val context: Context) {
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val adapter: BluetoothAdapter? = bluetoothManager.adapter

    private val APP_UUID = UUID.fromString("8ce255c0-200a-11e0-ac64-0800200c9a66")
    private val APP_NAME = "BlueCall"

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _scannedDevices = MutableStateFlow<List<BluetoothDeviceDomain>>(emptyList())
    val scannedDevices: StateFlow<List<BluetoothDeviceDomain>> = _scannedDevices.asStateFlow()
    
    private val _connectedDevice = MutableStateFlow<BluetoothDeviceDomain?>(null)
    val connectedDevice = _connectedDevice.asStateFlow()
    
    private val _incomingCallRequest = MutableStateFlow<BluetoothDeviceDomain?>(null)
    val incomingCallRequest = _incomingCallRequest.asStateFlow()

    private var serverSocket: BluetoothServerSocket? = null
    private var clientSocket: BluetoothSocket? = null
    
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    
    var onConnected: ((BluetoothSocket) -> Unit)? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device = intent.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE)
                    val rssi = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE).toInt()
                    device?.let {
                        val newDevice = BluetoothDeviceDomain(
                            name = it.name ?: "Unknown Device",
                            address = it.address,
                            isPaired = it.bondState == BluetoothDevice.BOND_BONDED,
                            rssi = rssi
                        )
                        val currentList = _scannedDevices.value.toMutableList()
                        val existingIndex = currentList.indexOfFirst { d -> d.address == newDevice.address }
                        if (existingIndex >= 0) {
                            currentList[existingIndex] = newDevice
                        } else {
                            currentList.add(newDevice)
                        }
                        _scannedDevices.value = currentList
                    }
                }
            }
        }
    }

    init {
        val filter = IntentFilter(BluetoothDevice.ACTION_FOUND)
        context.registerReceiver(receiver, filter)
    }

    fun getPairedDevices(): List<BluetoothDeviceDomain> {
        return try {
            adapter?.bondedDevices?.map {
                BluetoothDeviceDomain(it.name ?: "Unknown", it.address, true)
            } ?: emptyList()
        } catch (e: SecurityException) {
            emptyList()
        }
    }

    fun startDiscovery() {
        if (adapter?.isDiscovering == true) {
            adapter.cancelDiscovery()
        }
        _scannedDevices.value = emptyList()
        adapter?.startDiscovery()
    }

    fun stopDiscovery() {
        adapter?.cancelDiscovery()
    }

    fun startListening() {
        if (_connectionState.value == ConnectionState.LISTENING) return
        scope.launch {
            try {
                serverSocket = adapter?.listenUsingRfcommWithServiceRecord(APP_NAME, APP_UUID)
                _connectionState.value = ConnectionState.LISTENING
                while (_connectionState.value == ConnectionState.LISTENING) {
                    val socket = serverSocket?.accept()
                    socket?.let {
                        val dev = BluetoothDeviceDomain(it.remoteDevice.name ?: "Unknown", it.remoteDevice.address, it.remoteDevice.bondState == BluetoothDevice.BOND_BONDED)
                        _incomingCallRequest.value = dev
                        clientSocket = it
                        _connectionState.value = ConnectionState.CONNECTED
                        serverSocket?.close()
                    }
                }
            } catch (e: Exception) {
                Log.e("BT", "Listen failed", e)
            }
        }
    }
    
    fun acceptIncomingCall() {
        clientSocket?.let {
            _connectedDevice.value = _incomingCallRequest.value
            _incomingCallRequest.value = null
            onConnected?.invoke(it)
        }
    }
    
    fun rejectIncomingCall() {
        clientSocket?.close()
        clientSocket = null
        _incomingCallRequest.value = null
        _connectionState.value = ConnectionState.DISCONNECTED
        startListening()
    }

    fun connectToDevice(address: String) {
        scope.launch {
            adapter?.cancelDiscovery()
            _connectionState.value = ConnectionState.CONNECTING
            try {
                val device = adapter?.getRemoteDevice(address)
                clientSocket = device?.createRfcommSocketToServiceRecord(APP_UUID)
                clientSocket?.connect()
                _connectedDevice.value = BluetoothDeviceDomain(device?.name ?: "Unknown", address, true)
                _connectionState.value = ConnectionState.CONNECTED
                clientSocket?.let { onConnected?.invoke(it) }
            } catch (e: IOException) {
                clientSocket?.close()
                _connectionState.value = ConnectionState.DISCONNECTED
            }
        }
    }

    fun disconnect() {
        try {
            clientSocket?.close()
            serverSocket?.close()
        } catch (e: Exception) {}
        clientSocket = null
        serverSocket = null
        _connectionState.value = ConnectionState.DISCONNECTED
        _connectedDevice.value = null
        _incomingCallRequest.value = null
        startListening()
    }

    fun destroy() {
        try {
            context.unregisterReceiver(receiver)
        } catch (e: Exception) {}
        disconnect()
    }
}
