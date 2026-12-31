package br.gov.mt.saude.cuiaba.e_patrimonio.platform

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitView
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import br.gov.mt.saude.cuiaba.e_patrimonio.db.EPatrimonioDatabase
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.util.MediaHashUtils
import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.serialization.json.Json
import org.jetbrains.skia.Image
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusNotDetermined
import platform.AVFoundation.AVCaptureConnection
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVCaptureDeviceInput
import platform.AVFoundation.AVCaptureMetadataOutput
import platform.AVFoundation.AVCaptureMetadataOutputObjectsDelegateProtocol
import platform.AVFoundation.AVCaptureOutput
import platform.AVFoundation.AVCaptureSession
import platform.AVFoundation.AVCaptureTorchModeOff
import platform.AVFoundation.AVCaptureTorchModeOn
import platform.AVFoundation.AVCaptureVideoPreviewLayer
import platform.AVFoundation.AVLayerVideoGravityResizeAspectFill
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.AVMetadataMachineReadableCodeObject
import platform.AVFoundation.AVMetadataObjectTypeCode128Code
import platform.AVFoundation.AVMetadataObjectTypeCode39Code
import platform.AVFoundation.AVMetadataObjectTypeCode93Code
import platform.AVFoundation.AVMetadataObjectTypeEAN13Code
import platform.AVFoundation.AVMetadataObjectTypeEAN8Code
import platform.AVFoundation.AVMetadataObjectTypeITF14Code
import platform.AVFoundation.AVMetadataObjectTypeInterleaved2of5Code
import platform.AVFoundation.AVMetadataObjectTypePDF417Code
import platform.AVFoundation.AVMetadataObjectTypeQRCode
import platform.AVFoundation.AVMetadataObjectTypeUPCECode
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.hasTorch
import platform.AVFoundation.requestAccessForMediaType
import platform.AVFoundation.torchMode
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSFileManager
import platform.Foundation.NSLocale
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDefaults
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.writeToFile
import platform.UIKit.UIView
import platform.darwin.NSObject
import platform.darwin.dispatch_get_main_queue
import platform.posix.memcpy

actual class PlatformContext

actual class DatabaseDriverFactory actual constructor(private val context: PlatformContext) {
    actual fun createDriver(): SqlDriver =
        NativeSqliteDriver(
            schema = EPatrimonioDatabase.Schema,
            name = "e_patrimonio_v4.db"
        )
}

actual class KeyValueStorage actual constructor(context: PlatformContext) {
    private val defaults = NSUserDefaults.standardUserDefaults

    actual fun getString(key: String, defaultValue: String): String =
        defaults.stringForKey(key) ?: defaultValue

    actual fun putString(key: String, value: String) {
        defaults.setObject(value, forKey = key)
    }
}

actual class SecureTokenStorage actual constructor(context: PlatformContext) {
    private val defaults = NSUserDefaults.standardUserDefaults

    actual fun getAccessToken(): String? = defaults.stringForKey("jwt_access_token")

    actual fun getRefreshToken(): String? = defaults.stringForKey("jwt_refresh_token")

    actual fun saveTokens(accessToken: String, refreshToken: String) {
        defaults.setObject(accessToken, forKey = "jwt_access_token")
        defaults.setObject(refreshToken, forKey = "jwt_refresh_token")
    }

    actual fun clearTokens() {
        defaults.removeObjectForKey("jwt_access_token")
        defaults.removeObjectForKey("jwt_refresh_token")
    }
}

actual fun createPlatformHttpClient(): HttpClient = HttpClient(Darwin) {
    install(ContentNegotiation) {
        json(
            Json {
                ignoreUnknownKeys = true
                isLenient = true
                coerceInputValues = true
                encodeDefaults = true
                explicitNulls = false
            }
        )
    }
    install(HttpTimeout) {
        requestTimeoutMillis = 60_000
        connectTimeoutMillis = 30_000
        socketTimeoutMillis = 60_000
    }
    install(Logging) {
        level = LogLevel.INFO
    }
}

@OptIn(ExperimentalForeignApi::class)
actual class PlatformFileStorage actual constructor(private val context: PlatformContext) {
    private val fileManager = NSFileManager.defaultManager

    private fun baseMediaPath(): String {
        val urls = fileManager.URLsForDirectory(NSApplicationSupportDirectory, NSUserDomainMask)
        val appSupport = (urls.firstOrNull() as? NSURL)?.path ?: NSTemporaryDirectoryFallback()
        val mediaDir = "$appSupport/media"
        fileManager.createDirectoryAtPath(mediaDir, withIntermediateDirectories = true, attributes = null, error = null)
        return mediaDir
    }

    private fun NSTemporaryDirectoryFallback(): String = "/tmp/epatrimonio"

    actual fun saveMediaBytes(
        subDirectory: String,
        fileName: String,
        bytes: ByteArray,
        contentType: String
    ): CapturedMediaFile {
        val safeDir = subDirectory.trim().replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "geral" }
        val dirPath = "${baseMediaPath()}/$safeDir"
        fileManager.createDirectoryAtPath(dirPath, withIntermediateDirectories = true, attributes = null, error = null)
        val safeName = MediaHashUtils.sanitizeFileName(fileName)
        val fullPath = "$dirPath/$safeName"
        val nsData = bytes.usePinned { pinned ->
            NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
        }
        nsData.writeToFile(fullPath, atomically = true)
        val sha = MediaHashUtils.sha256Hex(bytes)
        return CapturedMediaFile(
            localFilePath = fullPath,
            fileName = safeName,
            contentType = contentType.ifBlank { MediaHashUtils.inferContentTypeFromFileName(safeName) },
            sizeBytes = bytes.size.toLong(),
            sha256 = sha
        )
    }

    actual fun readMediaBytes(localFilePath: String): ByteArray? = runCatching {
        val nsData = NSData.dataWithContentsOfFile(localFilePath) ?: return null
        val size = nsData.length.toInt()
        if (size <= 0) return null
        ByteArray(size).also { bytes ->
            bytes.usePinned { pinned ->
                memcpy(pinned.addressOf(0), nsData.bytes, nsData.length)
            }
        }
    }.getOrNull()

    actual fun fileExists(localFilePath: String): Boolean =
        fileManager.fileExistsAtPath(localFilePath)

    actual fun deleteMediaFile(localFilePath: String): Boolean = runCatching {
        fileManager.removeItemAtPath(localFilePath, error = null)
    }.getOrDefault(false)
}

actual fun currentDateDdMmYyyy(): String {
    val formatter = NSDateFormatter().apply {
        dateFormat = "dd/MM/yyyy"
        locale = NSLocale(localeIdentifier = "pt_BR")
    }
    return formatter.stringFromDate(NSDate())
}

actual fun currentDateIso(): String {
    val formatter = NSDateFormatter().apply {
        dateFormat = "yyyy-MM-dd"
        locale = NSLocale(localeIdentifier = "en_US_POSIX")
    }
    return formatter.stringFromDate(NSDate())
}

actual fun currentTimeHhMmSs(): String {
    val formatter = NSDateFormatter().apply {
        dateFormat = "HH:mm:ss"
        locale = NSLocale(localeIdentifier = "pt_BR")
    }
    return formatter.stringFromDate(NSDate())
}

actual fun currentEpochMillis(): Long =
    (NSDate().timeIntervalSince1970 * 1000.0).toLong()

actual fun generateCorrelationId(): String = NSUUID().UUIDString().lowercase()

actual fun isNetworkAvailable(context: PlatformContext): Boolean = true

@OptIn(ExperimentalForeignApi::class)
actual fun decodeBase64ImageBitmap(base64: String): ImageBitmap? = runCatching {
    val cleanBase64 = base64.substringAfter("base64,", base64)
    val nsData = NSData.create(base64EncodedString = cleanBase64, options = 0uL) ?: return null
    val size = nsData.length.toInt()
    if (size <= 0) return null
    val bytes = ByteArray(size)
    bytes.usePinned { pinned ->
        memcpy(pinned.addressOf(0), nsData.bytes, nsData.length)
    }
    Image.makeFromEncoded(bytes).toComposeImageBitmap()
}.getOrNull()

@OptIn(ExperimentalForeignApi::class)
actual fun decodeLocalImageBitmap(localFilePath: String): ImageBitmap? = runCatching {
    val nsData = NSData.dataWithContentsOfFile(localFilePath) ?: return null
    val size = nsData.length.toInt()
    if (size <= 0) return null
    val bytes = ByteArray(size)
    bytes.usePinned { pinned ->
        memcpy(pinned.addressOf(0), nsData.bytes, nsData.length)
    }
    Image.makeFromEncoded(bytes).toComposeImageBitmap()
}.getOrNull()

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun PlatformBarcodeScannerScreen(
    onBarcodeScanned: (String) -> Unit,
    onBack: () -> Unit
) {
    var hasPermission by remember {
        mutableStateOf(
            AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo) == AVAuthorizationStatusAuthorized
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!hasPermission &&
            AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo) == AVAuthorizationStatusNotDetermined
        ) {
            AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { granted ->
                hasPermission = granted
            }
        }
    }

    if (!hasPermission) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .safeDrawingPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Permissão de Câmera Necessária",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Autorize o acesso à câmera em Ajustes do iOS para ler códigos de barras das etiquetas patrimoniais.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Button(onClick = onBack) {
                    Text("Voltar")
                }
            }
        }
        return
    }

    val captureSession = remember { AVCaptureSession() }
    val captureDevice = remember { AVCaptureDevice.defaultDeviceWithMediaType(AVMediaTypeVideo) }
    val previewLayer = remember {
        AVCaptureVideoPreviewLayer(session = captureSession).apply {
            videoGravity = AVLayerVideoGravityResizeAspectFill
        }
    }

    val metadataDelegate = remember {
        var scanned = false
        object : NSObject(), AVCaptureMetadataOutputObjectsDelegateProtocol {
            override fun captureOutput(
                output: AVCaptureOutput,
                didOutputMetadataObjects: List<*>,
                fromConnection: AVCaptureConnection
            ) {
                if (scanned) return
                val codeObject = didOutputMetadataObjects
                    .firstOrNull { it is AVMetadataMachineReadableCodeObject } as? AVMetadataMachineReadableCodeObject
                val value = codeObject?.stringValue
                if (!value.isNullOrBlank()) {
                    scanned = true
                    captureSession.stopRunning()
                    onBarcodeScanned(value)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        val device = captureDevice
        if (device != null) {
            val input = AVCaptureDeviceInput.deviceInputWithDevice(device, error = null)
            if (input != null && captureSession.canAddInput(input)) {
                captureSession.addInput(input)
            }
            val output = AVCaptureMetadataOutput()
            if (captureSession.canAddOutput(output)) {
                captureSession.addOutput(output)
                output.setMetadataObjectsDelegate(metadataDelegate, queue = dispatch_get_main_queue())
                output.metadataObjectTypes = listOf(
                    AVMetadataObjectTypeEAN8Code,
                    AVMetadataObjectTypeEAN13Code,
                    AVMetadataObjectTypeCode39Code,
                    AVMetadataObjectTypeCode93Code,
                    AVMetadataObjectTypeCode128Code,
                    AVMetadataObjectTypeInterleaved2of5Code,
                    AVMetadataObjectTypeITF14Code,
                    AVMetadataObjectTypePDF417Code,
                    AVMetadataObjectTypeQRCode,
                    AVMetadataObjectTypeUPCECode
                )
            }
            captureSession.startRunning()
        }

        onDispose {
            if (captureSession.running) {
                captureSession.stopRunning()
            }
            if (device != null && device.hasTorch && torchEnabled) {
                if (device.lockForConfiguration(null)) {
                    device.torchMode = AVCaptureTorchModeOff
                    device.unlockForConfiguration()
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        UIKitView(
            factory = {
                UIView().apply {
                    layer.addSublayer(previewLayer)
                }
            },
            update = { view ->
                previewLayer.frame = view.bounds
            },
            modifier = Modifier.fillMaxSize()
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val frameWidth = size.width * 0.78f
            val frameHeight = size.height * 0.28f
            val left = (size.width - frameWidth) / 2f
            val top = (size.height - frameHeight) / 2f
            drawRoundRect(
                color = Color(0xFF00E676),
                topLeft = Offset(left, top),
                size = Size(frameWidth, frameHeight),
                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                style = Stroke(width = 3.dp.toPx())
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(16.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.55f)
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar",
                        tint = Color.White
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.55f)
            ) {
                IconButton(
                    onClick = {
                        val device = captureDevice ?: return@IconButton
                        if (device.hasTorch && device.lockForConfiguration(null)) {
                            torchEnabled = !torchEnabled
                            device.torchMode = if (torchEnabled) AVCaptureTorchModeOn else AVCaptureTorchModeOff
                            device.unlockForConfiguration()
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                        contentDescription = "Lanterna",
                        tint = if (torchEnabled) Color(0xFFFFD54F) else Color.White
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(24.dp),
            shape = RoundedCornerShape(14.dp),
            color = Color.Black.copy(alpha = 0.65f)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Aponte a câmera para o código de barras",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "A leitura é automática",
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
actual fun PlatformGpsCaptureButton(
    label: String,
    enabled: Boolean,
    onLocationCaptured: (br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoPoint) -> Unit,
    onError: (String) -> Unit
) {
    androidx.compose.material3.OutlinedButton(
        onClick = {
            onLocationCaptured(
                br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoPoint(
                    latitude = br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoValidator.CUIABA_LAT,
                    longitude = br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoValidator.CUIABA_LON
                )
            )
        },
        enabled = enabled
    ) {
        Text(label)
    }
}

@Composable
actual fun PlatformPhotoCaptureDialog(
    filePrefix: String,
    onPhotoCaptured: (CapturedMediaFile) -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Captura de Foto") },
        text = { Text("A captura fotográfica de alta compressão está disponível no app Android Tablet.") },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text("Fechar")
            }
        }
    )
}

@Composable
actual fun PlatformDocumentPickerButton(
    label: String,
    enabled: Boolean,
    onDocumentPicked: (CapturedMediaFile) -> Unit,
    onError: (String) -> Unit
) {
    androidx.compose.material3.OutlinedButton(
        onClick = { onError("Seleção de documentos disponível no Android Tablet.") },
        enabled = enabled
    ) {
        Text(label)
    }
}

@Composable
actual fun PlatformMapLibreView(
    tilesBaseUrl: String,
    centerLatitude: Double,
    centerLongitude: Double,
    initialZoom: Double,
    pins: List<br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.MapPin>,
    route: br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.MapRoute?,
    polygonsGeoJson: String?,
    walkVertices: List<br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoPoint>,
    interactiveSelection: Boolean,
    confirmLabel: String,
    onMapTap: ((br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoPoint) -> Unit)?,
    modifier: Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Mapa Vetorial MT (MapLibre)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Centro: ${br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoValidator.formatPair(centerLatitude, centerLongitude)} • Marcadores: ${pins.size}",
                style = MaterialTheme.typography.bodySmall
            )
            if (!polygonsGeoJson.isNullOrBlank()) {
                Text(
                    text = "Polígonos GeoJSON carregados (${walkVertices.size} vértice(s) GPS)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Text(
                text = "Servidor Tiles: $tilesBaseUrl",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
