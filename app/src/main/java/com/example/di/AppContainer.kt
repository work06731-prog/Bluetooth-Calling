package com.example.di

import android.content.Context
import androidx.room.Room
import com.example.data.local.AppDatabase
import com.example.service.audio.AudioEngine
import com.example.service.bluetooth.BluetoothManagerImpl
import com.example.service.crypto.CryptoManager

class AppContainer(private val context: Context) {
    val database: AppDatabase by lazy {
        Room.databaseBuilder(context, AppDatabase::class.java, "bluecall_db").build()
    }
    
    val cryptoManager by lazy { CryptoManager() }
    
    val audioEngine by lazy { AudioEngine(context, cryptoManager) }
    
    val bluetoothManager by lazy { BluetoothManagerImpl(context) }
}
