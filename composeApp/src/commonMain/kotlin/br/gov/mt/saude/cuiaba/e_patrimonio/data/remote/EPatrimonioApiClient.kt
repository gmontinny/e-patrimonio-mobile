package br.gov.mt.saude.cuiaba.e_patrimonio.data.remote

import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.ServerConfigRepository
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.SecureTokenStorage
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.KSerializer
import kotlinx.serialization.serializer

/**
 * Cliente REST oficial para a API v1 do backend Spring Boot 4.x (`/api/v1/...`).
 * - Autenticação JWT com `Authorization: Bearer` e rotação automática de `refreshToken` protegida por `Mutex`.
 * - Suporte transparente a coleções Spring HATEOAS HAL (`_embedded`) e erros RFC 9457 (`ProblemDetail`).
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

    suspend fun login(cpf: String, password: String): TokenResponseDto {
        val response = httpClient.post(endpoint("auth/login")) {
            contentType(ContentType.Application.Json)
            setBody(LoginRequestDto(cpf = cpf, password = password))
        }
        val bodyText = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw ApiException.fromResponse(response.status.value, bodyText)
        }
        val tokens = json.decodeFromString(TokenResponseDto.serializer(), bodyText)
        tokenStorage.saveTokens(tokens.accessToken, tokens.refreshToken)
        return tokens
    }

    suspend fun logout() {
        val refresh = tokenStorage.getRefreshToken()
        if (!refresh.isNullOrBlank()) {
            runCatching {
                httpClient.post(endpoint("auth/logout")) {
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
        executeSingle(AccountResponseDto.serializer()) {
            httpClient.get(endpoint("accounts/${userId.encodeURLPathPart()}")) { withAuth() }
        }

    suspend fun listAccounts(): List<AccountResponseDto> =
        executeHalList(AccountResponseDto.serializer()) {
            httpClient.get(endpoint("accounts")) { withAuth() }
        }

    suspend fun getPermissoes(userId: String): List<PermissaoResponseDto> =
        executeHalList(PermissaoResponseDto.serializer()) {
            httpClient.get(endpoint("accounts/${userId.encodeURLPathPart()}/permissoes")) { withAuth() }
        }

    // ===================== ORGANIZACAO (ENTES & UGs) =====================

    suspend fun listEntes(): List<EnteResponseDto> =
        executeHalList(EnteResponseDto.serializer()) {
            httpClient.get(endpoint("patrimonio/entes")) { withAuth() }
        }

    suspend fun listUnidadesGestoras(enteId: Long): List<UnidadeGestoraResponseDto> =
        executeHalList(UnidadeGestoraResponseDto.serializer()) {
            httpClient.get(endpoint("patrimonio/entes/$enteId/unidades-gestoras")) { withAuth() }
        }

    // ===================== CATALOGO =====================

    suspend fun listSecretarias(): List<SecretariaResponseDto> =
        executeHalList(SecretariaResponseDto.serializer()) {
            httpClient.get(endpoint("catalogo/secretarias")) { withAuth() }
        }

    suspend fun listSetores(): List<SetorResponseDto> =
        executeHalList(SetorResponseDto.serializer()) {
            httpClient.get(endpoint("catalogo/setores")) { withAuth() }
        }

    suspend fun listLocais(): List<LocalResponseDto> =
        executeHalList(LocalResponseDto.serializer()) {
            httpClient.get(endpoint("catalogo/locais")) { withAuth() }
        }

    suspend fun patchLocalCoordenada(
        localId: Long,
        latitude: Double,
        longitude: Double,
        version: Long
    ): LocalResponseDto = executeSingle(LocalResponseDto.serializer()) {
        httpClient.patch(endpoint("catalogo/locais/$localId/coordenada")) {
            withAuth()
            contentType(ContentType.Application.Json)
            setBody(PatchCoordenadaRequestDto(latitude, longitude, version))
        }
    }

    suspend fun listGrupos(): List<GrupoResponseDto> =
        executeHalList(GrupoResponseDto.serializer()) {
            httpClient.get(endpoint("catalogo/grupos")) { withAuth() }
        }

    suspend fun createGrupo(descricao: String): GrupoResponseDto =
        executeSingle(GrupoResponseDto.serializer()) {
            httpClient.post(endpoint("catalogo/grupos")) {
                withAuth()
                contentType(ContentType.Application.Json)
                setBody(DescricaoRequestDto(descricao))
            }
        }

    suspend fun updateGrupo(id: Long, descricao: String, version: Long): GrupoResponseDto =
        executeSingle(GrupoResponseDto.serializer()) {
            httpClient.put(endpoint("catalogo/grupos/$id")) {
                withAuth()
                contentType(ContentType.Application.Json)
                setBody(UpdateDescricaoRequestDto(descricao, version))
            }
        }

    suspend fun listSubgrupos(): List<SubgrupoResponseDto> =
        executeHalList(SubgrupoResponseDto.serializer()) {
            httpClient.get(endpoint("catalogo/subgrupos")) { withAuth() }
        }

    suspend fun createSubgrupo(descricao: String, grupoId: Long): SubgrupoResponseDto =
        executeSingle(SubgrupoResponseDto.serializer()) {
            httpClient.post(endpoint("catalogo/subgrupos")) {
                withAuth()
                contentType(ContentType.Application.Json)
                setBody(CreateSubgrupoRequestDto(descricao, grupoId))
            }
        }

    suspend fun updateSubgrupo(id: Long, descricao: String, version: Long): SubgrupoResponseDto =
        executeSingle(SubgrupoResponseDto.serializer()) {
            httpClient.put(endpoint("catalogo/subgrupos/$id")) {
                withAuth()
                contentType(ContentType.Application.Json)
                setBody(UpdateDescricaoRequestDto(descricao, version))
            }
        }

    suspend fun listMateriais(): List<MaterialResponseDto> =
        executeHalList(MaterialResponseDto.serializer()) {
            httpClient.get(endpoint("catalogo/materiais")) { withAuth() }
        }

    suspend fun createMaterial(descricao: String, subgrupoId: Long): MaterialResponseDto =
        executeSingle(MaterialResponseDto.serializer()) {
            httpClient.post(endpoint("catalogo/materiais")) {
                withAuth()
                contentType(ContentType.Application.Json)
                setBody(CreateMaterialRequestDto(descricao, subgrupoId))
            }
        }

    suspend fun updateMaterial(id: Long, descricao: String, version: Long): MaterialResponseDto =
        executeSingle(MaterialResponseDto.serializer()) {
            httpClient.put(endpoint("catalogo/materiais/$id")) {
                withAuth()
                contentType(ContentType.Application.Json)
                setBody(UpdateDescricaoRequestDto(descricao, version))
            }
        }

    suspend fun listMarcas(): List<MarcaResponseDto> =
        executeHalList(MarcaResponseDto.serializer()) {
            httpClient.get(endpoint("catalogo/marcas")) { withAuth() }
        }

    suspend fun createMarca(descricao: String): MarcaResponseDto =
        executeSingle(MarcaResponseDto.serializer()) {
            httpClient.post(endpoint("catalogo/marcas")) {
                withAuth()
                contentType(ContentType.Application.Json)
                setBody(DescricaoRequestDto(descricao))
            }
        }

    suspend fun updateMarca(id: Long, descricao: String, version: Long): MarcaResponseDto =
        executeSingle(MarcaResponseDto.serializer()) {
            httpClient.put(endpoint("catalogo/marcas/$id")) {
                withAuth()
                contentType(ContentType.Application.Json)
                setBody(UpdateDescricaoRequestDto(descricao, version))
            }
        }

    suspend fun listModelos(): List<ModeloResponseDto> =
        executeHalList(ModeloResponseDto.serializer()) {
            httpClient.get(endpoint("catalogo/modelos")) { withAuth() }
        }

    suspend fun createModelo(descricao: String, marcaId: Long): ModeloResponseDto =
        executeSingle(ModeloResponseDto.serializer()) {
            httpClient.post(endpoint("catalogo/modelos")) {
                withAuth()
                contentType(ContentType.Application.Json)
                setBody(CreateModeloRequestDto(descricao, marcaId))
            }
        }

    suspend fun updateModelo(id: Long, descricao: String, version: Long): ModeloResponseDto =
        executeSingle(ModeloResponseDto.serializer()) {
            httpClient.put(endpoint("catalogo/modelos/$id")) {
                withAuth()
                contentType(ContentType.Application.Json)
                setBody(UpdateDescricaoRequestDto(descricao, version))
            }
        }

    suspend fun listFornecedores(): List<FornecedorResponseDto> =
        executeHalList(FornecedorResponseDto.serializer()) {
            httpClient.get(endpoint("catalogo/fornecedores")) { withAuth() }
        }

    // ===================== PATRIMONIO (BENS) =====================

    suspend fun listBens(): List<BemResponseDto> =
        executeHalList(BemResponseDto.serializer()) {
            httpClient.get(endpoint("patrimonio/bens")) { withAuth() }
        }

    suspend fun getBem(id: String): BemResponseDto =
        executeSingle(BemResponseDto.serializer()) {
            httpClient.get(endpoint("patrimonio/bens/${id.encodeURLPathPart()}")) { withAuth() }
        }

    suspend fun createBem(request: CreateBemRequestDto): BemResponseDto =
        executeSingle(BemResponseDto.serializer()) {
            httpClient.post(endpoint("patrimonio/bens")) {
                withAuth()
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }

    suspend fun updateBem(id: String, request: UpdateBemRequestDto): BemResponseDto =
        executeSingle(BemResponseDto.serializer()) {
            httpClient.put(endpoint("patrimonio/bens/${id.encodeURLPathPart()}")) {
                withAuth()
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }

    // ===================== TRANSFERENCIAS =====================

    suspend fun listTransferencias(bemId: String): List<TransferenciaResponseDto> =
        executeHalList(TransferenciaResponseDto.serializer()) {
            httpClient.get(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/transferencias")) {
                withAuth()
            }
        }

    suspend fun createTransferencia(
        bemId: String,
        request: CreateTransferenciaRequestDto
    ): TransferenciaResponseDto = executeSingle(TransferenciaResponseDto.serializer()) {
        httpClient.post(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/transferencias")) {
            withAuth()
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    suspend fun receberTransferencia(
        bemId: String,
        transferenciaId: Long,
        version: Long
    ): TransferenciaResponseDto = executeSingle(TransferenciaResponseDto.serializer()) {
        httpClient.patch(
            endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/transferencias/$transferenciaId/receber")
        ) {
            withAuth()
            parameter("version", version)
        }
    }

    suspend fun recusarTransferencia(
        bemId: String,
        transferenciaId: Long,
        version: Long
    ): TransferenciaResponseDto = executeSingle(TransferenciaResponseDto.serializer()) {
        httpClient.patch(
            endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/transferencias/$transferenciaId/recusar")
        ) {
            withAuth()
            parameter("version", version)
        }
    }

    // ===================== BAIXAS =====================

    suspend fun getBaixa(bemId: String): BaixaResponseDto? {
        val response = executeWithAutoRefresh {
            httpClient.get(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/baixa")) { withAuth() }
        }
        if (response.status.value == 404) return null
        val text = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw ApiException.fromResponse(response.status.value, text)
        }
        return json.decodeFromString(BaixaResponseDto.serializer(), text)
    }

    suspend fun createBaixa(bemId: String, request: CreateBaixaRequestDto): BaixaResponseDto =
        executeSingle(BaixaResponseDto.serializer()) {
            httpClient.post(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/baixa")) {
                withAuth()
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }

    // ===================== TERMOS DE RESPONSABILIDADE =====================

    suspend fun listTermos(bemId: String): List<TermoResponsabilidadeResponseDto> =
        executeHalList(TermoResponsabilidadeResponseDto.serializer()) {
            httpClient.get(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/termos")) { withAuth() }
        }

    suspend fun emitirTermo(
        bemId: String,
        request: EmitirTermoRequestDto
    ): TermoResponsabilidadeResponseDto = executeSingle(TermoResponsabilidadeResponseDto.serializer()) {
        httpClient.post(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/termos")) {
            withAuth()
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    suspend fun encerrarTermoVigente(
        bemId: String,
        request: EncerrarTermoRequestDto
    ): TermoResponsabilidadeResponseDto = executeSingle(TermoResponsabilidadeResponseDto.serializer()) {
        httpClient.patch(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/termos/vigente/encerrar")) {
            withAuth()
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    // ===================== DEPRECIACAO =====================

    suspend fun getParametrosDepreciacao(bemId: String): ParametrosDepreciacaoResponseDto? {
        val response = executeWithAutoRefresh {
            httpClient.get(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/depreciacao/parametros")) {
                withAuth()
            }
        }
        if (response.status.value == 404) return null
        val text = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw ApiException.fromResponse(response.status.value, text)
        }
        return json.decodeFromString(ParametrosDepreciacaoResponseDto.serializer(), text)
    }

    suspend fun getHistoricoDepreciacao(bemId: String): List<LancamentoDepreciacaoResponseDto> =
        executeHalList(LancamentoDepreciacaoResponseDto.serializer()) {
            httpClient.get(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/depreciacao/historico")) {
                withAuth()
            }
        }

    suspend fun getSimulacaoDepreciacao(bemId: String): List<LancamentoDepreciacaoResponseDto> =
        executeHalList(LancamentoDepreciacaoResponseDto.serializer()) {
            httpClient.get(endpoint("patrimonio/bens/${bemId.encodeURLPathPart()}/depreciacao/simulacao")) {
                withAuth()
            }
        }

    // ===================== INVENTARIO ANUAL =====================

    suspend fun createInventario(request: CreateInventarioRequestDto): InventarioResponseDto =
        executeSingle(InventarioResponseDto.serializer()) {
            httpClient.post(endpoint("patrimonio/inventarios")) {
                withAuth()
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }

    suspend fun getInventario(inventarioId: Long): InventarioResponseDto =
        executeSingle(InventarioResponseDto.serializer()) {
            httpClient.get(endpoint("patrimonio/inventarios/$inventarioId")) { withAuth() }
        }

    suspend fun iniciarInventario(inventarioId: Long, version: Long): InventarioResponseDto =
        executeSingle(InventarioResponseDto.serializer()) {
            httpClient.patch(endpoint("patrimonio/inventarios/$inventarioId/iniciar")) {
                withAuth()
                parameter("version", version)
            }
        }

    suspend fun encerrarInventario(
        inventarioId: Long,
        request: EncerrarInventarioRequestDto
    ): InventarioResponseDto = executeSingle(InventarioResponseDto.serializer()) {
        httpClient.patch(endpoint("patrimonio/inventarios/$inventarioId/encerrar")) {
            withAuth()
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    suspend fun listInventarioItens(inventarioId: Long): List<InventarioItemResponseDto> =
        executeHalList(InventarioItemResponseDto.serializer()) {
            httpClient.get(endpoint("patrimonio/inventarios/$inventarioId/itens")) { withAuth() }
        }

    suspend fun registrarInventarioItem(
        inventarioId: Long,
        request: RegistrarItemInventarioRequestDto
    ): InventarioItemResponseDto = executeSingle(InventarioItemResponseDto.serializer()) {
        httpClient.post(endpoint("patrimonio/inventarios/$inventarioId/itens")) {
            withAuth()
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    suspend fun deleteCatalogItem(resourcePath: String, id: Long, version: Long) {
        val response = executeWithAutoRefresh {
            httpClient.delete(endpoint("catalogo/$resourcePath/$id")) {
                withAuth()
                parameter("version", version)
            }
        }
        if (!response.status.isSuccess()) {
            throw ApiException.fromResponse(response.status.value, response.bodyAsText())
        }
    }

    // ===================== EXECUCAO INTERNA + AUTO-REFRESH JWT =====================

    private fun HttpRequestBuilder.withAuth() {
        val token = tokenStorage.getAccessToken()
        if (!token.isNullOrBlank()) {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        header(HttpHeaders.Accept, "application/hal+json, application/json")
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
        // Outra corrotina já renovou o token enquanto aguardávamos o lock
        if (!currentAccess.isNullOrBlank() && currentAccess != failedAccessToken) {
            return true
        }
        val currentRefresh = tokenStorage.getRefreshToken() ?: return false
        val response = runCatching {
            httpClient.post(endpoint("auth/refresh")) {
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
        request: suspend () -> HttpResponse
    ): T {
        val response = executeWithAutoRefresh(request)
        val bodyText = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw ApiException.fromResponse(response.status.value, bodyText)
        }
        return json.decodeFromString(deserializer, bodyText)
    }

    private suspend fun <T> executeHalList(
        itemSerializer: KSerializer<T>,
        request: suspend () -> HttpResponse
    ): List<T> {
        val response = executeWithAutoRefresh(request)
        val bodyText = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw ApiException.fromResponse(response.status.value, bodyText)
        }
        return HalCollectionParser.parseList(bodyText, itemSerializer)
    }
}
