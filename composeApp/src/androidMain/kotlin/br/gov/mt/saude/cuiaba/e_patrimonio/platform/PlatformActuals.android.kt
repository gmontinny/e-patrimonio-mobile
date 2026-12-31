package br.gov.mt.saude.cuiaba.e_patrimonio.platform

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageAnalysis
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import br.gov.mt.saude.cuiaba.e_patrimonio.db.EPatrimonioDatabase
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.util.MediaHashUtils
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

actual class PlatformContext(val androidContext: Context)

actual class DatabaseDriverFactory actual constructor(private val context: PlatformContext) {
    actual fun createDriver(): SqlDriver =
        AndroidSqliteDriver(
            schema = EPatrimonioDatabase.Schema,
            context = context.androidContext,
            name = "e_patrimonio_v4.db"
        )
}

actual class KeyValueStorage actual constructor(context: PlatformContext) {
    private val prefs = context.androidContext.getSharedPreferences(
        "epatrimonio_prefs",
        Context.MODE_PRIVATE
    )

    actual fun getString(key: String, defaultValue: String): String =
        prefs.getString(key, defaultValue) ?: defaultValue

    actual fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }
}

actual class SecureTokenStorage actual constructor(context: PlatformContext) {
    private val prefs = createEncryptedPrefs(context.androidContext)

    actual fun getAccessToken(): String? = prefs.getString(KEY_ACCESS_TOKEN, null)

    actual fun getRefreshToken(): String? = prefs.getString(KEY_REFRESH_TOKEN, null)

    actual fun saveTokens(accessToken: String, refreshToken: String) {
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .apply()
    }

    actual fun clearTokens() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .apply()
    }

    companion object {
        private const val FILE_NAME = "epatrimonio_secure_tokens"
        private const val KEY_ACCESS_TOKEN = "jwt_access_token"
        private const val KEY_REFRESH_TOKEN = "jwt_refresh_token"

        @Suppress("DEPRECATION")
        private fun createEncryptedPrefs(context: Context): android.content.SharedPreferences =
            runCatching {
                val masterKey = androidx.security.crypto.MasterKey.Builder(context)
                    .setKeyScheme(androidx.security.crypto.MasterKey.KeyScheme.AES256_GCM)
                    .build()
                androidx.security.crypto.EncryptedSharedPreferences.create(
                    context,
                    FILE_NAME,
                    masterKey,
                    androidx.security.crypto.EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    androidx.security.crypto.EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
            }.getOrElse {
                context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            }
    }
}

actual fun createPlatformHttpClient(): HttpClient = HttpClient(OkHttp) {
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

actual class PlatformFileStorage actual constructor(private val context: PlatformContext) {
    private val mediaRoot: File
        get() = File(context.androidContext.filesDir, "media").apply {
            if (!exists()) mkdirs()
        }

    actual fun saveMediaBytes(
        subDirectory: String,
        fileName: String,
        bytes: ByteArray,
        contentType: String
    ): CapturedMediaFile {
        val safeDir = subDirectory.trim().replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "geral" }
        val targetDir = File(mediaRoot, safeDir).apply { if (!exists()) mkdirs() }
        val safeName = MediaHashUtils.sanitizeFileName(fileName)
        val targetFile = File(targetDir, safeName)
        targetFile.writeBytes(bytes)
        val sha = MediaHashUtils.sha256Hex(bytes)
        return CapturedMediaFile(
            localFilePath = targetFile.absolutePath,
            fileName = safeName,
            contentType = contentType.ifBlank { MediaHashUtils.inferContentTypeFromFileName(safeName) },
            sizeBytes = bytes.size.toLong(),
            sha256 = sha
        )
    }

    actual fun readMediaBytes(localFilePath: String): ByteArray? = runCatching {
        val file = File(localFilePath)
        if (file.exists() && file.isFile) file.readBytes() else null
    }.getOrNull()

    actual fun fileExists(localFilePath: String): Boolean = runCatching {
        val file = File(localFilePath)
        file.exists() && file.isFile && file.length() > 0L
    }.getOrDefault(false)

    actual fun deleteMediaFile(localFilePath: String): Boolean = runCatching {
        val file = File(localFilePath)
        file.exists() && file.delete()
    }.getOrDefault(false)
}

actual fun currentDateDdMmYyyy(): String =
    SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(Date())

actual fun currentDateIso(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

actual fun currentTimeHhMmSs(): String =
    SimpleDateFormat("HH:mm:ss", Locale("pt", "BR")).format(Date())

actual fun currentEpochMillis(): Long = System.currentTimeMillis()

actual fun generateCorrelationId(): String = UUID.randomUUID().toString()

actual fun isNetworkAvailable(context: PlatformContext): Boolean = runCatching {
    val cm = context.androidContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
        ?: return false
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
}.getOrDefault(true)

actual fun decodeBase64ImageBitmap(base64: String): ImageBitmap? = runCatching {
    val cleanBase64 = base64.substringAfter("base64,", base64)
    val bytes = Base64.decode(cleanBase64, Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
}.getOrNull()

actual fun decodeLocalImageBitmap(localFilePath: String): ImageBitmap? = runCatching {
    val file = File(localFilePath)
    if (!file.exists() || !file.isFile) return null
    BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
}.getOrNull()

@Composable
actual fun PlatformBarcodeScannerScreen(
    onBarcodeScanned: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (!hasCameraPermission) {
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
                    text = "Autorize o acesso à câmera para ler códigos de barras e QR Codes das etiquetas patrimoniais.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text("Permitir Câmera")
                }
                Button(onClick = onBack) {
                    Text("Voltar")
                }
            }
        }
        return
    }

    val cameraController = remember { LifecycleCameraController(context) }
    val alreadyScanned = remember { AtomicBoolean(false) }

    val barcodeScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
            .build()
        BarcodeScanning.getClient(options)
    }

    DisposableEffect(lifecycleOwner) {
        val executor = ContextCompat.getMainExecutor(context)
        cameraController.setImageAnalysisAnalyzer(
            executor,
            MlKitAnalyzer(
                listOf(barcodeScanner),
                ImageAnalysis.COORDINATE_SYSTEM_VIEW_REFERENCED,
                executor
            ) { result ->
                val barcodes = result?.getValue(barcodeScanner).orEmpty()
                val rawValue = barcodes.firstNotNullOfOrNull { it.rawValue }
                if (!rawValue.isNullOrBlank() && alreadyScanned.compareAndSet(false, true)) {
                    onBarcodeScanned(rawValue)
                }
            }
        )
        cameraController.bindToLifecycle(lifecycleOwner)

        onDispose {
            cameraController.unbind()
            barcodeScanner.close()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).apply {
                    controller = cameraController
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Moldura visual do leitor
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

        // Barra superior (Voltar + Lanterna)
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
                        torchEnabled = !torchEnabled
                        cameraController.enableTorch(torchEnabled)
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

        // Instrução inferior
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
