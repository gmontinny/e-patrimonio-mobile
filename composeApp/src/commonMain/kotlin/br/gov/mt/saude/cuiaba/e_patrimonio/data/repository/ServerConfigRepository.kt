package br.gov.mt.saude.cuiaba.e_patrimonio.data.repository

import br.gov.mt.saude.cuiaba.e_patrimonio.config.AppEnvConfig
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.KeyValueStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ServerConfigRepository(
    private val storage: KeyValueStorage
) {
    private val _baseUrl = MutableStateFlow(loadSavedUrl())
    val baseUrl: StateFlow<String> = _baseUrl.asStateFlow()

    private val _tilesBaseUrl = MutableStateFlow(loadSavedTilesUrl())
    val tilesBaseUrl: StateFlow<String> = _tilesBaseUrl.asStateFlow()

    fun getCurrentBaseUrl(): String = _baseUrl.value

    fun getCurrentTilesBaseUrl(): String = _tilesBaseUrl.value

    fun updateBaseUrl(rawUrl: String): Result<String> {
        val normalized = normalizeApiUrl(rawUrl)
        if (!normalized.startsWith("http://") && !normalized.startsWith("https://")) {
            return Result.failure(IllegalArgumentException("A URL deve começar com http:// ou https://"))
        }
        storage.putString(KEY_BASE_URL, normalized)
        _baseUrl.value = normalized
        return Result.success(normalized)
    }

    fun updateTilesBaseUrl(rawUrl: String): Result<String> {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) {
            storage.putString(KEY_TILES_URL, DEFAULT_TILES_URL)
            _tilesBaseUrl.value = DEFAULT_TILES_URL
            return Result.success(DEFAULT_TILES_URL)
        }
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            return Result.failure(IllegalArgumentException("A URL do servidor de tiles deve começar com http:// ou https://"))
        }
        storage.putString(KEY_TILES_URL, trimmed)
        _tilesBaseUrl.value = trimmed
        return Result.success(trimmed)
    }

    fun resetToDefault() {
        storage.putString(KEY_BASE_URL, DEFAULT_BASE_URL)
        storage.putString(KEY_TILES_URL, DEFAULT_TILES_URL)
        _baseUrl.value = DEFAULT_BASE_URL
        _tilesBaseUrl.value = DEFAULT_TILES_URL
    }

    private fun loadSavedUrl(): String {
        val saved = storage.getString(KEY_BASE_URL, DEFAULT_BASE_URL)
        // Migra automaticamente a URL legada (/patrimonio/) para a API v1 padrão
        if (saved.contains("/patrimonio/") && !saved.contains("/api/v1")) {
            return DEFAULT_BASE_URL
        }
        return normalizeApiUrl(saved)
    }

    private fun loadSavedTilesUrl(): String =
        storage.getString(KEY_TILES_URL, DEFAULT_TILES_URL).trim().trimEnd('/')

    private fun normalizeApiUrl(url: String): String {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return DEFAULT_BASE_URL
        return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
    }

    companion object {
        private const val KEY_BASE_URL = "server_base_url_v1"
        private const val KEY_TILES_URL = "martin_tiles_base_url"
        val ENV_NAME: String = AppEnvConfig.ENV_NAME
        val DEFAULT_BASE_URL: String = AppEnvConfig.DEFAULT_API_BASE_URL
        val DEFAULT_TILES_URL: String = AppEnvConfig.DEFAULT_TILES_BASE_URL
    }
}
