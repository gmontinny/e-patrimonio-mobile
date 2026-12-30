package br.gov.mt.saude.cuiaba.e_patrimonio.ui.imoveis

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.BemAnexo
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.BemImovel
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoValidator
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.MapPin
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.MediaSyncStatus
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.RbacPermissions
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.SituacaoFundiaria
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.TipoImovel
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.PlatformGpsCaptureButton
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.PlatformMapLibreView
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.PlatformPhotoCaptureDialog
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.decodeLocalImageBitmap
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.AdaptiveWindowSizeClass
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.EmptyListState
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.MasterDetailLayout
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.PendingSyncChip
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.StatusBadge
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.calculateWindowSizeClass

@Composable
fun ImoveisScreen(
    viewModel: ImoveisViewModel,
    tilesBaseUrl: String,
    rbacPermissions: RbacPermissions = RbacPermissions(isOfflineFallback = true),
    onShowMessage: (String) -> Unit
) {
    val imoveis by viewModel.imoveis.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val uiState by viewModel.uiState.collectAsState()

    val canEdit = rbacPermissions.canUpdate(RbacPermissions.RESOURCE_PATRIMONIO) ||
        rbacPermissions.canInsert(RbacPermissions.RESOURCE_PATRIMONIO)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = calculateWindowSizeClass(maxWidth) == AdaptiveWindowSizeClass.EXPANDED

        MasterDetailLayout(
            showDetailOnCompact = uiState.selectedImovel != null,
            masterWeight = 0.40f,
            detailWeight = 0.60f,
            masterPane = {
                ImoveisMasterPane(
                    imoveis = imoveis,
                    selectedBemId = uiState.selectedImovel?.bemId,
                    searchQuery = searchQuery,
                    isSyncing = uiState.isSyncingImoveis,
                    onSearchChange = viewModel::atualizarPesquisa,
                    onSyncClick = { viewModel.sincronizarImoveisDoServidor(onShowMessage) },
                    onSelectImovel = viewModel::selecionarImovel
                )
            },
            detailPane = {
                val selected = uiState.selectedImovel
                if (selected == null) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyListState(
                            message = "Selecione um bem imóvel na lista ao lado para visualizar o polígono GeoJSON no MapLibre, fazer caminhamento GPS e conferir sobreposições."
                        )
                    }
                } else {
                    ImovelDetailPane(
                        imovel = selected,
                        uiState = uiState,
                        tilesBaseUrl = tilesBaseUrl,
                        canEdit = canEdit,
                        showBackButton = !isExpanded,
                        onBack = viewModel::limparSelecao,
                        onUpdateSurveyorPosition = viewModel::atualizarPosicaoVistoriador,
                        onAddWalkVertex = viewModel::adicionarVerticeCaminhamento,
                        onUndoVertex = viewModel::removerUltimoVertice,
                        onClearWalk = viewModel::limparCaminhamento,
                        onSaveGeometry = { viewModel.salvarGeometriaCaminhamento(onShowMessage) },
                        onCheckOverlaps = { viewModel.verificarSobreposicoes(silent = false, onResult = onShowMessage) },
                        onCapturePhoto = { media, obs ->
                            viewModel.registrarFotoVistoria(media, obs, onShowMessage)
                        },
                        onShowMessage = onShowMessage
                    )
                }
            }
        )
    }
}

@Composable
private fun ImoveisMasterPane(
    imoveis: List<BemImovel>,
    selectedBemId: String?,
    searchQuery: String,
    isSyncing: Boolean,
    onSearchChange: (String) -> Unit,
    onSyncClick: () -> Unit,
    onSelectImovel: (BemImovel) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                label = { Text("Buscar imóvel (tombamento, matrícula, CAR, endereço)") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Limpar busca")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )

            FilledTonalButton(
                onClick = onSyncClick,
                enabled = !isSyncing,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = "Atualizar imóveis", modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text("Atualizar")
            }
        }

        Text(
            text = "${imoveis.size} bem(ns) imóvel(is) em cache local",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (imoveis.isEmpty()) {
            EmptyListState(
                message = "Nenhum bem imóvel encontrado no cache local. Clique em \"Atualizar\" ou sincronize os dados na barra superior."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(imoveis, key = { it.bemId }) { imovel ->
                    ImovelListCard(
                        imovel = imovel,
                        isSelected = imovel.bemId == selectedBemId,
                        onClick = { onSelectImovel(imovel) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImovelListCard(
    imovel: BemImovel,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val tipo = TipoImovel.fromApi(imovel.tipoImovel)
    val situacao = SituacaoFundiaria.fromApi(imovel.situacaoFundiaria)
    val (badgeBg, badgeFg) = situacaoFundiariaColors(situacao)
    val hasPolygon = !imovel.geojsonPoligono.isNullOrBlank()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tombamento ${imovel.bemId}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                StatusBadge(text = situacao.label, containerColor = badgeBg, contentColor = badgeFg)
            }

            if (imovel.enderecoCompleto.isNotBlank()) {
                Text(
                    text = imovel.enderecoCompleto,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StatusBadge(
                    text = tipo.label,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!imovel.matriculaCartorio.isNullOrBlank()) {
                    StatusBadge(
                        text = "Mat. ${imovel.matriculaCartorio}",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (hasPolygon) {
                    StatusBadge(
                        text = "Polígono GeoJSON",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                if (imovel.flag == 1) {
                    PendingSyncChip("Geometria pendente")
                }
            }

            val areaDisplay = ImoveisViewModel.formatAreaM2(imovel.areaGeodesicaM2 ?: imovel.areaTerrenoM2)
            Text(
                text = "Área: $areaDisplay" +
                    (imovel.comarca?.takeIf { it.isNotBlank() }?.let { " • Comarca: $it" }.orEmpty()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImovelDetailPane(
    imovel: BemImovel,
    uiState: ImoveisUiState,
    tilesBaseUrl: String,
    canEdit: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onUpdateSurveyorPosition: (br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoPoint) -> Unit,
    onAddWalkVertex: (br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoPoint) -> Unit,
    onUndoVertex: () -> Unit,
    onClearWalk: () -> Unit,
    onSaveGeometry: () -> Unit,
    onCheckOverlaps: () -> Unit,
    onCapturePhoto: (br.gov.mt.saude.cuiaba.e_patrimonio.platform.CapturedMediaFile, String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val tipo = TipoImovel.fromApi(imovel.tipoImovel)
    val situacao = SituacaoFundiaria.fromApi(imovel.situacaoFundiaria)
    val (badgeBg, badgeFg) = situacaoFundiariaColors(situacao)

    var showPhotoDialog by remember { mutableStateOf(false) }
    var fotoObservacao by remember { mutableStateOf("") }

    if (showPhotoDialog) {
        PlatformPhotoCaptureDialog(
            filePrefix = "vistoria_${imovel.bemId}",
            onPhotoCaptured = { media ->
                showPhotoDialog = false
                onCapturePhoto(media, fotoObservacao)
                fotoObservacao = ""
            },
            onDismiss = { showPhotoDialog = false }
        )
    }

    val centroid = remember(imovel.geojsonPoligono) {
        GeoValidator.extractCentroidFromGeoJson(imovel.geojsonPoligono)
    }
    val mapCenterLat = uiState.surveyorPosition?.latitude
        ?: centroid?.latitude
        ?: GeoValidator.CUIABA_LAT
    val mapCenterLon = uiState.surveyorPosition?.longitude
        ?: centroid?.longitude
        ?: GeoValidator.CUIABA_LON

    val pins = remember(imovel.bemId, centroid, uiState.surveyorPosition) {
        buildList {
            centroid?.let {
                add(
                    MapPin(
                        id = "imovel_${imovel.bemId}",
                        title = "Imóvel ${imovel.bemId}",
                        subtitle = imovel.matriculaCartorio,
                        latitude = it.latitude,
                        longitude = it.longitude,
                        isHighlighted = false
                    )
                )
            }
            uiState.surveyorPosition?.let {
                add(
                    MapPin(
                        id = "vistoriador",
                        title = "Vistoriador (GPS)",
                        latitude = it.latitude,
                        longitude = it.longitude,
                        isHighlighted = true
                    )
                )
            }
        }
    }

    val activePolygonsGeoJson = remember(imovel.geojsonPoligono, uiState.allPolygonsGeoJson) {
        imovel.geojsonPoligono?.takeIf { it.isNotBlank() } ?: uiState.allPolygonsGeoJson
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cabeçalho com botão voltar em telas compactas
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showBackButton) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar à lista")
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Vistoria de Imóvel • ${imovel.bemId}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${tipo.label} • ${if (imovel.depreciavelPadrao) "Depreciável" else "Não depreciável (NBC TSP 07)"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusBadge(text = situacao.label, containerColor = badgeBg, contentColor = badgeFg)
        }

        // Card 1: Dados Cartorários & Fundiários
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Dados Cartorários e Fundiários",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (imovel.flag == 1) {
                        PendingSyncChip("Geometria pendente de envio")
                    }
                }
                HorizontalDivider()
                ImovelDetailLine("Endereço", imovel.enderecoCompleto.ifBlank { "Não informado" })
                imovel.matriculaCartorio?.takeIf { it.isNotBlank() }?.let { ImovelDetailLine("Matrícula Cartório", it) }
                imovel.cartorioRegistro?.takeIf { it.isNotBlank() }?.let { ImovelDetailLine("Cartório Registro", it) }
                imovel.comarca?.takeIf { it.isNotBlank() }?.let { ImovelDetailLine("Comarca", it) }
                imovel.inscricaoImobiliaria?.takeIf { it.isNotBlank() }?.let { ImovelDetailLine("Inscrição Imobiliária", it) }
                imovel.codigoCar?.takeIf { it.isNotBlank() }?.let { ImovelDetailLine("Código CAR", it) }
                imovel.codigoSigef?.takeIf { it.isNotBlank() }?.let { ImovelDetailLine("Código SIGEF", it) }
                imovel.municipioIbge?.takeIf { it.isNotBlank() }?.let { ImovelDetailLine("Município IBGE", it) }
                ImovelDetailLine("Área Terreno", ImoveisViewModel.formatAreaM2(imovel.areaTerrenoM2))
                ImovelDetailLine("Área Construída", ImoveisViewModel.formatAreaM2(imovel.areaConstruidaM2))
                ImovelDetailLine("Área Geodésica (PostGIS)", ImoveisViewModel.formatAreaM2(imovel.areaGeodesicaM2))
            }
        }

        // Card 2: Mapa Interativo MapLibre (Polígono MultiPolygon + Posição do Vistoriador)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.Layers,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Mapa Fundiário (MapLibre Offline-First)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (!imovel.geojsonPoligono.isNullOrBlank()) {
                        StatusBadge(
                            text = "SRID 4326",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                PlatformMapLibreView(
                    tilesBaseUrl = tilesBaseUrl,
                    centerLatitude = mapCenterLat,
                    centerLongitude = mapCenterLon,
                    initialZoom = if (centroid != null || uiState.surveyorPosition != null) 16.0 else 13.0,
                    pins = pins,
                    polygonsGeoJson = activePolygonsGeoJson,
                    walkVertices = uiState.walkVertices,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(10.dp))
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PlatformGpsCaptureButton(
                        label = "Minha Posição GPS",
                        onLocationCaptured = onUpdateSurveyorPosition,
                        onError = onShowMessage
                    )

                    when (uiState.isInsideGleba) {
                        true -> Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Dentro da gleba",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        false -> Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.LocationOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Fora da gleba",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }

                        null -> Unit
                    }
                }

                uiState.surveyorPosition?.let { pos ->
                    val accText = pos.accuracyMeters?.let { " (±${it.toInt()}m)" }.orEmpty()
                    Text(
                        text = "Posição atual do vistoriador: ${GeoValidator.formatPair(pos.latitude, pos.longitude)}$accText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Card 3: Caminhamento GPS para Demarcação de Perímetro (MultiPolygon)
        if (canEdit) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.GpsFixed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Caminhamento GPS — Novo Perímetro (MultiPolygon)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = "Caminhe pelos marcos da divisa capturando ao menos 3 vértices GPS. O polígono é gravado offline no tablet e sincronizado com o PostGIS para cálculo de área geodésica.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlatformGpsCaptureButton(
                            label = "Capturar Vértice V${uiState.walkVertices.size + 1}",
                            onLocationCaptured = onAddWalkVertex,
                            onError = onShowMessage
                        )
                        if (uiState.walkVertices.isNotEmpty()) {
                            OutlinedButton(onClick = onUndoVertex) {
                                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Desfazer")
                            }
                            TextButton(onClick = onClearWalk) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Limpar")
                            }
                        }
                    }

                    if (uiState.walkVertices.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${uiState.walkVertices.size} vértice(s) capturado(s)" +
                                        if (uiState.walkVertices.size >= 3) {
                                            " • Área estimada: ${ImoveisViewModel.formatAreaM2(uiState.estimatedWalkAreaM2)}"
                                        } else {
                                            " • Capture mais ${3 - uiState.walkVertices.size} para fechar o polígono"
                                        },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                uiState.walkVertices.forEachIndexed { idx, pt ->
                                    Text(
                                        text = "V${idx + 1}: ${GeoValidator.formatPair(pt.latitude, pt.longitude)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = onSaveGeometry,
                            enabled = uiState.walkVertices.size >= 3 && !uiState.isSavingGeometry,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (uiState.isSavingGeometry) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("Salvar Polígono do Imóvel")
                        }
                    }
                }
            }
        }

        // Card 4: Alertas de Sobreposição Espacial (PostGIS ST_Intersects)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (uiState.sobreposicoes.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Sobreposições Espaciais (PostGIS)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    FilledTonalButton(
                        onClick = onCheckOverlaps,
                        enabled = !uiState.sobreposicoesLoading
                    ) {
                        if (uiState.sobreposicoesLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text("Verificar")
                    }
                }

                uiState.sobreposicoesError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (uiState.sobreposicoesChecked && uiState.sobreposicoes.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Nenhuma sobreposição espacial detectada com outros imóveis cadastrados.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                uiState.sobreposicoes.forEach { overlap ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Conflito de divisa com Tombamento ${overlap.bemIdSobreposto}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "Área de interseção: ${ImoveisViewModel.formatAreaM2(overlap.areaIntersecaoM2)}" +
                                    (overlap.matriculaCartorio?.takeIf { it.isNotBlank() }?.let { " • Mat. $it" }.orEmpty()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            if (overlap.enderecoCompleto.isNotBlank()) {
                                Text(
                                    text = overlap.enderecoCompleto,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // Card 5: Fotos Georreferenciadas da Vistoria (Silo S3 — Zero Base64)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Fotos Georreferenciadas da Vistoria (Silo S3)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (canEdit) {
                    OutlinedTextField(
                        value = fotoObservacao,
                        onValueChange = { fotoObservacao = it },
                        label = { Text("Observação da foto (opcional — coordenadas GPS são anexadas automaticamente)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    FilledTonalButton(
                        onClick = { showPhotoDialog = true },
                        enabled = !uiState.isUploadingFoto,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (uiState.isUploadingFoto) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("Fotografar Vistoria do Imóvel")
                    }
                }

                val fotos = uiState.anexosVistoria.filter { it.contentType.startsWith("image/", ignoreCase = true) }
                if (fotos.isEmpty()) {
                    Text(
                        text = "Nenhuma foto de vistoria registrada ainda para este imóvel.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    fotos.forEach { anexo ->
                        VistoriaFotoItem(anexo = anexo)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun VistoriaFotoItem(anexo: BemAnexo) {
    val thumb = remember(anexo.localFilePath) {
        anexo.localFilePath?.let { decodeLocalImageBitmap(it) }
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (thumb != null) {
                Image(
                    bitmap = thumb,
                    contentDescription = anexo.nomeOriginal,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Surface(
                    modifier = Modifier.size(56.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.MyLocation,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = anexo.descricao?.takeIf { it.isNotBlank() } ?: anexo.nomeOriginal,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${anexo.nomeOriginal} • ${anexo.tamanhoBytes / 1024} KB",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            when (anexo.mediaSyncStatus) {
                MediaSyncStatus.SYNCED -> StatusBadge(
                    text = "Silo S3",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                MediaSyncStatus.ERROR -> StatusBadge(
                    text = "Erro Sync",
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
                else -> PendingSyncChip("Pendente")
            }
        }
    }
}

@Composable
private fun ImovelDetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun situacaoFundiariaColors(situacao: SituacaoFundiaria) = when (situacao) {
    SituacaoFundiaria.REGULARIZADO ->
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    SituacaoFundiaria.EM_REGULARIZACAO, SituacaoFundiaria.POSSE ->
        MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    SituacaoFundiaria.CEDIDO ->
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    SituacaoFundiaria.INVADIDO ->
        MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
}
