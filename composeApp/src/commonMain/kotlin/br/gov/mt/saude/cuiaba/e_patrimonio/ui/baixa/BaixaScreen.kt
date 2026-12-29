package br.gov.mt.saude.cuiaba.e_patrimonio.ui.baixa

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Baixa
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
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.UnidadeGestora
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.PatrimonioDetalhado
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.ModalidadeBaixa
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.SituacaoPatrimonio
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
fun BaixaScreen(
    viewModel: BaixaViewModel,
    onOpenScanner: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val buscaNumero by viewModel.buscaNumero.collectAsState()
    val buscaSerial by viewModel.buscaSerial.collectAsState()
    val encontrado by viewModel.patrimonioEncontrado.collectAsState()
    val modalidade by viewModel.modalidade.collectAsState()
    val processo by viewModel.processoAdministrativo.collectAsState()
    val laudoAta by viewModel.laudoAta.collectAsState()
    val valorContabil by viewModel.valorContabilInput.collectAsState()
    val pesquisaQuery by viewModel.pesquisaQuery.collectAsState()
    val pesquisaPorNumero by viewModel.pesquisaPorNumero.collectAsState()
    val baixas by viewModel.baixas.collectAsState()
    val feedback by viewModel.feedback.collectAsState()

    LaunchedEffect(feedback) {
        feedback?.let {
            onShowMessage(it)
            viewModel.clearFeedback()
        }
    }

    BaixaScreenContent(
        buscaNumero = buscaNumero,
        buscaSerial = buscaSerial,
        patrimonioEncontrado = encontrado,
        modalidade = modalidade,
        processoAdministrativo = processo,
        laudoAta = laudoAta,
        valorContabilInput = valorContabil,
        pesquisaQuery = pesquisaQuery,
        pesquisaPorNumero = pesquisaPorNumero,
        baixas = baixas,
        onBuscaNumeroChange = viewModel::setBuscaNumero,
        onBuscaSerialChange = viewModel::setBuscaSerial,
        onBuscarPatrimonio = viewModel::buscarPatrimonio,
        onLimpar = viewModel::limpar,
        onModalidadeChange = viewModel::setModalidade,
        onProcessoChange = viewModel::setProcessoAdministrativo,
        onLaudoAtaChange = viewModel::setLaudoAta,
        onValorContabilChange = viewModel::setValorContabilInput,
        onConfirmarBaixa = viewModel::confirmarBaixa,
        onDeletarBaixa = viewModel::deletarBaixa,
        onPesquisaQueryChange = viewModel::setPesquisaQuery,
        onPesquisaPorNumeroChange = viewModel::setPesquisaPorNumero,
        onOpenScanner = onOpenScanner
    )
}

@Composable
fun BaixaScreenContent(
    buscaNumero: String,
    buscaSerial: String,
    patrimonioEncontrado: PatrimonioDetalhado?,
    pesquisaQuery: String,
    pesquisaPorNumero: Boolean,
    baixas: List<Baixa>,
    onBuscaNumeroChange: (String) -> Unit,
    onBuscaSerialChange: (String) -> Unit,
    onBuscarPatrimonio: () -> Unit,
    onLimpar: () -> Unit,
    onConfirmarBaixa: () -> Unit,
    onDeletarBaixa: (Baixa) -> Unit,
    onPesquisaQueryChange: (String) -> Unit,
    onPesquisaPorNumeroChange: (Boolean) -> Unit,
    onOpenScanner: () -> Unit,
    initialTab: Int = 0,
    modalidade: ModalidadeBaixa = ModalidadeBaixa.INUTILIZACAO,
    processoAdministrativo: String = "",
    laudoAta: String = "",
    valorContabilInput: String = "",
    onModalidadeChange: (ModalidadeBaixa) -> Unit = {},
    onProcessoChange: (String) -> Unit = {},
    onLaudoAtaChange: (String) -> Unit = {},
    onValorContabilChange: (String) -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var confirmarBaixaDialog by remember { mutableStateOf(false) }
    var baixaParaDeletar by remember { mutableStateOf<Baixa?>(null) }

    if (confirmarBaixaDialog && patrimonioEncontrado != null) {
        ConfirmActionDialog(
            title = "Confirmar Baixa Patrimonial Formalizada",
            message = "Deseja formalizar a baixa do patrimônio #${patrimonioEncontrado.patrimonio.idpatrimonio}?\n\n" +
                "• Modalidade: ${modalidade.label}\n" +
                "• Processo Administrativo: ${processoAdministrativo.ifBlank { "(obrigatório)" }}\n\n" +
                "Após sincronizada, a baixa é definitiva e bloqueia edições no bem.",
            confirmText = "Confirmar Baixa",
            isDestructive = true,
            onConfirm = {
                confirmarBaixaDialog = false
                onConfirmarBaixa()
            },
            onDismiss = { confirmarBaixaDialog = false }
        )
    }

    baixaParaDeletar?.let { item ->
        ConfirmActionDialog(
            title = "Remover Baixa Local",
            message = "Deseja remover o registro local de baixa do patrimônio #${item.idpatrimonio}?",
            confirmText = "Remover",
            isDestructive = true,
            onConfirm = {
                onDeletarBaixa(item)
                baixaParaDeletar = null
            },
            onDismiss = { baixaParaDeletar = null }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Registrar Baixa") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Baixas (${baixas.size})") }
            )
        }

        if (selectedTab == 0) {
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
                        text = "Dados Legais da Baixa",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    DropdownSelector(
                        label = "Modalidade da Baixa *",
                        items = ModalidadeBaixa.entries,
                        selectedItem = modalidade,
                        itemLabel = { it.label },
                        onItemSelected = onModalidadeChange
                    )

                    OutlinedTextField(
                        value = processoAdministrativo,
                        onValueChange = onProcessoChange,
                        label = { Text("Processo Administrativo (PROAD / SIGADOC) *") },
                        placeholder = { Text("Ex.: SES-PRO-2026/00412") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = laudoAta,
                        onValueChange = onLaudoAtaChange,
                        label = { Text("Laudo Técnico / Ata da Comissão") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = valorContabilInput,
                        onValueChange = onValorContabilChange,
                        label = { Text("Valor Contábil Baixado (R$, opcional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = { confirmarBaixaDialog = true },
                        enabled = processoAdministrativo.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Formalizar Baixa do Patrimônio", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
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

                if (baixas.isEmpty()) {
                    EmptyListState("Nenhuma baixa registrada.")
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(baixas, key = { it.idbaixa }) { item ->
                            val mod = ModalidadeBaixa.fromApi(item.modalidade)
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
                                                text = mod.label,
                                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                        Text(
                                            text = "Processo: ${item.processoAdministrativo.ifBlank { "-" }} • ${item.databaixa} ${item.horabaixa}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        if (!item.laudoAta.isNullOrBlank()) {
                                            Text("Laudo: ${item.laudoAta}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        if (item.flag == 1) PendingSyncChip()
                                    }
                                    if (item.flag == 1 && item.version == 0L) {
                                        IconButton(onClick = { baixaParaDeletar = item }) {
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

@Preview
@Composable
private fun BaixaScreenPreview() {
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
        secretaria = Secretaria(1, "SECRETARIA DE ESTADO DE SAÚDE"),
        setor = Setor(1, 1, "SUPERINTENDÊNCIA DE TECNOLOGIA DA INFORMAÇÃO"),
        local = Local(1, "SALA 102 - SUPORTE CENTRAL", 1),
        grupo = Grupo(1, "INFORMÁTICA", flag = 1),
        subGrupo = SubGrupo(1, 1, "COMPUTADORES", flag = 1),
        material = Material(1, 1, "NOTEBOOK", flag = 1),
        marca = Marca(1, "DELL", flag = 1),
        modelo = Modelo(1, 1, "LATITUDE 5440", flag = 1),
        fornecedor = Fornecedor(1, "TECH SOLUTIONS LTDA", "TECH SOLUTIONS")
    )

    EPatrimonioTheme {
        Surface {
            BaixaScreenContent(
                buscaNumero = "102030",
                buscaSerial = "",
                patrimonioEncontrado = sampleDetalhe,
                pesquisaQuery = "",
                pesquisaPorNumero = true,
                baixas = listOf(
                    Baixa(
                        idbaixa = 1,
                        databaixa = "2026-12-13",
                        horabaixa = "10:15:00",
                        usuarioId = "user-uuid-1",
                        idpatrimonio = "102030",
                        modalidade = ModalidadeBaixa.INUTILIZACAO.name,
                        processoAdministrativo = "SES-PRO-2026/00412",
                        laudoAta = "Equipamento com placa-mãe danificada sem reparo viável.",
                        flag = 1
                    )
                ),
                onBuscaNumeroChange = {},
                onBuscaSerialChange = {},
                onBuscarPatrimonio = {},
                onLimpar = {},
                onConfirmarBaixa = {},
                onDeletarBaixa = {},
                onPesquisaQueryChange = {},
                onPesquisaPorNumeroChange = {},
                onOpenScanner = {},
                modalidade = ModalidadeBaixa.INUTILIZACAO,
                processoAdministrativo = "SES-PRO-2026/00412",
                laudoAta = "Equipamento com placa-mãe danificada sem reparo viável.",
                valorContabilInput = "2450.00"
            )
        }
    }
}
