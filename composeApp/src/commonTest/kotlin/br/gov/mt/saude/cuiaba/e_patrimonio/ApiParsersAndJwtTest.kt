package br.gov.mt.saude.cuiaba.e_patrimonio

import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.ApiException
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.GrupoResponseDto
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.HalCollectionParser
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.JwtPayloadDecoder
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
    fun apiExceptionParsesRfc9457ProblemDetailWithCamposAndCriticas() {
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

        val ex = ApiException.fromResponse(422, raw422)
        assertTrue(ex.isValidationError)
        assertFalse(ex.isConflict)
        assertEquals(422, ex.httpStatus)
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
