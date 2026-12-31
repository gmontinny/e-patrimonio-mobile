package br.gov.mt.saude.cuiaba.e_patrimonio.data.remote

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

data class HalPagedResult<T>(
    val items: List<T>,
    val pageNumber: Int = 0,
    val pageSize: Int = items.size,
    val totalElements: Long = items.size.toLong(),
    val totalPages: Int = if (items.isEmpty()) 0 else 1,
    val hasNext: Boolean = false
)

/**
 * Parser genérico para respostas Spring HATEOAS / HAL+JSON (`_embedded`, `PagedModel` e array raiz).
 */
object HalCollectionParser {
    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        encodeDefaults = true
        explicitNulls = false
    }

    fun <T> parseList(rawBody: String, itemSerializer: KSerializer<T>): List<T> =
        parsePagedList(rawBody, itemSerializer).items

    fun <T> parsePagedList(rawBody: String, itemSerializer: KSerializer<T>): HalPagedResult<T> {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty() || trimmed == "{}" || trimmed == "[]") {
            return HalPagedResult(items = emptyList())
        }
        val root = json.parseToJsonElement(trimmed)
        val array: JsonArray? = when (root) {
            is JsonArray -> root
            is JsonObject -> {
                val embedded = root["_embedded"] as? JsonObject
                embedded?.values?.firstOrNull { it is JsonArray } as? JsonArray
            }
            else -> null
        }
        val items = array?.map { element -> json.decodeFromJsonElement(itemSerializer, element) } ?: emptyList()

        if (root is JsonObject) {
            val pageObj = root["page"] as? JsonObject
            val linksObj = root["_links"] as? JsonObject
            val hasNextLink = linksObj?.containsKey("next") == true
            if (pageObj != null) {
                val number = pageObj["number"]?.jsonPrimitive?.intOrNull ?: 0
                val size = pageObj["size"]?.jsonPrimitive?.intOrNull ?: items.size
                val totalElements = pageObj["totalElements"]?.jsonPrimitive?.longOrNull ?: items.size.toLong()
                val totalPages = pageObj["totalPages"]?.jsonPrimitive?.intOrNull ?: if (items.isEmpty()) 0 else 1
                val hasNext = hasNextLink || (totalPages > 0 && number + 1 < totalPages)
                return HalPagedResult(
                    items = items,
                    pageNumber = number,
                    pageSize = size,
                    totalElements = totalElements,
                    totalPages = totalPages,
                    hasNext = hasNext
                )
            }
            return HalPagedResult(
                items = items,
                hasNext = hasNextLink
            )
        }
        return HalPagedResult(items = items)
    }

    fun parseProblemDetail(rawBody: String, httpStatus: Int): ProblemDetailDto? {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) return null
        return runCatching {
            val dto = json.decodeFromString(ProblemDetailDto.serializer(), trimmed)
            if (dto.status == 0) dto.copy(status = httpStatus) else dto
        }.getOrNull()
    }
}

/**
 * RFC 9457 ProblemDetail retornado pelo `GlobalExceptionHandler` do backend Spring Boot 4.x.
 */
@Serializable
data class ProblemDetailDto(
    val type: String? = null,
    val title: String? = null,
    val status: Int = 0,
    val detail: String? = null,
    val instance: String? = null,
    val campos: Map<String, String>? = null,
    val criticas: List<String>? = null
)

class ApiException(
    val httpStatus: Int,
    val problemType: String? = null,
    val problemDetail: ProblemDetailDto? = null,
    val correlationId: String? = null,
    override val message: String
) : RuntimeException(message) {

    val isConflict: Boolean get() = httpStatus == 409
    val isUnauthorized: Boolean get() = httpStatus == 401
    val isForbidden: Boolean get() = httpStatus == 403
    val isValidationError: Boolean get() = httpStatus == 422 || httpStatus == 400
    val isRateLimited: Boolean get() = httpStatus == 429

    companion object {
        fun fromResponse(
            httpStatus: Int,
            rawBody: String,
            correlationId: String? = null
        ): ApiException {
            val pd = HalCollectionParser.parseProblemDetail(rawBody, httpStatus)
            val fieldsSummary = pd?.campos?.entries?.joinToString("; ") { "${it.key}: ${it.value}" }
            val criticasSummary = pd?.criticas?.takeIf { it.isNotEmpty() }?.joinToString("; ")
            val friendly = buildString {
                when (httpStatus) {
                    401 -> append(pd?.detail ?: "Credenciais inválidas ou sessão expirada. Faça login novamente.")
                    403 -> append(pd?.detail ?: "Acesso negado: seu perfil não possui permissão para esta operação.")
                    404 -> append(pd?.detail ?: "Registro não encontrado no servidor.")
                    409 -> append(pd?.detail ?: "Conflito de versão ou registro duplicado (HTTP 409). Revise na Central de Sincronização.")
                    422 -> append(pd?.detail ?: "Dados inválidos para a regra de negócio (HTTP 422).")
                    429 -> append("Muitas requisições consecutivas. Aguarde alguns segundos e tente novamente.")
                    else -> append(pd?.detail ?: pd?.title ?: "Erro de comunicação com o servidor (HTTP $httpStatus).")
                }
                if (!fieldsSummary.isNullOrBlank()) {
                    append(" [$fieldsSummary]")
                }
                if (!criticasSummary.isNullOrBlank()) {
                    append(" ($criticasSummary)")
                }
            }
            return ApiException(
                httpStatus = httpStatus,
                problemType = pd?.type,
                problemDetail = pd,
                correlationId = correlationId,
                message = friendly
            )
        }
    }
}

// ===================== AUTH & ACCOUNTS =====================

@Serializable
data class LoginRequestDto(
    val cpf: String,
    val password: String
)

@Serializable
data class RefreshRequestDto(
    val refreshToken: String
)

@Serializable
data class TokenResponseDto(
    val accessToken: String,
    val refreshToken: String
)

@Serializable
data class ForgotPasswordRequestDto(
    val cpf: String
)

@Serializable
data class ForgotPasswordResponseDto(
    val message: String = ""
)

@Serializable
data class ResetPasswordRequestDto(
    val token: String,
    val newPassword: String
)

@Serializable
data class AccountResponseDto(
    val id: String,
    val cpf: String = "",
    val nome: String = "",
    val email: String = "",
    val imagem: String? = null,
    val dataCadastro: String? = null,
    val active: Boolean = true,
    val roleId: String? = null,
    val roleNome: String? = null,
    val version: Long = 0
)

@Serializable
data class PermissaoResponseDto(
    val recursoId: Long = 0,
    val recursoNome: String = "",
    val inserir: Boolean = false,
    val consultar: Boolean = false,
    val alterar: Boolean = false,
    val excluir: Boolean = false,
    val version: Long = 0
)

// ===================== ORGANIZACAO (ENTE & UG) =====================

@Serializable
data class EnteResponseDto(
    val id: Long,
    val nome: String,
    val uf: String = "MT",
    val codigoIbge: String? = null,
    val esfera: String = "ESTADUAL",
    val cnpj: String? = null,
    val version: Long = 0
)

@Serializable
data class UnidadeGestoraResponseDto(
    val id: Long,
    val enteId: Long,
    val codigo: String = "",
    val nome: String = "",
    val version: Long = 0
)

// ===================== CATALOGO =====================

@Serializable
data class DescricaoRequestDto(
    val descricao: String
)

@Serializable
data class UpdateDescricaoRequestDto(
    val descricao: String,
    val version: Long
)

@Serializable
data class CreateSubgrupoRequestDto(
    val descricao: String,
    val grupoId: Long
)

@Serializable
data class CreateMaterialRequestDto(
    val descricao: String,
    val subgrupoId: Long
)

@Serializable
data class CreateModeloRequestDto(
    val descricao: String,
    val marcaId: Long
)

@Serializable
data class CreateSetorRequestDto(
    val descricao: String,
    val secretariaId: Long
)

@Serializable
data class CreateLocalRequestDto(
    val descricao: String,
    val setorId: Long
)

@Serializable
data class PatchCoordenadaRequestDto(
    val latitude: Double,
    val longitude: Double,
    val version: Long
)

@Serializable
data class SecretariaResponseDto(
    val id: Long,
    val descricao: String,
    val sigla: String? = null,
    val unidadeGestoraId: Long? = null,
    val version: Long = 0
)

@Serializable
data class SetorResponseDto(
    val id: Long,
    val descricao: String,
    val secretariaId: Long? = null,
    val version: Long = 0
)

@Serializable
data class LocalResponseDto(
    val id: Long,
    val descricao: String,
    val setorId: Long = 0,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val version: Long = 0
)

@Serializable
data class GrupoResponseDto(
    val id: Long,
    val descricao: String,
    val version: Long = 0
)

@Serializable
data class SubgrupoResponseDto(
    val id: Long,
    val descricao: String,
    val grupoId: Long = 0,
    val version: Long = 0
)

@Serializable
data class MaterialResponseDto(
    val id: Long,
    val descricao: String,
    val subgrupoId: Long = 0,
    val version: Long = 0
)

@Serializable
data class MarcaResponseDto(
    val id: Long,
    val descricao: String,
    val version: Long = 0
)

@Serializable
data class ModeloResponseDto(
    val id: Long,
    val descricao: String,
    val marcaId: Long = 0,
    val version: Long = 0
)

@Serializable
data class FornecedorResponseDto(
    val id: Long,
    val razaoSocial: String = "",
    val nomeFantasia: String = "",
    val cnpj: String = "",
    val email: String = "",
    val telefone: String? = null,
    val celular: String? = null,
    val contato: String? = null,
    val endereco: String = "",
    val bairro: String = "",
    val version: Long = 0
)

// ===================== PATRIMONIO (BENS) =====================

@Serializable
data class BemResponseDto(
    val id: String,
    val serial: String? = null,
    val situacao: String = "ATIVO",
    val statusBaixa: Boolean = false,
    val observacao: String? = null,
    val imagem: String? = null,
    val materialId: Long = 0,
    val modeloId: Long = 0,
    val fornecedorId: Long = 0,
    val localId: Long = 0,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val version: Long = 0
)

@Serializable
data class CreateBemRequestDto(
    val id: String,
    val serial: String? = null,
    val situacao: String = "ATIVO",
    val observacao: String? = null,
    val imagem: String? = null,
    val materialId: Long,
    val modeloId: Long,
    val fornecedorId: Long,
    val localId: Long
)

@Serializable
data class UpdateBemRequestDto(
    val situacao: String = "ATIVO",
    val serial: String? = null,
    val observacao: String? = null,
    val imagem: String? = null,
    val version: Long
)

// ===================== TRANSFERENCIAS =====================

@Serializable
data class TransferenciaResponseDto(
    val id: Long,
    val bemId: String,
    val situacao: String = "EM_TRANSITO",
    val motivo: String? = null,
    val localOrigemId: Long = 0,
    val localDestinoId: Long = 0,
    val latOrigem: Double? = null,
    val lonOrigem: Double? = null,
    val latDestino: Double? = null,
    val lonDestino: Double? = null,
    val data: String = "",
    val usuarioId: String? = null,
    val version: Long = 0
)

@Serializable
data class CreateTransferenciaRequestDto(
    val localDestinoId: Long,
    val latitudeDestino: Double? = null,
    val longitudeDestino: Double? = null,
    val data: String? = null,
    val motivo: String? = null
)

// ===================== BAIXA =====================

@Serializable
data class BaixaResponseDto(
    val id: Long,
    val bemId: String,
    val modalidade: String = "INUTILIZACAO",
    val processoAdministrativo: String = "",
    val laudoAta: String? = null,
    val data: String = "",
    val hora: String = "",
    val usuarioId: String? = null,
    val valorContabilBaixado: Double? = null,
    val version: Long = 0
)

@Serializable
data class CreateBaixaRequestDto(
    val modalidade: String,
    val processoAdministrativo: String,
    val laudoAta: String? = null,
    val valorContabilBaixado: Double? = null
)

// ===================== TERMOS DE RESPONSABILIDADE =====================

@Serializable
data class TermoResponsabilidadeResponseDto(
    val id: Long,
    val bemId: String,
    val guardiaoUserId: String,
    val situacao: String = "VIGENTE",
    val dataEmissao: String = "",
    val dataEncerramento: String? = null,
    val version: Long = 0
)

@Serializable
data class EmitirTermoRequestDto(
    val guardiaoUserId: String,
    val dataEmissao: String? = null
)

@Serializable
data class EncerrarTermoRequestDto(
    val dataEncerramento: String? = null,
    val version: Long
)

// ===================== DEPRECIACAO =====================

@Serializable
data class ParametrosDepreciacaoResponseDto(
    val bemId: String,
    val inicioDepreciacao: String = "",
    val valorAquisicao: Double = 0.0,
    val valorResidual: Double = 0.0,
    val taxaMensal: Double = 0.0,
    val vidaUtilMeses: Int = 0,
    val version: Long = 0
)

@Serializable
data class LancamentoDepreciacaoResponseDto(
    val id: Long? = null,
    val bemId: String = "",
    val competencia: String = "",
    val valorDepreciadoPeriodo: Double = 0.0,
    val depreciacaoAcumulada: Double = 0.0,
    val valorContabilLiquido: Double = 0.0,
    val version: Long = 0
)

// ===================== INVENTARIO ANUAL =====================

@Serializable
data class InventarioResponseDto(
    val id: Long,
    val unidadeGestoraId: Long,
    val exercicio: Int,
    val numeroPortaria: String = "",
    val situacao: String = "ABERTO",
    val dataInicio: String = "",
    val dataEncerramento: String? = null,
    val version: Long = 0
)

@Serializable
data class CreateInventarioRequestDto(
    val unidadeGestoraId: Long,
    val exercicio: Int,
    val numeroPortaria: String,
    val dataInicio: String? = null
)

@Serializable
data class EncerrarInventarioRequestDto(
    val dataEncerramento: String? = null,
    val version: Long
)

@Serializable
data class InventarioItemResponseDto(
    val id: Long,
    val inventarioId: Long,
    val bemId: String,
    val resultado: String,
    val observacao: String? = null,
    val version: Long = 0
)

@Serializable
data class RegistrarItemInventarioRequestDto(
    val bemId: String,
    val resultado: String,
    val observacao: String? = null
)

// ===================== MIDIA & ANEXOS (SILO S3) =====================

@Serializable
data class AnexoResponseDto(
    val id: Long,
    val bemId: String,
    val tipoAnexo: String,
    val descricao: String? = null,
    val objectKey: String? = null,
    val nomeOriginal: String = "",
    val contentType: String = "application/octet-stream",
    val tamanhoBytes: Long = 0,
    val sha256: String? = null,
    val uploadedBy: String? = null,
    val uploadedAt: String? = null,
    val version: Long = 0
)

// ===================== AJUSTE VALOR CONTABIL (NBC TSP 07) =====================

@Serializable
data class AjusteValorContabilResponseDto(
    val id: Long,
    val bemId: String,
    val tipo: String,
    val dataEvento: String = "",
    val valorContabilAnterior: Double = 0.0,
    val valorNovo: Double = 0.0,
    val diferenca: Double = 0.0,
    val novaVidaUtilMeses: Int? = null,
    val novoValorResidual: Double? = null,
    val processoAdministrativo: String = "",
    val laudoAvaliacao: String = "",
    val responsavelTecnico: String = "",
    val usuarioId: String? = null,
    val criadoEm: String? = null,
    val version: Long = 0
)

// ===================== BENS IMOVEIS (POSTGIS MULTIPOLYGON) =====================

@Serializable
data class ImovelResponseDto(
    val bemId: String,
    val tipoImovel: String = "TERRENO",
    val depreciavelPadrao: Boolean = false,
    val matriculaCartorio: String? = null,
    val cartorioRegistro: String? = null,
    val comarca: String? = null,
    val inscricaoImobiliaria: String? = null,
    val codigoCar: String? = null,
    val codigoSigef: String? = null,
    val situacaoFundiaria: String = "REGULARIZADO",
    val enderecoCompleto: String = "",
    val municipioIbge: String? = null,
    val areaTerrenoM2: Double? = null,
    val areaConstruidaM2: Double? = null,
    val areaGeodesicaM2: Double? = null,
    val geometria: JsonElement? = null,
    val version: Long = 0
)

@Serializable
data class SobreposicaoImovelResponseDto(
    val bemIdSobreposto: String,
    val matriculaCartorio: String? = null,
    val enderecoCompleto: String = "",
    val areaIntersecaoM2: Double = 0.0
)
