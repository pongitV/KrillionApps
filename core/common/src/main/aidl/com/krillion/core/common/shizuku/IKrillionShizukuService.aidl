package com.krillion.core.common.shizuku;

interface IKrillionShizukuService {
    void destroy() = 16777114;
    int getUid() = 1;
    String execShell(String command) = 2;
}
