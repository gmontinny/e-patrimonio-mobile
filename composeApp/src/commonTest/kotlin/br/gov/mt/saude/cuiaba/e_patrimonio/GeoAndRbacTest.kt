package br.gov.mt.saude.cuiaba.e_patrimonio

import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.PermissaoUsuario
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoPoint
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoValidator
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.MapPin
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.MapRoute
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.RbacPermissions
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.TipoAnexo
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.TipoImovel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GeoAndRbacTest {

    @Test
    fun geoValidatorValidatesSrid4326Coordinates() {
        assertTrue(GeoValidator.isValid(-15.5989, -56.0949)) // Cuiabá
        assertTrue(GeoValidator.isValid(-90.0, -180.0))
        assertTrue(GeoValidator.isValid(90.0, 180.0))

        assertFalse(GeoValidator.isValid(null, -56.0))
        assertFalse(GeoValidator.isValid(-15.5, null))
        assertFalse(GeoValidator.isValid(-90.1, -56.0))
        assertFalse(GeoValidator.isValid(-15.5, 181.0))
        assertFalse(GeoValidator.isValid(Double.NaN, -56.0))
        assertFalse(GeoValidator.isValid(Double.POSITIVE_INFINITY, -56.0))
    }

    @Test
    fun geoValidatorDetectsMatoGrossoBounds() {
        assertTrue(GeoValidator.isWithinMatoGrosso(-15.5989, -56.0949)) // Cuiabá
        assertTrue(GeoValidator.isWithinMatoGrosso(-11.8642, -55.5050)) // Sinop
        assertTrue(GeoValidator.isWithinMatoGrosso(-16.4708, -54.6356)) // Rondonópolis

        assertFalse(GeoValidator.isWithinMatoGrosso(-23.5505, -46.6333)) // São Paulo
        assertFalse(GeoValidator.isWithinMatoGrosso(-15.7939, -47.8828)) // Brasília
    }

    @Test
    fun haversineComputesRealisticDistances() {
        val zero = GeoValidator.haversineDistanceMeters(-15.5989, -56.0949, -15.5989, -56.0949)
        assertEquals(0.0, zero, 0.01)

        // Cuiabá (Centro) -> Várzea Grande (Centro) ~6 a 10 km
        val cuiabaToVg = GeoValidator.haversineDistanceMeters(-15.5989, -56.0949, -15.6467, -56.1326)
        assertTrue(cuiabaToVg in 5_000.0..10_000.0, "Distância esperada entre 5 km e 10 km, obtida: $cuiabaToVg m")
    }

    @Test
    fun geoJsonAndVectorStyleBuildersProduceValidStructures() {
        val pinsJson = GeoValidator.buildPinsGeoJson(
            listOf(MapPin(id = "102030", title = "Notebook \"Dell\"", latitude = -15.5989, longitude = -56.0949))
        )
        assertTrue(pinsJson.contains("\"type\":\"FeatureCollection\""))
        assertTrue(pinsJson.contains("-56.0949,-15.5989"))

        val routeJson = GeoValidator.buildRouteGeoJson(
            MapRoute(
                origin = GeoPoint(-15.5698, -56.0715),
                destination = GeoPoint(-15.5989, -56.0949)
            )
        )
        assertTrue(routeJson.contains("\"type\":\"LineString\""))

        val styleJson = GeoValidator.buildMtVectorStyleJson("http://10.0.2.2:3000/")
        assertTrue(styleJson.contains("http://10.0.2.2:3000/mato-grosso/{z}/{x}/{y}"))
        assertFalse(styleJson.contains("3000//mato-grosso"))
    }

    @Test
    fun multiPolygonBuilderAreaAndPointInPolygonWorkAccurately() {
        // Menos de 3 vértices não forma polígono
        assertNull(
            GeoValidator.buildMultiPolygonGeoJson(
                listOf(GeoPoint(-15.60, -56.10), GeoPoint(-15.60, -56.09))
            )
        )

        // Quadrado ~0.001° x 0.001° em Cuiabá (~111m x ~107m ≈ 11.900 m²)
        val square = listOf(
            GeoPoint(-15.600, -56.100),
            GeoPoint(-15.600, -56.099),
            GeoPoint(-15.599, -56.099),
            GeoPoint(-15.599, -56.100)
        )
        val multiPolygon = GeoValidator.buildMultiPolygonGeoJson(square)
        assertNotNull(multiPolygon)
        assertTrue(multiPolygon.contains("\"type\":\"MultiPolygon\""))

        val areaM2 = GeoValidator.estimatePolygonAreaM2(square)
        assertTrue(areaM2 in 11_000.0..13_000.0, "Área esperada ~11.900 m², obtida: $areaM2 m²")

        // Ponto interno e externo
        assertEquals(true, GeoValidator.isPointInsideGeoJsonPolygon(-15.5995, -56.0995, multiPolygon))
        assertEquals(false, GeoValidator.isPointInsideGeoJsonPolygon(-15.6050, -56.0995, multiPolygon))

        // Centróide aproximado
        val centroid = GeoValidator.extractCentroidFromGeoJson(multiPolygon)
        assertNotNull(centroid)
        assertEquals(-15.5995, centroid.latitude, 0.0001)
        assertEquals(-56.0995, centroid.longitude, 0.0001)

        // Normalização para FeatureCollection (MapLibre)
        val normalized = GeoValidator.normalizePolygonsFeatureCollection(multiPolygon)
        assertTrue(normalized.contains("\"type\":\"FeatureCollection\""))
        assertTrue(normalized.contains("\"type\":\"MultiPolygon\""))
    }

    @Test
    fun pointInPolygonRespectsInternalHoles() {
        // Polígono 0..10 com buraco interno 3..7
        val polygonWithHole = """
            {
              "type": "Feature",
              "properties": {},
              "geometry": {
                "type": "Polygon",
                "coordinates": [
                  [[0.0, 0.0], [10.0, 0.0], [10.0, 10.0], [0.0, 10.0], [0.0, 0.0]],
                  [[3.0, 3.0], [7.0, 3.0], [7.0, 7.0], [3.0, 7.0], [3.0, 3.0]]
                ]
              }
            }
        """.trimIndent()

        // Na borda interna (fora do buraco) -> dentro
        assertEquals(true, GeoValidator.isPointInsideGeoJsonPolygon(1.0, 1.0, polygonWithHole))
        // Dentro do buraco -> fora
        assertEquals(false, GeoValidator.isPointInsideGeoJsonPolygon(5.0, 5.0, polygonWithHole))
        // Completamente fora -> fora
        assertEquals(false, GeoValidator.isPointInsideGeoJsonPolygon(12.0, 5.0, polygonWithHole))
    }

    @Test
    fun domainRulesEnforceProbativeAnexosAndNbcTsp07Imoveis() {
        assertTrue(TipoAnexo.LAUDO_BAIXA.isProbatorio)
        assertTrue(TipoAnexo.BOLETIM_OCORRENCIA.isProbatorio)
        assertTrue(TipoAnexo.TERMO_ASSINADO.isProbatorio)
        assertFalse(TipoAnexo.NOTA_FISCAL.isProbatorio)
        assertFalse(TipoAnexo.FOTO_ADICIONAL.isProbatorio)

        assertFalse(TipoImovel.TERRENO.depreciavelPadrao)
        assertFalse(TipoImovel.GLEBA.depreciavelPadrao)
        assertTrue(TipoImovel.EDIFICACAO.depreciavelPadrao)
        assertTrue(TipoImovel.SALA_COMERCIAL.depreciavelPadrao)

        val secComSigla = br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Secretaria(
            idsecretaria = 1,
            nomsecretaria = "Secretaria de Estado de Saúde",
            sigla = "ses",
            unidadeGestoraId = 5
        )
        assertEquals("SES - Secretaria de Estado de Saúde", secComSigla.displayLabel())

        val secSemSigla = br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Secretaria(
            idsecretaria = 2,
            nomsecretaria = "Secretaria Geral",
            sigla = null
        )
        assertEquals("Secretaria Geral", secSemSigla.displayLabel())

        assertEquals("-15.601400", GeoValidator.formatCoordinateFixed(-15.6014, 6))
        assertEquals("-15.601400, -56.097900", GeoValidator.formatPair(-15.6014, -56.0979))
    }

    @Test
    fun rbacPermissionsEnforcesActionsAndOfflineFallback() {
        val onlinePerms = RbacPermissions.fromList(
            listOf(
                PermissaoUsuario(
                    recursoNome = "patrimonio",
                    consultar = true,
                    inserir = true,
                    alterar = false,
                    excluir = false
                )
            ),
            isOfflineFallback = false
        )
        assertTrue(onlinePerms.canConsult("PATRIMONIO"))
        assertTrue(onlinePerms.canInsert("patrimonio"))
        assertFalse(onlinePerms.canUpdate("patrimonio"))
        assertFalse(onlinePerms.canDelete("patrimonio"))
        assertFalse(onlinePerms.canConsult("integracao_tce"))

        val offlineFallback = RbacPermissions(isOfflineFallback = true)
        assertTrue(offlineFallback.canConsult("patrimonio"))
        assertTrue(offlineFallback.canInsert("patrimonio"))
        assertTrue(offlineFallback.canUpdate("patrimonio"))
    }
}
