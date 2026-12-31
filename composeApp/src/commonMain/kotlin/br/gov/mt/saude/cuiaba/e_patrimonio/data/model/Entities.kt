package br.gov.mt.saude.cuiaba.e_patrimonio.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Usuario(
    @SerialName("idusuario") val idusuario: String = "",
    @SerialName("nomusuario") val nomusuario: String = "",
    @SerialName("cpfusuario") val cpfusuario: String = "",
    @SerialName("emailusuario") val emailusuario: String = "",
    @SerialName("imagemusuario") val imagemusuario: String? = null,
    @SerialName("local_avatar_path") val localAvatarPath: String? = null,
    @SerialName("statususuario") val statususuario: Int = 1,
    @SerialName("tipousuario") val tipousuario: Int = 1,
    @SerialName("datausuario") val datausuario: String = "",
    @SerialName("role_id") val roleId: String? = null,
    @SerialName("role_nome") val roleNome: String? = null,
    @SerialName("version") val version: Long = 0
)

@Serializable
data class PermissaoUsuario(
    val recursoNome: String,
    val recursoId: Long = 0,
    val inserir: Boolean = false,
    val consultar: Boolean = false,
    val alterar: Boolean = false,
    val excluir: Boolean = false,
    val version: Long = 0
)

@Serializable
data class Ente(
    val id: Long = 0,
    val nome: String = "",
    val uf: String = "MT",
    val codigoIbge: String? = null,
    val esfera: String = "ESTADUAL",
    val cnpj: String? = null,
    val version: Long = 0
)

@Serializable
data class UnidadeGestora(
    val id: Long = 0,
    val enteId: Long = 0,
    val codigo: String = "",
    val nome: String = "",
    val version: Long = 0
)

@Serializable
data class Grupo(
    @SerialName("idgrupo") val idgrupo: Long = 0,
    @SerialName("descgrupo") val descgrupo: String = "",
    @SerialName("flag") val flag: Int = 0,
    @SerialName("version") val version: Long = 0
)

@Serializable
data class SubGrupo(
    @SerialName("idsubgrupo") val idsubgrupo: Long = 0,
    @SerialName("idgrupo") val idgrupo: Int = 0,
    @SerialName("descsubgrupo") val descsubgrupo: String = "",
    @SerialName("flag") val flag: Int = 0,
    @SerialName("version") val version: Long = 0
)

@Serializable
data class Material(
    @SerialName("idmaterial") val idmaterial: Long = 0,
    @SerialName("idsubgrupo") val idsubgrupo: Int = 0,
    @SerialName("descmaterial") val descmaterial: String = "",
    @SerialName("flag") val flag: Int = 0,
    @SerialName("version") val version: Long = 0
)

@Serializable
data class Marca(
    @SerialName("idmarca") val idmarca: Long = 0,
    @SerialName("descmarca") val descmarca: String = "",
    @SerialName("flag") val flag: Int = 0,
    @SerialName("version") val version: Long = 0
)

@Serializable
data class Modelo(
    @SerialName("idmodelo") val idmodelo: Long = 0,
    @SerialName("idmarca") val idmarca: Int = 0,
    @SerialName("descmodelo") val descmodelo: String = "",
    @SerialName("flag") val flag: Int = 0,
    @SerialName("version") val version: Long = 0
)

@Serializable
data class Patrimonio(
    @SerialName("idpatrimonio") val idpatrimonio: String = "",
    @SerialName("idmaterial") val idmaterial: Int = 0,
    @SerialName("idmodelo") val idmodelo: Int = 0,
    @SerialName("idlocal") val idlocal: Int = 0,
    @SerialName("idfornecedor") val idfornecedor: Int = 0,
    @SerialName("numeroarquivo") val numeroarquivo: Int = 0,
    @SerialName("situacaopatrimonio") val situacaopatrimonio: Int = 2,
    @SerialName("serialpatrimonio") val serialpatrimonio: String? = null,
    @SerialName("statusbaixa") val statusbaixa: Int = 0,
    @SerialName("obspatrimonio") val obspatrimonio: String? = null,
    @SerialName("imagem") val imagem: String? = null,
    @SerialName("local_file_path") val localFilePath: String? = null,
    @SerialName("remote_object_key") val remoteObjectKey: String? = null,
    @SerialName("sha256") val sha256: String? = null,
    @SerialName("media_sync_status") val mediaSyncStatus: String = "NONE",
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null,
    @SerialName("situacao_api") val situacaoApi: String = "ATIVO",
    @SerialName("ente_id") val enteId: Long? = null,
    @SerialName("unidade_gestora_id") val unidadeGestoraId: Long? = null,
    @SerialName("conta_pcasp") val contaPcasp: String? = null,
    @SerialName("tipo_incorporacao") val tipoIncorporacao: String? = null,
    @SerialName("data_aquisicao") val dataAquisicao: String? = null,
    @SerialName("numero_empenho") val numeroEmpenho: String? = null,
    @SerialName("nota_fiscal") val notaFiscal: String? = null,
    @SerialName("estado_conservacao") val estadoConservacao: String? = null,
    @SerialName("classificacao_inservibilidade") val classificacaoInservibilidade: String? = null,
    @SerialName("depreciavel") val depreciavel: Boolean = true,
    @SerialName("flag") val flag: Int = 0,
    @SerialName("version") val version: Long = 0
)

@Serializable
data class Secretaria(
    @SerialName("idsecretaria") val idsecretaria: Long = 0,
    @SerialName("nomsecretaria") val nomsecretaria: String = "",
    @SerialName("sigla") val sigla: String? = null,
    @SerialName("unidade_gestora_id") val unidadeGestoraId: Long? = null,
    @SerialName("flag") val flag: Int = 0,
    @SerialName("version") val version: Long = 0
) {
    fun displayLabel(): String {
        val cleanSigla = sigla?.trim()?.takeIf { it.isNotEmpty() }?.uppercase()
        return if (cleanSigla != null) "$cleanSigla - $nomsecretaria" else nomsecretaria
    }
}

@Serializable
data class Setor(
    @SerialName("idsetor") val idsetor: Long = 0,
    @SerialName("idsecretaria") val idsecretaria: Int = 0,
    @SerialName("nomsetor") val nomsetor: String = "",
    @SerialName("flag") val flag: Int = 0,
    @SerialName("version") val version: Long = 0
)

@Serializable
data class Local(
    @SerialName("idlocal") val idlocal: Long = 0,
    @SerialName("desclocal") val desclocal: String = "",
    @SerialName("idsetor") val idsetor: Int = 0,
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null,
    @SerialName("flag") val flag: Int = 0,
    @SerialName("version") val version: Long = 0
)

@Serializable
data class Fornecedor(
    @SerialName("idfornecedor") val idfornecedor: Long = 0,
    @SerialName("razaosocial") val razaosocial: String = "",
    @SerialName("nomefantasia") val nomefantasia: String = "",
    @SerialName("cnpjfornecedor") val cnpjfornecedor: String = "",
    @SerialName("enderecofornecedor") val enderecofornecedor: String = "",
    @SerialName("bairrofornecedor") val bairrofornecedor: String = "",
    @SerialName("emailfornecedor") val emailfornecedor: String = "",
    @SerialName("telefonefornecedor") val telefonefornecedor: String? = null,
    @SerialName("celularfornecedor") val celularfornecedor: String? = null,
    @SerialName("contatofornecedor") val contatofornecedor: String? = null,
    @SerialName("flag") val flag: Int = 0,
    @SerialName("version") val version: Long = 0
)

@Serializable
data class Baixa(
    @SerialName("idbaixa") val idbaixa: Long = 0,
    @SerialName("databaixa") val databaixa: String = "",
    @SerialName("horabaixa") val horabaixa: String = "",
    @SerialName("usuario_id") val usuarioId: String = "",
    @SerialName("idpatrimonio") val idpatrimonio: String = "",
    @SerialName("modalidade") val modalidade: String = "INUTILIZACAO",
    @SerialName("processo_administrativo") val processoAdministrativo: String = "",
    @SerialName("laudo_ata") val laudoAta: String? = null,
    @SerialName("valor_contabil_baixado") val valorContabilBaixado: Double? = null,
    @SerialName("flag") val flag: Int = 0,
    @SerialName("version") val version: Long = 0
)

@Serializable
data class Transferencia(
    @SerialName("idtransferencia") val idtransferencia: Long = 0,
    @SerialName("idsetororigem") val idsetororigem: Int = 0,
    @SerialName("idsetordestino") val idsetordestino: Int = 0,
    @SerialName("local_origem_id") val localOrigemId: Long = 0,
    @SerialName("local_destino_id") val localDestinoId: Long = 0,
    @SerialName("idpatrimonio") val idpatrimonio: String = "",
    @SerialName("datatransferencia") val datatransferencia: String = "",
    @SerialName("horatransferencia") val horatransferencia: String = "",
    @SerialName("usuario_id") val usuarioId: String = "",
    @SerialName("situacao") val situacao: String = "EM_TRANSITO",
    @SerialName("motivo") val motivo: String? = null,
    @SerialName("lat_origem") val latOrigem: Double? = null,
    @SerialName("lon_origem") val lonOrigem: Double? = null,
    @SerialName("lat_destino") val latDestino: Double? = null,
    @SerialName("lon_destino") val lonDestino: Double? = null,
    @SerialName("flag") val flag: Int = 0,
    @SerialName("version") val version: Long = 0
)

@Serializable
data class TermoResponsabilidade(
    val id: Long = 0,
    val bemId: String = "",
    val guardiaoUserId: String = "",
    val guardiaoNome: String? = null,
    val situacao: String = "VIGENTE",
    val dataEmissao: String = "",
    val dataEncerramento: String? = null,
    val version: Long = 0,
    val flag: Int = 0
)

@Serializable
data class InventarioAnual(
    val id: Long = 0,
    val unidadeGestoraId: Long = 0,
    val exercicio: Int = 2026,
    val numeroPortaria: String = "",
    val situacao: String = "ABERTO",
    val dataInicio: String = "",
    val dataEncerramento: String? = null,
    val version: Long = 0,
    val flag: Int = 0
)

@Serializable
data class InventarioItem(
    val id: Long = 0,
    val inventarioId: Long = 0,
    val bemId: String = "",
    val resultado: String = "ENCONTRADO",
    val observacao: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val fotoLocalPath: String? = null,
    val fotoSha256: String? = null,
    val registradoEm: String = "",
    val version: Long = 0,
    val flag: Int = 0
)

@Serializable
data class BemAnexo(
    val id: Long = 0,
    val remoteId: Long? = null,
    val bemId: String = "",
    val tipoAnexo: String = "OUTRO",
    val descricao: String? = null,
    val nomeOriginal: String = "",
    val contentType: String = "application/octet-stream",
    val tamanhoBytes: Long = 0,
    val localFilePath: String? = null,
    val remoteObjectKey: String? = null,
    val sha256: String? = null,
    val mediaSyncStatus: String = "PENDING_UPLOAD",
    val uploadedBy: String? = null,
    val uploadedAt: String? = null,
    val version: Long = 0
)

@Serializable
data class BemImovel(
    val bemId: String = "",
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
    val geojsonPoligono: String? = null,
    val version: Long = 0,
    val flag: Int = 0
)

@Serializable
data class AjusteValorContabil(
    val id: Long = 0,
    val bemId: String = "",
    val tipo: String = "REAVALIACAO",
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

@Serializable
data class SyncQueueItem(
    val id: Long = 0,
    val entityType: String = "",
    val entityId: String = "",
    val operation: String = "CREATE",
    val payloadJson: String = "",
    val version: Long = 0,
    val status: String = "PENDING", // PENDING, CONFLICT, ERROR, DONE
    val errorMessage: String? = null,
    val httpStatus: Int? = null,
    val correlationId: String? = null,
    val createdAt: Long = 0,
    val updatedAt: Long = 0
)
