package br.gov.mt.saude.cuiaba.e_patrimonio.ui.patrimonio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Baixa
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
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Transferencia
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.UnidadeGestora
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.EPatrimonioApiClient
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.LancamentoDepreciacaoResponseDto
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.ParametrosDepreciacaoResponseDto
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.PatrimonioRepository
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoPoint
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoValidator
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.ClassificacaoInservibilidade
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.EstadoConservacao
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.SituacaoPatrimonio
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.TipoIncorporacao
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PatrimonioFormState(
    val isEditing: Boolean = false,
    val numeroPatrimonio: String = "",
    val numeroSerial: String = "",
    val observacao: String = "",
    val imagemBase64: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val selectedEnte: Ente? = null,
    val selectedUnidadeGestora: UnidadeGestora? = null,
    val selectedSecretaria: Secretaria? = null,
    val selectedSetor: Setor? = null,
    val selectedLocal: Local? = null,
    val selectedGrupo: Grupo? = null,
    val selectedSubGrupo: SubGrupo? = null,
    val selectedMaterial: Material? = null,
    val selectedMarca: Marca? = null,
    val selectedModelo: Modelo? = null,
    val selectedFornecedor: Fornecedor? = null,
    val selectedSituacao: SituacaoPatrimonio? = SituacaoPatrimonio.USADO,
    // Campos públicos Fase 8
    val contaPcasp: String = "",
    val tipoIncorporacao: TipoIncorporacao? = null,
    val dataAquisicao: String = "",
    val numeroEmpenho: String = "",
    val notaFiscal: String = "",
    val estadoConservacao: EstadoConservacao? = null,
    val classificacaoInservibilidade: ClassificacaoInservibilidade? = null,
    val depreciavel: Boolean = true,
    // Listas em cascata
    val unidadesGestoras: List<UnidadeGestora> = emptyList(),
    val setores: List<Setor> = emptyList(),
    val locais: List<Local> = emptyList(),
    val subGrupos: List<SubGrupo> = emptyList(),
    val materiais: List<Material> = emptyList(),
    val modelos: List<Modelo> = emptyList(),
    val statusBaixa: Int = 0,
    val flag: Int = 1,
    val version: Long = 0
) {
    val isReadOnlyBaixado: Boolean get() = statusBaixa == 1
    val canDeleteLocalDraft: Boolean get() = isEditing && flag == 1 && version == 0L
}

data class PatrimonioExtrasState(
    val transferencias: List<Transferencia> = emptyList(),
    val termos: List<TermoResponsabilidade> = emptyList(),
    val baixa: Baixa? = null,
    val depreciacaoParametros: ParametrosDepreciacaoResponseDto? = null,
    val depreciacaoHistorico: List<LancamentoDepreciacaoResponseDto> = emptyList(),
    val depreciacaoLoading: Boolean = false,
    val depreciacaoInfo: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class PatrimonioViewModel(
    private val repository: PatrimonioRepository,
    private val apiClient: EPatrimonioApiClient? = null
) : ViewModel() {

    private val _form = MutableStateFlow(PatrimonioFormState())
    val form: StateFlow<PatrimonioFormState> = _form.asStateFlow()

    private val _extras = MutableStateFlow(PatrimonioExtrasState())
    val extras: StateFlow<PatrimonioExtrasState> = _extras.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchByNumero = MutableStateFlow(true)
    val searchByNumero: StateFlow<Boolean> = _searchByNumero.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    val entes: StateFlow<List<Ente>> = repository.observarEntes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val secretarias: StateFlow<List<Secretaria>> = repository.observarSecretarias()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val grupos: StateFlow<List<Grupo>> = repository.observarGrupos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val marcas: StateFlow<List<Marca>> = repository.observarMarcas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val fornecedores: StateFlow<List<Fornecedor>> = repository.observarFornecedores()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val patrimonios: StateFlow<List<Patrimonio>> = combine(_searchQuery, _searchByNumero) { q, byNum ->
        q to byNum
    }.flatMapLatest { (q, byNum) ->
        repository.pesquisarPatrimonios(q, byNum)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun clearFeedback() { _feedback.value = null }

    fun setSearchQuery(q: String) { _searchQuery.value = q }
    fun setSearchByNumero(byNum: Boolean) { _searchByNumero.value = byNum }

    fun onNumeroChanged(value: String) { _form.update { it.copy(numeroPatrimonio = value) } }
    fun onSerialChanged(value: String) { _form.update { it.copy(numeroSerial = value) } }
    fun onObservacaoChanged(value: String) { _form.update { it.copy(observacao = value) } }
    fun onSituacaoSelected(situacao: SituacaoPatrimonio) { _form.update { it.copy(selectedSituacao = situacao) } }
    fun onFornecedorSelected(fornecedor: Fornecedor) { _form.update { it.copy(selectedFornecedor = fornecedor) } }
    fun onFotoCapturada(base64: String) {
        _form.update { it.copy(imagemBase64 = base64) }
        _feedback.value = "Foto JPEG capturada e anexada ao bem."
    }
    fun onRemoverFoto() { _form.update { it.copy(imagemBase64 = null) } }

    fun onCoordenadaCapturada(point: GeoPoint) {
        if (!GeoValidator.isValid(point.latitude, point.longitude)) {
            _feedback.value = "Coordenadas fora da faixa SRID 4326."
            return
        }
        _form.update { it.copy(latitude = point.latitude, longitude = point.longitude) }
        val accText = point.accuracyMeters?.let { " (±${it.toInt()}m)" }.orEmpty()
        _feedback.value = "GPS capturado: ${GeoValidator.formatPair(point.latitude, point.longitude)}$accText"
    }

    fun salvarCoordenadaNoLocalSelecionado() {
        val state = _form.value
        val local = state.selectedLocal
        val lat = state.latitude
        val lon = state.longitude
        if (local == null) {
            _feedback.value = "Selecione um Local antes de salvar a coordenada."
            return
        }
        if (!GeoValidator.isValid(lat, lon)) {
            _feedback.value = "Capture o GPS ou toque no mapa antes de salvar a coordenada."
            return
        }
        viewModelScope.launch {
            repository.atualizarCoordenadaLocal(local.idlocal, lat!!, lon!!)
            _form.update {
                it.copy(
                    selectedLocal = local.copy(latitude = lat, longitude = lon, flag = 1),
                    locais = it.locais.map { l ->
                        if (l.idlocal == local.idlocal) l.copy(latitude = lat, longitude = lon, flag = 1) else l
                    }
                )
            }
            _feedback.value = "Coordenadas salvas para o local '${local.desclocal}' (pendente de envio)."
        }
    }

    // Campos públicos Fase 8
    fun onContaPcaspChanged(v: String) { _form.update { it.copy(contaPcasp = v) } }
    fun onTipoIncorporacaoSelected(v: TipoIncorporacao) { _form.update { it.copy(tipoIncorporacao = v) } }
    fun onDataAquisicaoChanged(v: String) { _form.update { it.copy(dataAquisicao = v) } }
    fun onNumeroEmpenhoChanged(v: String) { _form.update { it.copy(numeroEmpenho = v) } }
    fun onNotaFiscalChanged(v: String) { _form.update { it.copy(notaFiscal = v) } }
    fun onEstadoConservacaoSelected(v: EstadoConservacao) { _form.update { it.copy(estadoConservacao = v) } }
    fun onClassificacaoInservibilidadeSelected(v: ClassificacaoInservibilidade) {
        _form.update { it.copy(classificacaoInservibilidade = v) }
    }
    fun onDepreciavelChanged(v: Boolean) { _form.update { it.copy(depreciavel = v) } }

    fun onEnteSelected(ente: Ente) {
        _form.update {
            it.copy(
                selectedEnte = ente,
                selectedUnidadeGestora = null,
                unidadesGestoras = emptyList()
            )
        }
        viewModelScope.launch {
            val ugs = repository.listarUnidadesGestorasPorEnte(ente.id)
            _form.update { it.copy(unidadesGestoras = ugs) }
        }
    }

    fun onUnidadeGestoraSelected(ug: UnidadeGestora) {
        _form.update { it.copy(selectedUnidadeGestora = ug) }
    }

    fun onSecretariaSelected(secretaria: Secretaria) {
        _form.update {
            it.copy(
                selectedSecretaria = secretaria,
                selectedSetor = null,
                selectedLocal = null,
                setores = emptyList(),
                locais = emptyList()
            )
        }
        viewModelScope.launch {
            val setores = repository.listarSetoresPorSecretaria(secretaria.idsecretaria.toInt())
            _form.update { it.copy(setores = setores) }
        }
    }

    fun onSetorSelected(setor: Setor) {
        _form.update {
            it.copy(
                selectedSetor = setor,
                selectedLocal = null,
                locais = emptyList()
            )
        }
        viewModelScope.launch {
            val locais = repository.listarLocaisPorSetor(setor.idsetor.toInt())
            _form.update { it.copy(locais = locais) }
        }
    }

    fun onLocalSelected(local: Local) {
        _form.update {
            it.copy(
                selectedLocal = local,
                latitude = it.latitude ?: local.latitude,
                longitude = it.longitude ?: local.longitude
            )
        }
    }

    fun onGrupoSelected(grupo: Grupo) {
        _form.update {
            it.copy(
                selectedGrupo = grupo,
                selectedSubGrupo = null,
                selectedMaterial = null,
                subGrupos = emptyList(),
                materiais = emptyList()
            )
        }
        viewModelScope.launch {
            val subGrupos = repository.listarSubGruposPorGrupo(grupo.idgrupo.toInt())
            _form.update { it.copy(subGrupos = subGrupos) }
        }
    }

    fun onSubGrupoSelected(subGrupo: SubGrupo) {
        _form.update {
            it.copy(
                selectedSubGrupo = subGrupo,
                selectedMaterial = null,
                materiais = emptyList()
            )
        }
        viewModelScope.launch {
            val materiais = repository.listarMateriaisPorSubGrupo(subGrupo.idsubgrupo.toInt())
            _form.update { it.copy(materiais = materiais) }
        }
    }

    fun onMaterialSelected(material: Material) {
        _form.update { it.copy(selectedMaterial = material) }
    }

    fun onMarcaSelected(marca: Marca) {
        _form.update {
            it.copy(
                selectedMarca = marca,
                selectedModelo = null,
                modelos = emptyList()
            )
        }
        viewModelScope.launch {
            val modelos = repository.listarModelosPorMarca(marca.idmarca.toInt())
            _form.update { it.copy(modelos = modelos) }
        }
    }

    fun onModeloSelected(modelo: Modelo) {
        _form.update { it.copy(selectedModelo = modelo) }
    }

    fun aplicarCodigoEscaneado(codigo: String, paraPesquisa: Boolean) {
        val limpo = codigo.trim()
        if (limpo.isEmpty()) return
        if (paraPesquisa) {
            _searchQuery.value = limpo
            return
        }
        viewModelScope.launch {
            val existente = repository.buscarPatrimonioPorNumero(limpo)
            if (existente != null) {
                carregarParaEdicao(existente)
                _feedback.value = "Patrimônio #$limpo já cadastrado — carregado para consulta/edição."
            } else {
                _form.update { it.copy(numeroPatrimonio = limpo) }
                _feedback.value = "Código $limpo preenchido."
            }
        }
    }

    fun carregarParaEdicao(patrimonio: Patrimonio) {
        viewModelScope.launch {
            val detalhes = repository.resolverDetalhesPatrimonio(patrimonio)
            val ugs = detalhes.ente?.let { repository.listarUnidadesGestorasPorEnte(it.id) }.orEmpty()
            val setores = detalhes.secretaria?.let {
                repository.listarSetoresPorSecretaria(it.idsecretaria.toInt())
            }.orEmpty()
            val locais = detalhes.setor?.let {
                repository.listarLocaisPorSetor(it.idsetor.toInt())
            }.orEmpty()
            val subGrupos = detalhes.grupo?.let {
                repository.listarSubGruposPorGrupo(it.idgrupo.toInt())
            }.orEmpty()
            val materiais = detalhes.subGrupo?.let {
                repository.listarMateriaisPorSubGrupo(it.idsubgrupo.toInt())
            }.orEmpty()
            val modelos = detalhes.marca?.let {
                repository.listarModelosPorMarca(it.idmarca.toInt())
            }.orEmpty()

            _form.value = PatrimonioFormState(
                isEditing = true,
                numeroPatrimonio = patrimonio.idpatrimonio,
                numeroSerial = patrimonio.serialpatrimonio.orEmpty(),
                observacao = patrimonio.obspatrimonio.orEmpty(),
                imagemBase64 = patrimonio.imagem,
                latitude = patrimonio.latitude ?: detalhes.local?.latitude,
                longitude = patrimonio.longitude ?: detalhes.local?.longitude,
                selectedEnte = detalhes.ente,
                selectedUnidadeGestora = detalhes.unidadeGestora,
                selectedSecretaria = detalhes.secretaria,
                selectedSetor = detalhes.setor,
                selectedLocal = detalhes.local,
                selectedGrupo = detalhes.grupo,
                selectedSubGrupo = detalhes.subGrupo,
                selectedMaterial = detalhes.material,
                selectedMarca = detalhes.marca,
                selectedModelo = detalhes.modelo,
                selectedFornecedor = detalhes.fornecedor,
                selectedSituacao = SituacaoPatrimonio.fromCodigo(patrimonio.situacaopatrimonio) ?: SituacaoPatrimonio.USADO,
                contaPcasp = patrimonio.contaPcasp.orEmpty(),
                tipoIncorporacao = TipoIncorporacao.entries.firstOrNull { it.apiValue == patrimonio.tipoIncorporacao },
                dataAquisicao = patrimonio.dataAquisicao.orEmpty(),
                numeroEmpenho = patrimonio.numeroEmpenho.orEmpty(),
                notaFiscal = patrimonio.notaFiscal.orEmpty(),
                estadoConservacao = EstadoConservacao.entries.firstOrNull { it.apiValue == patrimonio.estadoConservacao },
                classificacaoInservibilidade = ClassificacaoInservibilidade.entries.firstOrNull {
                    it.apiValue == patrimonio.classificacaoInservibilidade
                },
                depreciavel = patrimonio.depreciavel,
                unidadesGestoras = ugs,
                setores = setores,
                locais = locais,
                subGrupos = subGrupos,
                materiais = materiais,
                modelos = modelos,
                statusBaixa = patrimonio.statusbaixa,
                flag = patrimonio.flag,
                version = patrimonio.version
            )

            carregarExtrasDoBem(patrimonio.idpatrimonio)
        }
    }

    private fun carregarExtrasDoBem(bemId: String) {
        viewModelScope.launch {
            val transferencias = repository.listarTransferenciasPorPatrimonio(bemId)
            val termos = repository.listarTermosPorPatrimonio(bemId)
            val baixa = repository.buscarBaixaPorPatrimonio(bemId)
            _extras.value = PatrimonioExtrasState(
                transferencias = transferencias,
                termos = termos,
                baixa = baixa,
                depreciacaoLoading = apiClient != null
            )

            if (apiClient != null) {
                val params = runCatching { apiClient.getParametrosDepreciacao(bemId) }.getOrNull()
                val hist = runCatching { apiClient.getHistoricoDepreciacao(bemId) }.getOrNull()
                val sim = if (hist.isNullOrEmpty()) {
                    runCatching { apiClient.getSimulacaoDepreciacao(bemId) }.getOrDefault(emptyList())
                } else emptyList()
                _extras.update {
                    it.copy(
                        depreciacaoParametros = params,
                        depreciacaoHistorico = if (!hist.isNullOrEmpty()) hist else sim,
                        depreciacaoLoading = false,
                        depreciacaoInfo = when {
                            params == null -> "Sem parâmetros de depreciação cadastrados ou dispositivo offline."
                            !hist.isNullOrEmpty() -> "Histórico contábil apurado no servidor."
                            sim.isNotEmpty() -> "Simulação linear projetada pelo servidor."
                            else -> "Nenhum lançamento de depreciação encontrado."
                        }
                    )
                }
            }
        }
    }

    // --- Termos de Responsabilidade ---
    fun emitirTermo(guardiaoUserId: String, guardiaoNome: String) {
        val bemId = _form.value.numeroPatrimonio.trim()
        if (bemId.isEmpty()) {
            _feedback.value = "Selecione um patrimônio primeiro."
            return
        }
        if (guardiaoUserId.isBlank()) {
            _feedback.value = "Informe o UUID ou identificador do guardião."
            return
        }
        viewModelScope.launch {
            repository.emitirTermoLocal(bemId, guardiaoUserId, guardiaoNome.ifBlank { null })
            carregarExtrasDoBem(bemId)
            _feedback.value = "Termo de responsabilidade emitido localmente (pendente de transmissão)."
        }
    }

    fun encerrarTermo(termo: TermoResponsabilidade) {
        val bemId = _form.value.numeroPatrimonio.trim()
        viewModelScope.launch {
            repository.encerrarTermoLocal(termo.id)
            carregarExtrasDoBem(bemId)
            _feedback.value = "Termo #${termo.id} encerrado localmente."
        }
    }

    fun limparFormulario() {
        _form.value = PatrimonioFormState()
        _extras.value = PatrimonioExtrasState()
    }

    fun salvar() {
        val state = _form.value
        if (state.isReadOnlyBaixado) {
            _feedback.value = "Bem baixado não pode ser editado."
            return
        }
        val numero = state.numeroPatrimonio.trim()
        if (numero.isEmpty()) {
            _feedback.value = "Informe o número do patrimônio (plaqueta)."
            return
        }
        val local = state.selectedLocal
        if (local == null) {
            _feedback.value = "Selecione Secretaria, Setor e Local."
            return
        }
        val material = state.selectedMaterial
        if (material == null) {
            _feedback.value = "Selecione Grupo, SubGrupo e Material."
            return
        }
        val modelo = state.selectedModelo
        if (modelo == null) {
            _feedback.value = "Selecione Marca e Modelo."
            return
        }
        val situacao = state.selectedSituacao
        if (situacao == null) {
            _feedback.value = "Selecione a situação do patrimônio."
            return
        }

        viewModelScope.launch {
            val entity = Patrimonio(
                idpatrimonio = numero,
                idmaterial = material.idmaterial.toInt(),
                idmodelo = modelo.idmodelo.toInt(),
                idlocal = local.idlocal.toInt(),
                idfornecedor = state.selectedFornecedor?.idfornecedor?.toInt() ?: 0,
                numeroarquivo = 0,
                situacaopatrimonio = situacao.codigo,
                serialpatrimonio = state.numeroSerial.trim().uppercase().ifEmpty { null },
                statusbaixa = state.statusBaixa,
                obspatrimonio = state.observacao.trim().ifEmpty { null },
                imagem = state.imagemBase64,
                latitude = state.latitude,
                longitude = state.longitude,
                situacaoApi = situacao.apiValue,
                enteId = state.selectedEnte?.id,
                unidadeGestoraId = state.selectedUnidadeGestora?.id,
                contaPcasp = state.contaPcasp.trim().ifEmpty { null },
                tipoIncorporacao = state.tipoIncorporacao?.apiValue,
                dataAquisicao = state.dataAquisicao.trim().ifEmpty { null },
                numeroEmpenho = state.numeroEmpenho.trim().ifEmpty { null },
                notaFiscal = state.notaFiscal.trim().ifEmpty { null },
                estadoConservacao = state.estadoConservacao?.apiValue,
                classificacaoInservibilidade = state.classificacaoInservibilidade?.apiValue,
                depreciavel = state.depreciavel,
                flag = 1,
                version = state.version
            )
            repository.salvarPatrimonio(entity)
            _feedback.value = if (state.isEditing) {
                "Patrimônio #$numero atualizado com sucesso!"
            } else {
                "Patrimônio #$numero cadastrado com sucesso!"
            }
            carregarParaEdicao(entity)
        }
    }

    fun deletar(patrimonio: Patrimonio) {
        viewModelScope.launch {
            repository.deletarPatrimonio(patrimonio).fold(
                onSuccess = {
                    _feedback.value = "Rascunho local #${patrimonio.idpatrimonio} removido."
                    if (_form.value.numeroPatrimonio == patrimonio.idpatrimonio) {
                        limparFormulario()
                    }
                },
                onFailure = { err ->
                    _feedback.value = err.message ?: "Não é permitido excluir bem já sincronizado."
                }
            )
        }
    }
}
