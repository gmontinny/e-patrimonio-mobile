package br.gov.mt.saude.cuiaba.e_patrimonio.ui.imoveis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.BemAnexo
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.BemImovel
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.ApiException
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.EPatrimonioApiClient
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.SobreposicaoImovelResponseDto
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.PatrimonioRepository
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoPoint
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoValidator
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.MediaSyncStatus
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.TipoAnexo
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.CapturedMediaFile
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.PlatformFileStorage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ImoveisUiState(
    val selectedImovel: BemImovel? = null,
    val allPolygonsGeoJson: String? = null,
    val surveyorPosition: GeoPoint? = null,
    val isInsideGleba: Boolean? = null,
    val walkVertices: List<GeoPoint> = emptyList(),
    val estimatedWalkAreaM2: Double = 0.0,
    val sobreposicoes: List<SobreposicaoImovelResponseDto> = emptyList(),
    val sobreposicoesLoading: Boolean = false,
    val sobreposicoesChecked: Boolean = false,
    val sobreposicoesError: String? = null,
    val anexosVistoria: List<BemAnexo> = emptyList(),
    val isSyncingImoveis: Boolean = false,
    val isSavingGeometry: Boolean = false,
    val isUploadingFoto: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class ImoveisViewModel(
    private val repository: PatrimonioRepository,
    private val apiClient: EPatrimonioApiClient,
    private val fileStorage: PlatformFileStorage
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _uiState = MutableStateFlow(ImoveisUiState())
    val uiState: StateFlow<ImoveisUiState> = _uiState.asStateFlow()

    val imoveis: StateFlow<List<BemImovel>> = _searchQuery
        .flatMapLatest { query -> repository.pesquisarImoveis(query) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun atualizarPesquisa(termo: String) {
        _searchQuery.value = termo
    }

    fun selecionarImovel(imovel: BemImovel) {
        val currentPos = _uiState.value.surveyorPosition
        val inside = currentPos?.let {
            GeoValidator.isPointInsideGeoJsonPolygon(it.latitude, it.longitude, imovel.geojsonPoligono)
        }
        _uiState.update {
            it.copy(
                selectedImovel = imovel,
                isInsideGleba = inside,
                walkVertices = emptyList(),
                estimatedWalkAreaM2 = 0.0,
                sobreposicoes = emptyList(),
                sobreposicoesChecked = false,
                sobreposicoesError = null,
                anexosVistoria = emptyList()
            )
        }
        carregarAnexosVistoria(imovel.bemId)
        verificarSobreposicoes(silent = true)
    }

    fun limparSelecao() {
        _uiState.update {
            it.copy(
                selectedImovel = null,
                isInsideGleba = null,
                walkVertices = emptyList(),
                estimatedWalkAreaM2 = 0.0,
                sobreposicoes = emptyList(),
                sobreposicoesChecked = false,
                sobreposicoesError = null,
                anexosVistoria = emptyList()
            )
        }
    }

    fun sincronizarImoveisDoServidor(onResult: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingImoveis = true) }
            try {
                val remotos = apiClient.listAllImoveis()
                val models = remotos.map { dto ->
                    BemImovel(
                        bemId = dto.bemId,
                        tipoImovel = dto.tipoImovel,
                        depreciavelPadrao = dto.depreciavelPadrao,
                        matriculaCartorio = dto.matriculaCartorio,
                        cartorioRegistro = dto.cartorioRegistro,
                        comarca = dto.comarca,
                        inscricaoImobiliaria = dto.inscricaoImobiliaria,
                        codigoCar = dto.codigoCar,
                        codigoSigef = dto.codigoSigef,
                        situacaoFundiaria = dto.situacaoFundiaria,
                        enderecoCompleto = dto.enderecoCompleto,
                        municipioIbge = dto.municipioIbge,
                        areaTerrenoM2 = dto.areaTerrenoM2,
                        areaConstruidaM2 = dto.areaConstruidaM2,
                        areaGeodesicaM2 = dto.areaGeodesicaM2,
                        geojsonPoligono = dto.geometria?.toString()?.takeIf { it != "null" },
                        version = dto.version,
                        flag = 0
                    )
                }
                repository.salvarImoveisRemotos(models)

                val allGeoJson = runCatching { apiClient.getImoveisGeoJson() }.getOrNull()
                val selectedId = _uiState.value.selectedImovel?.bemId
                val updatedSelected = selectedId?.let { repository.buscarImovelPorBemId(it) }
                _uiState.update { st ->
                    val target = updatedSelected ?: st.selectedImovel
                    val inside = st.surveyorPosition?.let { pos ->
                        GeoValidator.isPointInsideGeoJsonPolygon(
                            pos.latitude,
                            pos.longitude,
                            target?.geojsonPoligono
                        )
                    }
                    st.copy(
                        selectedImovel = target,
                        allPolygonsGeoJson = allGeoJson ?: st.allPolygonsGeoJson,
                        isInsideGleba = inside,
                        isSyncingImoveis = false
                    )
                }
                onResult("${models.size} bem(ns) imóvel(is) sincronizado(s) com sucesso.")
            } catch (e: ApiException) {
                _uiState.update { it.copy(isSyncingImoveis = false) }
                onResult("Falha ao sincronizar imóveis: ${e.message}")
            } catch (e: Exception) {
                _uiState.update { it.copy(isSyncingImoveis = false) }
                onResult("Sem conexão para atualizar imóveis (${e.message ?: "offline"}). Exibindo cache local.")
            }
        }
    }

    fun atualizarPosicaoVistoriador(point: GeoPoint) {
        _uiState.update { st ->
            val activePolygon = st.selectedImovel?.geojsonPoligono
                ?: GeoValidator.buildMultiPolygonGeoJson(st.walkVertices)
            val inside = GeoValidator.isPointInsideGeoJsonPolygon(
                point.latitude,
                point.longitude,
                activePolygon
            )
            st.copy(
                surveyorPosition = point,
                isInsideGleba = inside
            )
        }
    }

    fun adicionarVerticeCaminhamento(point: GeoPoint) {
        _uiState.update { st ->
            val updated = st.walkVertices + point
            val area = GeoValidator.estimatePolygonAreaM2(updated)
            val activePolygon = st.selectedImovel?.geojsonPoligono
                ?: GeoValidator.buildMultiPolygonGeoJson(updated)
            val inside = GeoValidator.isPointInsideGeoJsonPolygon(
                point.latitude,
                point.longitude,
                activePolygon
            )
            st.copy(
                surveyorPosition = point,
                walkVertices = updated,
                estimatedWalkAreaM2 = area,
                isInsideGleba = inside
            )
        }
    }

    fun removerUltimoVertice() {
        _uiState.update { st ->
            if (st.walkVertices.isEmpty()) return@update st
            val updated = st.walkVertices.dropLast(1)
            st.copy(
                walkVertices = updated,
                estimatedWalkAreaM2 = GeoValidator.estimatePolygonAreaM2(updated)
            )
        }
    }

    fun limparCaminhamento() {
        _uiState.update {
            it.copy(
                walkVertices = emptyList(),
                estimatedWalkAreaM2 = 0.0
            )
        }
    }

    fun salvarGeometriaCaminhamento(onResult: (String) -> Unit) {
        val current = _uiState.value
        val imovel = current.selectedImovel
        if (imovel == null) {
            onResult("Selecione um bem imóvel antes de salvar a geometria.")
            return
        }
        val geoJson = GeoValidator.buildMultiPolygonGeoJson(current.walkVertices)
        if (geoJson == null) {
            onResult("Capture ao menos 3 vértices GPS para formar um polígono válido.")
            return
        }
        val areaEstimada = GeoValidator.estimatePolygonAreaM2(current.walkVertices)

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingGeometry = true) }
            try {
                // 1. Offline-First: grava imediatamente no SQLite com flag = 1
                repository.atualizarGeometriaImovelLocal(
                    bemId = imovel.bemId,
                    geojsonPoligono = geoJson,
                    areaGeodesicaEstimadaM2 = areaEstimada
                )

                // 2. Tenta envio imediato ao backend (PostGIS calcula ST_Area geodésica)
                var syncMsg = "Polígono salvo localmente (pendente de envio na Central de Sync)."
                try {
                    val remoto = apiClient.atualizarGeometriaImovel(imovel.bemId, geoJson)
                    val areaPostGis = remoto.areaGeodesicaM2 ?: areaEstimada
                    repository.marcarImovelSincronizado(
                        bemId = imovel.bemId,
                        version = remoto.version,
                        areaGeodesicaM2 = areaPostGis
                    )
                    syncMsg = "Geometria MultiPolygon sincronizada com PostGIS! Área geodésica: ${formatAreaM2(areaPostGis)}."
                } catch (_: Exception) {
                    // Permanece flag = 1 para SyncRepository enviar depois
                }

                val refreshed = repository.buscarImovelPorBemId(imovel.bemId)
                _uiState.update { st ->
                    val target = refreshed ?: imovel.copy(
                        geojsonPoligono = geoJson,
                        areaGeodesicaM2 = areaEstimada,
                        flag = 1
                    )
                    val inside = st.surveyorPosition?.let { pos ->
                        GeoValidator.isPointInsideGeoJsonPolygon(
                            pos.latitude,
                            pos.longitude,
                            target.geojsonPoligono
                        )
                    }
                    st.copy(
                        selectedImovel = target,
                        walkVertices = emptyList(),
                        estimatedWalkAreaM2 = 0.0,
                        isInsideGleba = inside,
                        isSavingGeometry = false
                    )
                }
                verificarSobreposicoes(silent = true)
                onResult(syncMsg)
            } catch (e: Exception) {
                _uiState.update { it.copy(isSavingGeometry = false) }
                onResult("Erro ao salvar geometria: ${e.message ?: "desconhecido"}")
            }
        }
    }

    fun verificarSobreposicoes(silent: Boolean = false, onResult: ((String) -> Unit)? = null) {
        val bemId = _uiState.value.selectedImovel?.bemId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(sobreposicoesLoading = true, sobreposicoesError = null) }
            try {
                val overlaps = apiClient.listSobreposicoesImovel(bemId)
                _uiState.update {
                    it.copy(
                        sobreposicoes = overlaps,
                        sobreposicoesLoading = false,
                        sobreposicoesChecked = true,
                        sobreposicoesError = null
                    )
                }
                if (!silent) {
                    onResult?.invoke(
                        if (overlaps.isEmpty()) "Nenhuma sobreposição espacial detectada pelo PostGIS."
                        else "Atenção: ${overlaps.size} sobreposição(ões) espacial(is) encontrada(s)!"
                    )
                }
            } catch (e: ApiException) {
                _uiState.update {
                    it.copy(
                        sobreposicoesLoading = false,
                        sobreposicoesChecked = false,
                        sobreposicoesError = if (silent) null else e.message
                    )
                }
                if (!silent) onResult?.invoke("Erro ao verificar sobreposições: ${e.message}")
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        sobreposicoesLoading = false,
                        sobreposicoesChecked = false,
                        sobreposicoesError = if (silent) null else "Indisponível offline (requer consulta PostGIS)."
                    )
                }
                if (!silent) onResult?.invoke("Verificação de sobreposição requer conexão com o servidor.")
            }
        }
    }

    fun registrarFotoVistoria(
        media: CapturedMediaFile,
        observacao: String,
        onResult: (String) -> Unit
    ) {
        val current = _uiState.value
        val imovel = current.selectedImovel
        if (imovel == null) {
            onResult("Selecione um imóvel para registrar a foto da vistoria.")
            return
        }
        val gpsSuffix = current.surveyorPosition?.let {
            " [GPS: ${GeoValidator.formatCoordinate(it.latitude, 6)}, ${GeoValidator.formatCoordinate(it.longitude, 6)}]"
        }.orEmpty()
        val descricaoFinal = buildString {
            append("Vistoria fundiária")
            append(gpsSuffix)
            if (observacao.isNotBlank()) {
                append(" — ")
                append(observacao.trim())
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingFoto = true) }
            try {
                // 1. Offline-First: salva apenas metadados e caminho local (Zero Base64)
                repository.adicionarAnexoLocal(
                    bemId = imovel.bemId,
                    tipoAnexo = TipoAnexo.FOTO_ADICIONAL,
                    descricao = descricaoFinal,
                    nomeOriginal = media.fileName,
                    contentType = media.contentType,
                    tamanhoBytes = media.sizeBytes,
                    localFilePath = media.localFilePath,
                    sha256 = media.sha256
                )

                // 2. Tenta upload multipart imediato para Silo S3
                var msg = "Foto da vistoria salva localmente (envio ao Silo pendente na Central de Sync)."
                val bytes = fileStorage.readMediaBytes(media.localFilePath)
                if (bytes != null) {
                    try {
                        apiClient.uploadBemAnexo(
                            bemId = imovel.bemId,
                            bytes = bytes,
                            fileName = media.fileName,
                            contentType = media.contentType,
                            tipoAnexo = TipoAnexo.FOTO_ADICIONAL.apiValue,
                            descricao = descricaoFinal
                        )
                        // Remove o pendente local duplicado e sincroniza lista oficial preservando o cache local
                        val locais = repository.listarAnexosPorPatrimonio(imovel.bemId)
                        locais.filter {
                            it.mediaSyncStatus == MediaSyncStatus.PENDING_UPLOAD &&
                                it.localFilePath == media.localFilePath
                        }.forEach { repository.deletarAnexoLocal(it.id) }

                        val remotos = apiClient.listBemAnexos(imovel.bemId).map { dto ->
                            BemAnexo(
                                id = dto.id,
                                remoteId = dto.id,
                                bemId = dto.bemId,
                                tipoAnexo = dto.tipoAnexo,
                                descricao = dto.descricao,
                                nomeOriginal = dto.nomeOriginal,
                                contentType = dto.contentType,
                                tamanhoBytes = dto.tamanhoBytes,
                                localFilePath = if (dto.sha256 == media.sha256) media.localFilePath else null,
                                remoteObjectKey = dto.objectKey,
                                sha256 = dto.sha256,
                                mediaSyncStatus = MediaSyncStatus.SYNCED,
                                uploadedBy = dto.uploadedBy,
                                uploadedAt = dto.uploadedAt,
                                version = dto.version
                            )
                        }
                        repository.salvarAnexosRemotos(imovel.bemId, remotos)
                        msg = "Foto georreferenciada da vistoria enviada ao Silo S3!"
                    } catch (_: Exception) {
                        // Mantém PENDING_UPLOAD no SQLite
                    }
                }

                carregarAnexosVistoria(imovel.bemId)
                _uiState.update { it.copy(isUploadingFoto = false) }
                onResult(msg)
            } catch (e: Exception) {
                _uiState.update { it.copy(isUploadingFoto = false) }
                onResult("Erro ao registrar foto da vistoria: ${e.message ?: "desconhecido"}")
            }
        }
    }

    private fun carregarAnexosVistoria(bemId: String) {
        viewModelScope.launch {
            val locais = repository.listarAnexosPorPatrimonio(bemId)
            _uiState.update { it.copy(anexosVistoria = locais) }
        }
    }

    companion object {
        fun formatAreaM2(area: Double?): String {
            if (area == null || area <= 0.0) return "—"
            val rounded = kotlin.math.round(area * 100.0) / 100.0
            return if (rounded >= 10_000.0) {
                val ha = kotlin.math.round((rounded / 10_000.0) * 100.0) / 100.0
                "$rounded m² ($ha ha)"
            } else {
                "$rounded m²"
            }
        }
    }
}
