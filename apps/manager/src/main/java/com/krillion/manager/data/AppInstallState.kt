package com.krillion.manager.data

/**
 * Estágio detalhado da operação de download e instalação de um APK no Krillion Manager.
 */
enum class AppInstallStage {
    DOWNLOADING,
    INSTALLING_SHIZUKU,
    INSTALLING_NATIVE,
    LAUNCHED_NATIVE,
    INSTALLED_SILENT,
    SELF_UPDATE_SCHEDULED,
    FAILED,
}

/**
 * Estado em tempo real exibido dentro da janela de detalhes do app e no card do catálogo.
 */
data class AppInstallUiState(
    val appId: String,
    val downloadUrl: String,
    val stage: AppInstallStage,
    val progress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,
    val sha256: String? = null,
    val errorDetail: String? = null,
) {
    val isBusy: Boolean
        get() = stage == AppInstallStage.DOWNLOADING ||
            stage == AppInstallStage.INSTALLING_SHIZUKU ||
            stage == AppInstallStage.INSTALLING_NATIVE
}
