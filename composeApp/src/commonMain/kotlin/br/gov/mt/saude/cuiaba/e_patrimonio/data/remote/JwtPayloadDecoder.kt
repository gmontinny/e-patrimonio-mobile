package br.gov.mt.saude.cuiaba.e_patrimonio.data.remote

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

data class JwtClaims(
    val subject: String,
    val issuer: String? = null,
    val expiresAtEpochSeconds: Long? = null,
    val version: Int? = null
)

/**
 * Decodificador puro Kotlin (multiplataforma) do payload Base64URL de um JWT
 * para extrair o UUID do usuário (`sub`) e expiração (`exp`) sem depender de APIs JVM/Android.
 */
object JwtPayloadDecoder {

    private val json = Json { ignoreUnknownKeys = true }

    fun decode(jwt: String): JwtClaims? {
        val parts = jwt.split(".")
        if (parts.size < 2) return null
        val payloadBytes = base64UrlDecode(parts[1]) ?: return null
        val payloadJson = payloadBytes.decodeToString()
        return runCatching {
            val obj = json.parseToJsonElement(payloadJson).jsonObject
            val sub = obj["sub"]?.jsonPrimitive?.content ?: return null
            JwtClaims(
                subject = sub,
                issuer = obj["iss"]?.jsonPrimitive?.content,
                expiresAtEpochSeconds = obj["exp"]?.jsonPrimitive?.longOrNull,
                version = obj["version"]?.jsonPrimitive?.intOrNull
            )
        }.getOrNull()
    }

    fun isExpired(jwt: String, nowEpochSeconds: Long, leewaySeconds: Long = 30L): Boolean {
        val claims = decode(jwt) ?: return true
        val exp = claims.expiresAtEpochSeconds ?: return false
        return nowEpochSeconds + leewaySeconds >= exp
    }

    internal fun base64UrlDecode(input: String): ByteArray? {
        val cleaned = input.replace('-', '+').replace('_', '/')
        val padding = (4 - cleaned.length % 4) % 4
        val padded = cleaned + "=".repeat(padding)

        val table = IntArray(128) { -1 }
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        alphabet.forEachIndexed { idx, ch -> table[ch.code] = idx }

        val out = ByteArray((padded.length * 3) / 4)
        var outIndex = 0
        var i = 0
        while (i < padded.length) {
            val c0 = padded[i].code
            val c1 = padded[i + 1].code
            val c2 = padded[i + 2].code
            val c3 = padded[i + 3].code

            val v0 = if (c0 < 128) table[c0] else -1
            val v1 = if (c1 < 128) table[c1] else -1
            val v2 = if (c2 == '='.code) -2 else if (c2 < 128) table[c2] else -1
            val v3 = if (c3 == '='.code) -2 else if (c3 < 128) table[c3] else -1

            if (v0 < 0 || v1 < 0 || v2 == -1 || v3 == -1) return null

            val triple = (v0 shl 18) or (v1 shl 12) or
                ((if (v2 >= 0) v2 else 0) shl 6) or
                (if (v3 >= 0) v3 else 0)

            out[outIndex++] = ((triple shr 16) and 0xFF).toByte()
            if (v2 != -2) out[outIndex++] = ((triple shr 8) and 0xFF).toByte()
            if (v3 != -2) out[outIndex++] = (triple and 0xFF).toByte()
            i += 4
        }
        return out.copyOf(outIndex)
    }
}
