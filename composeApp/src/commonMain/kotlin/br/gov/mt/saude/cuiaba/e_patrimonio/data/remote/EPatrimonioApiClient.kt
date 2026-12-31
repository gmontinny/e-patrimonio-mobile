package br.gov.mt.saude.cuiaba.e_patrimonio.data.remote

import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.ServerConfigRepository
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.SecureTokenStorage
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.generateCorrelationId
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.readRawBytes
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.KSerializer

data class DownloadedMedia(
    val bytes: ByteArray,
    val contentType: String,
    val sha256Header: String? = null,
    val eTag: String? = null
)

/**
 * Cliente REST oficial para a API v1 do backend Spring Boot 4.x (`/api/v1/...`).
 * - Autenticação JWT com `Authorization: Bearer` e rotação automática de `refreshToken` protegida por `Mutex`.
 * - Propagação de `X-Correlation-Id` para rastreabilidade distribuída (MDC / `sync_queue`).
 * - Suporte a paginação HATEOAS (`PagedModel`), mídia binária/multipart no Silo (`pgsty/silo`) e RFC 9457 (`ProblemDetail`).
 */
class EPatrimonioApiClient(
    private val httpClient: HttpClient,
    private val serverConfigRepository: ServerConfigRepository,
    private val tokenStorage: SecureTokenStorage
) {
    private val refreshMutex = Mutex()
    private val json = HalCollectionParser.json

    private fun endpoint(path: String): String =
        "${serverConfigRepository.getCurrentBaseUrl()}${path.trimStart('/')}"

    // ===================== AUTH =====================

    suspend fun login(cpf: String, password: String, correlationId: String = generateCorrelationId()): TokenResponseDto {
        val response = httpClient.post(endpoint("auth/login")) {
            header(HEADER_CORRELATION_ID, correlationId)
            contentType(ContentType.Application.Json)
            setBody(LoginRequestDto(cpf = cpf, password = password))
        }
        val bodyText = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw buildApiException(response, bodyText, correlationId)
        }
        val tokens = json.decodeFromString(TokenResponseDto.serializer(), bodyText)
        tokenStorage.saveTokens(tokens.accessToken, tokens.refreshToken)
        return tokens
    }

    suspend fun forgotPassword(cpf: String, correlationId: String = generateCorrelationId()): String {
        val response = httpClient.post(endpoint("auth/forgot-password")) {
            header(HEADER_CORRELATION_ID, correlationId)
            contentType(ContentType.Application.Json)
            setBody(ForgotPasswordRequestDto(cpf = cpf))
        }
        val bodyText = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw buildApiException(response, bodyText, correlationId)
        }
        val parsed = runCatching {
            json.decodeFromString(ForgotPasswordResponseDto.serializer(), bodyText)
        }.getOrNull()
        return parsed?.message?.takeIf { it.isNotBlank() }
            ?: "Se o CPF estiver cadastrado, as instruções de redefinição foram enviadas ao e-mail institucional."
    }

    suspend fun resetPassword(
        token: String,
        newPassword: String,
        correlationId: String = generateCorrelationId()
    ) {
        val response = httpClient.post(endpoint("auth/reset-password")) {
            header(HEADER_CORRELATION_ID, correlationId)
            contentType(ContentType.Application.Json)
            setBody(ResetPasswordRequestDto(token = token, newPassword = newPassword))
        }
        if (!response.status.isSuccess()) {
            throw buildApiException(response, response.bodyAsText(), correlationId)
        }
    }

    suspend fun logout() {
        val refresh = tokenStorage.getRefreshToken()
        if (!refresh.isNullOrBlank()) {
            runCatching {
                httpClient.post(endpoint("auth/logout")) {
                    header(HEADER_CORRELATION_ID, generateCorrelationId())
                    contentType(ContentType.Application.Json)
                    setBody(RefreshRequestDto(refreshToken = refresh))
                }
            }
        }
        tokenStorage.clearTokens()
    }

    fun hasValidSessionTokens(): Boolean =
        !tokenStorage.getAccessToken().isNullOrBlank() && !tokenStorage.getRefreshToken().isNullOrBlank()

    // ===================== ACCOUNTS & RBAC =====================

    suspend fun getAccount(userId: String): AccountResponseDto =
        executeSingle(AccountResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("accounts/${userId.encodeURLPathPart()}")) { withAuth(corrId) }
        }

    suspend fun listAccounts(): List<AccountResponseDto> =
        executeHalList(AccountResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("accounts")) { withAuth(corrId) }
        }

    suspend fun getPermissoes(userId: String): List<PermissaoResponseDto> =
        executeHalList(PermissaoResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("accounts/${userId.encodeURLPathPart()}/permissoes")) { withAuth(corrId) }
        }

    suspend fun uploadAccountImagem(
        userId: String,
        bytes: ByteArray,
        fileName: String,
        contentType: String,
        correlationId: String = generateCorrelationId()
    ): AccountResponseDto = executeSingle(AccountResponseDto.serializer(), correlationId) { corrId ->
        httpClient.put(endpoint("accounts/${userId.encodeURLPathPart()}/imagem")) {
            withAuth(corrId)
            setBody(buildMultipartFileBody(bytes, fileName, contentType))
        }
    }

    suspend fun downloadAccountImagem(
        userId: String,
        correlationId: String = generateCorrelationId()
    ): DownloadedMedia? = executeDownload(correlationId) { corrId ->
        httpClient.get(endpoint("accounts/${userId.encodeURLPathPart()}/imagem")) {
            withAuth(corrId, accept = "image/*, application/octet-stream")
        }
    }

    // ===================== ORGANIZACAO (ENTES & UGs) =====================

    suspend fun listEntes(): List<EnteResponseDto> =
        executeHalList(EnteResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("patrimonio/entes")) { withAuth(corrId) }
        }

    suspend fun listUnidadesGestoras(enteId: Long): List<UnidadeGestoraResponseDto> =
        executeHalList(UnidadeGestoraResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("patrimonio/entes/$enteId/unidades-gestoras")) { withAuth(corrId) }
        }

    // ===================== CATALOGO =====================

    suspend fun listSecretarias(unidadeGestoraId: Long? = null): List<SecretariaResponseDto> =
        executeHalList(SecretariaResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("catalogo/secretarias")) {
                withAuth(corrId)
                if (unidadeGestoraId != null) {
                    parameter("unidadeGestoraId", unidadeGestoraId)
                }
            }
        }

    suspend fun listSetores(): List<SetorResponseDto> =
        executeHalList(SetorResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("catalogo/setores")) { withAuth(corrId) }
        }

    suspend fun listLocais(): List<LocalResponseDto> =
        executeHalList(LocalResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("catalogo/locais")) { withAuth(corrId) }
        }

    suspend fun patchLocalCoordenada(
        localId: Long,
        latitude: Double,
        longitude: Double,
        version: Long,
        correlationId: String = generateCorrelationId()
    ): LocalResponseDto = executeSingle(LocalResponseDto.serializer(), correlationId) { corrId ->
        httpClient.patch(endpoint("catalogo/locais/$localId/coordenada")) {
            withAuth(corrId)
            contentType(ContentType.Application.Json)
            setBody(PatchCoordenadaRequestDto(latitude, longitude, version))
        }
    }

    suspend fun listGrupos(): List<GrupoResponseDto> =
        executeHalList(GrupoResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("catalogo/grupos")) { withAuth(corrId) }
        }

    suspend fun createGrupo(
        descricao: String,
        correlationId: String = generateCorrelationId()
    ): GrupoResponseDto = executeSingle(GrupoResponseDto.serializer(), correlationId) { corrId ->
        httpClient.post(endpoint("catalogo/grupos")) {
            withAuth(corrId)
            contentType(ContentType.Application.Json)
            setBody(DescricaoRequestDto(descricao))
        }
    }

    suspend fun updateGrupo(
        id: Long,
        descricao: String,
        version: Long,
        correlationId: String = generateCorrelationId()
    ): GrupoResponseDto = executeSingle(GrupoResponseDto.serializer(), correlationId) { corrId ->
        httpClient.put(endpoint("catalogo/grupos/$id")) {
            withAuth(corrId)
            contentType(ContentType.Application.Json)
            setBody(UpdateDescricaoRequestDto(descricao, version))
        }
    }

    suspend fun listSubgrupos(): List<SubgrupoResponseDto> =
        executeHalList(SubgrupoResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("catalogo/subgrupos")) { withAuth(corrId) }
        }

    suspend fun createSubgrupo(
        descricao: String,
        grupoId: Long,
        correlationId: String = generateCorrelationId()
    ): SubgrupoResponseDto = executeSingle(SubgrupoResponseDto.serializer(), correlationId) { corrId ->
        httpClient.post(endpoint("catalogo/subgrupos")) {
            withAuth(corrId)
            contentType(ContentType.Application.Json)
            setBody(CreateSubgrupoRequestDto(descricao, grupoId))
        }
    }

    suspend fun updateSubgrupo(
        id: Long,
        descricao: String,
        version: Long,
        correlationId: String = generateCorrelationId()
    ): SubgrupoResponseDto = executeSingle(SubgrupoResponseDto.serializer(), correlationId) { corrId ->
        httpClient.put(endpoint("catalogo/subgrupos/$id")) {
            withAuth(corrId)
            contentType(ContentType.Application.Json)
            setBody(UpdateDescricaoRequestDto(descricao, version))
        }
    }

    suspend fun listMateriais(): List<MaterialResponseDto> =
        executeHalList(MaterialResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("catalogo/materiais")) { withAuth(corrId) }
        }

    suspend fun createMaterial(
        descricao: String,
        subgrupoId: Long,
        correlationId: String = generateCorrelationId()
    ): MaterialResponseDto = executeSingle(MaterialResponseDto.serializer(), correlationId) { corrId ->
        httpClient.post(endpoint("catalogo/materiais")) {
            withAuth(corrId)
            contentType(ContentType.Application.Json)
            setBody(CreateMaterialRequestDto(descricao, subgrupoId))
        }
    }

    suspend fun updateMaterial(
        id: Long,
        descricao: String,
        version: Long,
        correlationId: String = generateCorrelationId()
    ): MaterialResponseDto = executeSingle(MaterialResponseDto.serializer(), correlationId) { corrId ->
        httpClient.put(endpoint("catalogo/materiais/$id")) {
            withAuth(corrId)
            contentType(ContentType.Application.Json)
            setBody(UpdateDescricaoRequestDto(descricao, version))
        }
    }

    suspend fun listMarcas(): List<MarcaResponseDto> =
        executeHalList(MarcaResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("catalogo/marcas")) { withAuth(corrId) }
        }

    suspend fun createMarca(
        descricao: String,
        correlationId: String = generateCorrelationId()
    ): MarcaResponseDto = executeSingle(MarcaResponseDto.serializer(), correlationId) { corrId ->
        httpClient.post(endpoint("catalogo/marcas")) {
            withAuth(corrId)
            contentType(ContentType.Application.Json)
            setBody(DescricaoRequestDto(descricao))
        }
    }

    suspend fun updateMarca(
        id: Long,
        descricao: String,
        version: Long,
        correlationId: String = generateCorrelationId()
    ): MarcaResponseDto = executeSingle(MarcaResponseDto.serializer(), correlationId) { corrId ->
        httpClient.put(endpoint("catalogo/marcas/$id")) {
            withAuth(corrId)
            contentType(ContentType.Application.Json)
            setBody(UpdateDescricaoRequestDto(descricao, version))
        }
    }

    suspend fun listModelos(): List<ModeloResponseDto> =
        executeHalList(ModeloResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("catalogo/modelos")) { withAuth(corrId) }
        }

    suspend fun createModelo(
        descricao: String,
        marcaId: Long,
        correlationId: String = generateCorrelationId()
    ): ModeloResponseDto = executeSingle(ModeloResponseDto.serializer(), correlationId) { corrId ->
        httpClient.post(endpoint("catalogo/modelos")) {
            withAuth(corrId)
            contentType(ContentType.Application.Json)
            setBody(CreateModeloRequestDto(descricao, marcaId))
        }
    }

    suspend fun updateModelo(
        id: Long,
        descricao: String,
        version: Long,
        correlationId: String = generateCorrelationId()
    ): ModeloResponseDto = executeSingle(ModeloResponseDto.serializer(), correlationId) { corrId ->
        httpClient.put(endpoint("catalogo/modelos/$id")) {
            withAuth(corrId)
            contentType(ContentType.Application.Json)
            setBody(UpdateDescricaoRequestDto(descricao, version))
        }
    }

    suspend fun listFornecedores(): List<FornecedorResponseDto> =
        executeHalList(FornecedorResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("catalogo/fornecedores")) { withAuth(corrId) }
        }

    // ===================== PATRIMONIO (BENS - PAGINADO PagedModel) =====================

    suspend fun listBensPage(
        page: Int = 0,
        size: Int = DEFAULT_SYNC_PAGE_SIZE,
        correlationId: String = generateCorrelationId()
    ): HalPagedResult<BemResponseDto> = executeHalPaged(BemResponseDto.serializer(), correlationId) { corrId ->
        httpClient.get(endpoint("patrimonio/bens")) {
            withAuth(corrId)
            parameter("page", page)
            parameter("size", size.coerceIn(1, MAX_PAGE_SIZE))
        }
    }

    suspend fun listBens(pageSize: Int = DEFAULT_SYNC_PAGE_SIZE): List<BemResponseDto> =
        fetchAllPages(pageSize) { page, size -> listBensPage(page, size) }

    suspend fun getBem(id: String): BemResponseDto =
        executeSingle(BemResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("patrimonio/bens/${id.encodeURLPathPart()}")) { withAuth(corrId) }
        }

    suspend fun createBem(
        request: CreateBemRequestDto,
        correlationId: String = generateCorrelationId()
    ): BemResponseDto = executeSingle(BemResponseDto.serializer(), correlationId) { corrId ->
        httpClient.post(endpoint("patrimonio/bens")) {
            withAuth(corrId)
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    suspend fun updateBem(
        id: String,
        request: UpdateBemRequestDto,
        correlationId: String = generateCorrelationId()
    ): BemResponseDto = executeSingle(BemResponseDto.serializer(), correlationId) { corrId ->
        httpClient.put(endpoint("patrimonio/bens/${id.encodeURLPathPart()}")) {
            withAuth(corrId)
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    // ===================== MIDIA & ANEXOS DO BEM (SILO S3) =====================

    suspend fun uploadBemImagem(
        bemId: String,
        bytes: ByteArray,
        fileName: String,
        contentType: String,
        correlationId: String = generateCorrelationId()
    ): BemResponseDto = executeSingle(BemResponseDto.serializer(), correlationId) { corrId ->
        httpClient.put(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/imagem")) {
            withAuth(corrId)
            setBody(buildMultipartFileBody(bytes, fileName, contentType))
        }
    }

    suspend fun downloadBemImagem(
        bemId: String,
        correlationId: String = generateCorrelationId()
    ): DownloadedMedia? = executeDownload(correlationId) { corrId ->
        httpClient.get(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/imagem")) {
            withAuth(corrId, accept = "image/*, application/octet-stream")
        }
    }

    suspend fun deleteBemImagem(
        bemId: String,
        correlationId: String = generateCorrelationId()
    ) {
        val response = executeWithAutoRefresh {
            httpClient.delete(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/imagem")) {
                withAuth(correlationId)
            }
        }
        if (!response.status.isSuccess() && response.status.value != 404) {
            throw buildApiException(response, response.bodyAsText(), correlationId)
        }
    }

    suspend fun listBemAnexos(bemId: String): List<AnexoResponseDto> =
        executeHalList(AnexoResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/anexos")) {
                withAuth(corrId)
            }
        }

    suspend fun uploadBemAnexo(
        bemId: String,
        bytes: ByteArray,
        fileName: String,
        contentType: String,
        tipoAnexo: String,
        descricao: String? = null,
        correlationId: String = generateCorrelationId()
    ): AnexoResponseDto = executeSingle(AnexoResponseDto.serializer(), correlationId) { corrId ->
        httpClient.post(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/anexos")) {
            withAuth(corrId)
            parameter("tipoAnexo", tipoAnexo)
            if (!descricao.isNullOrBlank()) {
                parameter("descricao", descricao.trim())
            }
            setBody(buildMultipartFileBody(bytes, fileName, contentType))
        }
    }

    suspend fun downloadBemAnexo(
        bemId: String,
        anexoId: Long,
        correlationId: String = generateCorrelationId()
    ): DownloadedMedia? = executeDownload(correlationId) { corrId ->
        httpClient.get(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/anexos/$anexoId/download")) {
            withAuth(corrId, accept = "application/pdf, image/*, application/octet-stream")
            parameter("download", false)
        }
    }

    suspend fun deleteBemAnexo(
        bemId: String,
        anexoId: Long,
        version: Long,
        correlationId: String = generateCorrelationId()
    ) {
        val response = executeWithAutoRefresh {
            httpClient.delete(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/anexos/$anexoId")) {
                withAuth(correlationId)
                parameter("version", version)
            }
        }
        if (!response.status.isSuccess()) {
            throw buildApiException(response, response.bodyAsText(), correlationId)
        }
    }

    // ===================== AJUSTES CONTABEIS (REAVALIACAO & IMPAIRMENT NBC TSP 07) =====================

    suspend fun listAjustesValor(bemId: String): List<AjusteValorContabilResponseDto> =
        executeHalList(AjusteValorContabilResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/ajustes-valor")) {
                withAuth(corrId)
            }
        }

    // ===================== BENS IMOVEIS (POSTGIS MULTIPOLYGON) =====================

    suspend fun listImoveisPage(
        page: Int = 0,
        size: Int = DEFAULT_SYNC_PAGE_SIZE,
        busca: String? = null,
        tipoImovel: String? = null,
        situacaoFundiaria: String? = null,
        correlationId: String = generateCorrelationId()
    ): HalPagedResult<ImovelResponseDto> = executeHalPaged(ImovelResponseDto.serializer(), correlationId) { corrId ->
        httpClient.get(endpoint("patrimonio/imoveis")) {
            withAuth(corrId)
            parameter("page", page)
            parameter("size", size.coerceIn(1, MAX_PAGE_SIZE))
            if (!busca.isNullOrBlank()) parameter("busca", busca.trim())
            if (!tipoImovel.isNullOrBlank()) parameter("tipoImovel", tipoImovel.trim())
            if (!situacaoFundiaria.isNullOrBlank()) parameter("situacaoFundiaria", situacaoFundiaria.trim())
        }
    }

    suspend fun listAllImoveis(pageSize: Int = DEFAULT_SYNC_PAGE_SIZE): List<ImovelResponseDto> =
        fetchAllPages(pageSize) { page, size -> listImoveisPage(page, size) }

    suspend fun getImoveisGeoJson(correlationId: String = generateCorrelationId()): String {
        val response = executeWithAutoRefresh {
            httpClient.get(endpoint("patrimonio/imoveis/geojson")) { withAuth(correlationId) }
        }
        val bodyText = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw buildApiException(response, bodyText, correlationId)
        }
        return bodyText
    }

    suspend fun getImovel(bemId: String): ImovelResponseDto =
        executeSingle(ImovelResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("patrimonio/imoveis/${bemId.encodeURLPathPart()}")) { withAuth(corrId) }
        }

    suspend fun atualizarGeometriaImovel(
        bemId: String,
        geoJsonGeometry: String,
        correlationId: String = generateCorrelationId()
    ): ImovelResponseDto = executeSingle(ImovelResponseDto.serializer(), correlationId) { corrId ->
        httpClient.put(endpoint("patrimonio/imoveis/${bemId.encodeURLPathPart()}/geometria")) {
            withAuth(corrId)
            contentType(ContentType.Application.Json)
            setBody(geoJsonGeometry)
        }
    }

    suspend fun listSobreposicoesImovel(bemId: String): List<SobreposicaoImovelResponseDto> =
        executeHalList(SobreposicaoImovelResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("patrimonio/imoveis/${bemId.encodeURLPathPart()}/sobreposicoes")) {
                withAuth(corrId)
            }
        }

    // ===================== TRANSFERENCIAS =====================

    suspend fun listTransferencias(bemId: String): List<TransferenciaResponseDto> =
        executeHalList(TransferenciaResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/transferencias")) {
                withAuth(corrId)
            }
        }

    suspend fun createTransferencia(
        bemId: String,
        request: CreateTransferenciaRequestDto,
        correlationId: String = generateCorrelationId()
    ): TransferenciaResponseDto = executeSingle(TransferenciaResponseDto.serializer(), correlationId) { corrId ->
        httpClient.post(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/transferencias")) {
            withAuth(corrId)
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    suspend fun receberTransferencia(
        bemId: String,
        transferenciaId: Long,
        version: Long,
        correlationId: String = generateCorrelationId()
    ): TransferenciaResponseDto = executeSingle(TransferenciaResponseDto.serializer(), correlationId) { corrId ->
        httpClient.patch(
            endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/transferencias/$transferenciaId/receber")
        ) {
            withAuth(corrId)
            parameter("version", version)
        }
    }

    suspend fun recusarTransferencia(
        bemId: String,
        transferenciaId: Long,
        version: Long,
        correlationId: String = generateCorrelationId()
    ): TransferenciaResponseDto = executeSingle(TransferenciaResponseDto.serializer(), correlationId) { corrId ->
        httpClient.patch(
            endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/transferencias/$transferenciaId/recusar")
        ) {
            withAuth(corrId)
            parameter("version", version)
        }
    }

    // ===================== BAIXAS =====================

    suspend fun getBaixa(bemId: String, correlationId: String = generateCorrelationId()): BaixaResponseDto? {
        val response = executeWithAutoRefresh {
            httpClient.get(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/baixa")) {
                withAuth(correlationId)
            }
        }
        if (response.status.value == 404) return null
        val text = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw buildApiException(response, text, correlationId)
        }
        return json.decodeFromString(BaixaResponseDto.serializer(), text)
    }

    suspend fun createBaixa(
        bemId: String,
        request: CreateBaixaRequestDto,
        correlationId: String = generateCorrelationId()
    ): BaixaResponseDto = executeSingle(BaixaResponseDto.serializer(), correlationId) { corrId ->
        httpClient.post(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/baixa")) {
            withAuth(corrId)
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    // ===================== TERMOS DE RESPONSABILIDADE =====================

    suspend fun listTermos(bemId: String): List<TermoResponsabilidadeResponseDto> =
        executeHalList(TermoResponsabilidadeResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/termos")) { withAuth(corrId) }
        }

    suspend fun emitirTermo(
        bemId: String,
        request: EmitirTermoRequestDto,
        correlationId: String = generateCorrelationId()
    ): TermoResponsabilidadeResponseDto = executeSingle(TermoResponsabilidadeResponseDto.serializer(), correlationId) { corrId ->
        httpClient.post(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/termos")) {
            withAuth(corrId)
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    suspend fun encerrarTermoVigente(
        bemId: String,
        request: EncerrarTermoRequestDto,
        correlationId: String = generateCorrelationId()
    ): TermoResponsabilidadeResponseDto = executeSingle(TermoResponsabilidadeResponseDto.serializer(), correlationId) { corrId ->
        httpClient.patch(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/termos/vigente/encerrar")) {
            withAuth(corrId)
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    // ===================== DEPRECIACAO =====================

    suspend fun getParametrosDepreciacao(
        bemId: String,
        correlationId: String = generateCorrelationId()
    ): ParametrosDepreciacaoResponseDto? {
        val response = executeWithAutoRefresh {
            httpClient.get(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/depreciacao/parametros")) {
                withAuth(correlationId)
            }
        }
        if (response.status.value == 404) return null
        val text = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw buildApiException(response, text, correlationId)
        }
        return json.decodeFromString(ParametrosDepreciacaoResponseDto.serializer(), text)
    }

    suspend fun getHistoricoDepreciacao(bemId: String): List<LancamentoDepreciacaoResponseDto> =
        executeHalList(LancamentoDepreciacaoResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/depreciacao/historico")) {
                withAuth(corrId)
            }
        }

    suspend fun getSimulacaoDepreciacao(bemId: String): List<LancamentoDepreciacaoResponseDto> =
        executeHalList(LancamentoDepreciacaoResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/depreciacao/simulacao")) {
                withAuth(corrId)
            }
        }

    // ===================== INVENTARIO ANUAL =====================

    suspend fun createInventario(
        request: CreateInventarioRequestDto,
        correlationId: String = generateCorrelationId()
    ): InventarioResponseDto = executeSingle(InventarioResponseDto.serializer(), correlationId) { corrId ->
        httpClient.post(endpoint("patrimonio/inventarios")) {
            withAuth(corrId)
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    suspend fun getInventario(inventarioId: Long): InventarioResponseDto =
        executeSingle(InventarioResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("patrimonio/inventarios/$inventarioId")) { withAuth(corrId) }
        }

    suspend fun iniciarInventario(
        inventarioId: Long,
        version: Long,
        correlationId: String = generateCorrelationId()
    ): InventarioResponseDto = executeSingle(InventarioResponseDto.serializer(), correlationId) { corrId ->
        httpClient.patch(endpoint("patrimonio/inventarios/$inventarioId/iniciar")) {
            withAuth(corrId)
            parameter("version", version)
        }
    }

    suspend fun encerrarInventario(
        inventarioId: Long,
        request: EncerrarInventarioRequestDto,
        correlationId: String = generateCorrelationId()
    ): InventarioResponseDto = executeSingle(InventarioResponseDto.serializer(), correlationId) { corrId ->
        httpClient.patch(endpoint("patrimonio/inventarios/$inventarioId/encerrar")) {
            withAuth(corrId)
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    suspend fun listInventarioItens(inventarioId: Long): List<InventarioItemResponseDto> =
        executeHalList(InventarioItemResponseDto.serializer()) { corrId ->
            httpClient.get(endpoint("patrimonio/inventarios/$inventarioId/itens")) { withAuth(corrId) }
        }

    suspend fun registrarInventarioItem(
        inventarioId: Long,
        request: RegistrarItemInventarioRequestDto,
        correlationId: String = generateCorrelationId()
    ): InventarioItemResponseDto = executeSingle(InventarioItemResponseDto.serializer(), correlationId) { corrId ->
        httpClient.post(endpoint("patrimonio/inventarios/$inventarioId/itens")) {
            withAuth(corrId)
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    suspend fun deleteCatalogItem(
        resourcePath: String,
        id: Long,
        version: Long,
        correlationId: String = generateCorrelationId()
    ) {
        val response = executeWithAutoRefresh {
            httpClient.delete(endpoint("catalogo/$resourcePath/$id")) {
                withAuth(correlationId)
                parameter("version", version)
            }
        }
        if (!response.status.isSuccess()) {
            throw buildApiException(response, response.bodyAsText(), correlationId)
        }
    }

    // ===================== EXECUCAO INTERNA + AUTO-REFRESH JWT =====================

    private fun HttpRequestBuilder.withAuth(
        correlationId: String,
        accept: String = "application/hal+json, application/json"
    ) {
        val token = tokenStorage.getAccessToken()
        if (!token.isNullOrBlank()) {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        header(HttpHeaders.Accept, accept)
        header(HEADER_CORRELATION_ID, correlationId)
    }

    private fun buildMultipartFileBody(
        bytes: ByteArray,
        fileName: String,
        contentType: String
    ): MultiPartFormDataContent = MultiPartFormDataContent(
        formData {
            append(
                key = "file",
                value = bytes,
                headers = Headers.build {
                    append(HttpHeaders.ContentType, contentType)
                    append(HttpHeaders.ContentDisposition, "filename=\"${fileName.replace("\"", "_")}\"")
                }
            )
        }
    )

    private fun buildApiException(
        response: HttpResponse,
        bodyText: String,
        sentCorrelationId: String
    ): ApiException {
        val serverCorrId = response.headers[HEADER_CORRELATION_ID]?.takeIf { it.isNotBlank() }
            ?: sentCorrelationId
        return ApiException.fromResponse(
            httpStatus = response.status.value,
            rawBody = bodyText,
            correlationId = serverCorrId
        )
    }

    private suspend fun executeWithAutoRefresh(
        request: suspend () -> HttpResponse
    ): HttpResponse {
        val tokenBefore = tokenStorage.getAccessToken()
        val firstResponse = request()
        if (firstResponse.status.value != 401) {
            return firstResponse
        }

        val refreshed = tryRefreshTokens(tokenBefore)
        if (!refreshed) {
            return firstResponse
        }
        return request()
    }

    private suspend fun tryRefreshTokens(failedAccessToken: String?): Boolean = refreshMutex.withLock {
        val currentAccess = tokenStorage.getAccessToken()
        if (!currentAccess.isNullOrBlank() && currentAccess != failedAccessToken) {
            return true
        }
        val currentRefresh = tokenStorage.getRefreshToken() ?: return false
        val response = runCatching {
            httpClient.post(endpoint("auth/refresh")) {
                header(HEADER_CORRELATION_ID, generateCorrelationId())
                contentType(ContentType.Application.Json)
                setBody(RefreshRequestDto(refreshToken = currentRefresh))
            }
        }.getOrNull() ?: return false

        if (!response.status.isSuccess()) {
            tokenStorage.clearTokens()
            return false
        }

        val newTokens = runCatching {
            json.decodeFromString(TokenResponseDto.serializer(), response.bodyAsText())
        }.getOrNull() ?: return false

        tokenStorage.saveTokens(newTokens.accessToken, newTokens.refreshToken)
        return true
    }

    private suspend fun <T> executeSingle(
        deserializer: KSerializer<T>,
        correlationId: String = generateCorrelationId(),
        request: suspend (String) -> HttpResponse
    ): T {
        val response = executeWithAutoRefresh { request(correlationId) }
        val bodyText = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw buildApiException(response, bodyText, correlationId)
        }
        return json.decodeFromString(deserializer, bodyText)
    }

    private suspend fun <T> executeHalList(
        itemSerializer: KSerializer<T>,
        correlationId: String = generateCorrelationId(),
        request: suspend (String) -> HttpResponse
    ): List<T> {
        val response = executeWithAutoRefresh { request(correlationId) }
        val bodyText = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw buildApiException(response, bodyText, correlationId)
        }
        return HalCollectionParser.parseList(bodyText, itemSerializer)
    }

    private suspend fun <T> executeHalPaged(
        itemSerializer: KSerializer<T>,
        correlationId: String = generateCorrelationId(),
        request: suspend (String) -> HttpResponse
    ): HalPagedResult<T> {
        val response = executeWithAutoRefresh { request(correlationId) }
        val bodyText = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw buildApiException(response, bodyText, correlationId)
        }
        return HalCollectionParser.parsePagedList(bodyText, itemSerializer)
    }

    private suspend fun <T> fetchAllPages(
        pageSize: Int = DEFAULT_SYNC_PAGE_SIZE,
        fetchPage: suspend (page: Int, size: Int) -> HalPagedResult<T>
    ): List<T> {
        val accumulated = mutableListOf<T>()
        var page = 0
        val safeSize = pageSize.coerceIn(1, MAX_PAGE_SIZE)
        while (page < MAX_AUTO_PAGES) {
            val result = fetchPage(page, safeSize)
            accumulated.addAll(result.items)
            if (!result.hasNext || result.items.isEmpty()) break
            page++
        }
        return accumulated
    }

    private suspend fun executeDownload(
        correlationId: String = generateCorrelationId(),
        request: suspend (String) -> HttpResponse
    ): DownloadedMedia? {
        val response = executeWithAutoRefresh { request(correlationId) }
        if (response.status.value == 404) return null
        if (!response.status.isSuccess()) {
            throw buildApiException(response, response.bodyAsText(), correlationId)
        }
        val bytes = response.readRawBytes()
        if (bytes.isEmpty()) return null
        return DownloadedMedia(
            bytes = bytes,
            contentType = response.headers[HttpHeaders.ContentType] ?: "application/octet-stream",
            sha256Header = response.headers["X-File-SHA256"],
            eTag = response.headers[HttpHeaders.ETag]
        )
    }

    companion object {
        const val HEADER_CORRELATION_ID = "X-Correlation-Id"
        const val DEFAULT_SYNC_PAGE_SIZE = 100
        const val MAX_PAGE_SIZE = 200
        private const val MAX_AUTO_PAGES = 250
    }
}
