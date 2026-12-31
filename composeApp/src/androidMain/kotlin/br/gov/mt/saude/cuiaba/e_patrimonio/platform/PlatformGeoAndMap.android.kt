package br.gov.mt.saude.cuiaba.e_patrimonio.platform

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.LocationManager
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoPoint
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoValidator
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.MapPin
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.MapRoute
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.util.MediaHashUtils
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.offline.OfflineManager
import org.maplibre.android.offline.OfflineRegion
import org.maplibre.android.offline.OfflineRegionError
import org.maplibre.android.offline.OfflineRegionStatus
import org.maplibre.android.offline.OfflineTilePyramidRegionDefinition
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

// ===================== GPS (FusedLocationProvider + LocationManager fallback) =====================

@Composable
actual fun PlatformGpsCaptureButton(
    label: String,
    enabled: Boolean,
    onLocationCaptured: (GeoPoint) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    var loading by remember { mutableStateOf(false) }

    fun fetchLocation() {
        loading = true
        requestCurrentLocationAndroid(
            context = context,
            onSuccess = { point ->
                loading = false
                if (GeoValidator.isValid(point.latitude, point.longitude)) {
                    onLocationCaptured(point)
                } else {
                    onError("Coordenadas inválidas retornadas pelo GPS.")
                }
            },
            onFailure = { msg ->
                loading = false
                onError(msg)
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchLocation()
        } else {
            onError("Permissão de localização negada.")
        }
    }

    OutlinedButton(
        onClick = {
            val hasFine = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            val hasCoarse = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (hasFine || hasCoarse) {
                fetchLocation()
            } else {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        },
        enabled = enabled && !loading,
        shape = RoundedCornerShape(12.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
        } else {
            Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(6.dp))
        Text(if (loading) "Obtendo GPS..." else label)
    }
}

@SuppressLint("MissingPermission")
private fun requestCurrentLocationAndroid(
    context: Context,
    onSuccess: (GeoPoint) -> Unit,
    onFailure: (String) -> Unit
) {
    runCatching {
        val fused = LocationServices.getFusedLocationProviderClient(context)
        val cts = CancellationTokenSource()
        fused.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    onSuccess(GeoPoint(loc.latitude, loc.longitude, loc.accuracy))
                } else {
                    fused.lastLocation
                        .addOnSuccessListener { last ->
                            if (last != null) {
                                onSuccess(GeoPoint(last.latitude, last.longitude, last.accuracy))
                            } else {
                                fallbackLocationManager(context, onSuccess, onFailure)
                            }
                        }
                        .addOnFailureListener {
                            fallbackLocationManager(context, onSuccess, onFailure)
                        }
                }
            }
            .addOnFailureListener {
                fallbackLocationManager(context, onSuccess, onFailure)
            }
    }.onFailure {
        fallbackLocationManager(context, onSuccess, onFailure)
    }
}

@SuppressLint("MissingPermission")
private fun fallbackLocationManager(
    context: Context,
    onSuccess: (GeoPoint) -> Unit,
    onFailure: (String) -> Unit
) {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    val loc = runCatching {
        lm?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            ?: lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
    }.getOrNull()
    if (loc != null) {
        onSuccess(GeoPoint(loc.latitude, loc.longitude, loc.accuracy))
    } else {
        onFailure("Não foi possível obter a localização GPS. Verifique se o GPS está ativo ou toque no mapa para selecionar.")
    }
}

// ===================== CAPTURA DE FOTO CAMERAX (JPEG <= 2 MB) =====================

@Composable
actual fun PlatformPhotoCaptureDialog(
    filePrefix: String,
    onPhotoCaptured: (CapturedMediaFile) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val fileStorage = remember(context) { PlatformFileStorage(PlatformContext(context)) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var capturing by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black
        ) {
            if (!hasCameraPermission) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Autorize a câmera para fotografar o bem patrimonial.",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                            Text("Permitir Câmera")
                        }
                        OutlinedButton(onClick = onDismiss) {
                            Text("Fechar", color = Color.White)
                        }
                    }
                }
            } else {
                val controller = remember {
                    LifecycleCameraController(context).apply {
                        setEnabledUseCases(CameraController.IMAGE_CAPTURE)
                    }
                }

                DisposableEffect(lifecycleOwner) {
                    controller.bindToLifecycle(lifecycleOwner)
                    onDispose { controller.unbind() }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        factory = { ctx ->
                            PreviewView(ctx).apply {
                                this.controller = controller
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(16.dp)
                            .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(50))
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color.White)
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (errorMsg != null) {
                            Text(errorMsg!!, color = Color(0xFFFFB4AB))
                        }
                        Button(
                            onClick = {
                                if (capturing) return@Button
                                capturing = true
                                errorMsg = null
                                val executor = ContextCompat.getMainExecutor(context)
                                controller.takePicture(
                                    executor,
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            val jpegBytes = compressImageProxyToJpegBytes(image)
                                            image.close()
                                            capturing = false
                                            if (jpegBytes != null) {
                                                val safePrefix = MediaHashUtils.sanitizeFileName(filePrefix, "bem")
                                                val fileName = "${safePrefix}_${System.currentTimeMillis()}.jpg"
                                                val saved = fileStorage.saveMediaBytes(
                                                    subDirectory = "fotos",
                                                    fileName = fileName,
                                                    bytes = jpegBytes,
                                                    contentType = "image/jpeg"
                                                )
                                                onPhotoCaptured(saved)
                                            } else {
                                                errorMsg = "Falha ao comprimir a imagem capturada."
                                            }
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            capturing = false
                                            errorMsg = exception.message ?: "Erro ao capturar foto."
                                        }
                                    }
                                )
                            },
                            enabled = !capturing,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (capturing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Default.CameraAlt, contentDescription = null)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(if (capturing) "Salvando arquivo..." else "Capturar Foto (<= 2 MB)")
                        }
                    }
                }
            }
        }
    }
}

private const val MAX_JPEG_BYTES = 2 * 1024 * 1024 // 2 MB
private const val MAX_ANEXO_BYTES = 10 * 1024 * 1024 // 10 MB

private fun compressImageProxyToJpegBytes(image: ImageProxy): ByteArray? = runCatching {
    val buffer = image.planes[0].buffer
    val rawBytes = ByteArray(buffer.remaining())
    buffer.get(rawBytes)
    val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return null

    // Redimensiona proporcionalmente para no máximo 1280px no maior lado (ótimo para tablet/upload)
    val maxDim = 1280
    val scale = minOf(1f, maxDim.toFloat() / maxOf(decoded.width, decoded.height))
    val scaled = if (scale < 1f) {
        Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * scale).toInt().coerceAtLeast(1),
            (decoded.height * scale).toInt().coerceAtLeast(1),
            true
        )
    } else {
        decoded
    }

    var quality = 82
    var outputBytes: ByteArray
    do {
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        outputBytes = baos.toByteArray()
        quality -= 12
    } while (outputBytes.size > MAX_JPEG_BYTES && quality >= 30)

    if (scaled !== decoded) scaled.recycle()
    decoded.recycle()

    outputBytes
}.getOrNull()

@Composable
actual fun PlatformDocumentPickerButton(
    label: String,
    enabled: Boolean,
    onDocumentPicked: (CapturedMediaFile) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val fileStorage = remember(context) { PlatformFileStorage(PlatformContext(context)) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val resolver = context.contentResolver
            val displayName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            } ?: "anexo_${System.currentTimeMillis()}.pdf"

            val mimeType = resolver.getType(uri) ?: MediaHashUtils.inferContentTypeFromFileName(displayName)
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalStateException("Não foi possível ler o arquivo selecionado.")

            if (bytes.isEmpty()) {
                throw IllegalArgumentException("Arquivo selecionado está vazio.")
            }
            if (bytes.size > MAX_ANEXO_BYTES) {
                throw IllegalArgumentException("Arquivo excede o limite de 10 MB permitido pelo servidor Silo.")
            }

            val saved = fileStorage.saveMediaBytes(
                subDirectory = "anexos",
                fileName = "${System.currentTimeMillis()}_${MediaHashUtils.sanitizeFileName(displayName)}",
                bytes = bytes,
                contentType = mimeType
            )
            onDocumentPicked(saved)
        }.onFailure { err ->
            onError(err.message ?: "Falha ao ler documento selecionado.")
        }
    }

    OutlinedButton(
        onClick = {
            launcher.launch(arrayOf("application/pdf", "image/jpeg", "image/png", "image/webp"))
        },
        enabled = enabled,
        shape = RoundedCornerShape(10.dp)
    ) {
        Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label)
    }
}

// ===================== MAPLIBRE NATIVE VECTOR MAP (MARTIN MT + FALLBACK OPENFREEMAP) =====================

private const val POLYGONS_SOURCE_ID = "epatrimonio-imoveis-polygons-source"
private const val POLYGONS_FILL_LAYER_ID = "epatrimonio-imoveis-polygons-fill"
private const val POLYGONS_OUTLINE_LAYER_ID = "epatrimonio-imoveis-polygons-outline"
private const val WALK_SOURCE_ID = "epatrimonio-walk-source"
private const val WALK_LINE_LAYER_ID = "epatrimonio-walk-line"
private const val WALK_VERTEX_LAYER_ID = "epatrimonio-walk-vertex"
private const val WALK_LABEL_LAYER_ID = "epatrimonio-walk-label"
private const val PINS_SOURCE_ID = "epatrimonio-pins-source"
private const val ROUTE_SOURCE_ID = "epatrimonio-route-source"
private const val ROUTE_LAYER_ID = "epatrimonio-route-layer"
private const val PINS_CIRCLE_LAYER_ID = "epatrimonio-pins-circle"
private const val PINS_LABEL_LAYER_ID = "epatrimonio-pins-label"
private const val MARTIN_MT_SOURCE_ID = "mato-grosso"

@Composable
actual fun PlatformMapLibreView(
    tilesBaseUrl: String,
    centerLatitude: Double,
    centerLongitude: Double,
    initialZoom: Double,
    pins: List<MapPin>,
    route: MapRoute?,
    polygonsGeoJson: String?,
    walkVertices: List<GeoPoint>,
    interactiveSelection: Boolean,
    confirmLabel: String,
    onMapTap: ((GeoPoint) -> Unit)?,
    modifier: Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    remember {
        runCatching { MapLibre.getInstance(context) }
        true
    }

    var usingLocalMartin by remember(tilesBaseUrl) { mutableStateOf<Boolean?>(null) }
    var offlineStatus by remember { mutableStateOf<String?>(null) }
    var mapReadyStyle by remember { mutableStateOf<Style?>(null) }
    var appliedStyleKey by remember { mutableStateOf<String?>(null) }
    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var listenersAttached by remember { mutableStateOf(false) }

    val safeLat = if (GeoValidator.isValid(centerLatitude, centerLongitude)) centerLatitude else GeoValidator.CUIABA_LAT
    val safeLon = if (GeoValidator.isValid(centerLatitude, centerLongitude)) centerLongitude else GeoValidator.CUIABA_LON

    // Estado da mira central (ajuste fino por arrasto com confirmação explícita)
    var appliedCenter by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var draftPoint by remember(safeLat, safeLon) { mutableStateOf(GeoPoint(safeLat, safeLon)) }
    var hasPendingMove by remember(safeLat, safeLon) { mutableStateOf(false) }
    var isCameraMoving by remember { mutableStateOf(false) }

    val currentInteractive by rememberUpdatedState(interactiveSelection)
    val currentSafeCenter by rememberUpdatedState(safeLat to safeLon)
    val currentOnConfirm by rememberUpdatedState(onMapTap)

    LaunchedEffect(tilesBaseUrl) {
        usingLocalMartin = probeMartinCatalog(tilesBaseUrl)
    }

    val mapView = remember {
        MapView(context).apply {
            onCreate(null)
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        mapView.onStart()
        mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    // Atualiza camadas GeoJSON quando pins, rota, polígonos ou vértices mudam
    LaunchedEffect(pins, route, polygonsGeoJson, walkVertices, mapReadyStyle) {
        val style = mapReadyStyle ?: return@LaunchedEffect
        applyOverlaySources(style, pins, route, polygonsGeoJson, walkVertices)
    }

    // Centraliza a câmera somente quando a coordenada externa muda (ex.: GPS capturado ou outro registro)
    LaunchedEffect(safeLat, safeLon, initialZoom, mapRef) {
        val map = mapRef ?: return@LaunchedEffect
        val targetPair = safeLat to safeLon
        if (appliedCenter != targetPair) {
            appliedCenter = targetPair
            map.moveCamera(
                CameraUpdateFactory.newCameraPosition(
                    CameraPosition.Builder()
                        .target(LatLng(safeLat, safeLon))
                        .zoom(initialZoom)
                        .build()
                )
            )
            draftPoint = GeoPoint(safeLat, safeLon)
            hasPendingMove = false
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { mapView },
            update = { view ->
                val localAvailable = usingLocalMartin ?: return@AndroidView
                val targetStyleKey = if (localAvailable) "martin:$tilesBaseUrl" else "openfreemap"
                view.getMapAsync { map ->
                    if (mapRef !== map) {
                        mapRef = map
                    }

                    if (!listenersAttached) {
                        listenersAttached = true
                        map.addOnCameraMoveStartedListener { reason ->
                            if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                                isCameraMoving = true
                            }
                        }
                        map.addOnCameraMoveListener {
                            if (!currentInteractive) return@addOnCameraMoveListener
                            val target = map.cameraPosition.target ?: return@addOnCameraMoveListener
                            if (GeoValidator.isValid(target.latitude, target.longitude)) {
                                draftPoint = GeoPoint(target.latitude, target.longitude)
                                val (origLat, origLon) = currentSafeCenter
                                hasPendingMove = GeoValidator.haversineDistanceMeters(
                                    origLat,
                                    origLon,
                                    target.latitude,
                                    target.longitude
                                ) > 0.8
                            }
                        }
                        map.addOnCameraIdleListener {
                            isCameraMoving = false
                            if (!currentInteractive) return@addOnCameraIdleListener
                            val target = map.cameraPosition.target ?: return@addOnCameraIdleListener
                            if (GeoValidator.isValid(target.latitude, target.longitude)) {
                                draftPoint = GeoPoint(target.latitude, target.longitude)
                                val (origLat, origLon) = currentSafeCenter
                                hasPendingMove = GeoValidator.haversineDistanceMeters(
                                    origLat,
                                    origLon,
                                    target.latitude,
                                    target.longitude
                                ) > 0.8
                            }
                        }
                        map.addOnMapClickListener { latLng ->
                            if (currentInteractive && GeoValidator.isValid(latLng.latitude, latLng.longitude)) {
                                // Anima a mira central até o ponto tocado para confirmação explícita
                                map.animateCamera(CameraUpdateFactory.newLatLng(latLng))
                                draftPoint = GeoPoint(latLng.latitude, latLng.longitude)
                                val (origLat, origLon) = currentSafeCenter
                                hasPendingMove = GeoValidator.haversineDistanceMeters(
                                    origLat,
                                    origLon,
                                    latLng.latitude,
                                    latLng.longitude
                                ) > 0.8
                                true
                            } else {
                                false
                            }
                        }
                    }

                    val styleBuilder = if (localAvailable) {
                        Style.Builder().fromJson(GeoValidator.buildMtVectorStyleJson(tilesBaseUrl))
                    } else {
                        Style.Builder().fromUri(GeoValidator.OPEN_FREE_MAP_LIBERTY_STYLE)
                    }

                    if (map.style == null || appliedStyleKey != targetStyleKey) {
                        appliedStyleKey = targetStyleKey
                        map.setStyle(styleBuilder) { loadedStyle ->
                            ensureOverlayLayers(loadedStyle, pins, route, polygonsGeoJson, walkVertices)
                            mapReadyStyle = loadedStyle
                        }
                    } else {
                        map.style?.let { applyOverlaySources(it, pins, route, polygonsGeoJson, walkVertices) }
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Pino central fixo (mira) para ajuste fino por arrasto em telas Touch/Tablet
        if (interactiveSelection) {
            Box(
                modifier = Modifier.align(Alignment.Center),
                contentAlignment = Alignment.Center
            ) {
                // Ponto exato da mira no centro do viewport
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                            shape = CircleShape
                        )
                )
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = "Mira central de localização",
                    tint = if (hasPendingMove) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(40.dp)
                        .offset(y = if (isCameraMoving) (-24).dp else (-18).dp)
                )
            }
        }

        // Badge de origem do mapa + botão de cache offline Cuiabá/MT
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shadowElevation = 2.dp
            ) {
                Text(
                    text = when (usingLocalMartin) {
                        true -> "Mapa Vetorial MT (Martin)"
                        false -> "Mapa OpenFreeMap (Fallback)"
                        null -> "Carregando mapa..."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            FilledTonalButton(
                onClick = {
                    scope.launch {
                        offlineStatus = "Baixando cache Cuiabá..."
                        downloadOfflineCuiabaRegion(
                            context = context,
                            styleUrl = GeoValidator.OPEN_FREE_MAP_LIBERTY_STYLE,
                            onUpdate = { msg -> offlineStatus = msg }
                        )
                    }
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Cache Offline", style = MaterialTheme.typography.labelSmall)
            }
        }

        // Barra inferior com coordenada SRID 4326 (6 casas decimais) e confirmação explícita
        if (interactiveSelection && onMapTap != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(8.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val latStr = GeoValidator.formatCoordinateFixed(draftPoint.latitude, 6)
                    val lonStr = GeoValidator.formatCoordinateFixed(draftPoint.longitude, 6)
                    Text(
                        text = offlineStatus ?: if (hasPendingMove) {
                            "Nova posição (SRID 4326): $latStr, $lonStr"
                        } else {
                            "Arraste o mapa para ajustar a mira • $latStr, $lonStr"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (hasPendingMove) FontWeight.Bold else FontWeight.Medium,
                        color = if (hasPendingMove) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )

                    if (hasPendingMove) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    hasPendingMove = false
                                    draftPoint = GeoPoint(safeLat, safeLon)
                                    mapRef?.animateCamera(
                                        CameraUpdateFactory.newLatLng(LatLng(safeLat, safeLon))
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Cancelar / Restaurar", style = MaterialTheme.typography.labelSmall)
                            }
                            Button(
                                onClick = {
                                    val confirmed = draftPoint
                                    hasPendingMove = false
                                    currentOnConfirm?.invoke(confirmed)
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(confirmLabel, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        } else if (offlineStatus != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(8.dp),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shadowElevation = 2.dp
            ) {
                Text(
                    text = offlineStatus!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

private fun ensureOverlayLayers(
    style: Style,
    pins: List<MapPin>,
    route: MapRoute?,
    polygonsGeoJson: String?,
    walkVertices: List<GeoPoint>
) {
    // 1. Polígonos GeoJSON de Bens Imóveis (MultiPolygon / Polygon)
    if (style.getSource(POLYGONS_SOURCE_ID) == null) {
        style.addSource(
            GeoJsonSource(
                POLYGONS_SOURCE_ID,
                GeoValidator.normalizePolygonsFeatureCollection(polygonsGeoJson)
            )
        )
    }
    if (style.getLayer(POLYGONS_FILL_LAYER_ID) == null) {
        style.addLayer(
            FillLayer(POLYGONS_FILL_LAYER_ID, POLYGONS_SOURCE_ID).withProperties(
                PropertyFactory.fillColor("#1B3281"),
                PropertyFactory.fillOpacity(0.24f)
            )
        )
    }
    if (style.getLayer(POLYGONS_OUTLINE_LAYER_ID) == null) {
        style.addLayer(
            LineLayer(POLYGONS_OUTLINE_LAYER_ID, POLYGONS_SOURCE_ID).withProperties(
                PropertyFactory.lineColor("#1B3281"),
                PropertyFactory.lineWidth(2.6f),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
    }

    // 2. Caminhamento GPS de vértices (Vistoria Fundiária)
    if (style.getSource(WALK_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(WALK_SOURCE_ID, GeoValidator.buildWalkGeoJson(walkVertices)))
    }
    if (style.getLayer(WALK_LINE_LAYER_ID) == null) {
        style.addLayer(
            LineLayer(WALK_LINE_LAYER_ID, WALK_SOURCE_ID)
                .withFilter(Expression.eq(Expression.get("kind"), Expression.literal("walk_line")))
                .withProperties(
                    PropertyFactory.lineColor("#F2A900"),
                    PropertyFactory.lineWidth(3.0f),
                    PropertyFactory.lineDasharray(arrayOf(2f, 1.5f))
                )
        )
    }
    if (style.getLayer(WALK_VERTEX_LAYER_ID) == null) {
        style.addLayer(
            CircleLayer(WALK_VERTEX_LAYER_ID, WALK_SOURCE_ID)
                .withFilter(Expression.eq(Expression.get("kind"), Expression.literal("walk_vertex")))
                .withProperties(
                    PropertyFactory.circleRadius(6.5f),
                    PropertyFactory.circleColor("#F2A900"),
                    PropertyFactory.circleStrokeColor("#1B3281"),
                    PropertyFactory.circleStrokeWidth(2.0f)
                )
        )
    }
    if (style.getLayer(WALK_LABEL_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(WALK_LABEL_LAYER_ID, WALK_SOURCE_ID)
                .withFilter(Expression.eq(Expression.get("kind"), Expression.literal("walk_vertex")))
                .withProperties(
                    PropertyFactory.textField(Expression.get("label")),
                    PropertyFactory.textSize(10f),
                    PropertyFactory.textOffset(arrayOf(0f, -1.3f)),
                    PropertyFactory.textColor("#1B3281"),
                    PropertyFactory.textHaloColor("#FFFFFF"),
                    PropertyFactory.textHaloWidth(1.2f)
                )
        )
    }

    // 3. Rota Origem -> Destino (Transferências)
    if (style.getSource(ROUTE_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(ROUTE_SOURCE_ID, GeoValidator.buildRouteGeoJson(route)))
    }
    if (style.getLayer(ROUTE_LAYER_ID) == null) {
        style.addLayer(
            LineLayer(ROUTE_LAYER_ID, ROUTE_SOURCE_ID).withProperties(
                PropertyFactory.lineColor("#008B47"),
                PropertyFactory.lineWidth(3.5f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
    }

    // 4. Pins de Bens e Localização Atual
    if (style.getSource(PINS_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(PINS_SOURCE_ID, GeoValidator.buildPinsGeoJson(pins)))
    }
    if (style.getLayer(PINS_CIRCLE_LAYER_ID) == null) {
        style.addLayer(
            CircleLayer(PINS_CIRCLE_LAYER_ID, PINS_SOURCE_ID).withProperties(
                PropertyFactory.circleRadius(
                    Expression.match(
                        Expression.get("kind"),
                        Expression.literal(6.5f),
                        Expression.stop("primary", 9.5f)
                    )
                ),
                PropertyFactory.circleColor(
                    Expression.match(
                        Expression.get("kind"),
                        Expression.literal("#008B47"),
                        Expression.stop("primary", "#1B3281")
                    )
                ),
                PropertyFactory.circleStrokeColor("#FFFFFF"),
                PropertyFactory.circleStrokeWidth(2.2f)
            )
        )
    }
    if (style.getLayer(PINS_LABEL_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(PINS_LABEL_LAYER_ID, PINS_SOURCE_ID).withProperties(
                PropertyFactory.textField(Expression.get("title")),
                PropertyFactory.textSize(11f),
                PropertyFactory.textOffset(arrayOf(0f, 1.4f)),
                PropertyFactory.textColor("#1B3281"),
                PropertyFactory.textHaloColor("#FFFFFF"),
                PropertyFactory.textHaloWidth(1.2f)
            )
        )
    }
}

private fun applyOverlaySources(
    style: Style,
    pins: List<MapPin>,
    route: MapRoute?,
    polygonsGeoJson: String?,
    walkVertices: List<GeoPoint>
) {
    style.getSourceAs<GeoJsonSource>(POLYGONS_SOURCE_ID)
        ?.setGeoJson(GeoValidator.normalizePolygonsFeatureCollection(polygonsGeoJson))
    style.getSourceAs<GeoJsonSource>(WALK_SOURCE_ID)
        ?.setGeoJson(GeoValidator.buildWalkGeoJson(walkVertices))
    style.getSourceAs<GeoJsonSource>(ROUTE_SOURCE_ID)
        ?.setGeoJson(GeoValidator.buildRouteGeoJson(route))
    style.getSourceAs<GeoJsonSource>(PINS_SOURCE_ID)
        ?.setGeoJson(GeoValidator.buildPinsGeoJson(pins))
}

private suspend fun probeMartinCatalog(tilesBaseUrl: String): Boolean = withContext(Dispatchers.IO) {
    val base = tilesBaseUrl.trim().trimEnd('/')
    if (base.isBlank()) return@withContext false
    runCatching {
        val conn = (URL("$base/catalog").openConnection() as HttpURLConnection).apply {
            connectTimeout = 2000
            readTimeout = 2000
            requestMethod = "GET"
        }
        try {
            if (conn.responseCode !in 200..299) return@withContext false
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val catalog = JSONObject(body)
            val tiles = catalog.optJSONObject("tiles")
            (tiles?.has(MARTIN_MT_SOURCE_ID) == true) || catalog.has(MARTIN_MT_SOURCE_ID)
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(false)
}

private fun downloadOfflineCuiabaRegion(
    context: Context,
    styleUrl: String,
    onUpdate: (String) -> Unit
) {
    runCatching {
        val offlineManager = OfflineManager.getInstance(context)
        val bounds = LatLngBounds.Builder()
            .include(LatLng(-15.52, -56.00))
            .include(LatLng(-15.68, -56.18))
            .build()
        val pixelRatio = context.resources.displayMetrics.density
        val definition = OfflineTilePyramidRegionDefinition(
            styleUrl,
            bounds,
            10.0,
            14.0,
            pixelRatio
        )
        val metadata = "Cuiaba-MT".toByteArray()
        offlineManager.createOfflineRegion(
            definition,
            metadata,
            object : OfflineManager.CreateOfflineRegionCallback {
                override fun onCreate(offlineRegion: OfflineRegion) {
                    offlineRegion.setDownloadState(OfflineRegion.STATE_ACTIVE)
                    offlineRegion.setObserver(object : OfflineRegion.OfflineRegionObserver {
                        override fun onStatusChanged(status: OfflineRegionStatus) {
                            val pct = if (status.requiredResourceCount > 0) {
                                (100 * status.completedResourceCount / status.requiredResourceCount).toInt()
                            } else 0
                            if (status.isComplete) {
                                onUpdate("Cache offline de Cuiabá/MT concluído (100%).")
                            } else {
                                onUpdate("Baixando mapa offline Cuiabá/MT: $pct%")
                            }
                        }

                        override fun onError(error: OfflineRegionError) {
                            onUpdate("Erro no cache offline: ${error.message}")
                        }

                        override fun mapboxTileCountLimitExceeded(limit: Long) {
                            onUpdate("Limite de tiles offline atingido ($limit).")
                        }
                    })
                }

                override fun onError(error: String) {
                    onUpdate("Falha ao iniciar cache offline: $error")
                }
            }
        )
    }.onFailure {
        onUpdate("Cache offline indisponível neste dispositivo.")
    }
}
