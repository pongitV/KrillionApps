package com.krillion.music.nativeaudio

import kotlin.math.PI
import kotlin.math.cos

/**
 * Ponte JNI para o motor nativo C++/NDK (`libkrillion_audio_native.so`).
 * Oferece fallback puro em Kotlin para testes JVM quando a biblioteca nativa não está carregada.
 */
object KrillionNativeAudio {
    val isLoaded: Boolean = runCatching {
        System.loadLibrary("krillion_audio_native")
        true
    }.getOrDefault(false)

    private external fun nativeDecimateDsdToFloat(
        dsdBytes: ByteArray,
        byteCount: Int,
        lsbFirst: Boolean,
        decimationFactor: Int,
        outPcm: FloatArray,
    ): Int

    private external fun nativePackDoP24(
        leftDsd: ByteArray,
        rightDsd: ByteArray,
        pairCount: Int,
        startMarker05: Boolean,
        outFrames: IntArray,
    ): Int

    private external fun nativeUacClaimInterface(fd: Int, interfaceNumber: Int): Int
    private external fun nativeUacReleaseInterface(fd: Int, interfaceNumber: Int): Int
    private external fun nativeUacSetInterface(fd: Int, interfaceNumber: Int, altSetting: Int): Int
    private external fun nativeUacSubmitIsoPacket(
        fd: Int,
        endpointAddress: Int,
        data: ByteArray,
        length: Int,
        packetSize: Int,
    ): Int

    fun decimateDsdToFloat(
        dsdBytes: ByteArray,
        byteCount: Int = dsdBytes.size,
        lsbFirst: Boolean = true,
        decimationFactor: Int = 8,
        outPcm: FloatArray,
    ): Int {
        if (isLoaded) {
            return nativeDecimateDsdToFloat(dsdBytes, byteCount, lsbFirst, decimationFactor, outPcm)
        }
        val dec = if (decimationFactor == 8 || decimationFactor == 16) decimationFactor else 8
        val safeFrames = minOf((byteCount * 8) / dec, outPcm.size)
        if (safeFrames <= 0) return 0
        val kernel = FloatArray(dec)
        var sum = 0.0
        for (i in 0 until dec) {
            val w = 0.5 * (1.0 - cos((2.0 * PI * (i + 0.5)) / dec))
            kernel[i] = w.toFloat()
            sum += w
        }
        if (sum > 0.0) {
            for (i in 0 until dec) kernel[i] = (kernel[i] / sum).toFloat()
        }
        for (f in 0 until safeFrames) {
            var acc = 0f
            val base = f * dec
            for (k in 0 until dec) {
                val bitIdx = base + k
                val b = dsdBytes[bitIdx shr 3].toInt() and 0xFF
                val shift = if (lsbFirst) (bitIdx and 7) else (7 - (bitIdx and 7))
                val s = if (((b shr shift) and 1) != 0) 1f else -1f
                acc += s * kernel[k]
            }
            outPcm[f] = acc
        }
        return safeFrames
    }

    fun packDoP24(
        leftDsd: ByteArray,
        rightDsd: ByteArray,
        pairCount: Int,
        startMarker05: Boolean = true,
        outFrames: IntArray,
    ): Int {
        if (isLoaded) {
            return nativePackDoP24(leftDsd, rightDsd, pairCount, startMarker05, outFrames)
        }
        val count = minOf(pairCount, minOf(leftDsd.size, rightDsd.size) / 2, outFrames.size / 2)
        if (count <= 0) return 0
        var use05 = startMarker05
        for (i in 0 until count) {
            val marker = if (use05) 0x05 else 0xFA
            val src = i * 2
            val lHi = leftDsd[src].toInt() and 0xFF
            val lLo = leftDsd[src + 1].toInt() and 0xFF
            val rHi = rightDsd[src].toInt() and 0xFF
            val rLo = rightDsd[src + 1].toInt() and 0xFF
            outFrames[i * 2] = (marker shl 16) or (lHi shl 8) or lLo
            outFrames[i * 2 + 1] = (marker shl 16) or (rHi shl 8) or rLo
            use05 = !use05
        }
        return count
    }

    fun uacClaimInterface(fd: Int, interfaceNumber: Int): Int =
        if (isLoaded) nativeUacClaimInterface(fd, interfaceNumber) else -1

    fun uacReleaseInterface(fd: Int, interfaceNumber: Int): Int =
        if (isLoaded) nativeUacReleaseInterface(fd, interfaceNumber) else -1

    fun uacSetInterface(fd: Int, interfaceNumber: Int, altSetting: Int): Int =
        if (isLoaded) nativeUacSetInterface(fd, interfaceNumber, altSetting) else -1

    fun uacSubmitIsoPacket(
        fd: Int,
        endpointAddress: Int,
        data: ByteArray,
        length: Int,
        packetSize: Int,
    ): Int = if (isLoaded) nativeUacSubmitIsoPacket(fd, endpointAddress, data, length, packetSize) else -1
}
