#include <jni.h>
#include <cmath>
#include <cstdint>
#include <cstdlib>
#include <cstring>
#include <vector>
#include <cerrno>
#include <sys/ioctl.h>
#include <linux/usbdevice_fs.h>

namespace {
constexpr double kPi = 3.14159265358979323846;

// Filtro FIR janela de Hann para dizimação rápida de DSD 1-bit para PCM Float32
void buildRaisedCosineKernel(int taps, std::vector<float>& kernel) {
    kernel.resize(taps);
    double sum = 0.0;
    for (int i = 0; i < taps; ++i) {
        double w = 0.5 * (1.0 - std::cos((2.0 * kPi * (i + 0.5)) / taps));
        kernel[i] = static_cast<float>(w);
        sum += w;
    }
    if (sum > 0.0) {
        for (int i = 0; i < taps; ++i) {
            kernel[i] = static_cast<float>(kernel[i] / sum);
        }
    }
}
} // namespace

extern "C" {

JNIEXPORT jint JNICALL
Java_com_krillion_music_nativeaudio_KrillionNativeAudio_nativeDecimateDsdToFloat(
    JNIEnv* env,
    jobject /* thiz */,
    jbyteArray dsdBytes,
    jint byteCount,
    jboolean lsbFirst,
    jint decimationFactor,
    jfloatArray outPcm
) {
    if (dsdBytes == nullptr || outPcm == nullptr || byteCount <= 0) return 0;
    const int dec = (decimationFactor == 8 || decimationFactor == 16) ? decimationFactor : 8;
    const int totalBits = byteCount * 8;
    const int outCapacity = env->GetArrayLength(outPcm);
    const int frames = totalBits / dec;
    const int safeFrames = (frames < outCapacity) ? frames : outCapacity;
    if (safeFrames <= 0) return 0;

    jbyte* inPtr = env->GetByteArrayElements(dsdBytes, nullptr);
    jfloat* outPtr = env->GetFloatArrayElements(outPcm, nullptr);
    if (inPtr == nullptr || outPtr == nullptr) {
        if (inPtr != nullptr) env->ReleaseByteArrayElements(dsdBytes, inPtr, JNI_ABORT);
        if (outPtr != nullptr) env->ReleaseFloatArrayElements(outPcm, outPtr, JNI_ABORT);
        return 0;
    }

    std::vector<float> kernel;
    buildRaisedCosineKernel(dec, kernel);

    for (int f = 0; f < safeFrames; ++f) {
        float acc = 0.0f;
        const int bitBase = f * dec;
        for (int k = 0; k < dec; ++k) {
            const int bitIdx = bitBase + k;
            const uint8_t b = static_cast<uint8_t>(inPtr[bitIdx >> 3]);
            const int shift = lsbFirst ? (bitIdx & 7) : (7 - (bitIdx & 7));
            const float sample = ((b >> shift) & 1) ? 1.0f : -1.0f;
            acc += sample * kernel[k];
        }
        outPtr[f] = acc;
    }

    env->ReleaseByteArrayElements(dsdBytes, inPtr, JNI_ABORT);
    env->ReleaseFloatArrayElements(outPcm, outPtr, 0);
    return safeFrames;
}

JNIEXPORT jint JNICALL
Java_com_krillion_music_nativeaudio_KrillionNativeAudio_nativePackDoP24(
    JNIEnv* env,
    jobject /* thiz */,
    jbyteArray leftDsd,
    jbyteArray rightDsd,
    jint pairCount,
    jboolean startMarker05,
    jintArray outFrames
) {
    if (leftDsd == nullptr || rightDsd == nullptr || outFrames == nullptr || pairCount <= 0) {
        return 0;
    }
    const int leftLen = env->GetArrayLength(leftDsd);
    const int rightLen = env->GetArrayLength(rightDsd);
    const int outLen = env->GetArrayLength(outFrames);
    const int maxPairsFromBytes = ((leftLen < rightLen) ? leftLen : rightLen) / 2;
    const int maxPairsFromOut = outLen / 2;
    int count = pairCount;
    if (count > maxPairsFromBytes) count = maxPairsFromBytes;
    if (count > maxPairsFromOut) count = maxPairsFromOut;
    if (count <= 0) return 0;

    jbyte* lPtr = env->GetByteArrayElements(leftDsd, nullptr);
    jbyte* rPtr = env->GetByteArrayElements(rightDsd, nullptr);
    jint* oPtr = env->GetIntArrayElements(outFrames, nullptr);
    if (lPtr == nullptr || rPtr == nullptr || oPtr == nullptr) {
        if (lPtr != nullptr) env->ReleaseByteArrayElements(leftDsd, lPtr, JNI_ABORT);
        if (rPtr != nullptr) env->ReleaseByteArrayElements(rightDsd, rPtr, JNI_ABORT);
        if (oPtr != nullptr) env->ReleaseIntArrayElements(outFrames, oPtr, JNI_ABORT);
        return 0;
    }

    bool use05 = (startMarker05 == JNI_TRUE);
    for (int i = 0; i < count; ++i) {
        const uint32_t marker = use05 ? 0x05u : 0xFAu;
        const int srcIdx = i * 2;
        const uint32_t lHi = static_cast<uint8_t>(lPtr[srcIdx]);
        const uint32_t lLo = static_cast<uint8_t>(lPtr[srcIdx + 1]);
        const uint32_t rHi = static_cast<uint8_t>(rPtr[srcIdx]);
        const uint32_t rLo = static_cast<uint8_t>(rPtr[srcIdx + 1]);
        // Empacota DoP 24-bit dentro de int32: [0x00 | marker | dsd_hi | dsd_lo]
        oPtr[i * 2] = static_cast<jint>((marker << 16) | (lHi << 8) | lLo);
        oPtr[i * 2 + 1] = static_cast<jint>((marker << 16) | (rHi << 8) | rLo);
        use05 = !use05;
    }

    env->ReleaseByteArrayElements(leftDsd, lPtr, JNI_ABORT);
    env->ReleaseByteArrayElements(rightDsd, rPtr, JNI_ABORT);
    env->ReleaseIntArrayElements(outFrames, oPtr, 0);
    return count;
}

JNIEXPORT jint JNICALL
Java_com_krillion_music_nativeaudio_KrillionNativeAudio_nativeUacClaimInterface(
    JNIEnv* /* env */,
    jobject /* thiz */,
    jint fd,
    jint interfaceNumber
) {
    if (fd < 0) return -EINVAL;
    unsigned int iface = static_cast<unsigned int>(interfaceNumber);
    return ioctl(fd, USBDEVFS_CLAIMINTERFACE, &iface) == 0 ? 0 : -errno;
}

JNIEXPORT jint JNICALL
Java_com_krillion_music_nativeaudio_KrillionNativeAudio_nativeUacReleaseInterface(
    JNIEnv* /* env */,
    jobject /* thiz */,
    jint fd,
    jint interfaceNumber
) {
    if (fd < 0) return -EINVAL;
    unsigned int iface = static_cast<unsigned int>(interfaceNumber);
    return ioctl(fd, USBDEVFS_RELEASEINTERFACE, &iface) == 0 ? 0 : -errno;
}

JNIEXPORT jint JNICALL
Java_com_krillion_music_nativeaudio_KrillionNativeAudio_nativeUacSetInterface(
    JNIEnv* /* env */,
    jobject /* thiz */,
    jint fd,
    jint interfaceNumber,
    jint altSetting
) {
    if (fd < 0) return -EINVAL;
    struct usbdevfs_setinterface setIf{};
    setIf.interface = static_cast<unsigned int>(interfaceNumber);
    setIf.altsetting = static_cast<unsigned int>(altSetting);
    return ioctl(fd, USBDEVFS_SETINTERFACE, &setIf) == 0 ? 0 : -errno;
}

JNIEXPORT jint JNICALL
Java_com_krillion_music_nativeaudio_KrillionNativeAudio_nativeUacSubmitIsoPacket(
    JNIEnv* env,
    jobject /* thiz */,
    jint fd,
    jint endpointAddress,
    jbyteArray data,
    jint length,
    jint packetSize
) {
    if (fd < 0 || data == nullptr || length <= 0 || packetSize <= 0) return -EINVAL;
    const int arrLen = env->GetArrayLength(data);
    const int safeLen = (length < arrLen) ? length : arrLen;
    const int numPackets = (safeLen + packetSize - 1) / packetSize;
    if (numPackets <= 0 || numPackets > 64) return -EINVAL;

    jbyte* bufPtr = env->GetByteArrayElements(data, nullptr);
    if (bufPtr == nullptr) return -ENOMEM;

    const size_t urbSize = sizeof(struct usbdevfs_urb) +
        static_cast<size_t>(numPackets) * sizeof(struct usbdevfs_iso_packet_desc);
    auto* urb = static_cast<struct usbdevfs_urb*>(std::calloc(1, urbSize));
    if (urb == nullptr) {
        env->ReleaseByteArrayElements(data, bufPtr, JNI_ABORT);
        return -ENOMEM;
    }

    urb->type = USBDEVFS_URB_TYPE_ISO;
    urb->endpoint = static_cast<unsigned char>(endpointAddress);
    urb->flags = USBDEVFS_URB_ISO_ASAP;
    urb->buffer = bufPtr;
    urb->buffer_length = safeLen;
    urb->number_of_packets = numPackets;

    int remaining = safeLen;
    for (int i = 0; i < numPackets; ++i) {
        const int sz = (remaining < packetSize) ? remaining : packetSize;
        urb->iso_frame_desc[i].length = static_cast<unsigned int>(sz);
        remaining -= sz;
    }

    int rc = ioctl(fd, USBDEVFS_SUBMITURB, urb);
    if (rc == 0) {
        struct usbdevfs_urb* reaped = nullptr;
        rc = ioctl(fd, USBDEVFS_REAPURB, &reaped);
        if (rc != 0) rc = -errno;
    } else {
        rc = -errno;
    }

    std::free(urb);
    env->ReleaseByteArrayElements(data, bufPtr, JNI_ABORT);
    return rc;
}

} // extern "C"
