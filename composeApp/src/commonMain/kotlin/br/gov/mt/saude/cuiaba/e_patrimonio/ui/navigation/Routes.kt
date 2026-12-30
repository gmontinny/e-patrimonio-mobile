package br.gov.mt.saude.cuiaba.e_patrimonio.ui.navigation

enum class AppSection(val route: String, val title: String, val shortLabel: String) {
    HOME("home", "Início", "Início"),
    PATRIMONIO("patrimonio", "Patrimônio", "Bens"),
    IMOVEIS("imoveis", "Imóveis / Vistoria", "Imóveis"),
    INVENTARIO("inventario", "Inventário Físico", "Invent."),
    TRANSFERENCIA("transferencia", "Transferência", "Transf."),
    BAIXA("baixa", "Baixa Patrimonial", "Baixa"),
    SYNC_CENTER("sync_center", "Central de Sincronização", "Sync"),
    GRUPO("grupo", "Grupo", "Grupo"),
    SUBGRUPO("subgrupo", "SubGrupo", "SubGrp"),
    MATERIAL("material", "Material", "Mater."),
    MARCA("marca", "Marca", "Marca"),
    MODELO("modelo", "Modelo", "Modelo")
}

object ScannerRoute {
    const val BASE = "scanner"
    const val ARG_TARGET = "target"
    const val PATTERN = "$BASE/{$ARG_TARGET}"

    fun create(target: String): String = "$BASE/$target"
}
