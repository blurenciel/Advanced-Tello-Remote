package com.blurenciel.atr.video

import android.media.MediaCodec
import android.media.MediaFormat
import android.view.Surface
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.nio.ByteBuffer

class TelloVideoPlayer(
    private val surface: Surface,
    private val isFpvMode: Boolean
) {
    private var codec: MediaCodec? = null
    private var socket: DatagramSocket? = null
    private val scope = CoroutineScope(Dispatchers.IO)
    private var job: Job? = null

    fun start() {
        job = scope.launch {
            try {
                // Configure decoder
                val format = MediaFormat.createVideoFormat("video/avc", 960, 720)
                if (isFpvMode) {
                    format.setInteger(MediaFormat.KEY_WIDTH, 640)
                    format.setInteger(MediaFormat.KEY_HEIGHT, 360)
                    format.setInteger(MediaFormat.KEY_OPERATING_RATE, 60)
                }

                codec = MediaCodec.createDecoderByType("video/avc").apply {
                    configure(format, surface, null, 0)
                    start()
                }

                socket = DatagramSocket(11111)
                val packetBuffer = ByteArray(2048)

                while (true) {
                    val packet = DatagramPacket(packetBuffer, packetBuffer.size)
                    socket?.receive(packet)

                    val inputIndex = codec?.dequeueInputBuffer(10_000) ?: -1
                    if (inputIndex >= 0) {
                        val buffer: ByteBuffer? = codec?.getInputBuffer(inputIndex)
                        buffer?.clear()
                        buffer?.put(packet.data, 0, packet.length)
                        codec?.queueInputBuffer(inputIndex, 0, packet.length, System.nanoTime() / 1000, 0)
                    }

                    val bufferInfo = MediaCodec.BufferInfo()
                    var outputIndex = codec?.dequeueOutputBuffer(bufferInfo, 10_000) ?: -1
                    while (outputIndex >= 0) {
                        codec?.releaseOutputBuffer(outputIndex, true)
                        outputIndex = codec?.dequeueOutputBuffer(bufferInfo, 0) ?: -1
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                stop()
            }
        }
    }

    fun stop() {
        job?.cancel()
        scope.cancel()
        socket?.close()
        socket = null
        codec?.stop()
        codec?.release()
        codec = null
    }
}