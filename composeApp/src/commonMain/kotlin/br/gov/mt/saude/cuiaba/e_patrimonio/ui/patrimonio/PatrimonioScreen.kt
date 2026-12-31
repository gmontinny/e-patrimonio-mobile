package br.gov.mt.saude.cuiaba.e_patrimonio.ui.patrimonio

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.gov.mt.saude.cuiaba.e_patrimonio.config.AppEnvConfig
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.BemAnexo
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Ente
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
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.TermoResponsabilidade
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.UnidadeGestora
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoPoint
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoValidator
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.MapPin
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.ClassificacaoInservibilidade
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.EstadoConservacao
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.MediaSyncStatus
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.ModalidadeBaixa
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.RbacPermissions
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.SituacaoPatrimonio
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.SituacaoTransferencia
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.TipoAjusteValor
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.TipoAnexo
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.TipoIncorporacao
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.CapturedMediaFile
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.PlatformDocumentPickerButton
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.PlatformGpsCaptureButton
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.PlatformMapLibreView
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.PlatformPhotoCaptureDialog
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.decodeLocalImageBitmap
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.ConfirmActionDialog
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.DropdownSelector
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.EmptyListState
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.MasterDetailLayout
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.PendingSyncChip
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.SearchModeChips
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.StatusBadge
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.theme.EPatrimonioTheme
import org.jetbrains.compose.ui.tooling.preview.Preview
import kotlin.math.roundToInt

@Composable
fun PatrimonioScreen(
    viewModel: PatrimonioViewModel,
    tilesBaseUrl: String = AppEnvConfig.DEFAULT_TILES_BASE_URL,
    rbacPermissions: RbacPermissions = RbacPermissions(isOfflineFallback = true),
    onOpenScannerForForm: () -> Unit,
    onOpenScannerForSearch: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val form by viewModel.form.collectAsState()
    val extras by viewModel.extras.collectAsState()
    val entes by viewModel.entes.collectAsState()
    val secretarias by viewModel.secretarias.collectAsState()
    val grupos by viewModel.grupos.collectAsState()
    val marcas by viewModel.marcas.collectAsState()
    val fornecedores by viewModel.fornecedores.collectAsState()
    val patrimonios by viewModel.patrimonios.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchByNumero by viewModel.searchByNumero.collectAsState()
    val feedback by viewModel.feedback.collectAsState()

    LaunchedEffect(feedback) {
        feedback?.let {
            onShowMessage(it)
            viewModel.clearFeedback()
        }
    }

    PatrimonioScreenContent(
        form = form,
        extras = extras,
        entes = entes,
        secretarias = secretarias,
        grupos = grupos,
        marcas = marcas,
        fornecedores = fornecedores,
        patrimonios = patrimonios,
        searchQuery = searchQuery,
        searchByNumero = searchByNumero,
        tilesBaseUrl = tilesBaseUrl,
        canWrite = rbacPermissions.canInsert(RbacPermissions.RESOURCE_PATRIMONIO) ||
            rbacPermissions.canUpdate(RbacPermissions.RESOURCE_PATRIMONIO),
        onNumeroChanged = viewModel::onNumeroChanged,
        onSerialChanged = viewModel::onSerialChanged,
        onObservacaoChanged = viewModel::onObservacaoChanged,
        onEnteSelected = viewModel::onEnteSelected,
        onUnidadeGestoraSelected = viewModel::onUnidadeGestoraSelected,
        onSecretariaSelected = viewModel::onSecretariaSelected,
        onSetorSelected = viewModel::onSetorSelected,
        onLocalSelected = viewModel::onLocalSelected,
        onGrupoSelected = viewModel::onGrupoSelected,
        onSubGrupoSelected = viewModel::onSubGrupoSelected,
        onMaterialSelected = viewModel::onMaterialSelected,
        onMarcaSelected = viewModel::onMarcaSelected,
        onModeloSelected = viewModel::onModeloSelected,
        onFornecedorSelected = viewModel::onFornecedorSelected,
        onSituacaoSelected = viewModel::onSituacaoSelected,
        onContaPcaspChanged = viewModel::onContaPcaspChanged,
        onTipoIncorporacaoSelected = viewModel::onTipoIncorporacaoSelected,
        onDataAquisicaoChanged = viewModel::onDataAquisicaoChanged,
        onNumeroEmpenhoChanged = viewModel::onNumeroEmpenhoChanged,
        onNotaFiscalChanged = viewModel::onNotaFiscalChanged,
        onEstadoConservacaoSelected = viewModel::onEstadoConservacaoSelected,
        onClassificacaoInservibilidadeSelected = viewModel::onClassificacaoInservibilidadeSelected,
        onDepreciavelChanged = viewModel::onDepreciavelChanged,
        onCoordenadaCapturada = viewModel::onCoordenadaCapturada,
        onSalvarCoordenadaLocal = viewModel::salvarCoordenadaNoLocalSelecionado,
        onFotoCapturada = viewModel::onFotoCapturada,
        onRemoverFoto = viewModel::onRemoverFoto,
        onAdicionarAnexo = viewModel::adicionarAnexo,
        onBaixarAnexoOffline = viewModel::baixarAnexoOffline,
        onRemoverAnexo = viewModel::removerAnexo,
        onEmitirTermo = viewModel::emitirTermo,
        onEncerrarTermo = viewModel::encerrarTermo,
        onSalvar = viewModel::salvar,
        onLimpar = viewModel::limparFormulario,
        onSelecionarPatrimonio = viewModel::carregarParaEdicao,
        onDeletarPatrimonio = viewModel::deletar,
        onSearchQueryChange = viewModel::setSearchQuery,
        onSearchByNumeroChange = viewModel::setSearchByNumero,
        onOpenScannerForForm = onOpenScannerForForm,
        onOpenScannerForSearch = onOpenScannerForSearch,
        onError = onShowMessage
    )
}

@Composable
fun PatrimonioScreenContent(
    form: PatrimonioFormState,
    secretarias: List<Secretaria>,
    grupos: List<Grupo>,
    marcas: List<Marca>,
    fornecedores: List<Fornecedor>,
    patrimonios: List<Patrimonio>,
    searchQuery: String,
    searchByNumero: Boolean,
    onNumeroChanged: (String) -> Unit,
    onSerialChanged: (String) -> Unit,
    onObservacaoChanged: (String) -> Unit,
    onSecretariaSelected: (Secretaria) -> Unit,
    onSetorSelected: (Setor) -> Unit,
    onLocalSelected: (Local) -> Unit,
    onGrupoSelected: (Grupo) -> Unit,
    onSubGrupoSelected: (SubGrupo) -> Unit,
    onMaterialSelected: (Material) -> Unit,
    onMarcaSelected: (Marca) -> Unit,
    onModeloSelected: (Modelo) -> Unit,
    onFornecedorSelected: (Fornecedor) -> Unit,
    onSituacaoSelected: (SituacaoPatrimonio) -> Unit,
    onSalvar: () -> Unit,
    onLimpar: () -> Unit,
    onSelecionarPatrimonio: (Patrimonio) -> Unit,
    onDeletarPatrimonio: (Patrimonio) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchByNumeroChange: (Boolean) -> Unit,
    onOpenScannerForForm: () -> Unit,
    onOpenScannerForSearch: () -> Unit,
    initialTab: Int = 0,
    extras: PatrimonioExtrasState = PatrimonioExtrasState(),
    entes: List<Ente> = emptyList(),
    tilesBaseUrl: String = AppEnvConfig.DEFAULT_TILES_BASE_URL,
    canWrite: Boolean = true,
    onEnteSelected: (Ente) -> Unit = {},
    onUnidadeGestoraSelected: (UnidadeGestora) -> Unit = {},
    onContaPcaspChanged: (String) -> Unit = {},
    onTipoIncorporacaoSelected: (TipoIncorporacao) -> Unit = {},
    onDataAquisicaoChanged: (String) -> Unit = {},
    onNumeroEmpenhoChanged: (String) -> Unit = {},
    onNotaFiscalChanged: (String) -> Unit = {},
    onEstadoConservacaoSelected: (EstadoConservacao) -> Unit = {},
    onClassificacaoInservibilidadeSelected: (ClassificacaoInservibilidade) -> Unit = {},
    onDepreciavelChanged: (Boolean) -> Unit = {},
    onCoordenadaCapturada: (GeoPoint) -> Unit = {},
    onSalvarCoordenadaLocal: () -> Unit = {},
    onFotoCapturada: (CapturedMediaFile) -> Unit = {},
    onRemoverFoto: () -> Unit = {},
    onAdicionarAnexo: (CapturedMediaFile, TipoAnexo, String) -> Unit = { _, _, _ -> },
    onBaixarAnexoOffline: (BemAnexo) -> Unit = {},
    onRemoverAnexo: (BemAnexo) -> Unit = {},
    onEmitirTermo: (guardiaoUserId: String, guardiaoNome: String) -> Unit = { _, _ -> },
    onEncerrarTermo: (TermoResponsabilidade) -> Unit = {},
    onError: (String) -> Unit = {}
) {
    // Controle para telas compactas (< 840dp): 0 = Cadastro/Detalhe, 1 = Pesquisa
    var compactTab by remember { mutableIntStateOf(initialTab) }
    var detailSubTab by remember { mutableIntStateOf(0) }
    var patrimonioParaDeletar by remember { mutableStateOf<Patrimonio?>(null) }
    var showPhotoDialog by remember { mutableStateOf(false) }

    if (showPhotoDialog) {
        PlatformPhotoCaptureDialog(
            filePrefix = "bem_${form.numeroPatrimonio.ifBlank { "novo" }}",
            onPhotoCaptured = { media ->
                showPhotoDialog = false
                onFotoCapturada(media)
            },
            onDismiss = { showPhotoDialog = false }
        )
    }

    patrimonioParaDeletar?.let { item ->
        ConfirmActionDialog(
            title = "Excluir Rascunho Local",
            message = "Deseja remover o rascunho não sincronizado #${item.idpatrimonio}?",
            confirmText = "Excluir",
            isDestructive = true,
            onConfirm = {
                onDeletarPatrimonio(item)
                patrimonioParaDeletar = null
            },
            onDismiss = { patrimonioParaDeletar = null }
        )
    }

    val masterListPane: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Bens Patrimoniais (${patrimonios.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (canWrite) {
                        OutlinedButton(
                            onClick = {
                                onLimpar()
                                compactTab = 0
                                detailSubTab = 0
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Novo")
                        }
                    }
                }

                SearchModeChips(
                    porNumero = searchByNumero,
                    onChangeMode = onSearchByNumeroChange
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    label = {
                        Text(if (searchByNumero) "Pesquisar por Nº Patrimônio" else "Pesquisar por Serial")
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = onOpenScannerForSearch) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = "Escanear")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (patrimonios.isEmpty()) {
                EmptyListState("Nenhum patrimônio encontrado.")
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(patrimonios, key = { it.idpatrimonio }) { item ->
                        val isSelected = form.isEditing && form.numeroPatrimonio == item.idpatrimonio
                        PatrimonioListItem(
                            item = item,
                            isSelected = isSelected,
                            onClick = {
                                onSelecionarPatrimonio(item)
                                compactTab = 0
                            },
                            onDeleteDraft = if (item.flag == 1 && item.version == 0L) {
                                { patrimonioParaDeletar = item }
                            } else null
                        )
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }

    val detailWorkspacePane: @Composable () -> Unit = {
        val tabs = listOf(
            "Dados",
            "Anexos (${extras.anexos.size})",
            "Mapa / GPS",
            "Termos",
            "Transferências",
            "Depreciação & Ajustes",
            "Baixa"
        )
        Column(modifier = Modifier.fillMaxSize()) {
            ScrollableTabRow(
                selectedTabIndex = detailSubTab.coerceAtMost(tabs.lastIndex),
                edgePadding = 12.dp
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = detailSubTab == index,
                        onClick = { detailSubTab = index },
                        text = { Text(title) }
                    )
                }
            }

            when (detailSubTab) {
                0 -> PatrimonioDadosTab(
                    form = form,
                    entes = entes,
                    secretarias = secretarias,
                    grupos = grupos,
                    marcas = marcas,
                    fornecedores = fornecedores,
                    canWrite = canWrite,
                    onNumeroChanged = onNumeroChanged,
                    onSerialChanged = onSerialChanged,
                    onObservacaoChanged = onObservacaoChanged,
                    onEnteSelected = onEnteSelected,
                    onUnidadeGestoraSelected = onUnidadeGestoraSelected,
                    onSecretariaSelected = onSecretariaSelected,
                    onSetorSelected = onSetorSelected,
                    onLocalSelected = onLocalSelected,
                    onGrupoSelected = onGrupoSelected,
                    onSubGrupoSelected = onSubGrupoSelected,
                    onMaterialSelected = onMaterialSelected,
                    onMarcaSelected = onMarcaSelected,
                    onModeloSelected = onModeloSelected,
                    onFornecedorSelected = onFornecedorSelected,
                    onSituacaoSelected = onSituacaoSelected,
                    onContaPcaspChanged = onContaPcaspChanged,
                    onTipoIncorporacaoSelected = onTipoIncorporacaoSelected,
                    onDataAquisicaoChanged = onDataAquisicaoChanged,
                    onNumeroEmpenhoChanged = onNumeroEmpenhoChanged,
                    onNotaFiscalChanged = onNotaFiscalChanged,
                    onEstadoConservacaoSelected = onEstadoConservacaoSelected,
                    onClassificacaoInservibilidadeSelected = onClassificacaoInservibilidadeSelected,
                    onDepreciavelChanged = onDepreciavelChanged,
                    onCoordenadaCapturada = onCoordenadaCapturada,
                    onOpenPhotoCapture = { showPhotoDialog = true },
                    onRemoverFoto = onRemoverFoto,
                    onOpenScannerForForm = onOpenScannerForForm,
                    onSalvar = onSalvar,
                    onLimpar = onLimpar,
                    onError = onError
                )

                1 -> PatrimonioAnexosTab(
                    form = form,
                    extras = extras,
                    canWrite = canWrite,
                    onAdicionarAnexo = onAdicionarAnexo,
                    onBaixarAnexoOffline = onBaixarAnexoOffline,
                    onRemoverAnexo = onRemoverAnexo,
                    onError = onError
                )

                2 -> PatrimonioMapaTab(
                    form = form,
                    allPatrimonios = patrimonios,
                    tilesBaseUrl = tilesBaseUrl,
                    onCoordenadaCapturada = onCoordenadaCapturada,
                    onSalvarCoordenadaLocal = onSalvarCoordenadaLocal,
                    onError = onError
                )

                3 -> PatrimonioTermosTab(
                    bemId = form.numeroPatrimonio,
                    termos = extras.termos,
                    canWrite = canWrite && !form.isReadOnlyBaixado,
                    onEmitirTermo = onEmitirTermo,
                    onEncerrarTermo = onEncerrarTermo
                )

                4 -> PatrimonioTransferenciasTab(extras = extras)
                5 -> PatrimonioDepreciacaoTab(extras = extras)
                6 -> PatrimonioBaixaTab(form = form, extras = extras)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Em telas compactas/médias (< 840dp), exibe seletor Cadastro/Pesquisa no topo;
        // em tablets Expanded (>= 840dp), MasterDetailLayout exibe ambos simultaneamente.
        androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 840.dp
            Column(modifier = Modifier.fillMaxSize()) {
                if (!isExpanded) {
                    TabRow(selectedTabIndex = compactTab) {
                        Tab(
                            selected = compactTab == 0,
                            onClick = { compactTab = 0 },
                            text = { Text(if (form.isEditing) "Bem #${form.numeroPatrimonio}" else "Cadastro") }
                        )
                        Tab(
                            selected = compactTab == 1,
                            onClick = { compactTab = 1 },
                            text = { Text("Pesquisa (${patrimonios.size})") }
                        )
                    }
                }
                MasterDetailLayout(
                    showDetailOnCompact = compactTab == 0,
                    masterPane = masterListPane,
                    detailPane = detailWorkspacePane,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PatrimonioListItem(
    item: Patrimonio,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDeleteDraft: (() -> Unit)?
) {
    val situacao = SituacaoPatrimonio.fromCodigo(item.situacaopatrimonio)?.label ?: item.situacaoApi
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 3.dp else 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "Plaqueta #${item.idpatrimonio}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Serial: ${item.serialpatrimonio.orEmpty().ifBlank { "-" }} • $situacao",
                    style = MaterialTheme.typography.bodySmall
                )
                if (GeoValidator.isValid(item.latitude, item.longitude)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = GeoValidator.formatPair(item.latitude, item.longitude),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.statusbaixa == 1) {
                        StatusBadge(
                            text = "BAIXADO",
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    if (item.flag == 1) {
                        PendingSyncChip()
                    }
                }
            }
            if (onDeleteDraft != null) {
                IconButton(onClick = onDeleteDraft) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Excluir rascunho local",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun PatrimonioDadosTab(
    form: PatrimonioFormState,
    entes: List<Ente>,
    secretarias: List<Secretaria>,
    grupos: List<Grupo>,
    marcas: List<Marca>,
    fornecedores: List<Fornecedor>,
    canWrite: Boolean,
    onNumeroChanged: (String) -> Unit,
    onSerialChanged: (String) -> Unit,
    onObservacaoChanged: (String) -> Unit,
    onEnteSelected: (Ente) -> Unit,
    onUnidadeGestoraSelected: (UnidadeGestora) -> Unit,
    onSecretariaSelected: (Secretaria) -> Unit,
    onSetorSelected: (Setor) -> Unit,
    onLocalSelected: (Local) -> Unit,
    onGrupoSelected: (Grupo) -> Unit,
    onSubGrupoSelected: (SubGrupo) -> Unit,
    onMaterialSelected: (Material) -> Unit,
    onMarcaSelected: (Marca) -> Unit,
    onModeloSelected: (Modelo) -> Unit,
    onFornecedorSelected: (Fornecedor) -> Unit,
    onSituacaoSelected: (SituacaoPatrimonio) -> Unit,
    onContaPcaspChanged: (String) -> Unit,
    onTipoIncorporacaoSelected: (TipoIncorporacao) -> Unit,
    onDataAquisicaoChanged: (String) -> Unit,
    onNumeroEmpenhoChanged: (String) -> Unit,
    onNotaFiscalChanged: (String) -> Unit,
    onEstadoConservacaoSelected: (EstadoConservacao) -> Unit,
    onClassificacaoInservibilidadeSelected: (ClassificacaoInservibilidade) -> Unit,
    onDepreciavelChanged: (Boolean) -> Unit,
    onCoordenadaCapturada: (GeoPoint) -> Unit,
    onOpenPhotoCapture: () -> Unit,
    onRemoverFoto: () -> Unit,
    onOpenScannerForForm: () -> Unit,
    onSalvar: () -> Unit,
    onLimpar: () -> Unit,
    onError: (String) -> Unit
) {
    val editable = canWrite && !form.isReadOnlyBaixado
    var showPublicFields by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (form.isReadOnlyBaixado) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Este patrimônio está BAIXADO. Edição e exclusão estão bloqueadas conforme governança patrimonial.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (form.isEditing) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Editando Plaqueta #${form.numeroPatrimonio} (v${form.version})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                if (form.flag == 1) PendingSyncChip()
            }
        }

        // Identificação
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = form.numeroPatrimonio,
                onValueChange = onNumeroChanged,
                label = { Text("Nº Patrimônio (Plaqueta) *") },
                singleLine = true,
                enabled = editable && !form.isEditing,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = onOpenScannerForForm,
                enabled = editable,
                modifier = Modifier.height(54.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = "Ler código")
            }
        }

        OutlinedTextField(
            value = form.numeroSerial,
            onValueChange = onSerialChanged,
            label = { Text("Nº de Série / Serial") },
            singleLine = true,
            enabled = editable,
            modifier = Modifier.fillMaxWidth()
        )

        // Foto & GPS rápidos (Silo S3 Offline-First — sem Base64)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onOpenPhotoCapture,
                enabled = editable,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (form.localFilePath == null && form.remoteObjectKey == null) "Fotografar Bem" else "Trocar Foto")
            }

            PlatformGpsCaptureButton(
                label = "Capturar GPS",
                enabled = editable,
                onLocationCaptured = onCoordenadaCapturada,
                onError = onError
            )
        }

        if (GeoValidator.isValid(form.latitude, form.longitude)) {
            Text(
                text = "GPS (SRID 4326): ${GeoValidator.formatPair(form.latitude, form.longitude)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Medium
            )
        }

        if (form.imagemLoading) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text("Baixando foto do Silo S3...", style = MaterialTheme.typography.bodySmall)
            }
        } else {
            val bitmap = remember(form.localFilePath) {
                form.localFilePath?.takeIf { it.isNotBlank() }?.let { decodeLocalImageBitmap(it) }
            }
            if (bitmap != null || !form.remoteObjectKey.isNullOrBlank()) {
                Card(shape = RoundedCornerShape(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = "Foto do bem patrimonial",
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Foto Principal (Silo S3)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val (statusLabel, bgColor, fgColor) = when (form.mediaSyncStatus) {
                                    MediaSyncStatus.SYNCED -> Triple(
                                        "Sincronizada no Silo",
                                        MaterialTheme.colorScheme.secondaryContainer,
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    MediaSyncStatus.PENDING_UPLOAD -> Triple(
                                        "Pendente de envio (Offline)",
                                        MaterialTheme.colorScheme.tertiaryContainer,
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    MediaSyncStatus.ERROR -> Triple(
                                        "Erro no envio",
                                        MaterialTheme.colorScheme.errorContainer,
                                        MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    else -> Triple(
                                        "Cache local",
                                        MaterialTheme.colorScheme.surfaceVariant,
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusBadge(text = statusLabel, containerColor = bgColor, contentColor = fgColor)
                                form.sha256?.take(16)?.let { hash ->
                                    Text(
                                        text = "SHA-256: $hash...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (editable) {
                            TextButton(onClick = onRemoverFoto) {
                                Text("Remover", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        // Ente / Unidade Gestora (se disponível)
        if (entes.isNotEmpty()) {
            DropdownSelector(
                label = "Ente Federativo",
                items = entes,
                selectedItem = form.selectedEnte,
                itemLabel = { "${it.nome} (${it.uf})" },
                onItemSelected = onEnteSelected,
                enabled = editable
            )
            DropdownSelector(
                label = "Unidade Gestora (UG)",
                items = form.unidadesGestoras,
                selectedItem = form.selectedUnidadeGestora,
                itemLabel = { "${it.codigo} - ${it.nome}" },
                onItemSelected = onUnidadeGestoraSelected,
                enabled = editable && form.selectedEnte != null
            )
        }

        // Localização Organizacional (Cascata Ente → UG → Secretaria → Setor → Local)
        val secretariasDisponiveis = if (form.selectedUnidadeGestora != null) {
            form.secretariasFiltradas
        } else {
            secretarias
        }
        DropdownSelector(
            label = "Secretaria *",
            items = secretariasDisponiveis,
            selectedItem = form.selectedSecretaria,
            itemLabel = { it.displayLabel() },
            onItemSelected = onSecretariaSelected,
            enabled = editable && (entes.isEmpty() || form.selectedEnte == null || form.selectedUnidadeGestora != null)
        )
        DropdownSelector(
            label = "Setor *",
            items = form.setores,
            selectedItem = form.selectedSetor,
            itemLabel = { it.nomsetor },
            onItemSelected = onSetorSelected,
            enabled = editable && form.selectedSecretaria != null
        )
        DropdownSelector(
            label = "Local *",
            items = form.locais,
            selectedItem = form.selectedLocal,
            itemLabel = { it.desclocal },
            onItemSelected = onLocalSelected,
            enabled = editable && form.selectedSetor != null
        )

        // Classificação Material / Modelo
        DropdownSelector(
            label = "Grupo *",
            items = grupos,
            selectedItem = form.selectedGrupo,
            itemLabel = { it.descgrupo },
            onItemSelected = onGrupoSelected,
            enabled = editable
        )
        DropdownSelector(
            label = "SubGrupo *",
            items = form.subGrupos,
            selectedItem = form.selectedSubGrupo,
            itemLabel = { it.descsubgrupo },
            onItemSelected = onSubGrupoSelected,
            enabled = editable && form.selectedGrupo != null
        )
        DropdownSelector(
            label = "Material *",
            items = form.materiais,
            selectedItem = form.selectedMaterial,
            itemLabel = { it.descmaterial },
            onItemSelected = onMaterialSelected,
            enabled = editable && form.selectedSubGrupo != null
        )
        DropdownSelector(
            label = "Marca *",
            items = marcas,
            selectedItem = form.selectedMarca,
            itemLabel = { it.descmarca },
            onItemSelected = onMarcaSelected,
            enabled = editable
        )
        DropdownSelector(
            label = "Modelo *",
            items = form.modelos,
            selectedItem = form.selectedModelo,
            itemLabel = { it.descmodelo },
            onItemSelected = onModeloSelected,
            enabled = editable && form.selectedMarca != null
        )
        DropdownSelector(
            label = "Fornecedor",
            items = fornecedores,
            selectedItem = form.selectedFornecedor,
            itemLabel = { it.razaosocial.ifBlank { it.nomefantasia } },
            onItemSelected = onFornecedorSelected,
            enabled = editable
        )
        DropdownSelector(
            label = "Situação *",
            items = SituacaoPatrimonio.entries,
            selectedItem = form.selectedSituacao,
            itemLabel = { "${it.label} (${it.apiValue})" },
            onItemSelected = onSituacaoSelected,
            enabled = editable
        )

        OutlinedTextField(
            value = form.observacao,
            onValueChange = onObservacaoChanged,
            label = { Text("Observação") },
            minLines = 2,
            maxLines = 4,
            enabled = editable,
            modifier = Modifier.fillMaxWidth()
        )

        // Seção Expansível — Campos Públicos / PCASP (Fase 8)
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPublicFields = !showPublicFields }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Dados Públicos / PCASP (Opcional)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = if (showPublicFields) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null
                    )
                }
                if (showPublicFields) {
                    Column(
                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = form.contaPcasp,
                            onValueChange = onContaPcaspChanged,
                            label = { Text("Conta Contábil PCASP") },
                            singleLine = true,
                            enabled = editable,
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownSelector(
                            label = "Tipo de Incorporação",
                            items = TipoIncorporacao.entries,
                            selectedItem = form.tipoIncorporacao,
                            itemLabel = { it.label },
                            onItemSelected = onTipoIncorporacaoSelected,
                            enabled = editable
                        )
                        OutlinedTextField(
                            value = form.dataAquisicao,
                            onValueChange = onDataAquisicaoChanged,
                            label = { Text("Data Aquisição (YYYY-MM-DD)") },
                            singleLine = true,
                            enabled = editable,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = form.numeroEmpenho,
                                onValueChange = onNumeroEmpenhoChanged,
                                label = { Text("Nº Empenho") },
                                singleLine = true,
                                enabled = editable,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = form.notaFiscal,
                                onValueChange = onNotaFiscalChanged,
                                label = { Text("Nota Fiscal") },
                                singleLine = true,
                                enabled = editable,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        DropdownSelector(
                            label = "Estado de Conservação",
                            items = EstadoConservacao.entries,
                            selectedItem = form.estadoConservacao,
                            itemLabel = { it.label },
                            onItemSelected = onEstadoConservacaoSelected,
                            enabled = editable
                        )
                        DropdownSelector(
                            label = "Classificação de Inservibilidade",
                            items = ClassificacaoInservibilidade.entries,
                            selectedItem = form.classificacaoInservibilidade,
                            itemLabel = { it.label },
                            onItemSelected = onClassificacaoInservibilidadeSelected,
                            enabled = editable
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = form.depreciavel,
                                onCheckedChange = onDepreciavelChanged,
                                enabled = editable
                            )
                            Text("Bem sujeito à depreciação contábil")
                        }
                    }
                }
            }
        }

        // Botões principais
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onSalvar,
                enabled = editable,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (form.isEditing) "Atualizar" else "Salvar", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onLimpar,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Limpar")
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun PatrimonioMapaTab(
    form: PatrimonioFormState,
    allPatrimonios: List<Patrimonio>,
    tilesBaseUrl: String,
    onCoordenadaCapturada: (GeoPoint) -> Unit,
    onSalvarCoordenadaLocal: () -> Unit,
    onError: (String) -> Unit
) {
    val centerLat = form.latitude ?: form.selectedLocal?.latitude ?: GeoValidator.CUIABA_LAT
    val centerLon = form.longitude ?: form.selectedLocal?.longitude ?: GeoValidator.CUIABA_LON

    val pins = remember(form.numeroPatrimonio, form.latitude, form.longitude, allPatrimonios) {
        buildList {
            if (GeoValidator.isValid(form.latitude, form.longitude)) {
                add(
                    MapPin(
                        id = form.numeroPatrimonio.ifBlank { "atual" },
                        title = if (form.numeroPatrimonio.isNotBlank()) "#${form.numeroPatrimonio}" else "Ponto atual",
                        latitude = form.latitude!!,
                        longitude = form.longitude!!,
                        isHighlighted = true
                    )
                )
            }
            allPatrimonios.forEach { p ->
                if (p.idpatrimonio != form.numeroPatrimonio && GeoValidator.isValid(p.latitude, p.longitude)) {
                    val dist = GeoValidator.haversineDistanceMeters(centerLat, centerLon, p.latitude!!, p.longitude!!)
                    if (dist <= 5_000.0) {
                        add(
                            MapPin(
                                id = p.idpatrimonio,
                                title = "#${p.idpatrimonio}",
                                subtitle = "${dist.roundToInt()}m",
                                latitude = p.latitude,
                                longitude = p.longitude,
                                isHighlighted = false
                            )
                        )
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlatformGpsCaptureButton(
                label = "Capturar GPS Atual",
                enabled = !form.isReadOnlyBaixado,
                onLocationCaptured = onCoordenadaCapturada,
                onError = onError
            )
            Button(
                onClick = onSalvarCoordenadaLocal,
                enabled = !form.isReadOnlyBaixado && form.selectedLocal != null && GeoValidator.isValid(form.latitude, form.longitude),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Salvar no Local")
            }
        }

        Text(
            text = "Coordenada atual: ${GeoValidator.formatPair(form.latitude, form.longitude)} • " +
                "Local: ${form.selectedLocal?.desclocal ?: "não selecionado"} • ${pins.size} marcador(es)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        PlatformMapLibreView(
            tilesBaseUrl = tilesBaseUrl,
            centerLatitude = centerLat,
            centerLongitude = centerLon,
            initialZoom = 14.0,
            pins = pins,
            interactiveSelection = !form.isReadOnlyBaixado,
            confirmLabel = "Confirmar Localização",
            onMapTap = onCoordenadaCapturada,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
        )
    }
}

@Composable
private fun PatrimonioTermosTab(
    bemId: String,
    termos: List<TermoResponsabilidade>,
    canWrite: Boolean,
    onEmitirTermo: (String, String) -> Unit,
    onEncerrarTermo: (TermoResponsabilidade) -> Unit
) {
    var guardiaoUuid by remember { mutableStateOf("") }
    var guardiaoNome by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (bemId.isBlank()) {
            EmptyListState("Selecione um patrimônio para visualizar ou emitir Termos de Responsabilidade.")
            return
        }

        if (canWrite) {
            Card(shape = RoundedCornerShape(12.dp)) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Emitir Termo de Responsabilidade",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = guardiaoUuid,
                        onValueChange = { guardiaoUuid = it },
                        label = { Text("UUID do Guardião (Account ID) *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = guardiaoNome,
                        onValueChange = { guardiaoNome = it },
                        label = { Text("Nome do Servidor / Guardião") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onEmitirTermo(guardiaoUuid, guardiaoNome)
                            guardiaoUuid = ""
                            guardiaoNome = ""
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Emitir Termo Vigente")
                    }
                }
            }
        }

        Text(
            text = "Histórico de Termos (${termos.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )

        if (termos.isEmpty()) {
            EmptyListState("Nenhum termo de responsabilidade registrado para este bem.")
        } else {
            termos.forEach { termo ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = termo.guardiaoNome?.ifBlank { null } ?: termo.guardiaoUserId,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            StatusBadge(
                                text = termo.situacao,
                                containerColor = if (termo.situacao == "VIGENTE")
                                    MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (termo.situacao == "VIGENTE")
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text("Emissão: ${termo.dataEmissao}", style = MaterialTheme.typography.bodySmall)
                        if (!termo.dataEncerramento.isNullOrBlank()) {
                            Text("Encerramento: ${termo.dataEncerramento}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (termo.flag == 1) PendingSyncChip()
                        if (canWrite && termo.situacao == "VIGENTE") {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { onEncerrarTermo(termo) }) {
                                    Text("Encerrar Termo", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PatrimonioTransferenciasTab(extras: PatrimonioExtrasState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (extras.transferencias.isEmpty()) {
            EmptyListState("Nenhuma transferência registrada para este patrimônio.")
        } else {
            extras.transferencias.forEach { t ->
                val situacao = SituacaoTransferencia.fromApi(t.situacao)
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Transferência #${t.idtransferencia}", fontWeight = FontWeight.Bold)
                            StatusBadge(
                                text = situacao.label,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text("Data: ${t.datatransferencia}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "Local origem #${t.localOrigemId} -> destino #${t.localDestinoId}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (!t.motivo.isNullOrBlank()) {
                            Text("Motivo: ${t.motivo}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (t.flag == 1) PendingSyncChip()
                    }
                }
            }
        }
    }
}

@Composable
private fun PatrimonioAnexosTab(
    form: PatrimonioFormState,
    extras: PatrimonioExtrasState,
    canWrite: Boolean,
    onAdicionarAnexo: (CapturedMediaFile, TipoAnexo, String) -> Unit,
    onBaixarAnexoOffline: (BemAnexo) -> Unit,
    onRemoverAnexo: (BemAnexo) -> Unit,
    onError: (String) -> Unit
) {
    var selectedTipo by remember { mutableStateOf(TipoAnexo.NOTA_FISCAL) }
    var descricao by remember { mutableStateOf("") }
    var showCameraForAnexo by remember { mutableStateOf(false) }

    if (showCameraForAnexo) {
        PlatformPhotoCaptureDialog(
            filePrefix = "anexo_${form.numeroPatrimonio.ifBlank { "bem" }}",
            onPhotoCaptured = { media ->
                showCameraForAnexo = false
                onAdicionarAnexo(media, selectedTipo, descricao)
                descricao = ""
            },
            onDismiss = { showCameraForAnexo = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (form.numeroPatrimonio.isBlank()) {
            EmptyListState("Selecione ou salve um patrimônio para gerenciar anexos no Silo S3.")
            return
        }

        if (canWrite) {
            Card(shape = RoundedCornerShape(12.dp)) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Juntar Anexo Documental (Silo S3 — até 10 MB)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Permitido inclusive em bens baixados (juntada de laudos, B.O. ou sindicâncias). Documentos probatórios são imutáveis após envio.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    DropdownSelector(
                        label = "Classificação do Anexo",
                        items = TipoAnexo.entries,
                        selectedItem = selectedTipo,
                        itemLabel = { if (it.isProbatorio) "${it.label} (Probatório)" else it.label },
                        onItemSelected = { selectedTipo = it }
                    )
                    OutlinedTextField(
                        value = descricao,
                        onValueChange = { descricao = it },
                        label = { Text("Descrição / Referência (opcional)") },
                        placeholder = { Text("Ex.: NF-e 45920 ou Vistoria de campo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlatformDocumentPickerButton(
                            label = "Selecionar PDF/Img",
                            enabled = true,
                            onDocumentPicked = { media ->
                                onAdicionarAnexo(media, selectedTipo, descricao)
                                descricao = ""
                            },
                            onError = onError
                        )
                        OutlinedButton(
                            onClick = { showCameraForAnexo = true },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Foto Câmera")
                        }
                    }
                }
            }
        }

        if (extras.anexosLoading) {
            Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        if (extras.anexos.isEmpty()) {
            EmptyListState("Nenhum anexo vinculado a este bem.")
        } else {
            extras.anexos.forEach { anexo ->
                val tipo = TipoAnexo.fromApi(anexo.tipoAnexo)
                val bloqueado = form.isReadOnlyBaixado || tipo.isProbatorio
                val isImage = anexo.contentType.startsWith("image/", ignoreCase = true)
                val thumb = remember(anexo.localFilePath, isImage) {
                    if (isImage) anexo.localFilePath?.let { decodeLocalImageBitmap(it) } else null
                }

                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (thumb != null) {
                                    Image(
                                        bitmap = thumb,
                                        contentDescription = anexo.nomeOriginal,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column {
                                    Text(
                                        text = anexo.nomeOriginal,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${tipo.label} • ${formatBytes(anexo.tamanhoBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            StatusBadge(
                                text = when (anexo.mediaSyncStatus) {
                                    MediaSyncStatus.SYNCED -> "Silo OK"
                                    MediaSyncStatus.PENDING_UPLOAD -> "Pendente"
                                    MediaSyncStatus.ERROR -> "Erro"
                                    else -> anexo.mediaSyncStatus
                                },
                                containerColor = when (anexo.mediaSyncStatus) {
                                    MediaSyncStatus.SYNCED -> MaterialTheme.colorScheme.secondaryContainer
                                    MediaSyncStatus.ERROR -> MaterialTheme.colorScheme.errorContainer
                                    else -> MaterialTheme.colorScheme.tertiaryContainer
                                },
                                contentColor = when (anexo.mediaSyncStatus) {
                                    MediaSyncStatus.SYNCED -> MaterialTheme.colorScheme.onSecondaryContainer
                                    MediaSyncStatus.ERROR -> MaterialTheme.colorScheme.onErrorContainer
                                    else -> MaterialTheme.colorScheme.onTertiaryContainer
                                }
                            )
                        }

                        if (!anexo.descricao.isNullOrBlank()) {
                            Text(anexo.descricao, style = MaterialTheme.typography.bodySmall)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = buildString {
                                    if (!anexo.sha256.isNullOrBlank()) append("SHA-256: ${anexo.sha256.take(12)}...")
                                    if (!anexo.localFilePath.isNullOrBlank()) {
                                        if (isNotEmpty()) append(" • ")
                                        append("Em cache offline")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (anexo.localFilePath.isNullOrBlank() && anexo.remoteId != null) {
                                    TextButton(onClick = { onBaixarAnexoOffline(anexo) }) {
                                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Baixar Cache")
                                    }
                                }
                                if (canWrite && !bloqueado) {
                                    IconButton(onClick = { onRemoverAnexo(anexo) }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Remover anexo",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                } else if (bloqueado) {
                                    Icon(
                                        Icons.Default.Lock,
                                        contentDescription = "Documento probatório imutável",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(8.dp).size(18.dp)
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

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> "${((bytes * 10) / (1024L * 1024L)) / 10.0} MB"
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "$bytes B"
}

@Composable
private fun PatrimonioDepreciacaoTab(extras: PatrimonioExtrasState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (extras.depreciacaoLoading) {
            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }

        val params = extras.depreciacaoParametros
        if (params != null) {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Parâmetros Contábeis (NBC TSP)", fontWeight = FontWeight.Bold)
                    Text("Início: ${params.inicioDepreciacao}")
                    Text("Valor Aquisição: R$ ${params.valorAquisicao}")
                    Text("Valor Residual: R$ ${params.valorResidual}")
                    Text("Taxa Mensal: ${params.taxaMensal}% • Vida Útil: ${params.vidaUtilMeses} meses")
                }
            }
        }

        // Eventos Contábeis — Reavaliação & Impairment (NBC TSP 07)
        Text(
            text = "Ajustes Contábeis — Reavaliação & Impairment (NBC TSP 07)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        if (extras.ajustesValor.isEmpty()) {
            Text(
                text = "Nenhum evento de reavaliação, impairment ou reversão registrado para este bem.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            extras.ajustesValor.forEach { ajuste ->
                val tipo = TipoAjusteValor.fromApi(ajuste.tipo)
                val isImpairment = tipo == TipoAjusteValor.IMPAIRMENT
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tipo.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            StatusBadge(
                                text = ajuste.dataEvento,
                                containerColor = if (isImpairment) MaterialTheme.colorScheme.errorContainer
                                else MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = if (isImpairment) MaterialTheme.colorScheme.onErrorContainer
                                else MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Text(
                            text = "Anterior: R$ ${ajuste.valorContabilAnterior}  →  Novo: R$ ${ajuste.valorNovo} (Δ R$ ${ajuste.diferenca})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isImpairment) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                        if (ajuste.novaVidaUtilMeses != null || ajuste.novoValorResidual != null) {
                            Text(
                                text = buildString {
                                    ajuste.novaVidaUtilMeses?.let { append("Nova vida útil: $it meses") }
                                    ajuste.novoValorResidual?.let {
                                        if (isNotEmpty()) append(" • ")
                                        append("Novo residual: R$ $it")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            text = "Processo: ${ajuste.processoAdministrativo} • Laudo: ${ajuste.laudoAvaliacao}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (ajuste.responsavelTecnico.isNotBlank()) {
                            Text(
                                text = "Resp. Técnico: ${ajuste.responsavelTecnico}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        Text(
            text = "Histórico / Simulação de Depreciação",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        if (!extras.depreciacaoInfo.isNullOrBlank()) {
            Text(
                text = extras.depreciacaoInfo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (extras.depreciacaoHistorico.isEmpty()) {
            EmptyListState("Nenhum lançamento de depreciação disponível.")
        } else {
            extras.depreciacaoHistorico.forEach { l ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Competência: ${l.competencia}", fontWeight = FontWeight.SemiBold)
                        Text("Período: R$ ${l.valorDepreciadoPeriodo} • Acumulada: R$ ${l.depreciacaoAcumulada}")
                        Text(
                            "Valor Contábil Líquido: R$ ${l.valorContabilLiquido}",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PatrimonioBaixaTab(form: PatrimonioFormState, extras: PatrimonioExtrasState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val baixa = extras.baixa
        if (baixa == null) {
            EmptyListState(
                if (form.isReadOnlyBaixado) "Patrimônio marcado como baixado sem detalhamento local."
                else "Este patrimônio está ativo e não possui registro de baixa."
            )
        } else {
            val modalidade = ModalidadeBaixa.fromApi(baixa.modalidade)
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Baixa Formalizada #${baixa.idbaixa}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    HorizontalDivider()
                    Text("Modalidade: ${modalidade.label}")
                    Text("Processo Administrativo: ${baixa.processoAdministrativo.ifBlank { "-" }}")
                    Text("Data/Hora: ${baixa.databaixa} ${baixa.horabaixa}")
                    if (!baixa.laudoAta.isNullOrBlank()) {
                        Text("Laudo / Ata: ${baixa.laudoAta}")
                    }
                    if (baixa.valorContabilBaixado != null) {
                        Text("Valor Contábil Baixado: R$ ${baixa.valorContabilBaixado}")
                    }
                    if (baixa.flag == 1) PendingSyncChip()
                }
            }
        }
    }
}

@Preview
@Composable
private fun PatrimonioScreenPreview() {
    val sampleEnte = Ente(1, "GOVERNO DO ESTADO DE MATO GROSSO", uf = "MT")
    val sampleUg = UnidadeGestora(1, 1, "21101", "SECRETARIA DE ESTADO DE SAÚDE - MT")
    val sampleSecretaria = Secretaria(1, "SECRETARIA DE ESTADO DE SAÚDE")
    val sampleSetor = Setor(1, 1, "SUPERINTENDÊNCIA DE TECNOLOGIA DA INFORMAÇÃO")
    val sampleLocal = Local(1, "SALA 102 - SUPORTE CENTRAL", 1, latitude = -15.5698, longitude = -56.0715)
    val sampleGrupo = Grupo(1, "INFORMÁTICA", flag = 1)
    val sampleSubGrupo = SubGrupo(1, 1, "COMPUTADORES", flag = 1)
    val sampleMaterial = Material(1, 1, "NOTEBOOK", flag = 1)
    val sampleMarca = Marca(1, "DELL", flag = 1)
    val sampleModelo = Modelo(1, 1, "LATITUDE 5440", flag = 1)
    val sampleFornecedor = Fornecedor(1, "TECH SOLUTIONS LTDA", "TECH SOLUTIONS")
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

    EPatrimonioTheme {
        Surface {
            PatrimonioScreenContent(
                form = PatrimonioFormState(
                    numeroPatrimonio = "102030",
                    numeroSerial = "SN-998877",
                    observacao = "Equipamento em perfeito estado.",
                    latitude = -15.5698,
                    longitude = -56.0715,
                    selectedEnte = sampleEnte,
                    selectedUnidadeGestora = sampleUg,
                    selectedSecretaria = sampleSecretaria,
                    selectedSetor = sampleSetor,
                    selectedLocal = sampleLocal,
                    selectedGrupo = sampleGrupo,
                    selectedSubGrupo = sampleSubGrupo,
                    selectedMaterial = sampleMaterial,
                    selectedMarca = sampleMarca,
                    selectedModelo = sampleModelo,
                    selectedFornecedor = sampleFornecedor,
                    selectedSituacao = SituacaoPatrimonio.NOVO,
                    unidadesGestoras = listOf(sampleUg),
                    setores = listOf(sampleSetor),
                    locais = listOf(sampleLocal),
                    subGrupos = listOf(sampleSubGrupo),
                    materiais = listOf(sampleMaterial),
                    modelos = listOf(sampleModelo)
                ),
                entes = listOf(sampleEnte),
                secretarias = listOf(sampleSecretaria),
                grupos = listOf(sampleGrupo),
                marcas = listOf(sampleMarca),
                fornecedores = listOf(sampleFornecedor),
                patrimonios = listOf(
                    samplePatrimonio,
                    Patrimonio(
                        idpatrimonio = "102031",
                        serialpatrimonio = "SN-445566",
                        situacaopatrimonio = SituacaoPatrimonio.USADO.codigo,
                        statusbaixa = 1
                    )
                ),
                searchQuery = "",
                searchByNumero = true,
                onNumeroChanged = {},
                onSerialChanged = {},
                onObservacaoChanged = {},
                onSecretariaSelected = {},
                onSetorSelected = {},
                onLocalSelected = {},
                onGrupoSelected = {},
                onSubGrupoSelected = {},
                onMaterialSelected = {},
                onMarcaSelected = {},
                onModeloSelected = {},
                onFornecedorSelected = {},
                onSituacaoSelected = {},
                onSalvar = {},
                onLimpar = {},
                onSelecionarPatrimonio = {},
                onDeletarPatrimonio = {},
                onSearchQueryChange = {},
                onSearchByNumeroChange = {},
                onOpenScannerForForm = {},
                onOpenScannerForSearch = {}
            )
        }
    }
}
