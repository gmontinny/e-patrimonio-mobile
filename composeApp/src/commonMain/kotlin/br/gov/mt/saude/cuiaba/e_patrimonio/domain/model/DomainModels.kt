package br.gov.mt.saude.cuiaba.e_patrimonio.domain.model

import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.PermissaoUsuario

enum class SituacaoPatrimonio(val codigo: Int, val label: String, val apiValue: String) {
    DOADO(1, "DOADO", "ATIVO"),
    NOVO(2, "NOVO", "ATIVO"),
    USADO(3, "USADO", "ATIVO"),
    QUEBRADO(4, "QUEBRADO", "INATIVO");

    companion object {
        fun fromCodigo(codigo: Int): SituacaoPatrimonio? =
            entries.firstOrNull { it.codigo == codigo }

        fun fromApi(apiValue: String?): SituacaoPatrimonio =
            if (apiValue.equals("INATIVO", ignoreCase = true)) QUEBRADO else USADO
    }
}

enum class ModalidadeBaixa(val apiValue: String, val label: String) {
    ALIENACAO_LEILAO("ALIENACAO_LEILAO", "Alienação / Leilão"),
    DOACAO("DOACAO", "Doação"),
    PERMUTA("PERMUTA", "Permuta"),
    INUTILIZACAO("INUTILIZACAO", "Inutilização / Descarte"),
    EXTRAVIO_FURTO("EXTRAVIO_FURTO", "Extravio ou Furto"),
    SINISTRO("SINISTRO", "Sinistro"),
    TRANSFERENCIA_EXTERNA("TRANSFERENCIA_EXTERNA", "Transferência Externa");

    companion object {
        fun fromApi(value: String?): ModalidadeBaixa =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: INUTILIZACAO
    }
}

enum class SituacaoTransferencia(val apiValue: String, val label: String) {
    EM_TRANSITO("EM_TRANSITO", "Em Trânsito"),
    RECEBIDA("RECEBIDA", "Recebida"),
    RECUSADA("RECUSADA", "Recusada");

    companion object {
        fun fromApi(value: String?): SituacaoTransferencia =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: EM_TRANSITO
    }
}

enum class ResultadoInventario(val apiValue: String, val label: String) {
    ENCONTRADO("ENCONTRADO", "Encontrado"),
    NAO_LOCALIZADO("NAO_LOCALIZADO", "Não Localizado"),
    OUTRO_SETOR("OUTRO_SETOR", "Outro Setor"),
    SEM_TOMBAMENTO("SEM_TOMBAMENTO", "Sem Tombamento");

    companion object {
        fun fromApi(value: String?): ResultadoInventario =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: ENCONTRADO
    }
}

enum class TipoIncorporacao(val apiValue: String, val label: String) {
    COMPRA("COMPRA", "Compra"),
    DOACAO("DOACAO", "Doação"),
    TRANSFERENCIA_EXTERNA("TRANSFERENCIA_EXTERNA", "Transferência Externa"),
    COMODATO("COMODATO", "Comodato"),
    CONSTRUCAO("CONSTRUCAO", "Construção / Produção Própria"),
    INVENTARIO("INVENTARIO", "Incorporação por Inventário")
}

enum class EstadoConservacao(val apiValue: String, val label: String) {
    NOVO("NOVO", "Novo"),
    BOM("BOM", "Bom"),
    REGULAR("REGULAR", "Regular"),
    RUIM("RUIM", "Ruim"),
    INSERVIVEL("INSERVIVEL", "Inservível")
}

enum class ClassificacaoInservibilidade(val apiValue: String, val label: String) {
    OCIOSO("OCIOSO", "Ocioso"),
    RECUPERAVEL("RECUPERAVEL", "Recuperável"),
    ANTIECONOMICO("ANTIECONOMICO", "Antieconômico"),
    IRRECUPERAVEL("IRRECUPERAVEL", "Irrecuperável")
}

/**
 * Helper RBAC baseado nas permissões retornadas por `GET /api/v1/accounts/{userId}/permissoes`.
 * Em modo offline sem permissões sincronizadas ainda, permite consulta e operações locais básicas.
 */
data class RbacPermissions(
    val permissionsByResource: Map<String, PermissaoUsuario> = emptyMap(),
    val isOfflineFallback: Boolean = false
) {
    fun canConsult(resource: String): Boolean {
        if (isOfflineFallback || permissionsByResource.isEmpty()) return true
        return permissionsByResource[resource.lowercase()]?.consultar ?: false
    }

    fun canInsert(resource: String): Boolean {
        if (isOfflineFallback || permissionsByResource.isEmpty()) return true
        return permissionsByResource[resource.lowercase()]?.inserir ?: false
    }

    fun canUpdate(resource: String): Boolean {
        if (isOfflineFallback || permissionsByResource.isEmpty()) return true
        return permissionsByResource[resource.lowercase()]?.alterar ?: false
    }

    fun canDelete(resource: String): Boolean {
        if (isOfflineFallback || permissionsByResource.isEmpty()) return true
        return permissionsByResource[resource.lowercase()]?.excluir ?: false
    }

    companion object {
        const val RESOURCE_PATRIMONIO = "patrimonio"
        const val RESOURCE_CATALOGO = "catalogo"
        const val RESOURCE_ACCOUNTS = "accounts"
        const val RESOURCE_INTEGRACAO_TCE = "integracao_tce"

        fun fromList(list: List<PermissaoUsuario>, isOfflineFallback: Boolean = false): RbacPermissions =
            RbacPermissions(
                permissionsByResource = list.associateBy { it.recursoNome.lowercase() },
                isOfflineFallback = isOfflineFallback
            )
    }
}

data class PendingSyncSummary(
    val grupos: Int = 0,
    val subGrupos: Int = 0,
    val materiais: Int = 0,
    val marcas: Int = 0,
    val modelos: Int = 0,
    val baixas: Int = 0,
    val transferencias: Int = 0,
    val patrimonios: Int = 0,
    val termos: Int = 0,
    val inventarios: Int = 0,
    val inventarioItens: Int = 0,
    val conflitos: Int = 0,
    val erros: Int = 0
) {
    val total: Int
        get() = grupos + subGrupos + materiais + marcas + modelos +
            baixas + transferencias + patrimonios + termos + inventarios + inventarioItens
}

data class DashboardStats(
    val totalPatrimonios: Int = 0,
    val totalBaixas: Int = 0,
    val totalTransferencias: Int = 0,
    val totalGrupos: Int = 0,
    val pendingSummary: PendingSyncSummary = PendingSyncSummary()
)

sealed interface SyncState {
    data object Idle : SyncState
    data class Loading(val message: String, val progress: Float? = null) : SyncState
    data class Success(val message: String, val suggestSyncAfterUpload: Boolean = false) : SyncState
    data class Error(val message: String) : SyncState
}
