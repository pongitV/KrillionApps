package com.krillion.music.nativeaudio

import android.content.Context
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbManager

data class UsbDacInfo(
    val deviceId: Int,
    val deviceName: String,
    val productName: String,
    val vendorId: Int,
    val productId: Int,
    val streamingInterface: Int,
    val altSetting: Int,
    val isoOutEndpoint: Int,
    val maxPacketSize: Int,
)

/**
 * Descoberta e reivindicação direta de interfaces USB Audio Class (UAC 1.0 / 2.0)
 * para transporte isócrono via JNI/usbdevice_fs em Android < 14 (sem root).
 */
object UsbAudioDriver {
    fun findUsbAudioDacs(context: Context): List<UsbDacInfo> {
        val manager = context.getSystemService(Context.USB_SERVICE) as? UsbManager ?: return emptyList()
        val result = mutableListOf<UsbDacInfo>()

        manager.deviceList.values.forEach { device ->
            for (i in 0 until device.interfaceCount) {
                val iface = device.getInterface(i)
                // Classe USB Audio (0x01) + Subclasse Audio Streaming (0x02)
                if (iface.interfaceClass == UsbConstants.USB_CLASS_AUDIO && iface.interfaceSubclass == 2) {
                    for (e in 0 until iface.endpointCount) {
                        val ep = iface.getEndpoint(e)
                        if (ep.type == UsbConstants.USB_ENDPOINT_XFER_ISOC && ep.direction == UsbConstants.USB_DIR_OUT) {
                            result.add(
                                UsbDacInfo(
                                    deviceId = device.deviceId,
                                    deviceName = device.deviceName,
                                    productName = device.productName ?: "USB Audio DAC",
                                    vendorId = device.vendorId,
                                    productId = device.productId,
                                    streamingInterface = iface.id,
                                    altSetting = iface.alternateSetting,
                                    isoOutEndpoint = ep.address,
                                    maxPacketSize = ep.maxPacketSize,
                                ),
                            )
                            break
                        }
                    }
                }
            }
        }
        return result.distinctBy { "${it.deviceId}_${it.streamingInterface}" }
    }

    fun openAndClaim(context: Context, dac: UsbDacInfo): UsbDeviceConnection? {
        val manager = context.getSystemService(Context.USB_SERVICE) as? UsbManager ?: return null
        val device = manager.deviceList.values.firstOrNull { it.deviceId == dac.deviceId } ?: return null
        if (!manager.hasPermission(device)) return null
        val conn = manager.openDevice(device) ?: return null
        val fd = conn.fileDescriptor
        if (KrillionNativeAudio.uacClaimInterface(fd, dac.streamingInterface) != 0) {
            conn.close()
            return null
        }
        if (dac.altSetting > 0) {
            KrillionNativeAudio.uacSetInterface(fd, dac.streamingInterface, dac.altSetting)
        }
        return conn
    }
}
