package br.gov.mt.saude.cuiaba.e_patrimonio.ui.transferencia

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.gov.mt.saude.cuiaba.e_patrimonio.config.AppEnvConfig
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Fornecedor
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Grupo
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Local
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Marca
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Material
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Modelo
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Patrimonio
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Secretaria
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Setor
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.SubGrupo
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Transferencia
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.UnidadeGestora
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.PatrimonioDetalhado
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoPoint
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoValidator
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.MapPin
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.MapRoute
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.SituacaoPatrimonio
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.SituacaoTransferencia
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.PlatformGpsCaptureButton
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.PlatformMapLibreView
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.ConfirmActionDialog
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.DropdownSelector
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.EmptyListState
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.PatrimonioDetailCard
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.PendingSyncChip
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.SearchModeChips
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.StatusBadge
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.theme.EPatrimonioTheme
import org.jetbrains.compose.ui.tooling.preview.Preview

@Composable
fun TransferenciaScreen(
    viewModel: TransferenciaViewModel,
    tilesBaseUrl: String = AppEnvConfig.DEFAULT_TILES_BASE_URL,
    onOpenScanner: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val buscaNumero by viewModel.buscaNumero.collectAsState()
    val buscaSerial by viewModel.buscaSerial.collectAsState()
    val encontrado by viewModel.patrimonioEncontrado.collectAsState()
    val secretarias by viewModel.secretarias.collectAsState()
    val selectedSecretaria by viewModel.selectedSecretariaDestino.collectAsState()
    val setores by viewModel.setoresDestino.collectAsState()
    val selectedSetor by viewModel.selectedSetorDestino.collectAsState()
    val locais by viewModel.locaisDestino.collectAsState()
    val selectedLocal by viewModel.selectedLocalDestino.collectAsState()
    val motivo by viewModel.motivo.collectAsState()
    val latDestino by viewModel.latitudeDestino.collectAsState()
    val lonDestino by viewModel.longitudeDestino.collectAsState()
    val pesquisaQuery by viewModel.pesquisaQuery.collectAsState()
    val pesquisaPorNumero by viewModel.pesquisaPorNumero.collectAsState()
    val transferencias by viewModel.transferencias.collectAsState()
    val emTransito by viewModel.transferenciasEmTransito.collectAsState()
    val feedback by viewModel.feedback.collectAsState()

    LaunchedEffect(feedback) {
        feedback?.let {
            onShowMessage(it)
            viewModel.clearFeedback()
        }
    }

    TransferenciaScreenContent(
        buscaNumero = buscaNumero,
        buscaSerial = buscaSerial,
        patrimonioEncontrado = encontrado,
        secretarias = secretarias,
        selectedSecretaria = selectedSecretaria,
        setores = setores,
        selectedSetor = selectedSetor,
        locais = locais,
        selectedLocal = selectedLocal,
        motivo = motivo,
        latitudeDestino = latDestino,
        longitudeDestino = lonDestino,
        tilesBaseUrl = tilesBaseUrl,
        pesquisaQuery = pesquisaQuery,
        pesquisaPorNumero = pesquisaPorNumero,
        transferencias = transferencias,
        emTransito = emTransito,
        onBuscaNumeroChange = viewModel::setBuscaNumero,
        onBuscaSerialChange = viewModel::setBuscaSerial,
        onBuscarPatrimonio = viewModel::buscarPatrimonio,
        onLimpar = viewModel::limpar,
        onSecretariaSelected = viewModel::onSecretariaDestinoSelected,
        onSetorSelected = viewModel::onSetorDestinoSelected,
        onLocalSelected = viewModel::onLocalDestinoSelected,
        onMotivoChange = viewModel::setMotivo,
        onCoordenadaDestinoCapturada = viewModel::onCoordenadaDestinoCapturada,
        onConfirmarTransferencia = viewModel::confirmarTransferencia,
        onReceberTransferencia = viewModel::receberTransferencia,
        onRecusarTransferencia = viewModel::recusarTransferencia,
        onDeletarTransferencia = viewModel::deletarTransferencia,
        onPesquisaQueryChange = viewModel::setPesquisaQuery,
        onPesquisaPorNumeroChange = viewModel::setPesquisaPorNumero,
        onOpenScanner = onOpenScanner,
        onError = onShowMessage
    )
}

@Composable
fun TransferenciaScreenContent(
    buscaNumero: String,
    buscaSerial: String,
    patrimonioEncontrado: PatrimonioDetalhado?,
    secretarias: List<Secretaria>,
    selectedSecretaria: Secretaria?,
    setores: List<Setor>,
    selectedSetor: Setor?,
    locais: List<Local>,
    selectedLocal: Local?,
    pesquisaQuery: String,
    pesquisaPorNumero: Boolean,
    transferencias: List<Transferencia>,
    onBuscaNumeroChange: (String) -> Unit,
    onBuscaSerialChange: (String) -> Unit,
    onBuscarPatrimonio: () -> Unit,
    onLimpar: () -> Unit,
    onSecretariaSelected: (Secretaria) -> Unit,
    onSetorSelected: (Setor) -> Unit,
    onLocalSelected: (Local) -> Unit,
    onConfirmarTransferencia: () -> Unit,
    onDeletarTransferencia: (Transferencia) -> Unit,
    onPesquisaQueryChange: (String) -> Unit,
    onPesquisaPorNumeroChange: (Boolean) -> Unit,
    onOpenScanner: () -> Unit,
    initialTab: Int = 0,
    motivo: String = "",
    latitudeDestino: Double? = null,
    longitudeDestino: Double? = null,
    tilesBaseUrl: String = AppEnvConfig.DEFAULT_TILES_BASE_URL,
    emTransito: List<Transferencia> = emptyList(),
    onMotivoChange: (String) -> Unit = {},
    onCoordenadaDestinoCapturada: (GeoPoint) -> Unit = {},
    onReceberTransferencia: (Transferencia) -> Unit = {},
    onRecusarTransferencia: (Transferencia) -> Unit = {},
    onError: (String) -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var confirmarEnvio by remember { mutableStateOf(false) }
    var itemParaDeletar by remember { mutableStateOf<Transferencia?>(null) }

    if (confirmarEnvio && patrimonioEncontrado != null && selectedLocal != null) {
        ConfirmActionDialog(
            title = "Confirmar Transferência",
            message = "Solicitar transferência do patrimônio #${patrimonioEncontrado.patrimonio.idpatrimonio} para '${selectedLocal.desclocal}' (status inicial: EM TRÂNSITO)?",
            confirmText = "Transferir",
            onConfirm = {
                confirmarEnvio = false
                onConfirmarTransferencia()
            },
            onDismiss = { confirmarEnvio = false }
        )
    }

    itemParaDeletar?.let { item ->
        ConfirmActionDialog(
            title = "Remover Transferência Local",
            message = "Deseja remover o registro local de transferência #${item.idtransferencia}?",
            confirmText = "Remover",
            isDestructive = true,
            onConfirm = {
                onDeletarTransferencia(item)
                itemParaDeletar = null
            },
            onDismiss = { itemParaDeletar = null }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Nova") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Em Trânsito (${emTransito.size})") }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Histórico (${transferencias.size})") }
            )
        }

        when (selectedTab) {
            0 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = buscaNumero,
                            onValueChange = onBuscaNumeroChange,
                            label = { Text("Nº Patrimônio") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = onOpenScanner,
                            modifier = Modifier.height(54.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = "Ler código")
                        }
                    }

                    OutlinedTextField(
                        value = buscaSerial,
                        onValueChange = onBuscaSerialChange,
                        label = { Text("Ou Nº de Serial") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onBuscarPatrimonio,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Localizar")
                        }
                        OutlinedButton(
                            onClick = onLimpar,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Limpar")
                        }
                    }

                    if (patrimonioEncontrado != null) {
                        PatrimonioDetailCard(detalhe = patrimonioEncontrado)

                        Text(
                            text = "Destino da Transferência",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        DropdownSelector(
                            label = "Secretaria Destino *",
                            items = secretarias,
                            selectedItem = selectedSecretaria,
                            itemLabel = { it.nomsecretaria },
                            onItemSelected = onSecretariaSelected
                        )
                        DropdownSelector(
                            label = "Setor Destino *",
                            items = setores,
                            selectedItem = selectedSetor,
                            itemLabel = { it.nomsetor },
                            onItemSelected = onSetorSelected,
                            enabled = selectedSecretaria != null
                        )
                        DropdownSelector(
                            label = "Local Destino *",
                            items = locais,
                            selectedItem = selectedLocal,
                            itemLabel = { it.desclocal },
                            onItemSelected = onLocalSelected,
                            enabled = selectedSetor != null
                        )

                        OutlinedTextField(
                            value = motivo,
                            onValueChange = onMotivoChange,
                            label = { Text("Motivo da Transferência") },
                            placeholder = { Text("Ex.: Remanejamento operacional entre unidades") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlatformGpsCaptureButton(
                                label = "GPS Destino",
                                onLocationCaptured = onCoordenadaDestinoCapturada,
                                onError = onError
                            )
                            Text(
                                text = GeoValidator.formatPair(latitudeDestino, longitudeDestino),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Mini-mapa Origem -> Destino com MapLibre
                        val origLat = patrimonioEncontrado.patrimonio.latitude ?: patrimonioEncontrado.local?.latitude
                        val origLon = patrimonioEncontrado.patrimonio.longitude ?: patrimonioEncontrado.local?.longitude
                        val destLat = latitudeDestino ?: selectedLocal?.latitude
                        val destLon = longitudeDestino ?: selectedLocal?.longitude

                        if (GeoValidator.isValid(origLat, origLon) || GeoValidator.isValid(destLat, destLon)) {
                            val pins = buildList {
                                if (GeoValidator.isValid(origLat, origLon)) {
                                    add(MapPin("origem", "Origem", latitude = origLat!!, longitude = origLon!!, isHighlighted = false))
                                }
                                if (GeoValidator.isValid(destLat, destLon)) {
                                    add(MapPin("destino", "Destino", latitude = destLat!!, longitude = destLon!!, isHighlighted = true))
                                }
                            }
                            val route = if (GeoValidator.isValid(origLat, origLon) && GeoValidator.isValid(destLat, destLon)) {
                                MapRoute(GeoPoint(origLat!!, origLon!!), GeoPoint(destLat!!, destLon!!))
                            } else null

                            PlatformMapLibreView(
                                tilesBaseUrl = tilesBaseUrl,
                                centerLatitude = destLat ?: origLat ?: GeoValidator.CUIABA_LAT,
                                centerLongitude = destLon ?: origLon ?: GeoValidator.CUIABA_LON,
                                initialZoom = 13.0,
                                pins = pins,
                                route = route,
                                interactiveSelection = true,
                                onMapTap = onCoordenadaDestinoCapturada,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }

                        Button(
                            onClick = { confirmarEnvio = true },
                            enabled = selectedLocal != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Registrar Transferência (Em Trânsito)", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            1 -> {
                if (emTransito.isEmpty()) {
                    EmptyListState("Nenhuma transferência aguardando recebimento (EM TRÂNSITO).")
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(emTransito, key = { it.idtransferencia }) { item ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                                            text = "Patrimônio #${item.idpatrimonio}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        StatusBadge(
                                            text = "EM TRÂNSITO",
                                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                    Text(
                                        text = "Local origem #${item.localOrigemId} -> destino #${item.localDestinoId} • ${item.datatransferencia}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (!item.motivo.isNullOrBlank()) {
                                        Text("Motivo: ${item.motivo}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (item.flag == 1) PendingSyncChip()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = { onReceberTransferencia(item) },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Receber")
                                        }
                                        OutlinedButton(
                                            onClick = { onRecusarTransferencia(item) },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Recusar", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SearchModeChips(
                            porNumero = pesquisaPorNumero,
                            onChangeMode = onPesquisaPorNumeroChange
                        )
                        OutlinedTextField(
                            value = pesquisaQuery,
                            onValueChange = onPesquisaQueryChange,
                            label = {
                                Text(if (pesquisaPorNumero) "Filtrar por Nº Patrimônio" else "Filtrar por Nº Serial")
                            },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (transferencias.isEmpty()) {
                        EmptyListState("Nenhuma transferência registrada.")
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(transferencias, key = { it.idtransferencia }) { item ->
                                val situacao = SituacaoTransferencia.fromApi(item.situacao)
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Patrimônio #${item.idpatrimonio}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                StatusBadge(
                                                    text = situacao.label,
                                                    containerColor = when (situacao) {
                                                        SituacaoTransferencia.RECEBIDA -> MaterialTheme.colorScheme.secondaryContainer
                                                        SituacaoTransferencia.RECUSADA -> MaterialTheme.colorScheme.errorContainer
                                                        SituacaoTransferencia.EM_TRANSITO -> MaterialTheme.colorScheme.tertiaryContainer
                                                    },
                                                    contentColor = when (situacao) {
                                                        SituacaoTransferencia.RECEBIDA -> MaterialTheme.colorScheme.onSecondaryContainer
                                                        SituacaoTransferencia.RECUSADA -> MaterialTheme.colorScheme.onErrorContainer
                                                        SituacaoTransferencia.EM_TRANSITO -> MaterialTheme.colorScheme.onTertiaryContainer
                                                    }
                                                )
                                            }
                                            Text(
                                                text = "Data: ${item.datatransferencia} • Local #${item.localOrigemId} -> #${item.localDestinoId}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            if (!item.motivo.isNullOrBlank()) {
                                                Text("Motivo: ${item.motivo}", style = MaterialTheme.typography.bodySmall)
                                            }
                                            if (item.flag == 1) PendingSyncChip()
                                        }
                                        if (item.flag == 1 && item.version == 0L) {
                                            IconButton(onClick = { itemParaDeletar = item }) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Remover",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun TransferenciaScreenPreview() {
    val sampleSecretaria = Secretaria(1, "SECRETARIA DE ESTADO DE SAÚDE")
    val sampleSetorOrigem = Setor(1, 1, "SUPERINTENDÊNCIA DE TECNOLOGIA DA INFORMAÇÃO")
    val sampleSetorDestino = Setor(2, 1, "COORDENADORIA DE PATRIMÔNIO")
    val sampleLocalOrigem = Local(1, "SALA 102 - SUPORTE CENTRAL", 1)
    val sampleLocalDestino = Local(2, "SALA 205 - ALMOXARIFADO CENTRAL", 2)
    val sampleDetalhe = PatrimonioDetalhado(
        patrimonio = Patrimonio(
            idpatrimonio = "102030",
            idmaterial = 1,
            idmodelo = 1,
            idlocal = 1,
            idfornecedor = 1,
            situacaopatrimonio = SituacaoPatrimonio.NOVO.codigo,
            serialpatrimonio = "SN-998877",
            statusbaixa = 0,
            obspatrimonio = "Equipamento alocado no Centro Político Administrativo.",
            flag = 1
        ),
        unidadeGestora = UnidadeGestora(1, 1, "21101", "SECRETARIA DE ESTADO DE SAÚDE - MT"),
        secretaria = sampleSecretaria,
        setor = sampleSetorOrigem,
        local = sampleLocalOrigem,
        grupo = Grupo(1, "INFORMÁTICA", flag = 1),
        subGrupo = SubGrupo(1, 1, "COMPUTADORES", flag = 1),
        material = Material(1, 1, "NOTEBOOK", flag = 1),
        marca = Marca(1, "DELL", flag = 1),
        modelo = Modelo(1, 1, "LATITUDE 5440", flag = 1),
        fornecedor = Fornecedor(1, "TECH SOLUTIONS LTDA", "TECH SOLUTIONS")
    )
    val sampleTransferencia = Transferencia(
        idtransferencia = 1,
        idsetororigem = 1,
        idsetordestino = 2,
        localOrigemId = 1,
        localDestinoId = 2,
        idpatrimonio = "102030",
        datatransferencia = "2026-12-13",
        horatransferencia = "11:30:00",
        usuarioId = "user-uuid-1",
        situacao = SituacaoTransferencia.EM_TRANSITO.name,
        motivo = "Remanejamento operacional entre unidades",
        flag = 1
    )

    EPatrimonioTheme {
        Surface {
            TransferenciaScreenContent(
                buscaNumero = "102030",
                buscaSerial = "",
                patrimonioEncontrado = sampleDetalhe,
                secretarias = listOf(sampleSecretaria),
                selectedSecretaria = sampleSecretaria,
                setores = listOf(sampleSetorOrigem, sampleSetorDestino),
                selectedSetor = sampleSetorDestino,
                locais = listOf(sampleLocalDestino),
                selectedLocal = sampleLocalDestino,
                pesquisaQuery = "",
                pesquisaPorNumero = true,
                transferencias = listOf(sampleTransferencia),
                emTransito = listOf(sampleTransferencia),
                motivo = "Remanejamento operacional entre unidades",
                onBuscaNumeroChange = {},
                onBuscaSerialChange = {},
                onBuscarPatrimonio = {},
                onLimpar = {},
                onSecretariaSelected = {},
                onSetorSelected = {},
                onLocalSelected = {},
                onConfirmarTransferencia = {},
                onDeletarTransferencia = {},
                onPesquisaQueryChange = {},
                onPesquisaPorNumeroChange = {},
                onOpenScanner = {}
            )
        }
    }
}
