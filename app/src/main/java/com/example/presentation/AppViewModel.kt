package com.example.presentation

import android.bluetooth.BluetoothSocket
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.CallRecord
import com.example.data.local.FavoriteDevice
import com.example.di.AppContainer
import com.example.service.audio.AudioEngine
import com.example.service.bluetooth.BluetoothDeviceDomain
import com.example.service.bluetooth.BluetoothManagerImpl
import com.example.service.bluetooth.ConnectionState
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers

class AppViewModel(
    private val bluetoothManager: BluetoothManagerImpl,
    private val audioEngine: AudioEngine,
    private val db: AppDatabase
) : ViewModel() {

    val connectionState = bluetoothManager.connectionState
    val scannedDevices = bluetoothManager.scannedDevices
    val connectedDevice = bluetoothManager.connectedDevice
    val incomingCallRequest = bluetoothManager.incomingCallRequest

    val pairedDevices = MutableStateFlow<List<BluetoothDeviceDomain>>(emptyList())
    
    val callHistory = db.callDao().getAllCalls().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val favorites = db.favoriteDao().getAllFavorites().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    
    private val _isCallActive = MutableStateFlow(false)
    val isCallActive = _isCallActive.asStateFlow()
    
    private val _callDurationSeconds = MutableStateFlow(0)
    val callDurationSeconds = _callDurationSeconds.asStateFlow()
    
    private var callStartTime: Long = 0
    private var timerJob: kotlinx.coroutines.Job? = null
    
    private var initialized = false

    init {
        bluetoothManager.onConnected = { socket ->
            startVoiceCall(socket)
        }
    }
    
    fun initializeBluetooth() {
        if (initialized) return
        initialized = true
        refreshPairedDevices()
        bluetoothManager.startListening()
    }

    fun refreshPairedDevices() {
        pairedDevices.value = bluetoothManager.getPairedDevices()
    }

    fun startDiscovery() {
        bluetoothManager.startDiscovery()
    }

    fun stopDiscovery() {
        bluetoothManager.stopDiscovery()
    }

    fun connectToDevice(address: String) {
        bluetoothManager.connectToDevice(address)
    }

    fun acceptCall() {
        bluetoothManager.acceptIncomingCall()
    }

    fun rejectCall() {
        bluetoothManager.rejectIncomingCall()
    }

    fun endCall() {
        timerJob?.cancel()
        timerJob = null
        audioEngine.stopAudio()
        _isCallActive.value = false
        bluetoothManager.disconnect()
        
        val dev = connectedDevice.value
        if (dev != null && callStartTime > 0) {
            val duration = ((System.currentTimeMillis() - callStartTime) / 1000).toInt()
            viewModelScope.launch(Dispatchers.IO) {
                db.callDao().insertCall(
                    CallRecord(
                        deviceName = dev.name,
                        deviceAddress = dev.address,
                        timestamp = System.currentTimeMillis(),
                        durationSeconds = duration,
                        isIncoming = true // Simplified
                    )
                )
            }
        }
        callStartTime = 0
    }

    private fun startVoiceCall(socket: BluetoothSocket) {
        _isCallActive.value = true
        callStartTime = System.currentTimeMillis()
        _callDurationSeconds.value = 0
        timerJob = viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(1000)
                _callDurationSeconds.value++
            }
        }
        try {
            audioEngine.startAudio(socket.inputStream, socket.outputStream)
        } catch (e: Exception) {
            endCall()
        }
    }
    
    fun toggleFavorite(device: BluetoothDeviceDomain) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentFavs = favorites.value
            if (currentFavs.any { it.deviceAddress == device.address }) {
                db.favoriteDao().deleteFavorite(FavoriteDevice(device.address, device.name))
            } else {
                db.favoriteDao().insertFavorite(FavoriteDevice(device.address, device.name))
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.stopAudio()
        bluetoothManager.destroy()
    }
}

class AppViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AppViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AppViewModel(container.bluetoothManager, container.audioEngine, container.database) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
