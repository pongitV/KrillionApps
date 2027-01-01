package com.krillion.core.common.shizuku;

import android.os.ParcelFileDescriptor;

interface IKrillionShizukuService {
    void destroy() = 16777114;
    int getUid() = 1;
    String execShell(String command) = 2;
    String installApkFd(in ParcelFileDescriptor pfd, long sizeBytes, boolean allowDowngrade, boolean selfUpdate, String relaunchPackage) = 3;
    String execute(String command, String input, long timeoutMs) = 4;
}
