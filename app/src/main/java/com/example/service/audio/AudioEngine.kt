package com.example.service.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.*
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.util.Log
import com.example.service.crypto.CryptoManager
import kotlinx.coroutines.*
import java.io.InputStream
import java.io.OutputStream

class AudioEngine(private val context: Context, private val crypto: CryptoManager) {

    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    
    private var aec: AcousticEchoCanceler? = null
    private var ns: NoiseSuppressor? = null
    private var agc: AutomaticGainControl? = null

    private var isRecording = false
    private var isPlaying = false
    private var isMicrophoneMuted = false

    var onDisconnected: (() -> Unit)? = null

    fun setSpeakerphoneOn(isOn: Boolean) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager.isSpeakerphoneOn = isOn
    }

    fun setMuted(isMuted: Boolean) {
        isMicrophoneMuted = isMuted
    }

    private val sampleRate = 16000
    private val channelConfigIn = AudioFormat.CHANNEL_IN_MONO
    private val channelConfigOut = AudioFormat.CHANNEL_OUT_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT
    private val bufferSizeIn = AudioRecord.getMinBufferSize(sampleRate, channelConfigIn, audioFormat)
    private val bufferSizeOut = AudioTrack.getMinBufferSize(sampleRate, channelConfigOut, audioFormat)

    private val scope = CoroutineScope(Dispatchers.IO + Job())
    
    @SuppressLint("MissingPermission")
    fun startAudio(inputStream: InputStream, outputStream: OutputStream) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        audioManager.isSpeakerphoneOn = true

        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            sampleRate, channelConfigIn, audioFormat, bufferSizeIn
        )
        if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
            throw IllegalStateException("AudioRecord not initialized")
        }

        audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(audioFormat)
                    .setSampleRate(sampleRate)
                    .setChannelMask(channelConfigOut)
                    .build()
            )
            .setBufferSizeInBytes(bufferSizeOut)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        if (audioTrack?.state != AudioTrack.STATE_INITIALIZED) {
            throw IllegalStateException("AudioTrack not initialized")
        }

        // Enhancements
        try {
            audioRecord?.let {
                if (AcousticEchoCanceler.isAvailable()) {
                    aec = AcousticEchoCanceler.create(it.audioSessionId)
                    aec?.enabled = true
                }
                if (NoiseSuppressor.isAvailable()) {
                    ns = NoiseSuppressor.create(it.audioSessionId)
                    ns?.enabled = true
                }
                if (AutomaticGainControl.isAvailable()) {
                    agc = AutomaticGainControl.create(it.audioSessionId)
                    agc?.enabled = true
                }
            }
        } catch (e: Exception) {
            Log.e("AudioEngine", "Error initializing audio effects", e)
        }

        audioRecord?.startRecording()
        audioTrack?.play()
        isRecording = true
        isPlaying = true

        // Record and send
        scope.launch {
            val buffer = ByteArray(bufferSizeIn)
            val silentBuffer = ByteArray(bufferSizeIn)
            while (isRecording) {
                val read = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                if (read > 0) {
                    try {
                        val dataToSend = if (isMicrophoneMuted) silentBuffer.copyOf(read) else buffer.copyOf(read)
                        val encrypted = crypto.encrypt(dataToSend)
                        val length = encrypted.size
                        // Simple framing: send length then data
                        val lengthBytes = byteArrayOf(
                            (length shr 24).toByte(),
                            (length shr 16).toByte(),
                            (length shr 8).toByte(),
                            length.toByte()
                        )
                        outputStream.write(lengthBytes)
                        outputStream.write(encrypted)
                        outputStream.flush()
                    } catch (e: Exception) {
                        Log.e("AudioEngine", "Send error", e)
                        onDisconnected?.invoke()
                        break
                    }
                }
            }
        }

        // Receive and play
        scope.launch {
            try {
                val lengthBytes = ByteArray(4)
                while (isPlaying) {
                    var read = 0
                    while (read < 4) {
                        val r = inputStream.read(lengthBytes, read, 4 - read)
                        if (r == -1) throw Exception("Stream closed")
                        read += r
                    }
                    val length = ((lengthBytes[0].toInt() and 0xFF) shl 24) or
                                 ((lengthBytes[1].toInt() and 0xFF) shl 16) or
                                 ((lengthBytes[2].toInt() and 0xFF) shl 8) or
                                 (lengthBytes[3].toInt() and 0xFF)
                    
                    if (length > 0 && length < 100000) { // arbitrary sanity check
                        val encryptedData = ByteArray(length)
                        var dataRead = 0
                        while (dataRead < length) {
                            val r = inputStream.read(encryptedData, dataRead, length - dataRead)
                            if (r == -1) throw Exception("Stream closed")
                            dataRead += r
                        }
                        val decrypted = crypto.decrypt(encryptedData)
                        if (decrypted != null) {
                            audioTrack?.write(decrypted, 0, decrypted.size)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("AudioEngine", "Receive error", e)
                onDisconnected?.invoke()
            }
        }
    }

    fun stopAudio() {
        isRecording = false
        isPlaying = false
        
        aec?.release()
        ns?.release()
        agc?.release()
        
        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null
        
        audioTrack?.stop()
        audioTrack?.release()
        audioTrack = null
        
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager.mode = AudioManager.MODE_NORMAL
        audioManager.isSpeakerphoneOn = false
    }
}
