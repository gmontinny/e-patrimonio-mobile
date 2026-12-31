package br.gov.mt.saude.cuiaba.e_patrimonio.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import app.cash.sqldelight.db.SqlDriver
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoPoint
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.MapPin
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.MapRoute
import io.ktor.client.HttpClient

data class CapturedMediaFile(
    val localFilePath: String,
    val fileName: String,
    val contentType: String,
    val sizeBytes: Long,
    val sha256: String
)

expect class PlatformContext

expect class DatabaseDriverFactory(context: PlatformContext) {
    fun createDriver(): SqlDriver
}

expect class KeyValueStorage(context: PlatformContext) {
    fun getString(key: String, defaultValue: String): String
    fun putString(key: String, value: String)
}

/**
 * Armazenamento cifrado local para tokens JWT (`accessToken` e `refreshToken`).
 * Nunca persiste senhas em texto puro.
 */
expect class SecureTokenStorage(context: PlatformContext) {
    fun getAccessToken(): String?
    fun getRefreshToken(): String?
    fun saveTokens(accessToken: String, refreshToken: String)
    fun clearTokens()
}

/**
 * Armazenamento privado de mídia Offline-First (sem Base64 no SQLite):
 * - Android: `filesDir/media/`
 * - iOS: `Application Support/media/`
 */
expect class PlatformFileStorage(context: PlatformContext) {
    fun saveMediaBytes(
        subDirectory: String,
        fileName: String,
        bytes: ByteArray,
        contentType: String = "image/jpeg"
    ): CapturedMediaFile

    fun readMediaBytes(localFilePath: String): ByteArray?
    fun fileExists(localFilePath: String): Boolean
    fun deleteMediaFile(localFilePath: String): Boolean
}

expect fun createPlatformHttpClient(): HttpClient

expect fun currentDateDdMmYyyy(): String

expect fun currentDateIso(): String

expect fun currentTimeHhMmSs(): String

expect fun currentEpochMillis(): Long

expect fun generateCorrelationId(): String

expect fun isNetworkAvailable(context: PlatformContext): Boolean

expect fun decodeBase64ImageBitmap(base64: String): ImageBitmap?

expect fun decodeLocalImageBitmap(localFilePath: String): ImageBitmap?

@Composable
expect fun PlatformBarcodeScannerScreen(
    onBarcodeScanned: (String) -> Unit,
    onBack: () -> Unit
)

@Composable
expect fun PlatformGpsCaptureButton(
    label: String = "Capturar GPS",
    enabled: Boolean = true,
    onLocationCaptured: (GeoPoint) -> Unit,
    onError: (String) -> Unit
)

@Composable
expect fun PlatformPhotoCaptureDialog(
    filePrefix: String = "bem",
    onPhotoCaptured: (CapturedMediaFile) -> Unit,
    onDismiss: () -> Unit
)

@Composable
expect fun PlatformDocumentPickerButton(
    label: String = "Anexar PDF / Imagem",
    enabled: Boolean = true,
    onDocumentPicked: (CapturedMediaFile) -> Unit,
    onError: (String) -> Unit
)

@Composable
expect fun PlatformMapLibreView(
    tilesBaseUrl: String,
    centerLatitude: Double,
    centerLongitude: Double,
    initialZoom: Double = 13.5,
    pins: List<MapPin> = emptyList(),
    route: MapRoute? = null,
    polygonsGeoJson: String? = null,
    walkVertices: List<GeoPoint> = emptyList(),
    interactiveSelection: Boolean = false,
    confirmLabel: String = "Confirmar Localização",
    onMapTap: ((GeoPoint) -> Unit)? = null,
    modifier: Modifier = Modifier
)
