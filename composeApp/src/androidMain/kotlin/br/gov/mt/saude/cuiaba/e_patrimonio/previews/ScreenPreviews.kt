package br.gov.mt.saude.cuiaba.e_patrimonio.previews

import android.content.res.Configuration
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Baixa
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
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.SyncQueueItem
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Transferencia
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.UnidadeGestora
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.PatrimonioDetalhado
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.DashboardStats
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.PendingSyncSummary
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.SituacaoPatrimonio
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.baixa.BaixaScreenContent
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.cadastro.GrupoScreenContent
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.cadastro.MarcaScreenContent
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.cadastro.MaterialScreenContent
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.cadastro.ModeloScreenContent
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.cadastro.SubGrupoScreenContent
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.home.HomeScreen
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.inventario.ColetorUiState
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.inventario.InventarioScreenContent
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.login.LoginScreenContent
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.login.LoginUiState
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.patrimonio.PatrimonioFormState
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.patrimonio.PatrimonioScreenContent
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.splash.SplashScreen
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.sync.SyncCenterContent
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.theme.EPatrimonioTheme
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.transferencia.TransferenciaScreenContent

private val sampleUg = UnidadeGestora(1, 1, "21101", "SECRETARIA DE ESTADO DE SAÚDE - MT")
private val sampleSecretaria = Secretaria(1, "SECRETARIA DE ESTADO DE SAÚDE")
private val sampleSetor = Setor(1, 1, "SUPERINTENDÊNCIA DE TECNOLOGIA DA INFORMAÇÃO")
private val sampleLocal = Local(1, "SALA 102 - SUPORTE CENTRAL", 1, latitude = -15.5698, longitude = -56.0715)
private val sampleGrupo = Grupo(1, "INFORMÁTICA", flag = 1)
private val sampleSubGrupo = SubGrupo(1, 1, "COMPUTADORES", flag = 1)
private val sampleMaterial = Material(1, 1, "NOTEBOOK", flag = 1)
private val sampleMarca = Marca(1, "DELL", flag = 1)
private val sampleModelo = Modelo(1, 1, "LATITUDE 5440", flag = 1)
private val sampleFornecedor = Fornecedor(1, "TECH SOLUTIONS LTDA", "TECH SOLUTIONS")
private val samplePatrimonio = Patrimonio(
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
private val sampleDetalhe = PatrimonioDetalhado(
    patrimonio = samplePatrimonio,
    unidadeGestora = sampleUg,
    secretaria = sampleSecretaria,
    setor = sampleSetor,
    local = sampleLocal,
    grupo = sampleGrupo,
    subGrupo = sampleSubGrupo,
    material = sampleMaterial,
    marca = sampleMarca,
    modelo = sampleModelo,
    fornecedor = sampleFornecedor
)
private val sampleInventario = InventarioAnual(
    id = 1,
    unidadeGestoraId = 1,
    exercicio = 2026,
    numeroPortaria = "PORT-SEPLAG-012/2026",
    situacao = "EM_ANDAMENTO",
    dataInicio = "2026-10-01",
    flag = 1
)

@Preview(group = "1. Splash & Login", name = "Splash - Celular", device = Devices.PIXEL_7, showSystemUi = true)
@Preview(group = "1. Splash & Login", name = "Splash - Tablet", device = Devices.PIXEL_TABLET, showSystemUi = true)
@Composable
fun SplashScreenAndroidPreview() {
    EPatrimonioTheme {
        SplashScreen()
    }
}

@Preview(group = "1. Splash & Login", name = "Login - Celular Light", device = Devices.PIXEL_7, showSystemUi = true)
@Preview(group = "1. Splash & Login", name = "Login - Tablet Light", device = Devices.PIXEL_TABLET, showSystemUi = true)
@Preview(
    group = "1. Splash & Login",
    name = "Login - Tablet Dark",
    device = Devices.PIXEL_TABLET,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun LoginScreenAndroidPreview() {
    EPatrimonioTheme {
        LoginScreenContent(
            state = LoginUiState(cpfDigits = "12345678901"),
            serverUrl = "http://10.0.2.2:8080/api/v1/",
            onCpfChanged = {},
            onSenhaChanged = {},
            onLogin = {},
            onEntrarOffline = {},
            onOpenServerDialog = {}
        )
    }
}

@Preview(group = "2. Início", name = "Home - Celular Light", device = Devices.PIXEL_7, showSystemUi = true)
@Preview(group = "2. Início", name = "Home - Tablet Light", device = Devices.PIXEL_TABLET, showSystemUi = true)
@Preview(
    group = "2. Início",
    name = "Home - Tablet Dark",
    device = Devices.PIXEL_TABLET,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun HomeScreenAndroidPreview() {
    EPatrimonioTheme {
        Surface {
            HomeScreen(
                userName = "Maria Silva",
                userRole = "GESTOR_PATRIMONIAL",
                stats = DashboardStats(
                    totalPatrimonios = 148,
                    totalBaixas = 12,
                    totalTransferencias = 9,
                    totalGrupos = 18,
                    pendingSummary = PendingSyncSummary(patrimonios = 3, baixas = 1, inventarioItens = 4)
                ),
                serverUrl = "http://10.0.2.2:8080/api/v1/",
                onSincronizarClick = {},
                onTransmitirClick = {},
                onNovoPatrimonioClick = {},
                onLerCodigoClick = {}
            )
        }
    }
}

@Preview(group = "3. Patrimônio", name = "Patrimônio - Tablet 2-Pane Light", device = Devices.PIXEL_TABLET, showSystemUi = true)
@Preview(
    group = "3. Patrimônio",
    name = "Patrimônio - Tablet 2-Pane Dark",
    device = Devices.PIXEL_TABLET,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Preview(group = "3. Patrimônio", name = "Patrimônio - Celular Cadastro", device = Devices.PIXEL_7, showSystemUi = true)
@Composable
fun PatrimonioCadastroAndroidPreview() {
    EPatrimonioTheme {
        Surface {
            PatrimonioScreenContent(
                form = PatrimonioFormState(
                    numeroPatrimonio = "102030",
                    numeroSerial = "SN-998877",
                    observacao = "Equipamento em perfeito estado",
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
                    setores = listOf(sampleSetor),
                    locais = listOf(sampleLocal),
                    subGrupos = listOf(sampleSubGrupo),
                    materiais = listOf(sampleMaterial),
                    modelos = listOf(sampleModelo)
                ),
                secretarias = listOf(sampleSecretaria),
                grupos = listOf(sampleGrupo),
                marcas = listOf(sampleMarca),
                fornecedores = listOf(sampleFornecedor),
                patrimonios = listOf(samplePatrimonio),
                searchQuery = "",
                searchByNumero = true,
                onNumeroChanged = {},
                onSerialChanged = {},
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
                onObservacaoChanged = {},
                onSalvar = {},
                onLimpar = {},
                onSearchByNumeroChange = {},
                onSearchQueryChange = {},
                onSelecionarPatrimonio = {},
                onDeletarPatrimonio = {},
                onOpenScannerForForm = {},
                onOpenScannerForSearch = {},
                initialTab = 0
            )
        }
    }
}

@Preview(group = "3. Patrimônio", name = "Patrimônio - Celular Pesquisa", device = Devices.PIXEL_7, showSystemUi = true)
@Composable
fun PatrimonioPesquisaAndroidPreview() {
    EPatrimonioTheme {
        Surface {
            PatrimonioScreenContent(
                form = PatrimonioFormState(),
                secretarias = listOf(sampleSecretaria),
                grupos = listOf(sampleGrupo),
                marcas = listOf(sampleMarca),
                fornecedores = listOf(sampleFornecedor),
                patrimonios = listOf(
                    samplePatrimonio,
                    Patrimonio(idpatrimonio = "102031", serialpatrimonio = "SN-445566", situacaopatrimonio = 3, statusbaixa = 1)
                ),
                searchQuery = "",
                searchByNumero = true,
                onNumeroChanged = {},
                onSerialChanged = {},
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
                onObservacaoChanged = {},
                onSalvar = {},
                onLimpar = {},
                onSearchByNumeroChange = {},
                onSearchQueryChange = {},
                onSelecionarPatrimonio = {},
                onDeletarPatrimonio = {},
                onOpenScannerForForm = {},
                onOpenScannerForSearch = {},
                initialTab = 1
            )
        }
    }
}

@Preview(group = "4. Inventário", name = "Inventário Coletor - Tablet Light", device = Devices.PIXEL_TABLET, showSystemUi = true)
@Preview(
    group = "4. Inventário",
    name = "Inventário Coletor - Tablet Dark",
    device = Devices.PIXEL_TABLET,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun InventarioColetorAndroidPreview() {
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

@Preview(group = "5. Sincronização", name = "Sync Center - Tablet Light", device = Devices.PIXEL_TABLET, showSystemUi = true)
@Preview(
    group = "5. Sincronização",
    name = "Sync Center - Tablet Dark",
    device = Devices.PIXEL_TABLET,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun SyncCenterAndroidPreview() {
    EPatrimonioTheme {
        Surface {
            SyncCenterContent(
                summary = PendingSyncSummary(patrimonios = 3, transferencias = 1, inventarioItens = 5, conflitos = 1),
                queue = listOf(
                    SyncQueueItem(
                        id = 1,
                        entityType = "PATRIMONIO",
                        entityId = "102030",
                        operation = "UPDATE",
                        status = "CONFLICT",
                        httpStatus = 409,
                        errorMessage = "Versão desatualizada no servidor (optimistic lock)."
                    )
                ),
                serverUrl = "http://10.0.2.2:8080/api/v1/",
                tilesUrl = "http://10.0.2.2:3000",
                isOnline = true,
                onSincronizarClick = {},
                onTransmitirClick = {},
                onConfigurarServidorClick = {},
                onLimparConcluidos = {},
                onAceitarServidor = {},
                onDescartarItem = {}
            )
        }
    }
}

@Preview(group = "6. Baixa & Transferência", name = "Baixa - Registrar", device = Devices.PIXEL_7, showSystemUi = true)
@Composable
fun BaixaRegistrarAndroidPreview() {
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
                        modalidade = "INUTILIZACAO",
                        processoAdministrativo = "PROAD-2026-001",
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
                initialTab = 0
            )
        }
    }
}

@Preview(group = "6. Baixa & Transferência", name = "Transferência - Formulário", device = Devices.PIXEL_7, showSystemUi = true)
@Composable
fun TransferenciaAndroidPreview() {
    EPatrimonioTheme {
        Surface {
            TransferenciaScreenContent(
                buscaNumero = "102030",
                buscaSerial = "",
                patrimonioEncontrado = sampleDetalhe,
                secretarias = listOf(sampleSecretaria),
                selectedSecretaria = sampleSecretaria,
                setores = listOf(sampleSetor),
                selectedSetor = sampleSetor,
                locais = listOf(sampleLocal),
                selectedLocal = sampleLocal,
                pesquisaQuery = "",
                pesquisaPorNumero = true,
                transferencias = listOf(
                    Transferencia(
                        idtransferencia = 1,
                        idsetororigem = 1,
                        idsetordestino = 2,
                        localOrigemId = 1,
                        localDestinoId = 2,
                        idpatrimonio = "102030",
                        datatransferencia = "2026-12-13",
                        horatransferencia = "11:30:00",
                        usuarioId = "user-uuid-1",
                        situacao = "EM_TRANSITO",
                        motivo = "Remanejamento interno",
                        flag = 1
                    )
                ),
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
                onOpenScanner = {},
                initialTab = 0
            )
        }
    }
}

@Preview(group = "7. Cadastros", name = "Grupo", device = Devices.PIXEL_7, showSystemUi = true)
@Composable
fun GrupoAndroidPreview() {
    EPatrimonioTheme {
        Surface {
            GrupoScreenContent(
                query = "",
                grupos = listOf(sampleGrupo, Grupo(2, "MOBILIÁRIO")),
                onQueryChange = {},
                onSalvar = { _, _ -> },
                onDeletar = {},
                initialTab = 1
            )
        }
    }
}

@Preview(group = "7. Cadastros", name = "SubGrupo", device = Devices.PIXEL_7, showSystemUi = true)
@Composable
fun SubGrupoAndroidPreview() {
    EPatrimonioTheme {
        Surface {
            SubGrupoScreenContent(
                grupos = listOf(sampleGrupo),
                query = "",
                subGrupos = listOf(sampleSubGrupo),
                onQueryChange = {},
                onSalvar = { _, _, _ -> },
                onDeletar = {},
                initialTab = 0
            )
        }
    }
}

@Preview(group = "7. Cadastros", name = "Material", device = Devices.PIXEL_7, showSystemUi = true)
@Composable
fun MaterialAndroidPreview() {
    EPatrimonioTheme {
        Surface {
            MaterialScreenContent(
                grupos = listOf(sampleGrupo),
                todosSubGrupos = listOf(sampleSubGrupo),
                query = "",
                materiais = listOf(sampleMaterial),
                onQueryChange = {},
                onSalvar = { _, _, _ -> },
                onDeletar = {},
                initialTab = 0
            )
        }
    }
}

@Preview(group = "7. Cadastros", name = "Marca", device = Devices.PIXEL_7, showSystemUi = true)
@Composable
fun MarcaAndroidPreview() {
    EPatrimonioTheme {
        Surface {
            MarcaScreenContent(
                query = "",
                marcas = listOf(sampleMarca, Marca(2, "LENOVO")),
                onQueryChange = {},
                onSalvar = { _, _ -> },
                onDeletar = {},
                initialTab = 1
            )
        }
    }
}

@Preview(group = "7. Cadastros", name = "Modelo", device = Devices.PIXEL_7, showSystemUi = true)
@Composable
fun ModeloAndroidPreview() {
    EPatrimonioTheme {
        Surface {
            ModeloScreenContent(
                marcas = listOf(sampleMarca),
                query = "",
                modelos = listOf(sampleModelo),
                onQueryChange = {},
                onSalvar = { _, _, _ -> },
                onDeletar = {},
                initialTab = 0
            )
        }
    }
}
