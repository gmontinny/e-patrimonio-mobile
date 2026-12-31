package br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt

data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float? = null
)

data class MapPin(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val latitude: Double,
    val longitude: Double,
    val isHighlighted: Boolean = false
)

data class MapRoute(
    val origin: GeoPoint,
    val destination: GeoPoint
)

/**
 * Validação geoespacial SRID 4326 (WGS 84), distância Haversine, utilitários GeoJSON MultiPolygon
 * (caminhamento GPS, área geodésica aproximada e teste ponto-em-polígono) e estilo MapLibre MT.
 */
object GeoValidator {

    const val CUIABA_LAT = -15.6014
    const val CUIABA_LON = -56.0979

    const val MT_MIN_LAT = -18.04
    const val MT_MAX_LAT = -7.35
    const val MT_MIN_LON = -61.64
    const val MT_MAX_LON = -50.22

    const val OPEN_FREE_MAP_LIBERTY_STYLE = "https://tiles.openfreemap.org/styles/liberty"

    private const val EARTH_RADIUS_METERS = 6_371_000.0
    private val geoJsonParser = Json { isLenient = true; ignoreUnknownKeys = true }

    fun isValid(latitude: Double?, longitude: Double?): Boolean {
        if (latitude == null || longitude == null) return false
        if (latitude.isNaN() || longitude.isNaN() || !latitude.isFinite() || !longitude.isFinite()) {
            return false
        }
        return latitude in -90.0..90.0 && longitude in -180.0..180.0
    }

    fun isWithinMatoGrosso(latitude: Double, longitude: Double): Boolean =
        isValid(latitude, longitude) &&
            latitude in MT_MIN_LAT..MT_MAX_LAT &&
            longitude in MT_MIN_LON..MT_MAX_LON

    /**
     * Calcula a distância geodésica em metros entre dois pontos WGS 84 usando a fórmula de Haversine.
     */
    fun haversineDistanceMeters(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val dLat = (lat2 - lat1) * PI / 180.0
        val dLon = (lon2 - lon1) * PI / 180.0
        val rLat1 = lat1 * PI / 180.0
        val rLat2 = lat2 * PI / 180.0

        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(rLat1) * cos(rLat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
        return EARTH_RADIUS_METERS * c
    }

    fun formatCoordinate(value: Double, decimals: Int = 6): String {
        var factor = 1.0
        repeat(decimals) { factor *= 10.0 }
        val rounded = round(value * factor) / factor
        return rounded.toString()
    }

    /**
     * Formata uma coordenada WGS 84 / SRID 4326 com exatamente [decimals] casas decimais
     * (ex.: `-15.601400`), preenchendo zeros à direita para leitura clara em campo.
     */
    fun formatCoordinateFixed(value: Double, decimals: Int = 6): String {
        if (!value.isFinite()) return "0.${"0".repeat(decimals)}"
        var factor = 1L
        repeat(decimals) { factor *= 10L }
        val scaled = round(value * factor).toLong()
        val sign = if (scaled < 0L) "-" else ""
        val absScaled = abs(scaled)
        val intPart = absScaled / factor
        val fracPart = (absScaled % factor).toString().padStart(decimals, '0')
        return "$sign$intPart.$fracPart"
    }

    fun formatPair(latitude: Double?, longitude: Double?): String {
        if (!isValid(latitude, longitude)) return "Sem coordenadas"
        return "${formatCoordinateFixed(latitude!!, 6)}, ${formatCoordinateFixed(longitude!!, 6)}"
    }

    /**
     * Monta o GeoJSON de marcadores para renderização nativa no MapLibre.
     */
    fun buildPinsGeoJson(pins: List<MapPin>): String {
        val validPins = pins.filter { isValid(it.latitude, it.longitude) }
        val features = validPins.joinToString(",") { pin ->
            val safeTitle = pin.title.replace("\"", "'")
            val kind = if (pin.isHighlighted) "primary" else "secondary"
            """{"type":"Feature","properties":{"id":"${pin.id.replace("\"", "'")}","title":"$safeTitle","kind":"$kind"},"geometry":{"type":"Point","coordinates":[${pin.longitude},${pin.latitude}]}}"""
        }
        return """{"type":"FeatureCollection","features":[$features]}"""
    }

    /**
     * Monta o GeoJSON de linha reta Origem -> Destino para visualização de transferências no MapLibre.
     */
    fun buildRouteGeoJson(route: MapRoute?): String {
        if (route == null ||
            !isValid(route.origin.latitude, route.origin.longitude) ||
            !isValid(route.destination.latitude, route.destination.longitude)
        ) {
            return """{"type":"FeatureCollection","features":[]}"""
        }
        return """{"type":"FeatureCollection","features":[{"type":"Feature","properties":{},"geometry":{"type":"LineString","coordinates":[[${route.origin.longitude},${route.origin.latitude}],[${route.destination.longitude},${route.destination.latitude}]]}}]}"""
    }

    /**
     * Constrói um GeoJSON `MultiPolygon` (SRID 4326) fechado a partir de vértices capturados via caminhamento GPS.
     * Requer ao menos 3 vértices válidos.
     */
    fun buildMultiPolygonGeoJson(vertices: List<GeoPoint>): String? {
        val valid = vertices.filter { isValid(it.latitude, it.longitude) }
        if (valid.size < 3) return null
        val closedRing = if (
            valid.first().latitude == valid.last().latitude &&
            valid.first().longitude == valid.last().longitude
        ) valid else valid + valid.first()

        val coords = closedRing.joinToString(",") { "[${it.longitude},${it.latitude}]" }
        return """{"type":"MultiPolygon","coordinates":[[[$coords]]]}"""
    }

    /**
     * Monta uma FeatureCollection com os vértices e o perímetro do caminhamento GPS para exibição no MapLibre.
     */
    fun buildWalkGeoJson(vertices: List<GeoPoint>): String {
        val valid = vertices.filter { isValid(it.latitude, it.longitude) }
        if (valid.isEmpty()) return """{"type":"FeatureCollection","features":[]}"""
        val features = mutableListOf<String>()

        if (valid.size >= 2) {
            val linePoints = if (valid.size >= 3) valid + valid.first() else valid
            val coords = linePoints.joinToString(",") { "[${it.longitude},${it.latitude}]" }
            features.add(
                """{"type":"Feature","properties":{"kind":"walk_line"},"geometry":{"type":"LineString","coordinates":[$coords]}}"""
            )
        }
        valid.forEachIndexed { idx, pt ->
            features.add(
                """{"type":"Feature","properties":{"kind":"walk_vertex","label":"V${idx + 1}"},"geometry":{"type":"Point","coordinates":[${pt.longitude},${pt.latitude}]}}"""
            )
        }
        return """{"type":"FeatureCollection","features":[${features.joinToString(",")}]}"""
    }

    /**
     * Garante que qualquer GeoJSON de imóvel (`Polygon`, `MultiPolygon`, `Feature` ou `FeatureCollection`)
     * seja encapsulado em uma `FeatureCollection` válida para o MapLibre `GeoJsonSource`.
     */
    fun normalizePolygonsFeatureCollection(geoJson: String?): String {
        val trimmed = geoJson?.trim().orEmpty()
        if (trimmed.isEmpty()) return """{"type":"FeatureCollection","features":[]}"""
        return runCatching {
            val root = geoJsonParser.parseToJsonElement(trimmed) as? JsonObject
                ?: return """{"type":"FeatureCollection","features":[]}"""
            when (root["type"]?.jsonPrimitive?.content) {
                "FeatureCollection" -> trimmed
                "Feature" -> """{"type":"FeatureCollection","features":[$trimmed]}"""
                "Polygon", "MultiPolygon" ->
                    """{"type":"FeatureCollection","features":[{"type":"Feature","properties":{},"geometry":$trimmed}]}"""
                else -> """{"type":"FeatureCollection","features":[]}"""
            }
        }.getOrDefault("""{"type":"FeatureCollection","features":[]}""")
    }

    /**
     * Estima a área geodésica em m² de um polígono definido por vértices WGS 84
     * usando projeção local equiretangular centrada no polígono + fórmula de Gauss (Shoelace).
     */
    fun estimatePolygonAreaM2(vertices: List<GeoPoint>): Double {
        val valid = vertices.filter { isValid(it.latitude, it.longitude) }
        if (valid.size < 3) return 0.0
        val meanLatRad = (valid.map { it.latitude }.average()) * PI / 180.0
        val meanLonRad = (valid.map { it.longitude }.average()) * PI / 180.0
        val cosMeanLat = cos(meanLatRad)

        val xy = valid.map { pt ->
            val x = (pt.longitude * PI / 180.0 - meanLonRad) * cosMeanLat * EARTH_RADIUS_METERS
            val y = (pt.latitude * PI / 180.0 - meanLatRad) * EARTH_RADIUS_METERS
            x to y
        }
        var sum = 0.0
        for (i in xy.indices) {
            val (x1, y1) = xy[i]
            val (x2, y2) = xy[(i + 1) % xy.size]
            sum += (x1 * y2) - (x2 * y1)
        }
        return abs(sum) * 0.5
    }

    /**
     * Verifica se o ponto (latitude, longitude) encontra-se dentro de qualquer polígono do GeoJSON
     * (respeitando anéis externos e buracos internos via ray-casting).
     * Retorna `null` se o GeoJSON não contiver geometria válida.
     */
    fun isPointInsideGeoJsonPolygon(
        latitude: Double,
        longitude: Double,
        geoJson: String?
    ): Boolean? {
        if (!isValid(latitude, longitude)) return null
        val polygons = extractPolygonsFromGeoJson(geoJson)
        if (polygons.isEmpty()) return null
        for (rings in polygons) {
            if (rings.isEmpty()) continue
            val inOuter = isPointInRing(longitude, latitude, rings.first())
            if (inOuter) {
                val inHole = rings.drop(1).any { hole -> isPointInRing(longitude, latitude, hole) }
                if (!inHole) return true
            }
        }
        return false
    }

    /**
     * Extrai o centro aproximado (bounding-box midpoint) de um GeoJSON de imóvel para centralizar o mapa.
     */
    fun extractCentroidFromGeoJson(geoJson: String?): GeoPoint? {
        val polygons = extractPolygonsFromGeoJson(geoJson)
        val allPoints = polygons.flatMap { rings -> rings.firstOrNull().orEmpty() }
        if (allPoints.isEmpty()) return null
        var minLat = Double.POSITIVE_INFINITY
        var maxLat = Double.NEGATIVE_INFINITY
        var minLon = Double.POSITIVE_INFINITY
        var maxLon = Double.NEGATIVE_INFINITY
        for ((lon, lat) in allPoints) {
            if (lat < minLat) minLat = lat
            if (lat > maxLat) maxLat = lat
            if (lon < minLon) minLon = lon
            if (lon > maxLon) maxLon = lon
        }
        val centerLat = (minLat + maxLat) / 2.0
        val centerLon = (minLon + maxLon) / 2.0
        return if (isValid(centerLat, centerLon)) GeoPoint(centerLat, centerLon) else null
    }

    private fun extractPolygonsFromGeoJson(geoJson: String?): List<List<List<Pair<Double, Double>>>> {
        val trimmed = geoJson?.trim().orEmpty()
        if (trimmed.isEmpty()) return emptyList()
        val result = mutableListOf<List<List<Pair<Double, Double>>>>()
        runCatching {
            val root = geoJsonParser.parseToJsonElement(trimmed)
            collectPolygons(root, result)
        }
        return result
    }

    private fun collectPolygons(
        element: JsonElement,
        out: MutableList<List<List<Pair<Double, Double>>>>
    ) {
        val obj = element as? JsonObject ?: return
        when (obj["type"]?.jsonPrimitive?.content) {
            "FeatureCollection" -> {
                (obj["features"] as? JsonArray)?.forEach { collectPolygons(it, out) }
            }
            "Feature" -> {
                obj["geometry"]?.let { collectPolygons(it, out) }
            }
            "Polygon" -> {
                val rings = parsePolygonRings(obj["coordinates"] as? JsonArray)
                if (rings.isNotEmpty()) out.add(rings)
            }
            "MultiPolygon" -> {
                (obj["coordinates"] as? JsonArray)?.forEach { polyElem ->
                    val rings = parsePolygonRings(polyElem as? JsonArray)
                    if (rings.isNotEmpty()) out.add(rings)
                }
            }
        }
    }

    private fun parsePolygonRings(polyArray: JsonArray?): List<List<Pair<Double, Double>>> {
        if (polyArray == null) return emptyList()
        return polyArray.mapNotNull { ringElem ->
            val ringArr = ringElem as? JsonArray ?: return@mapNotNull null
            val pts = ringArr.mapNotNull { coordElem ->
                val coordArr = coordElem as? JsonArray ?: return@mapNotNull null
                if (coordArr.size < 2) return@mapNotNull null
                val lon = coordArr[0].jsonPrimitive.doubleOrNull ?: return@mapNotNull null
                val lat = coordArr[1].jsonPrimitive.doubleOrNull ?: return@mapNotNull null
                if (isValid(lat, lon)) lon to lat else null
            }
            if (pts.size >= 3) pts else null
        }
    }

    private fun isPointInRing(x: Double, y: Double, ring: List<Pair<Double, Double>>): Boolean {
        var inside = false
        var j = ring.lastIndex
        for (i in ring.indices) {
            val (xi, yi) = ring[i]
            val (xj, yj) = ring[j]
            val intersect = ((yi > y) != (yj > y)) &&
                (x < (xj - xi) * (y - yi) / ((yj - yi).takeIf { it != 0.0 } ?: 1e-12) + xi)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }

    /**
     * Estilo vetorial local do Governo de Mato Grosso consumindo tiles Martin (`mato-grosso.pmtiles`),
     * espelhando `public/assets/map/mt-local-style.json` do frontend web.
     */
    fun buildMtVectorStyleJson(tilesBaseUrl: String): String {
        val base = tilesBaseUrl.trim().trimEnd('/')
        val tileTemplate = "$base/mato-grosso/{z}/{x}/{y}"
        return """
        {
          "version": 8,
          "name": "Mato Grosso Vetorial Local (Martin)",
          "glyphs": "https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf",
          "sources": {
            "openmaptiles": {
              "type": "vector",
              "tiles": ["$tileTemplate"],
              "minzoom": 0,
              "maxzoom": 14,
              "bounds": [$MT_MIN_LON, $MT_MIN_LAT, $MT_MAX_LON, $MT_MAX_LAT]
            }
          },
          "layers": [
            { "id": "background", "type": "background", "paint": { "background-color": "#f4f6fa" } },
            { "id": "landcover", "type": "fill", "source": "openmaptiles", "source-layer": "landcover", "paint": { "fill-color": "#e6efe6", "fill-opacity": 0.65 } },
            { "id": "park", "type": "fill", "source": "openmaptiles", "source-layer": "park", "paint": { "fill-color": "#d3ebd3", "fill-opacity": 0.7 } },
            { "id": "water", "type": "fill", "source": "openmaptiles", "source-layer": "water", "paint": { "fill-color": "#a8d2f0" } },
            { "id": "waterway", "type": "line", "source": "openmaptiles", "source-layer": "waterway", "paint": { "line-color": "#8ac0e8", "line-width": 1.5 } },
            { "id": "building", "type": "fill", "source": "openmaptiles", "source-layer": "building", "minzoom": 13, "paint": { "fill-color": "#d6dce6", "fill-outline-color": "#bcc5d4" } },
            { "id": "boundary", "type": "line", "source": "openmaptiles", "source-layer": "boundary", "paint": { "line-color": "#1B3281", "line-dasharray": [3, 2], "line-width": 1.2, "line-opacity": 0.65 } },
            { "id": "roads-minor", "type": "line", "source": "openmaptiles", "source-layer": "transportation", "filter": ["in", "class", "minor", "service", "track"], "paint": { "line-color": "#ffffff", "line-width": 1.6 } },
            { "id": "roads-major", "type": "line", "source": "openmaptiles", "source-layer": "transportation", "filter": ["in", "class", "primary", "secondary", "tertiary", "trunk", "motorway"], "paint": { "line-color": "#ffd97d", "line-width": 2.8 } },
            { "id": "road-labels", "type": "symbol", "source": "openmaptiles", "source-layer": "transportation_name", "minzoom": 13, "layout": { "symbol-placement": "line", "text-field": "{name}", "text-size": 10 }, "paint": { "text-color": "#394257", "text-halo-color": "#ffffff", "text-halo-width": 1.2 } },
            { "id": "place-labels", "type": "symbol", "source": "openmaptiles", "source-layer": "place", "layout": { "text-field": "{name}", "text-size": 12 }, "paint": { "text-color": "#1B3281", "text-halo-color": "#ffffff", "text-halo-width": 1.5 } }
          ]
        }
        """.trimIndent()
    }
}
