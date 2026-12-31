package br.gov.mt.saude.cuiaba.e_patrimonio

import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.AjusteValorContabilResponseDto
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.AnexoResponseDto
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.ApiException
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.FornecedorResponseDto
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.GrupoResponseDto
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.HalCollectionParser
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.ImovelResponseDto
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.JwtPayloadDecoder
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.SetorResponseDto
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.SobreposicaoImovelResponseDto
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.util.MediaHashUtils
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ApiParsersAndJwtTest {

    @Test
    fun halParserExtractsEmbeddedCollection() {
        val raw = """
            {
              "_embedded": {
                "grupoResponseList": [
                  {"id": 1, "descricao": "INFORMÁTICA", "version": 2},
                  {"id": 2, "descricao": "MOBILIÁRIO", "version": 0}
                ]
              },
              "_links": {"self": {"href": "http://localhost:8080/api/v1/catalogo/grupos"}}
            }
        """.trimIndent()

        val result = HalCollectionParser.parseList(raw, GrupoResponseDto.serializer())
        assertEquals(2, result.size)
        assertEquals("INFORMÁTICA", result[0].descricao)
        assertEquals(2L, result[0].version)
        assertEquals("MOBILIÁRIO", result[1].descricao)
    }

    @Test
    fun halParserExtractsPagedModelMetadataAndHasNext() {
        val page0 = """
            {
              "_embedded": {
                "grupoResponseList": [
                  {"id": 1, "descricao": "INFORMÁTICA", "version": 1},
                  {"id": 2, "descricao": "MOBILIÁRIO", "version": 0}
                ]
              },
              "_links": {
                "self": {"href": "http://localhost:8080/api/v1/catalogo/grupos?page=0&size=2"},
                "next": {"href": "http://localhost:8080/api/v1/catalogo/grupos?page=1&size=2"}
              },
              "page": {
                "size": 2,
                "totalElements": 5,
                "totalPages": 3,
                "number": 0
              }
            }
        """.trimIndent()

        val parsed0 = HalCollectionParser.parsePagedList(page0, GrupoResponseDto.serializer())
        assertEquals(2, parsed0.items.size)
        assertEquals(0, parsed0.pageNumber)
        assertEquals(2, parsed0.pageSize)
        assertEquals(5L, parsed0.totalElements)
        assertEquals(3, parsed0.totalPages)
        assertTrue(parsed0.hasNext)

        val lastPage = """
            {
              "_embedded": {
                "grupoResponseList": [
                  {"id": 5, "descricao": "IMÓVEIS", "version": 0}
                ]
              },
              "_links": {
                "self": {"href": "http://localhost:8080/api/v1/catalogo/grupos?page=2&size=2"}
              },
              "page": {
                "size": 2,
                "totalElements": 5,
                "totalPages": 3,
                "number": 2
              }
            }
        """.trimIndent()

        val parsedLast = HalCollectionParser.parsePagedList(lastPage, GrupoResponseDto.serializer())
        assertEquals(1, parsedLast.items.size)
        assertEquals(2, parsedLast.pageNumber)
        assertFalse(parsedLast.hasNext)
    }

    @Test
    fun halParserHandlesEmptyObjectAndPlainArray() {
        val emptyObj = HalCollectionParser.parseList("{}", GrupoResponseDto.serializer())
        assertTrue(emptyObj.isEmpty())

        val blank = HalCollectionParser.parseList("   ", GrupoResponseDto.serializer())
        assertTrue(blank.isEmpty())

        val plainArray = HalCollectionParser.parseList(
            """[{"id": 10, "descricao": "VEÍCULOS", "version": 1}]""",
            GrupoResponseDto.serializer()
        )
        assertEquals(1, plainArray.size)
        assertEquals(10L, plainArray.first().id)
    }

    @Test
    fun apiExceptionParsesRfc9457ProblemDetailWithCamposCriticasAndCorrelationId() {
        val raw422 = """
            {
              "type": "https://epatrimonio.mt.gov.br/errors/validation",
              "title": "Unprocessable Entity",
              "status": 422,
              "detail": "Falha de validação patrimonial",
              "campos": {"processoAdministrativo": "obrigatório"},
              "criticas": ["Bem já baixado"]
            }
        """.trimIndent()

        val ex = ApiException.fromResponse(422, raw422, correlationId = "corr-mt-2026-001")
        assertTrue(ex.isValidationError)
        assertFalse(ex.isConflict)
        assertEquals(422, ex.httpStatus)
        assertEquals("corr-mt-2026-001", ex.correlationId)
        assertTrue(ex.message.contains("Falha de validação patrimonial"))
        assertTrue(ex.message.contains("processoAdministrativo: obrigatório"))
        assertTrue(ex.message.contains("Bem já baixado"))
    }

    @Test
    fun apiExceptionClassifiesHttpStatusFlags() {
        val ex409 = ApiException.fromResponse(409, """{"status":409,"detail":"Versão desatualizada"}""")
        assertTrue(ex409.isConflict)
        assertEquals(409, ex409.httpStatus)

        val ex401 = ApiException.fromResponse(401, "")
        assertTrue(ex401.isUnauthorized)

        val ex403 = ApiException.fromResponse(403, "")
        assertTrue(ex403.isForbidden)

        val ex429 = ApiException.fromResponse(429, "")
        assertTrue(ex429.isRateLimited)
    }

    @Test
    fun phase15And16DtosDeserializeFromHalJson() {
        val anexosRaw = """
            {
              "_embedded": {
                "anexoResponseList": [
                  {
                    "id": 91,
                    "bemId": "000123",
                    "tipoAnexo": "LAUDO_BAIXA",
                    "descricao": "Laudo técnico",
                    "objectKey": "patrimonio/anexos/000123/laudo.pdf",
                    "nomeOriginal": "laudo.pdf",
                    "contentType": "application/pdf",
                    "tamanhoBytes": 42000,
                    "sha256": "abc123",
                    "version": 1
                  }
                ]
              }
            }
        """.trimIndent()
        val anexos = HalCollectionParser.parseList(anexosRaw, AnexoResponseDto.serializer())
        assertEquals(1, anexos.size)
        assertEquals("LAUDO_BAIXA", anexos.first().tipoAnexo)
        assertEquals(42000L, anexos.first().tamanhoBytes)

        val ajustesRaw = """
            {
              "_embedded": {
                "ajusteValorResponseList": [
                  {
                    "id": 7,
                    "bemId": "000123",
                    "tipo": "REAVALIACAO",
                    "dataEvento": "2026-04-10",
                    "valorContabilAnterior": 10000.0,
                    "valorNovo": 14500.0,
                    "diferenca": 4500.0,
                    "processoAdministrativo": "SES-PRO-2026/00123",
                    "laudoAvaliacao": "LAUDO-01/2026",
                    "responsavelTecnico": "Eng. João Silva",
                    "version": 0
                  }
                ]
              }
            }
        """.trimIndent()
        val ajustes = HalCollectionParser.parseList(ajustesRaw, AjusteValorContabilResponseDto.serializer())
        assertEquals(1, ajustes.size)
        assertEquals("REAVALIACAO", ajustes.first().tipo)
        assertEquals(4500.0, ajustes.first().diferenca, 0.01)

        val imoveisRaw = """
            {
              "_embedded": {
                "imovelResponseList": [
                  {
                    "bemId": "IMV-001",
                    "tipoImovel": "TERRENO",
                    "depreciavelPadrao": false,
                    "matriculaCartorio": "12345-2CRI",
                    "comarca": "Cuiabá",
                    "situacaoFundiaria": "REGULARIZADO",
                    "enderecoCompleto": "Av. Historiador Rubens de Mendonça, 1000",
                    "areaGeodesicaM2": 12500.5,
                    "geometria": {"type": "MultiPolygon", "coordinates": [[[[-56.1,-15.6],[-56.09,-15.6],[-56.09,-15.59],[-56.1,-15.6]]]]},
                    "version": 2
                  }
                ]
              },
              "page": {"size": 50, "totalElements": 1, "totalPages": 1, "number": 0}
            }
        """.trimIndent()
        val imoveisPage = HalCollectionParser.parsePagedList(imoveisRaw, ImovelResponseDto.serializer())
        assertEquals(1, imoveisPage.items.size)
        assertEquals("IMV-001", imoveisPage.items.first().bemId)
        assertFalse(imoveisPage.items.first().depreciavelPadrao)
        assertNotNull(imoveisPage.items.first().geometria)

        val sobreposicoesRaw = """
            {
              "_embedded": {
                "sobreposicaoImovelResponseList": [
                  {
                    "bemIdSobreposto": "IMV-002",
                    "matriculaCartorio": "9988-2CRI",
                    "enderecoCompleto": "Gleba Vizinha",
                    "areaIntersecaoM2": 320.75
                  }
                ]
              }
            }
        """.trimIndent()
        val sobreposicoes = HalCollectionParser.parseList(sobreposicoesRaw, SobreposicaoImovelResponseDto.serializer())
        assertEquals(1, sobreposicoes.size)
        assertEquals("IMV-002", sobreposicoes.first().bemIdSobreposto)
        assertEquals(320.75, sobreposicoes.first().areaIntersecaoM2, 0.01)

        val secretariasRaw = """
            {
              "_embedded": {
                "secretariaResponseList": [
                  {"id": 1, "descricao": "Secretaria de Estado de Planejamento e Gestão", "sigla": "SEPLAG", "unidadeGestoraId": 10, "version": 2},
                  {"id": 2, "descricao": "Secretaria Sem Sigla", "version": 0}
                ]
              }
            }
        """.trimIndent()
        val secretarias = HalCollectionParser.parseList(
            secretariasRaw,
            br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.SecretariaResponseDto.serializer()
        )
        assertEquals(2, secretarias.size)
        assertEquals("SEPLAG", secretarias[0].sigla)
        assertEquals(10L, secretarias[0].unidadeGestoraId)
        assertNull(secretarias[1].sigla)
        assertNull(secretarias[1].unidadeGestoraId)
    }

    @Test
    fun halParserHandlesNullFieldsInSetorAndFornecedorResponses() {
        val setorRaw = """
            {
              "_embedded": {
                "setorResponseList": [
                  {"id": 1, "descricao": "Coordenadoria de Planejamento e Almoxerifado", "secretariaId": null, "version": 0}
                ]
              }
            }
        """.trimIndent()
        val setores = HalCollectionParser.parseList(setorRaw, SetorResponseDto.serializer())
        assertEquals(1, setores.size)
        assertEquals("Coordenadoria de Planejamento e Almoxerifado", setores[0].descricao)
        assertNull(setores[0].secretariaId)

        val fornecedorRaw = """
            {
              "_embedded": {
                "fornecedorResponseList": [
                  {"id": 1, "razaoSocial": "EMPRESA LTDA", "nomeFantasia": null, "cnpj": "00000000000100", "email": null, "endereco": null, "bairro": null, "version": null}
                ]
              }
            }
        """.trimIndent()
        val fornecedores = HalCollectionParser.parseList(fornecedorRaw, FornecedorResponseDto.serializer())
        assertEquals(1, fornecedores.size)
        assertEquals("", fornecedores[0].nomeFantasia)
        assertEquals("", fornecedores[0].email)
        assertEquals(0L, fornecedores[0].version)
    }

    @Test
    fun mediaHashUtilsComputesStandardSha256VectorsAndSanitizesNames() {
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            MediaHashUtils.sha256Hex(ByteArray(0))
        )
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            MediaHashUtils.sha256Hex("abc".encodeToByteArray())
        )
        assertEquals("application/pdf", MediaHashUtils.inferContentTypeFromFileName("laudo_2026.PDF"))
        assertEquals("image/jpeg", MediaHashUtils.inferContentTypeFromFileName("foto.jpg"))
        assertEquals("image/png", MediaHashUtils.inferContentTypeFromFileName("avatar.png"))
        assertFalse(MediaHashUtils.sanitizeFileName("../pasta/laudo final?.pdf").contains("/"))
    }

    @Test
    fun jwtPayloadDecoderExtractsSubExpAndChecksExpiration() {
        // Header: {"alg":"HS256","typ":"JWT"} -> eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9
        // Payload: {"sub":"550e8400-e29b-41d4-a716-446655440000","iss":"e-patrimonio","exp":2000000000,"version":3}
        // Base64URL: eyJzdWIiOiI1NTBlODQwMC1lMjliLTQxZDQtYTcxNi00NDY2NTU0NDAwMDAiLCJpc3MiOiJlLXBhdHJpbW9uaW8iLCJleHAiOjIwMDAwMDAwMDAsInZlcnNpb24iOjN9
        val jwt = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9." +
            "eyJzdWIiOiI1NTBlODQwMC1lMjliLTQxZDQtYTcxNi00NDY2NTU0NDAwMDAiLCJpc3MiOiJlLXBhdHJpbW9uaW8iLCJleHAiOjIwMDAwMDAwMDAsInZlcnNpb24iOjN9." +
            "signature"

        val claims = JwtPayloadDecoder.decode(jwt)
        assertNotNull(claims)
        assertEquals("550e8400-e29b-41d4-a716-446655440000", claims.subject)
        assertEquals("e-patrimonio", claims.issuer)
        assertEquals(2000000000L, claims.expiresAtEpochSeconds)
        assertEquals(3, claims.version)

        assertFalse(JwtPayloadDecoder.isExpired(jwt, nowEpochSeconds = 1999999900L, leewaySeconds = 30L))
        assertTrue(JwtPayloadDecoder.isExpired(jwt, nowEpochSeconds = 1999999980L, leewaySeconds = 30L))
        assertTrue(JwtPayloadDecoder.isExpired(jwt, nowEpochSeconds = 2000000001L, leewaySeconds = 0L))
    }

    @Test
    fun jwtPayloadDecoderRejectsMalformedToken() {
        assertNull(JwtPayloadDecoder.decode("invalid-token"))
        assertTrue(JwtPayloadDecoder.isExpired("invalid-token", nowEpochSeconds = 1000L))
    }
}
