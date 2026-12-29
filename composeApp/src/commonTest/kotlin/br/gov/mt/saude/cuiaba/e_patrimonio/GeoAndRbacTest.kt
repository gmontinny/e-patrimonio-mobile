package br.gov.mt.saude.cuiaba.e_patrimonio

import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.PermissaoUsuario
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoPoint
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoValidator
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.MapPin
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.MapRoute
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.RbacPermissions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
