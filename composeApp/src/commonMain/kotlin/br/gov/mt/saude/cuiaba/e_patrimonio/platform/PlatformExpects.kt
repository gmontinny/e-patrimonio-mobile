package br.gov.mt.saude.cuiaba.e_patrimonio.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import app.cash.sqldelight.db.SqlDriver
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoPoint
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.MapPin
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.MapRoute
import io.ktor.client.HttpClient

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

expect fun createPlatformHttpClient(): HttpClient

expect fun currentDateDdMmYyyy(): String

expect fun currentDateIso(): String

expect fun currentTimeHhMmSs(): String

expect fun currentEpochMillis(): Long

expect fun isNetworkAvailable(context: PlatformContext): Boolean

expect fun decodeBase64ImageBitmap(base64: String): ImageBitmap?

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
    onPhotoCaptured: (base64Jpeg: String) -> Unit,
    onDismiss: () -> Unit
)

@Composable
expect fun PlatformMapLibreView(
    tilesBaseUrl: String,
    centerLatitude: Double,
    centerLongitude: Double,
    initialZoom: Double = 13.5,
    pins: List<MapPin> = emptyList(),
    route: MapRoute? = null,
    interactiveSelection: Boolean = false,
    onMapTap: ((GeoPoint) -> Unit)? = null,
    modifier: Modifier = Modifier
)
