package br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo

import kotlin.math.PI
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
 * Validação geoespacial SRID 4326 (WGS 84), distância Haversine e geração do estilo MapLibre MT
 * compatível com o servidor de tiles vetoriais Martin (`mato-grosso.pmtiles`) e fallback OpenFreeMap.
 */
object GeoValidator {

    const val CUIABA_LAT = -15.6014
    const val CUIABA_LON = -56.0979

    const val MT_MIN_LAT = -18.04
    const val MT_MAX_LAT = -7.35
    const val MT_MIN_LON = -61.64
    const val MT_MAX_LON = -50.22

    const val OPEN_FREE_MAP_LIBERTY_STYLE = "https://tiles.openfreemap.org/styles/liberty"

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
        val earthRadiusMeters = 6_371_000.0
        val dLat = (lat2 - lat1) * PI / 180.0
        val dLon = (lon2 - lon1) * PI / 180.0
        val rLat1 = lat1 * PI / 180.0
        val rLat2 = lat2 * PI / 180.0

        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(rLat1) * cos(rLat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
        return earthRadiusMeters * c
    }

    fun formatCoordinate(value: Double, decimals: Int = 6): String {
        var factor = 1.0
        repeat(decimals) { factor *= 10.0 }
        val rounded = round(value * factor) / factor
        return rounded.toString()
    }

    fun formatPair(latitude: Double?, longitude: Double?): String {
        if (!isValid(latitude, longitude)) return "Sem coordenadas"
        return "${formatCoordinate(latitude!!, 5)}, ${formatCoordinate(longitude!!, 5)}"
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
