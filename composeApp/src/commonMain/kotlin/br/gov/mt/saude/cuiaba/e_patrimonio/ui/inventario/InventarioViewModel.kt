package br.gov.mt.saude.cuiaba.e_patrimonio.ui.inventario

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.InventarioAnual
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.InventarioItem
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Patrimonio
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.UnidadeGestora
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.EPatrimonioApiClient
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.EncerrarInventarioRequestDto
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.PatrimonioDetalhado
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.PatrimonioRepository
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoPoint
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoValidator
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.ResultadoInventario
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.CapturedMediaFile
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.currentDateIso
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ColetorUiState(
    val codigoInput: String = "",
    val patrimonioLido: PatrimonioDetalhado? = null,
    val codigoNaoEncontradoNaBase: Boolean = false,
    val resultadoSelecionado: ResultadoInventario = ResultadoInventario.ENCONTRADO,
    val observacao: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val fotoLocalPath: String? = null,
    val fotoSha256: String? = null,
    val registroAutomaticoEncontrado: Boolean = false,
    val filtroResultado: ResultadoInventario? = null,
    val isSubmitting: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class InventarioViewModel(
    private val repository: PatrimonioRepository,
    private val apiClient: EPatrimonioApiClient? = null
) : ViewModel() {

    val inventarios: StateFlow<List<InventarioAnual>> = repository.observarInventarios()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val unidadesGestoras: StateFlow<List<UnidadeGestora>> = repository.observarUnidadesGestoras()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val patrimonios: StateFlow<List<Patrimonio>> = repository.observarPatrimonios()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedInventarioId = MutableStateFlow<Long?>(null)
    val selectedInventarioId: StateFlow<Long?> = _selectedInventarioId.asStateFlow()

    val itensCampanha: StateFlow<List<InventarioItem>> = _selectedInventarioId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else repository.observarItensInventario(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _coletor = MutableStateFlow(ColetorUiState())
    val coletor: StateFlow<ColetorUiState> = _coletor.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    fun selecionarCampanha(inventario: InventarioAnual) {
        _selectedInventarioId.value = inventario.id
        limparLeituraAtual()
    }

    fun criarCampanha(unidadeGestoraId: Long, exercicio: Int, numeroPortaria: String) {
        if (unidadeGestoraId <= 0L) {
            _feedback.value = "Selecione uma Unidade Gestora válida."
            return
        }
        if (exercicio < 2000 || exercicio > 2100) {
            _feedback.value = "Informe um exercício válido (ex.: 2026)."
            return
        }
        if (numeroPortaria.isBlank()) {
            _feedback.value = "Informe o número da portaria do inventário."
            return
        }
        viewModelScope.launch {
            runCatching {
                repository.criarInventarioLocal(
                    unidadeGestoraId = unidadeGestoraId,
                    exercicio = exercicio,
                    numeroPortaria = numeroPortaria.trim()
                )
            }.onSuccess {
                _feedback.value = "Campanha de inventário $exercicio criada (pendente de sincronização)."
            }.onFailure { err ->
                _feedback.value = err.message ?: "Erro ao criar campanha de inventário."
            }
        }
    }

    fun iniciarCampanha(inventario: InventarioAnual) {
        if (!inventario.situacao.equals("ABERTO", ignoreCase = true)) {
            _feedback.value = "Apenas campanhas em situação ABERTO podem ser iniciadas."
            return
        }
        viewModelScope.launch {
            val remoteOk = if (apiClient != null && inventario.version > 0L) {
                runCatching {
                    apiClient.iniciarInventario(inventario.id, inventario.version)
                }.isSuccess
            } else {
                false
            }
            repository.atualizarSituacaoInventarioLocal(
                inventario = inventario,
                novaSituacao = "EM_ANDAMENTO",
                dataEncerramento = null
            )
            _selectedInventarioId.value = inventario.id
            _feedback.value = if (remoteOk) {
                "Campanha #${inventario.id} iniciada no servidor!"
            } else {
                "Campanha #${inventario.id} iniciada localmente (será sincronizada ao transmitir)."
            }
        }
    }

    fun encerrarCampanha(inventario: InventarioAnual) {
        if (inventario.situacao.equals("ENCERRADO", ignoreCase = true)) {
            _feedback.value = "Campanha já encerrada."
            return
        }
        val hoje = currentDateIso()
        viewModelScope.launch {
            val remoteOk = if (apiClient != null && inventario.version > 0L) {
                runCatching {
                    apiClient.encerrarInventario(
                        inventarioId = inventario.id,
                        request = EncerrarInventarioRequestDto(
                            dataEncerramento = hoje,
                            version = inventario.version
                        )
                    )
                }.isSuccess
            } else {
                false
            }
            repository.atualizarSituacaoInventarioLocal(
                inventario = inventario,
                novaSituacao = "ENCERRADO",
                dataEncerramento = hoje
            )
            _feedback.value = if (remoteOk) {
                "Campanha #${inventario.id} encerrada no servidor!"
            } else {
                "Campanha #${inventario.id} encerrada localmente (pendente de sincronização)."
            }
        }
    }

    // --- Coletor Contínuo ---
    fun setCodigoInput(value: String) {
        _coletor.update { it.copy(codigoInput = value) }
    }

    fun setResultado(resultado: ResultadoInventario) {
        _coletor.update { it.copy(resultadoSelecionado = resultado) }
    }

    fun setObservacao(value: String) {
        _coletor.update { it.copy(observacao = value) }
    }

    fun setFiltroResultado(resultado: ResultadoInventario?) {
        _coletor.update { it.copy(filtroResultado = resultado) }
    }

    fun setRegistroAutomatico(enabled: Boolean) {
        _coletor.update { it.copy(registroAutomaticoEncontrado = enabled) }
    }

    fun onCoordenadaCapturada(point: GeoPoint) {
        if (!GeoValidator.isValid(point.latitude, point.longitude)) {
            _feedback.value = "Coordenada GPS inválida (SRID 4326)."
            return
        }
        _coletor.update { it.copy(latitude = point.latitude, longitude = point.longitude) }
        _feedback.value = if (GeoValidator.isWithinMatoGrosso(point.latitude, point.longitude)) {
            "GPS capturado: ${GeoValidator.formatPair(point.latitude, point.longitude)}"
        } else {
            "GPS capturado (fora dos limites estimados de MT)."
        }
    }

    fun onFotoCapturada(media: CapturedMediaFile) {
        _coletor.update {
            it.copy(
                fotoLocalPath = media.localFilePath,
                fotoSha256 = media.sha256
            )
        }
    }

    fun removerFoto() {
        _coletor.update { it.copy(fotoLocalPath = null, fotoSha256 = null) }
    }

    fun limparLeituraAtual() {
        _coletor.update {
            it.copy(
                codigoInput = "",
                patrimonioLido = null,
                codigoNaoEncontradoNaBase = false,
                resultadoSelecionado = ResultadoInventario.ENCONTRADO,
                observacao = "",
                fotoLocalPath = null,
                fotoSha256 = null
            )
        }
    }

    /**
     * Processa uma leitura vinda da câmera, leitor HID Bluetooth/USB (Enter) ou digitação manual.
     */
    fun processarLeituraCodigo(codigoBruto: String) {
        val clean = codigoBruto.trim().replace("\r", "").replace("\n", "")
        if (clean.isBlank()) return

        val campanhaId = _selectedInventarioId.value
        val campanha = inventarios.value.firstOrNull { it.id == campanhaId }
            ?: inventarios.value.firstOrNull { !it.situacao.equals("ENCERRADO", ignoreCase = true) }
            ?: inventarios.value.firstOrNull()

        if (campanha == null) {
            _feedback.value = "Crie ou selecione uma campanha de inventário antes de coletar."
            return
        }
        if (_selectedInventarioId.value == null) {
            _selectedInventarioId.value = campanha.id
        }
        if (campanha.situacao.equals("ENCERRADO", ignoreCase = true)) {
            _feedback.value = "A campanha #${campanha.id} está encerrada e não aceita novas leituras."
            return
        }

        viewModelScope.launch {
            val patrimonio = repository.buscarPatrimonioPorNumeroOuSerial(clean, clean)
            if (patrimonio != null) {
                val detalhe = repository.resolverDetalhesPatrimonio(patrimonio)
                _coletor.update {
                    it.copy(
                        codigoInput = patrimonio.idpatrimonio,
                        patrimonioLido = detalhe,
                        codigoNaoEncontradoNaBase = false,
                        resultadoSelecionado = ResultadoInventario.ENCONTRADO
                    )
                }
                if (_coletor.value.registroAutomaticoEncontrado) {
                    registrarConferenciaAtual()
                } else {
                    _feedback.value = "Patrimônio #${patrimonio.idpatrimonio} localizado na base local."
                }
            } else {
                _coletor.update {
                    it.copy(
                        codigoInput = clean,
                        patrimonioLido = null,
                        codigoNaoEncontradoNaBase = true,
                        resultadoSelecionado = ResultadoInventario.SEM_TOMBAMENTO
                    )
                }
                _feedback.value = "Código '$clean' não encontrado na base local. Pré-classificado como Sem Tombamento."
            }
        }
    }

    fun registrarConferenciaAtual() {
        val campanhaId = _selectedInventarioId.value
        if (campanhaId == null) {
            _feedback.value = "Selecione uma campanha de inventário."
            return
        }
        val campanha = inventarios.value.firstOrNull { it.id == campanhaId }
        if (campanha?.situacao.equals("ENCERRADO", ignoreCase = true)) {
            _feedback.value = "Campanha encerrada não permite novos registros."
            return
        }
        val state = _coletor.value
        val bemId = state.patrimonioLido?.patrimonio?.idpatrimonio
            ?: state.codigoInput.trim()

        if (bemId.isBlank()) {
            _feedback.value = "Leia ou informe o número do patrimônio para registrar a conferência."
            return
        }

        viewModelScope.launch {
            _coletor.update { it.copy(isSubmitting = true) }
            runCatching {
                repository.registrarItemInventarioLocal(
                    inventarioId = campanhaId,
                    bemId = bemId,
                    resultado = state.resultadoSelecionado,
                    observacao = state.observacao,
                    latitude = state.latitude,
                    longitude = state.longitude,
                    fotoLocalPath = state.fotoLocalPath,
                    fotoSha256 = state.fotoSha256
                )
            }.onSuccess {
                _feedback.value = "Bem #$bemId conferido como ${state.resultadoSelecionado.label}."
                limparLeituraAtual()
            }.onFailure { err ->
                _feedback.value = err.message ?: "Erro ao registrar conferência."
            }
            _coletor.update { it.copy(isSubmitting = false) }
        }
    }

    fun marcarNaoLocalizadoRapido(patrimonio: Patrimonio) {
        val campanhaId = _selectedInventarioId.value ?: return
        val campanha = inventarios.value.firstOrNull { it.id == campanhaId }
        if (campanha?.situacao.equals("ENCERRADO", ignoreCase = true)) {
            _feedback.value = "Campanha encerrada não permite novos registros."
            return
        }
        viewModelScope.launch {
            repository.registrarItemInventarioLocal(
                inventarioId = campanhaId,
                bemId = patrimonio.idpatrimonio,
                resultado = ResultadoInventario.NAO_LOCALIZADO,
                observacao = "Marcado como não localizado durante conferência em campo.",
                latitude = _coletor.value.latitude,
                longitude = _coletor.value.longitude
            )
            _feedback.value = "Patrimônio #${patrimonio.idpatrimonio} marcado como Não Localizado."
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }
}
