package br.gov.mt.saude.cuiaba.e_patrimonio.ui.patrimonio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.AjusteValorContabil
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Baixa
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
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.MediaSyncStatus
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.SituacaoPatrimonio
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.TipoAnexo
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.TipoIncorporacao
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.util.MediaHashUtils
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.CapturedMediaFile
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.PlatformFileStorage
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
    val localFilePath: String? = null,
    val remoteObjectKey: String? = null,
    val sha256: String? = null,
    val mediaSyncStatus: String = MediaSyncStatus.NONE,
    val imagemLoading: Boolean = false,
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
    val secretariasFiltradas: List<Secretaria> = emptyList(),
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
    val anexos: List<BemAnexo> = emptyList(),
    val anexosLoading: Boolean = false,
    val ajustesValor: List<AjusteValorContabil> = emptyList(),
    val depreciacaoParametros: ParametrosDepreciacaoResponseDto? = null,
    val depreciacaoHistorico: List<LancamentoDepreciacaoResponseDto> = emptyList(),
    val depreciacaoLoading: Boolean = false,
    val depreciacaoInfo: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class PatrimonioViewModel(
    private val repository: PatrimonioRepository,
    private val apiClient: EPatrimonioApiClient? = null,
    private val fileStorage: PlatformFileStorage? = null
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

    fun onFotoCapturada(media: CapturedMediaFile) {
        val state = _form.value
        _form.update {
            it.copy(
                localFilePath = media.localFilePath,
                sha256 = media.sha256,
                mediaSyncStatus = MediaSyncStatus.PENDING_UPLOAD
            )
        }
        val bemId = state.numeroPatrimonio.trim()
        if (state.isEditing && bemId.isNotEmpty()) {
            viewModelScope.launch {
                repository.atualizarMidiaLocalPatrimonio(
                    bemId = bemId,
                    localFilePath = media.localFilePath,
                    remoteObjectKey = state.remoteObjectKey,
                    sha256 = media.sha256,
                    mediaSyncStatus = MediaSyncStatus.PENDING_UPLOAD
                )
                val bytes = fileStorage?.readMediaBytes(media.localFilePath)
                if (apiClient != null && bytes != null && state.version > 0L) {
                    runCatching {
                        apiClient.uploadBemImagem(
                            bemId = bemId,
                            bytes = bytes,
                            fileName = media.fileName,
                            contentType = media.contentType
                        )
                    }.onSuccess { updated ->
                        repository.marcarMidiaPatrimonioSincronizada(
                            bemId = bemId,
                            remoteObjectKey = updated.imagem,
                            version = updated.version
                        )
                        _form.update {
                            it.copy(
                                remoteObjectKey = updated.imagem,
                                mediaSyncStatus = MediaSyncStatus.SYNCED,
                                version = updated.version
                            )
                        }
                        _feedback.value = "Foto enviada ao Silo S3 e sincronizada!"
                    }.onFailure {
                        _feedback.value = "Foto salva localmente em arquivo (pendente de envio ao Silo)."
                    }
                } else {
                    _feedback.value = "Foto salva localmente (será enviada ao Silo ao sincronizar)."
                }
            }
        } else {
            _feedback.value = "Foto JPEG salva localmente (será enviada ao Silo após salvar o bem)."
        }
    }

    fun onRemoverFoto() {
        val state = _form.value
        if (state.isReadOnlyBaixado) {
            _feedback.value = "Bem baixado não permite remover a foto principal."
            return
        }
        val oldPath = state.localFilePath
        val bemId = state.numeroPatrimonio.trim()
        _form.update {
            it.copy(
                localFilePath = null,
                remoteObjectKey = null,
                sha256 = null,
                mediaSyncStatus = MediaSyncStatus.NONE
            )
        }
        if (oldPath != null) {
            fileStorage?.deleteMediaFile(oldPath)
        }
        if (state.isEditing && bemId.isNotEmpty()) {
            viewModelScope.launch {
                repository.atualizarMidiaLocalPatrimonio(
                    bemId = bemId,
                    localFilePath = null,
                    remoteObjectKey = null,
                    sha256 = null,
                    mediaSyncStatus = MediaSyncStatus.NONE
                )
                if (apiClient != null && !state.remoteObjectKey.isNullOrBlank()) {
                    runCatching { apiClient.deleteBemImagem(bemId) }
                }
                _feedback.value = "Foto principal removida."
            }
        }
    }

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
                selectedSecretaria = null,
                selectedSetor = null,
                selectedLocal = null,
                unidadesGestoras = emptyList(),
                secretariasFiltradas = emptyList(),
                setores = emptyList(),
                locais = emptyList()
            )
        }
        viewModelScope.launch {
            val ugs = repository.listarUnidadesGestorasPorEnte(ente.id)
            _form.update { it.copy(unidadesGestoras = ugs) }
        }
    }

    fun onUnidadeGestoraSelected(ug: UnidadeGestora) {
        _form.update {
            it.copy(
                selectedUnidadeGestora = ug,
                selectedSecretaria = null,
                selectedSetor = null,
                selectedLocal = null,
                secretariasFiltradas = emptyList(),
                setores = emptyList(),
                locais = emptyList()
            )
        }
        viewModelScope.launch {
            val secs = repository.listarSecretariasPorUnidadeGestora(ug.id)
            _form.update { it.copy(secretariasFiltradas = secs) }
        }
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
            val secretariasFiltradas = detalhes.unidadeGestora?.let {
                repository.listarSecretariasPorUnidadeGestora(it.id)
            }.orEmpty()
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

            val effectiveLocalPath = patrimonio.localFilePath?.takeIf { path ->
                fileStorage?.fileExists(path) ?: true
            }
            val remoteKey = patrimonio.remoteObjectKey ?: patrimonio.imagem
            val shouldDownloadFoto = effectiveLocalPath == null &&
                !remoteKey.isNullOrBlank() &&
                apiClient != null &&
                fileStorage != null

            _form.value = PatrimonioFormState(
                isEditing = true,
                numeroPatrimonio = patrimonio.idpatrimonio,
                numeroSerial = patrimonio.serialpatrimonio.orEmpty(),
                observacao = patrimonio.obspatrimonio.orEmpty(),
                localFilePath = effectiveLocalPath,
                remoteObjectKey = remoteKey,
                sha256 = patrimonio.sha256,
                mediaSyncStatus = patrimonio.mediaSyncStatus,
                imagemLoading = shouldDownloadFoto,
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
                secretariasFiltradas = secretariasFiltradas,
                setores = setores,
                locais = locais,
                subGrupos = subGrupos,
                materiais = materiais,
                modelos = modelos,
                statusBaixa = patrimonio.statusbaixa,
                flag = patrimonio.flag,
                version = patrimonio.version
            )

            if (shouldDownloadFoto) {
                baixarFotoPrincipalParaCache(patrimonio.idpatrimonio, remoteKey!!)
            }

            carregarExtrasDoBem(patrimonio.idpatrimonio)
        }
    }

    private fun baixarFotoPrincipalParaCache(bemId: String, remoteKey: String) {
        val client = apiClient ?: return
        val storage = fileStorage ?: return
        viewModelScope.launch {
            val downloaded = runCatching { client.downloadBemImagem(bemId) }.getOrNull()
            if (downloaded != null) {
                val ext = when {
                    downloaded.contentType.contains("png", ignoreCase = true) -> "png"
                    downloaded.contentType.contains("webp", ignoreCase = true) -> "webp"
                    else -> "jpg"
                }
                val saved = storage.saveMediaBytes(
                    subDirectory = "fotos",
                    fileName = "bem_${MediaHashUtils.sanitizeFileName(bemId)}.$ext",
                    bytes = downloaded.bytes,
                    contentType = downloaded.contentType
                )
                repository.atualizarMidiaLocalPatrimonio(
                    bemId = bemId,
                    localFilePath = saved.localFilePath,
                    remoteObjectKey = remoteKey,
                    sha256 = saved.sha256,
                    mediaSyncStatus = MediaSyncStatus.SYNCED
                )
                if (_form.value.numeroPatrimonio == bemId) {
                    _form.update {
                        it.copy(
                            localFilePath = saved.localFilePath,
                            sha256 = saved.sha256,
                            mediaSyncStatus = MediaSyncStatus.SYNCED,
                            imagemLoading = false
                        )
                    }
                }
            } else if (_form.value.numeroPatrimonio == bemId) {
                _form.update { it.copy(imagemLoading = false) }
            }
        }
    }

    private fun carregarExtrasDoBem(bemId: String) {
        viewModelScope.launch {
            val transferencias = repository.listarTransferenciasPorPatrimonio(bemId)
            val termos = repository.listarTermosPorPatrimonio(bemId)
            val baixa = repository.buscarBaixaPorPatrimonio(bemId)
            val anexosLocais = repository.listarAnexosPorPatrimonio(bemId)
            val ajustesLocais = repository.listarAjustesValorPorPatrimonio(bemId)

            _extras.value = PatrimonioExtrasState(
                transferencias = transferencias,
                termos = termos,
                baixa = baixa,
                anexos = anexosLocais,
                anexosLoading = apiClient != null,
                ajustesValor = ajustesLocais,
                depreciacaoLoading = apiClient != null
            )

            if (apiClient != null) {
                // Anexos do Silo S3
                runCatching { apiClient.listBemAnexos(bemId) }.onSuccess { remoteAnexos ->
                    val mapped = remoteAnexos.map { dto ->
                        BemAnexo(
                            id = dto.id,
                            remoteId = dto.id,
                            bemId = dto.bemId,
                            tipoAnexo = dto.tipoAnexo,
                            descricao = dto.descricao,
                            nomeOriginal = dto.nomeOriginal,
                            contentType = dto.contentType,
                            tamanhoBytes = dto.tamanhoBytes,
                            localFilePath = null,
                            remoteObjectKey = dto.objectKey,
                            sha256 = dto.sha256,
                            mediaSyncStatus = MediaSyncStatus.SYNCED,
                            uploadedBy = dto.uploadedBy,
                            uploadedAt = dto.uploadedAt,
                            version = dto.version
                        )
                    }
                    repository.salvarAnexosRemotos(bemId, mapped)
                }
                val anexosAtualizados = repository.listarAnexosPorPatrimonio(bemId)

                // Ajustes Contábeis (Reavaliação & Impairment — NBC TSP 07)
                runCatching { apiClient.listAjustesValor(bemId) }.onSuccess { remoteAjustes ->
                    val mapped = remoteAjustes.map { dto ->
                        AjusteValorContabil(
                            id = dto.id,
                            bemId = dto.bemId,
                            tipo = dto.tipo,
                            dataEvento = dto.dataEvento,
                            valorContabilAnterior = dto.valorContabilAnterior,
                            valorNovo = dto.valorNovo,
                            diferenca = dto.diferenca,
                            novaVidaUtilMeses = dto.novaVidaUtilMeses,
                            novoValorResidual = dto.novoValorResidual,
                            processoAdministrativo = dto.processoAdministrativo,
                            laudoAvaliacao = dto.laudoAvaliacao,
                            responsavelTecnico = dto.responsavelTecnico,
                            usuarioId = dto.usuarioId,
                            criadoEm = dto.criadoEm,
                            version = dto.version
                        )
                    }
                    repository.salvarAjustesValorRemotos(bemId, mapped)
                }
                val ajustesAtualizados = repository.listarAjustesValorPorPatrimonio(bemId)

                // Depreciação
                val params = runCatching { apiClient.getParametrosDepreciacao(bemId) }.getOrNull()
                val hist = runCatching { apiClient.getHistoricoDepreciacao(bemId) }.getOrNull()
                val sim = if (hist.isNullOrEmpty()) {
                    runCatching { apiClient.getSimulacaoDepreciacao(bemId) }.getOrDefault(emptyList())
                } else emptyList()

                _extras.update {
                    it.copy(
                        anexos = anexosAtualizados,
                        anexosLoading = false,
                        ajustesValor = ajustesAtualizados,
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

    // --- Anexos Documentais (Silo S3 Offline-First) ---
    fun adicionarAnexo(media: CapturedMediaFile, tipoAnexo: TipoAnexo, descricao: String) {
        val bemId = _form.value.numeroPatrimonio.trim()
        if (bemId.isEmpty()) {
            _feedback.value = "Selecione ou salve o patrimônio antes de anexar documentos."
            return
        }
        viewModelScope.launch {
            repository.adicionarAnexoLocal(
                bemId = bemId,
                tipoAnexo = tipoAnexo,
                descricao = descricao.ifBlank { null },
                nomeOriginal = media.fileName,
                contentType = media.contentType,
                tamanhoBytes = media.sizeBytes,
                localFilePath = media.localFilePath,
                sha256 = media.sha256
            )
            // Tenta envio imediato ao Silo se estiver online e bem já sincronizado
            val bytes = fileStorage?.readMediaBytes(media.localFilePath)
            val syncedNow = if (apiClient != null && bytes != null && _form.value.version > 0L) {
                runCatching {
                    apiClient.uploadBemAnexo(
                        bemId = bemId,
                        bytes = bytes,
                        fileName = media.fileName,
                        contentType = media.contentType,
                        tipoAnexo = tipoAnexo.apiValue,
                        descricao = descricao.ifBlank { null }
                    )
                }.isSuccess
            } else {
                false
            }
            if (syncedNow) {
                // Remove rascunho local e recarrega lista oficial do servidor
                val locais = repository.listarAnexosPorPatrimonio(bemId)
                locais.firstOrNull { it.localFilePath == media.localFilePath && it.remoteId == null }
                    ?.let { repository.deletarAnexoLocal(it.id) }
                carregarExtrasDoBem(bemId)
                _feedback.value = "Anexo '${media.fileName}' enviado ao Silo S3!"
            } else {
                val atualizados = repository.listarAnexosPorPatrimonio(bemId)
                _extras.update { it.copy(anexos = atualizados) }
                _feedback.value = "Anexo '${media.fileName}' salvo localmente (pendente de envio ao Silo)."
            }
        }
    }

    fun baixarAnexoOffline(anexo: BemAnexo) {
        val remoteId = anexo.remoteId
        val client = apiClient
        val storage = fileStorage
        if (remoteId == null || client == null || storage == null) {
            _feedback.value = "Anexo já disponível localmente ou cliente indisponível."
            return
        }
        viewModelScope.launch {
            _extras.update { it.copy(anexosLoading = true) }
            runCatching {
                val dl = client.downloadBemAnexo(anexo.bemId, remoteId)
                    ?: throw IllegalStateException("Arquivo não encontrado no Silo.")
                val saved = storage.saveMediaBytes(
                    subDirectory = "anexos",
                    fileName = "${remoteId}_${MediaHashUtils.sanitizeFileName(anexo.nomeOriginal)}",
                    bytes = dl.bytes,
                    contentType = dl.contentType
                )
                repository.atualizarAnexoLocalPath(anexo.id, saved.localFilePath)
                saved
            }.onSuccess { saved ->
                val integridadeOk = anexo.sha256.isNullOrBlank() ||
                    anexo.sha256.equals(saved.sha256, ignoreCase = true)
                val atualizados = repository.listarAnexosPorPatrimonio(anexo.bemId)
                _extras.update { it.copy(anexos = atualizados, anexosLoading = false) }
                _feedback.value = if (integridadeOk) {
                    "Anexo baixado em cache offline (SHA-256 verificado)."
                } else {
                    "Anexo baixado em cache offline (aviso: hash divergiu do metadado)."
                }
            }.onFailure { err ->
                _extras.update { it.copy(anexosLoading = false) }
                _feedback.value = err.message ?: "Erro ao baixar anexo do Silo."
            }
        }
    }

    fun removerAnexo(anexo: BemAnexo) {
        val tipo = TipoAnexo.fromApi(anexo.tipoAnexo)
        if (_form.value.isReadOnlyBaixado || tipo.isProbatorio) {
            _feedback.value = "Exclusão bloqueada por imutabilidade probatória (${tipo.label} ou bem baixado)."
            return
        }
        viewModelScope.launch {
            val remoteId = anexo.remoteId
            if (remoteId != null && apiClient != null) {
                val remoteResult = runCatching {
                    apiClient.deleteBemAnexo(anexo.bemId, remoteId, anexo.version)
                }
                if (remoteResult.isFailure) {
                    _feedback.value = remoteResult.exceptionOrNull()?.message
                        ?: "Não foi possível remover o anexo no servidor."
                    return@launch
                }
            }
            anexo.localFilePath?.let { fileStorage?.deleteMediaFile(it) }
            repository.deletarAnexoLocal(anexo.id)
            val atualizados = repository.listarAnexosPorPatrimonio(anexo.bemId)
            _extras.update { it.copy(anexos = atualizados) }
            _feedback.value = "Anexo '${anexo.nomeOriginal}' removido."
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
                imagem = state.remoteObjectKey,
                localFilePath = state.localFilePath,
                remoteObjectKey = state.remoteObjectKey,
                sha256 = state.sha256,
                mediaSyncStatus = state.mediaSyncStatus,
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
