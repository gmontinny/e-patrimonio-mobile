package br.gov.mt.saude.cuiaba.e_patrimonio.ui.inventario

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Fornecedor
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Grupo
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.InventarioAnual
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.InventarioItem
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Local
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Marca
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Material
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Modelo
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Patrimonio
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Secretaria
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Setor
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.SubGrupo
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.UnidadeGestora
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.PatrimonioDetalhado
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoPoint
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoValidator
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.ResultadoInventario
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.SituacaoPatrimonio
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.CapturedMediaFile
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.PlatformGpsCaptureButton
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.PlatformPhotoCaptureDialog
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.decodeLocalImageBitmap
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.AdaptiveWindowSizeClass
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.ConfirmActionDialog
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.DropdownSelector
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.EmptyListState
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.MasterDetailLayout
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.PatrimonioDetailCard
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.PendingSyncChip
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.StatusBadge
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.calculateWindowSizeClass
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.theme.EPatrimonioTheme
import org.jetbrains.compose.ui.tooling.preview.Preview
import kotlin.math.roundToInt

@Composable
fun InventarioScreen(
    viewModel: InventarioViewModel,
    onOpenScanner: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val inventarios by viewModel.inventarios.collectAsState()
    val unidadesGestoras by viewModel.unidadesGestoras.collectAsState()
    val patrimonios by viewModel.patrimonios.collectAsState()
    val selectedId by viewModel.selectedInventarioId.collectAsState()
    val itens by viewModel.itensCampanha.collectAsState()
    val coletor by viewModel.coletor.collectAsState()
    val feedback by viewModel.feedback.collectAsState()

    LaunchedEffect(feedback) {
        feedback?.let {
            onShowMessage(it)
            viewModel.clearFeedback()
        }
    }

    LaunchedEffect(inventarios, selectedId) {
        if (selectedId == null && inventarios.isNotEmpty()) {
            val preferida = inventarios.firstOrNull { it.situacao.equals("EM_ANDAMENTO", ignoreCase = true) }
                ?: inventarios.firstOrNull { it.situacao.equals("ABERTO", ignoreCase = true) }
                ?: inventarios.first()
            viewModel.selecionarCampanha(preferida)
        }
    }

    InventarioScreenContent(
        inventarios = inventarios,
        unidadesGestoras = unidadesGestoras,
        patrimonios = patrimonios,
        selectedInventario = inventarios.firstOrNull { it.id == selectedId },
        itens = itens,
        coletor = coletor,
        onSelecionarCampanha = viewModel::selecionarCampanha,
        onCriarCampanha = viewModel::criarCampanha,
        onIniciarCampanha = viewModel::iniciarCampanha,
        onEncerrarCampanha = viewModel::encerrarCampanha,
        onCodigoChange = viewModel::setCodigoInput,
        onProcessarCodigo = viewModel::processarLeituraCodigo,
        onResultadoSelected = viewModel::setResultado,
        onObservacaoChange = viewModel::setObservacao,
        onRegistroAutomaticoChange = viewModel::setRegistroAutomatico,
        onFiltroResultadoChange = viewModel::setFiltroResultado,
        onCoordenadaCapturada = viewModel::onCoordenadaCapturada,
        onFotoCapturada = viewModel::onFotoCapturada,
        onRemoverFoto = viewModel::removerFoto,
        onRegistrarConferencia = viewModel::registrarConferenciaAtual,
        onLimparLeitura = viewModel::limparLeituraAtual,
        onMarcarNaoLocalizadoRapido = viewModel::marcarNaoLocalizadoRapido,
        onOpenScanner = onOpenScanner,
        onError = onShowMessage
    )
}

@Composable
fun InventarioScreenContent(
    inventarios: List<InventarioAnual>,
    unidadesGestoras: List<UnidadeGestora>,
    patrimonios: List<Patrimonio>,
    selectedInventario: InventarioAnual?,
    itens: List<InventarioItem>,
    coletor: ColetorUiState,
    onSelecionarCampanha: (InventarioAnual) -> Unit,
    onCriarCampanha: (unidadeGestoraId: Long, exercicio: Int, numeroPortaria: String) -> Unit,
    onIniciarCampanha: (InventarioAnual) -> Unit,
    onEncerrarCampanha: (InventarioAnual) -> Unit,
    onCodigoChange: (String) -> Unit,
    onProcessarCodigo: (String) -> Unit,
    onResultadoSelected: (ResultadoInventario) -> Unit,
    onObservacaoChange: (String) -> Unit,
    onRegistroAutomaticoChange: (Boolean) -> Unit,
    onFiltroResultadoChange: (ResultadoInventario?) -> Unit,
    onCoordenadaCapturada: (GeoPoint) -> Unit,
    onFotoCapturada: (CapturedMediaFile) -> Unit,
    onRemoverFoto: () -> Unit,
    onRegistrarConferencia: () -> Unit,
    onLimparLeitura: () -> Unit,
    onMarcarNaoLocalizadoRapido: (Patrimonio) -> Unit,
    onOpenScanner: () -> Unit,
    onError: (String) -> Unit = {},
    initialCompactTab: Int = 0
) {
    var compactTab by remember { mutableIntStateOf(initialCompactTab) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var campanhaParaEncerrar by remember { mutableStateOf<InventarioAnual?>(null) }
    var showPhotoDialog by remember { mutableStateOf(false) }

    if (showCreateDialog) {
        NovaCampanhaDialog(
            unidadesGestoras = unidadesGestoras,
            onDismiss = { showCreateDialog = false },
            onConfirm = { ugId, exercicio, portaria ->
                showCreateDialog = false
                onCriarCampanha(ugId, exercicio, portaria)
            }
        )
    }

    campanhaParaEncerrar?.let { inv ->
        ConfirmActionDialog(
            title = "Encerrar Campanha de Inventário",
            message = "Deseja encerrar o inventário #${inv.id} (${inv.exercicio} - Portaria ${inv.numeroPortaria})?\n\nApós o encerramento, novas leituras serão bloqueadas.",
            confirmText = "Encerrar",
            isDestructive = true,
            onConfirm = {
                campanhaParaEncerrar = null
                onEncerrarCampanha(inv)
            },
            onDismiss = { campanhaParaEncerrar = null }
        )
    }

    if (showPhotoDialog) {
        PlatformPhotoCaptureDialog(
            filePrefix = "inv_${coletor.codigoInput.ifBlank { "item" }}",
            onPhotoCaptured = { media ->
                showPhotoDialog = false
                onFotoCapturada(media)
            },
            onDismiss = { showPhotoDialog = false }
        )
    }

    val ugById = remember(unidadesGestoras) { unidadesGestoras.associateBy { it.id } }
    val patrimoniosAtivos = remember(patrimonios) { patrimonios.filter { it.statusbaixa == 0 } }
    val ugNome = selectedInventario?.let { ugById[it.unidadeGestoraId]?.nome ?: "UG #${it.unidadeGestoraId}" }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = calculateWindowSizeClass(maxWidth) == AdaptiveWindowSizeClass.EXPANDED
        Column(modifier = Modifier.fillMaxSize()) {
            if (!isExpanded) {
                TabRow(selectedTabIndex = compactTab) {
                    Tab(
                        selected = compactTab == 0,
                        onClick = { compactTab = 0 },
                        text = { Text("Campanhas (${inventarios.size})") }
                    )
                    Tab(
                        selected = compactTab == 1,
                        onClick = { compactTab = 1 },
                        text = { Text("Coletor") }
                    )
                }
            }
            MasterDetailLayout(
                showDetailOnCompact = compactTab == 1,
                masterWeight = 0.36f,
                detailWeight = 0.64f,
                masterPane = {
                    CampanhasPane(
                        inventarios = inventarios,
                        ugById = ugById,
                        selectedId = selectedInventario?.id,
                        onNovaCampanha = { showCreateDialog = true },
                        onSelect = { inv ->
                            onSelecionarCampanha(inv)
                            compactTab = 1
                        },
                        onIniciar = onIniciarCampanha,
                        onEncerrar = { campanhaParaEncerrar = it }
                    )
                },
                detailPane = {
                    ColetorPane(
                        inventario = selectedInventario,
                        ugNome = ugNome,
                        patrimoniosAtivos = patrimoniosAtivos,
                        itens = itens,
                        coletor = coletor,
                        onCodigoChange = onCodigoChange,
                        onProcessarCodigo = onProcessarCodigo,
                        onResultadoSelected = onResultadoSelected,
                        onObservacaoChange = onObservacaoChange,
                        onRegistroAutomaticoChange = onRegistroAutomaticoChange,
                        onFiltroResultadoChange = onFiltroResultadoChange,
                        onCoordenadaCapturada = onCoordenadaCapturada,
                        onOpenPhoto = { showPhotoDialog = true },
                        onRemoverFoto = onRemoverFoto,
                        onRegistrarConferencia = onRegistrarConferencia,
                        onLimparLeitura = onLimparLeitura,
                        onMarcarNaoLocalizadoRapido = onMarcarNaoLocalizadoRapido,
                        onOpenScanner = onOpenScanner,
                        onError = onError
                    )
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CampanhasPane(
    inventarios: List<InventarioAnual>,
    ugById: Map<Long, UnidadeGestora>,
    selectedId: Long?,
    onNovaCampanha: () -> Unit,
    onSelect: (InventarioAnual) -> Unit,
    onIniciar: (InventarioAnual) -> Unit,
    onEncerrar: (InventarioAnual) -> Unit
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
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Campanhas de Inventário",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Selecione uma campanha para iniciar a coleta",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = onNovaCampanha) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Nova")
            }
        }

        if (inventarios.isEmpty()) {
            EmptyListState("Nenhuma campanha cadastrada.\nToque em 'Nova' ou sincronize com o servidor.")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(inventarios, key = { it.id }) { inv ->
                    val isSelected = inv.id == selectedId
                    val isAberto = inv.situacao.equals("ABERTO", ignoreCase = true)
                    val isEmAndamento = inv.situacao.equals("EM_ANDAMENTO", ignoreCase = true)
                    val isEncerrado = inv.situacao.equals("ENCERRADO", ignoreCase = true)
                    val ugLabel = ugById[inv.unidadeGestoraId]?.let { "${it.codigo} - ${it.nome}" }
                        ?: "UG #${inv.unidadeGestoraId}"

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(inv) },
                        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Exercício ${inv.exercicio} • #${inv.id}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                StatusBadge(
                                    text = inv.situacao,
                                    containerColor = when {
                                        isEmAndamento -> MaterialTheme.colorScheme.secondaryContainer
                                        isEncerrado -> MaterialTheme.colorScheme.surfaceVariant
                                        else -> MaterialTheme.colorScheme.primaryContainer
                                    },
                                    contentColor = when {
                                        isEmAndamento -> MaterialTheme.colorScheme.onSecondaryContainer
                                        isEncerrado -> MaterialTheme.colorScheme.onSurfaceVariant
                                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                                )
                            }
                            Text(
                                text = ugLabel,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Portaria: ${inv.numeroPortaria.ifBlank { "Não informada" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (inv.dataInicio.isNotBlank()) {
                                Text(
                                    text = "Início: ${inv.dataInicio}" +
                                        (inv.dataEncerramento?.let { " • Fim: $it" } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (inv.flag == 1) {
                                    PendingSyncChip()
                                } else {
                                    Spacer(Modifier.width(1.dp))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (isAberto) {
                                        OutlinedButton(onClick = { onIniciar(inv) }) {
                                            Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Iniciar")
                                        }
                                    }
                                    if (isAberto || isEmAndamento) {
                                        OutlinedButton(onClick = { onEncerrar(inv) }) {
                                            Icon(Icons.Default.Stop, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Encerrar")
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColetorPane(
    inventario: InventarioAnual?,
    ugNome: String?,
    patrimoniosAtivos: List<Patrimonio>,
    itens: List<InventarioItem>,
    coletor: ColetorUiState,
    onCodigoChange: (String) -> Unit,
    onProcessarCodigo: (String) -> Unit,
    onResultadoSelected: (ResultadoInventario) -> Unit,
    onObservacaoChange: (String) -> Unit,
    onRegistroAutomaticoChange: (Boolean) -> Unit,
    onFiltroResultadoChange: (ResultadoInventario?) -> Unit,
    onCoordenadaCapturada: (GeoPoint) -> Unit,
    onOpenPhoto: () -> Unit,
    onRemoverFoto: () -> Unit,
    onRegistrarConferencia: () -> Unit,
    onLimparLeitura: () -> Unit,
    onMarcarNaoLocalizadoRapido: (Patrimonio) -> Unit,
    onOpenScanner: () -> Unit,
    onError: (String) -> Unit
) {
    if (inventario == null) {
        EmptyListState("Selecione ou crie uma campanha à esquerda para ativar o Modo Coletor Contínuo.")
        return
    }

    val isEncerrado = inventario.situacao.equals("ENCERRADO", ignoreCase = true)
    val conferidosIds = remember(itens) { itens.map { it.bemId }.toSet() }
    val faltantes = remember(patrimoniosAtivos, conferidosIds) {
        patrimoniosAtivos.filter { it.idpatrimonio !in conferidosIds }
    }
    val totalEsperado = patrimoniosAtivos.size.coerceAtLeast(itens.size)
    val progress = if (totalEsperado > 0) (itens.size.toFloat() / totalEsperado.toFloat()).coerceIn(0f, 1f) else 0f
    val pct = (progress * 100f).roundToInt()

    val encontradosCount = itens.count { it.resultado.equals(ResultadoInventario.ENCONTRADO.apiValue, ignoreCase = true) }
    val naoLocCount = itens.count { it.resultado.equals(ResultadoInventario.NAO_LOCALIZADO.apiValue, ignoreCase = true) }
    val outroSetorCount = itens.count { it.resultado.equals(ResultadoInventario.OUTRO_SETOR.apiValue, ignoreCase = true) }
    val semTombCount = itens.count { it.resultado.equals(ResultadoInventario.SEM_TOMBAMENTO.apiValue, ignoreCase = true) }

    var listaSubTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cabeçalho de Progresso em Tempo Real
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Modo Coletor Contínuo • Exercício ${inventario.exercicio}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${ugNome.orEmpty()} • Portaria ${inventario.numeroPortaria}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusBadge(
                        text = "$pct%",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )

                Text(
                    text = "${itens.size} conferido(s) de $totalEsperado bem(ns) ativos na base local • ${faltantes.size} pendente(s)",
                    style = MaterialTheme.typography.labelMedium
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusBadge("Encontrados: $encontradosCount", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                    StatusBadge("Não Localizados: $naoLocCount", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
                    StatusBadge("Outro Setor: $outroSetorCount", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                    StatusBadge("Sem Tombamento: $semTombCount", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        if (isEncerrado) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                    Text(
                        text = "Campanha encerrada em ${inventario.dataEncerramento ?: "—"}. Modo somente leitura.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        } else {
            // Card de Leitura (Câmera + Leitor HID Bluetooth/USB)
            Card {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Leitura de Tombamento / Código de Barras (Câmera ou Leitor HID)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = coletor.codigoInput,
                            onValueChange = onCodigoChange,
                            label = { Text("Bipe ou digite o número do patrimônio / serial") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = { onProcessarCodigo(coletor.codigoInput) }
                            ),
                            trailingIcon = {
                                Row {
                                    if (coletor.codigoInput.isNotEmpty()) {
                                        IconButton(onClick = onLimparLeitura) {
                                            Icon(Icons.Default.Clear, contentDescription = "Limpar")
                                        }
                                    }
                                    IconButton(onClick = { onProcessarCodigo(coletor.codigoInput) }) {
                                        Icon(Icons.Default.Search, contentDescription = "Consultar código")
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .onPreviewKeyEvent { event ->
                                    if (event.type == KeyEventType.KeyUp &&
                                        (event.key == Key.Enter || event.key == Key.NumPadEnter)
                                    ) {
                                        onProcessarCodigo(coletor.codigoInput)
                                        true
                                    } else {
                                        false
                                    }
                                }
                        )
                        Button(
                            onClick = onOpenScanner,
                            modifier = Modifier.height(54.dp)
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = "Abrir leitor de câmera")
                            Spacer(Modifier.width(6.dp))
                            Text("Câmera")
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            onRegistroAutomaticoChange(!coletor.registroAutomaticoEncontrado)
                        }
                    ) {
                        Checkbox(
                            checked = coletor.registroAutomaticoEncontrado,
                            onCheckedChange = onRegistroAutomaticoChange
                        )
                        Text(
                            text = "Registrar automaticamente como ENCONTRADO ao bipar bem válido (coleta rápida)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    // Resumo do bem lido ou alerta de sem tombamento
                    coletor.patrimonioLido?.let { detalhe ->
                        PatrimonioDetailCard(detalhe = detalhe)
                    }
                    if (coletor.codigoNaoEncontradoNaBase) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "Código '${coletor.codigoInput}' não localizado na base local. Você pode registrar como 'Sem Tombamento' ou ajustar abaixo.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }

                    // Classificação rápida em 1 toque
                    Text(
                        text = "Classificação da Conferência (1 toque)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ResultadoInventario.entries.forEach { res ->
                            FilterChip(
                                selected = coletor.resultadoSelecionado == res,
                                onClick = { onResultadoSelected(res) },
                                label = { Text(res.label) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = coletor.observacao,
                        onValueChange = onObservacaoChange,
                        label = { Text("Observação da conferência (opcional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // GPS e Foto opcionais
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlatformGpsCaptureButton(
                            label = if (coletor.latitude != null) "Atualizar GPS" else "Capturar GPS",
                            onLocationCaptured = onCoordenadaCapturada,
                            onError = onError
                        )
                        OutlinedButton(onClick = onOpenPhoto) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (coletor.fotoLocalPath != null) "Trocar Foto" else "Anexar Foto")
                        }
                    }

                    if (coletor.latitude != null && coletor.longitude != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "GPS: ${GeoValidator.formatPair(coletor.latitude, coletor.longitude)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    coletor.fotoLocalPath?.let { path ->
                        val bitmap = remember(path) { decodeLocalImageBitmap(path) }
                        if (bitmap != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = "Foto da conferência",
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                TextButton(onClick = onRemoverFoto) {
                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Remover foto")
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onRegistrarConferencia,
                            enabled = !coletor.isSubmitting && coletor.codigoInput.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Registrar Conferência")
                        }
                        OutlinedButton(onClick = onLimparLeitura) {
                            Text("Limpar")
                        }
                    }
                }
            }
        }

        // Sub-abas: Itens Conferidos vs Faltantes na Base
        TabRow(selectedTabIndex = listaSubTab) {
            Tab(
                selected = listaSubTab == 0,
                onClick = { listaSubTab = 0 },
                text = { Text("Conferidos (${itens.size})") }
            )
            Tab(
                selected = listaSubTab == 1,
                onClick = { listaSubTab = 1 },
                text = { Text("Pendentes na Base (${faltantes.size})") }
            )
        }

        if (listaSubTab == 0) {
            // Filtro por resultado
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = coletor.filtroResultado == null,
                    onClick = { onFiltroResultadoChange(null) },
                    label = { Text("Todos (${itens.size})") }
                )
                ResultadoInventario.entries.forEach { res ->
                    FilterChip(
                        selected = coletor.filtroResultado == res,
                        onClick = { onFiltroResultadoChange(res) },
                        label = { Text(res.label) }
                    )
                }
            }

            val itensFiltrados = remember(itens, coletor.filtroResultado) {
                if (coletor.filtroResultado == null) itens
                else itens.filter { it.resultado.equals(coletor.filtroResultado.apiValue, ignoreCase = true) }
            }

            if (itensFiltrados.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Nenhum item conferido para o filtro selecionado.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itensFiltrados.forEach { item ->
                        val resEnum = ResultadoInventario.fromApi(item.resultado)
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Patrimônio #${item.bemId}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    StatusBadge(
                                        text = resEnum.label,
                                        containerColor = when (resEnum) {
                                            ResultadoInventario.ENCONTRADO -> MaterialTheme.colorScheme.secondaryContainer
                                            ResultadoInventario.NAO_LOCALIZADO -> MaterialTheme.colorScheme.errorContainer
                                            ResultadoInventario.OUTRO_SETOR -> MaterialTheme.colorScheme.tertiaryContainer
                                            ResultadoInventario.SEM_TOMBAMENTO -> MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        contentColor = when (resEnum) {
                                            ResultadoInventario.ENCONTRADO -> MaterialTheme.colorScheme.onSecondaryContainer
                                            ResultadoInventario.NAO_LOCALIZADO -> MaterialTheme.colorScheme.onErrorContainer
                                            ResultadoInventario.OUTRO_SETOR -> MaterialTheme.colorScheme.onTertiaryContainer
                                            ResultadoInventario.SEM_TOMBAMENTO -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                if (!item.observacao.isNullOrBlank()) {
                                    Text(
                                        text = item.observacao,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = buildString {
                                            append(item.registradoEm.ifBlank { "—" })
                                            if (item.latitude != null && item.longitude != null) {
                                                append(" • GPS ok")
                                            }
                                            if (!item.fotoLocalPath.isNullOrBlank()) {
                                                append(" • Foto")
                                            }
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (item.flag == 1) {
                                        PendingSyncChip()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (faltantes.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Todos os bens ativos da base local já foram conferidos!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    faltantes.take(60).forEach { bem ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Patrimônio #${bem.idpatrimonio}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Serial: ${bem.serialpatrimonio.orEmpty().ifBlank { "—" }} • Local #${bem.idlocal}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!isEncerrado) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TextButton(onClick = { onProcessarCodigo(bem.idpatrimonio) }) {
                                            Text("Selecionar")
                                        }
                                        OutlinedButton(onClick = { onMarcarNaoLocalizadoRapido(bem) }) {
                                            Text("Não loc.")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (faltantes.size > 60) {
                        HorizontalDivider()
                        Text(
                            text = "Exibindo 60 de ${faltantes.size} bens pendentes. Use o leitor para localizar qualquer item.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NovaCampanhaDialog(
    unidadesGestoras: List<UnidadeGestora>,
    onDismiss: () -> Unit,
    onConfirm: (unidadeGestoraId: Long, exercicio: Int, numeroPortaria: String) -> Unit
) {
    var selectedUg by remember(unidadesGestoras) { mutableStateOf(unidadesGestoras.firstOrNull()) }
    var ugIdManual by remember { mutableStateOf("1") }
    var exercicioInput by remember { mutableStateOf("2026") }
    var portariaInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nova Campanha de Inventário", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (unidadesGestoras.isNotEmpty()) {
                    DropdownSelector(
                        label = "Unidade Gestora",
                        items = unidadesGestoras,
                        selectedItem = selectedUg,
                        itemLabel = { "${it.codigo} - ${it.nome}" },
                        onItemSelected = { selectedUg = it }
                    )
                } else {
                    OutlinedTextField(
                        value = ugIdManual,
                        onValueChange = { ugIdManual = it.filter(Char::isDigit) },
                        label = { Text("ID da Unidade Gestora") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = exercicioInput,
                    onValueChange = { exercicioInput = it.filter(Char::isDigit).take(4) },
                    label = { Text("Exercício (Ano)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = portariaInput,
                    onValueChange = { portariaInput = it },
                    label = { Text("Número da Portaria *") },
                    placeholder = { Text("Ex.: PORT-MT-001/2026") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ugId = selectedUg?.id ?: ugIdManual.toLongOrNull() ?: 0L
                    val exercicio = exercicioInput.toIntOrNull() ?: 2026
                    onConfirm(ugId, exercicio, portariaInput)
                },
                enabled = portariaInput.isNotBlank()
            ) {
                Text("Criar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Preview
@Composable
private fun InventarioScreenPreview() {
    val sampleUg = UnidadeGestora(1, 1, "21101", "SECRETARIA DE ESTADO DE SAÚDE - MT")
    val samplePatrimonio = Patrimonio(
        idpatrimonio = "102030",
        idmaterial = 1,
        idmodelo = 1,
        idlocal = 1,
        idfornecedor = 1,
        situacaopatrimonio = SituacaoPatrimonio.NOVO.codigo,
        serialpatrimonio = "SN-998877",
        statusbaixa = 0,
        obspatrimonio = "Equipamento alocado no Centro Político Administrativo.",
        latitude = -15.5698,
        longitude = -56.0715,
        flag = 1
    )
    val sampleDetalhe = PatrimonioDetalhado(
        patrimonio = samplePatrimonio,
        unidadeGestora = sampleUg,
        secretaria = Secretaria(1, "SECRETARIA DE ESTADO DE SAÚDE"),
        setor = Setor(1, 1, "SUPERINTENDÊNCIA DE TECNOLOGIA DA INFORMAÇÃO"),
        local = Local(1, "SALA 102 - SUPORTE CENTRAL", 1, latitude = -15.5698, longitude = -56.0715),
        grupo = Grupo(1, "INFORMÁTICA", flag = 1),
        subGrupo = SubGrupo(1, 1, "COMPUTADORES", flag = 1),
        material = Material(1, 1, "NOTEBOOK", flag = 1),
        marca = Marca(1, "DELL", flag = 1),
        modelo = Modelo(1, 1, "LATITUDE 5440", flag = 1),
        fornecedor = Fornecedor(1, "TECH SOLUTIONS LTDA", "TECH SOLUTIONS")
    )
    val sampleInventario = InventarioAnual(
        id = 1,
        unidadeGestoraId = 1,
        exercicio = 2026,
        numeroPortaria = "PORT-SEPLAG-012/2026",
        situacao = "EM_ANDAMENTO",
        dataInicio = "2026-10-01",
        flag = 1
    )

    EPatrimonioTheme {
        Surface {
            InventarioScreenContent(
                inventarios = listOf(sampleInventario),
                unidadesGestoras = listOf(sampleUg),
                patrimonios = listOf(
                    samplePatrimonio,
                    Patrimonio(idpatrimonio = "102045", serialpatrimonio = "SN-776655", idlocal = 1)
                ),
                selectedInventario = sampleInventario,
                itens = listOf(
                    InventarioItem(
                        id = 1,
                        inventarioId = 1,
                        bemId = "102030",
                        resultado = "ENCONTRADO",
                        observacao = "Etiqueta íntegra",
                        latitude = -15.5698,
                        longitude = -56.0715,
                        registradoEm = "2026-10-10 09:45:00",
                        flag = 1
                    )
                ),
                coletor = ColetorUiState(
                    codigoInput = "102030",
                    patrimonioLido = sampleDetalhe,
                    latitude = -15.5698,
                    longitude = -56.0715
                ),
                onSelecionarCampanha = {},
                onCriarCampanha = { _, _, _ -> },
                onIniciarCampanha = {},
                onEncerrarCampanha = {},
                onCodigoChange = {},
                onProcessarCodigo = {},
                onResultadoSelected = {},
                onObservacaoChange = {},
                onRegistroAutomaticoChange = {},
                onFiltroResultadoChange = {},
                onCoordenadaCapturada = {},
                onFotoCapturada = {},
                onRemoverFoto = {},
                onRegistrarConferencia = {},
                onLimparLeitura = {},
                onMarcarNaoLocalizadoRapido = {},
                onOpenScanner = {}
            )
        }
    }
}
