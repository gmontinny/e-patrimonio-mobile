package br.gov.mt.saude.cuiaba.e_patrimonio.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import br.gov.mt.saude.cuiaba.e_patrimonio.data.local.toModel
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.AjusteValorContabil
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Baixa
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.BemAnexo
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.BemImovel
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Ente
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Fornecedor
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Grupo
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.InventarioAnual
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.InventarioItem
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Local
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Marca
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Material
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Modelo
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Patrimonio
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Secretaria
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Setor
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.SubGrupo
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.TermoResponsabilidade
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Transferencia
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.UnidadeGestora
import br.gov.mt.saude.cuiaba.e_patrimonio.db.EPatrimonioDatabase
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.MediaSyncStatus
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.ModalidadeBaixa
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.ResultadoInventario
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.SituacaoPatrimonio
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.SituacaoTransferencia
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.TipoAnexo
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.currentDateIso
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.currentTimeHhMmSs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class PatrimonioDetalhado(
    val patrimonio: Patrimonio,
    val ente: Ente? = null,
    val unidadeGestora: UnidadeGestora? = null,
    val secretaria: Secretaria?,
    val setor: Setor?,
    val local: Local?,
    val grupo: Grupo?,
    val subGrupo: SubGrupo?,
    val material: Material?,
    val marca: Marca?,
    val modelo: Modelo?,
    val fornecedor: Fornecedor?
)

class PatrimonioRepository(
    private val database: EPatrimonioDatabase
) {
    private val q = database.ePatrimonioQueries

    // --- Reactive Flows ---
    fun observarEntes(): Flow<List<Ente>> =
        q.selectAllEntes().asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun observarUnidadesGestoras(): Flow<List<UnidadeGestora>> =
        q.selectAllUnidadesGestoras().asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun observarGrupos(): Flow<List<Grupo>> =
        q.selectAllGrupos().asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun pesquisarGrupos(termo: String): Flow<List<Grupo>> =
        if (termo.isBlank()) observarGrupos()
        else q.searchGruposByDesc(termo).asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun observarSubGrupos(): Flow<List<SubGrupo>> =
        q.selectAllSubGrupos().asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun pesquisarSubGrupos(termo: String): Flow<List<SubGrupo>> =
        if (termo.isBlank()) observarSubGrupos()
        else q.searchSubGruposByDesc(termo).asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun observarMateriais(): Flow<List<Material>> =
        q.selectAllMateriais().asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun pesquisarMateriais(termo: String): Flow<List<Material>> =
        if (termo.isBlank()) observarMateriais()
        else q.searchMateriaisByDesc(termo).asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun observarMarcas(): Flow<List<Marca>> =
        q.selectAllMarcas().asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun pesquisarMarcas(termo: String): Flow<List<Marca>> =
        if (termo.isBlank()) observarMarcas()
        else q.searchMarcasByDesc(termo).asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun observarModelos(): Flow<List<Modelo>> =
        q.selectAllModelos().asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun pesquisarModelos(termo: String): Flow<List<Modelo>> =
        if (termo.isBlank()) observarModelos()
        else q.searchModelosByDesc(termo).asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun observarSecretarias(): Flow<List<Secretaria>> =
        q.selectAllSecretarias().asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun observarLocais(): Flow<List<Local>> =
        q.selectAllLocais().asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun observarFornecedores(): Flow<List<Fornecedor>> =
        q.selectAllFornecedores().asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun observarPatrimonios(): Flow<List<Patrimonio>> =
        q.selectAllPatrimonios().asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun pesquisarPatrimonios(termo: String, porNumero: Boolean): Flow<List<Patrimonio>> =
        if (termo.isBlank()) observarPatrimonios()
        else q.searchPatrimoniosFiltered(porNumero = if (porNumero) 1L else 0L, termo = termo)
            .asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun observarBaixas(): Flow<List<Baixa>> =
        q.selectAllBaixas().asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun pesquisarBaixas(termo: String, porNumero: Boolean): Flow<List<Baixa>> =
        if (termo.isBlank()) observarBaixas()
        else q.searchBaixasFiltered(porNumero = if (porNumero) 1L else 0L, termo = termo)
            .asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun observarTransferencias(): Flow<List<Transferencia>> =
        q.selectAllTransferencias().asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun observarTransferenciasEmTransito(): Flow<List<Transferencia>> =
        q.selectTransferenciasEmTransito().asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun pesquisarTransferencias(termo: String, porNumero: Boolean): Flow<List<Transferencia>> =
        if (termo.isBlank()) observarTransferencias()
        else q.searchTransferenciasFiltered(porNumero = if (porNumero) 1L else 0L, termo = termo)
            .asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun observarInventarios(): Flow<List<InventarioAnual>> =
        q.selectAllInventarios().asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun observarItensInventario(inventarioId: Long): Flow<List<InventarioItem>> =
        q.selectItensByInventario(inventarioId).asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    // --- Lookups ---
    suspend fun listarUnidadesGestorasPorEnte(enteId: Long): List<UnidadeGestora> = withContext(Dispatchers.IO) {
        q.selectUnidadesGestorasByEnte(enteId).executeAsList().map { it.toModel() }
    }

    suspend fun listarSecretariasPorUnidadeGestora(unidadeGestoraId: Long): List<Secretaria> = withContext(Dispatchers.IO) {
        q.selectSecretariasByUnidadeGestora(unidadeGestoraId).executeAsList().map { it.toModel() }
    }

    suspend fun listarTodasSecretarias(): List<Secretaria> = withContext(Dispatchers.IO) {
        q.selectAllSecretarias().executeAsList().map { it.toModel() }
    }

    suspend fun listarSetoresPorSecretaria(idSecretaria: Int): List<Setor> = withContext(Dispatchers.IO) {
        q.selectSetoresBySecretaria(idSecretaria.toLong()).executeAsList().map { it.toModel() }
    }

    suspend fun listarLocaisPorSetor(idSetor: Int): List<Local> = withContext(Dispatchers.IO) {
        q.selectLocaisBySetor(idSetor.toLong()).executeAsList().map { it.toModel() }
    }

    suspend fun listarSubGruposPorGrupo(idGrupo: Int): List<SubGrupo> = withContext(Dispatchers.IO) {
        q.selectSubGruposByGrupo(idGrupo.toLong()).executeAsList().map { it.toModel() }
    }

    suspend fun listarMateriaisPorSubGrupo(idSubGrupo: Int): List<Material> = withContext(Dispatchers.IO) {
        q.selectMateriaisBySubGrupo(idSubGrupo.toLong()).executeAsList().map { it.toModel() }
    }

    suspend fun listarModelosPorMarca(idMarca: Int): List<Modelo> = withContext(Dispatchers.IO) {
        q.selectModelosByMarca(idMarca.toLong()).executeAsList().map { it.toModel() }
    }

    suspend fun buscarGrupoPorCodigo(id: Int): Grupo? = withContext(Dispatchers.IO) {
        q.selectGrupoById(id.toLong()).executeAsOneOrNull()?.toModel()
    }

    suspend fun buscarSubGrupoPorCodigo(id: Int): SubGrupo? = withContext(Dispatchers.IO) {
        q.selectSubGrupoById(id.toLong()).executeAsOneOrNull()?.toModel()
    }

    suspend fun buscarMarcaPorCodigo(id: Int): Marca? = withContext(Dispatchers.IO) {
        q.selectMarcaById(id.toLong()).executeAsOneOrNull()?.toModel()
    }

    suspend fun buscarLocalPorCodigo(id: Long): Local? = withContext(Dispatchers.IO) {
        q.selectLocalById(id).executeAsOneOrNull()?.toModel()
    }

    suspend fun buscarPatrimonioPorNumero(numero: String): Patrimonio? = withContext(Dispatchers.IO) {
        q.selectPatrimonioById(numero.trim()).executeAsOneOrNull()?.toModel()
    }

    suspend fun buscarPatrimonioPorNumeroOuSerial(numero: String, serial: String): Patrimonio? =
        withContext(Dispatchers.IO) {
            q.selectPatrimonioByIdOrSerial(numero = numero.trim(), serial = serial.trim())
                .executeAsOneOrNull()?.toModel()
        }

    suspend fun listarTransferenciasPorPatrimonio(bemId: String): List<Transferencia> =
        withContext(Dispatchers.IO) {
            q.selectTransferenciasByPatrimonio(bemId.trim()).executeAsList().map { it.toModel() }
        }

    suspend fun listarTermosPorPatrimonio(bemId: String): List<TermoResponsabilidade> =
        withContext(Dispatchers.IO) {
            q.selectTermosByPatrimonio(bemId.trim()).executeAsList().map { it.toModel() }
        }

    suspend fun buscarBaixaPorPatrimonio(bemId: String): Baixa? =
        withContext(Dispatchers.IO) {
            q.selectBaixaByPatrimonio(bemId.trim()).executeAsOneOrNull()?.toModel()
        }

    suspend fun resolverDetalhesPatrimonio(patrimonio: Patrimonio): PatrimonioDetalhado =
        withContext(Dispatchers.IO) {
            val ente = patrimonio.enteId?.let { q.selectEnteById(it).executeAsOneOrNull()?.toModel() }
            val ug = patrimonio.unidadeGestoraId?.let { q.selectUnidadeGestoraById(it).executeAsOneOrNull()?.toModel() }
            val local = q.selectLocalById(patrimonio.idlocal.toLong()).executeAsOneOrNull()?.toModel()
            val setor = local?.let { q.selectSetorById(it.idsetor.toLong()).executeAsOneOrNull()?.toModel() }
            val secretaria = setor?.let { q.selectSecretariaById(it.idsecretaria.toLong()).executeAsOneOrNull()?.toModel() }
            val material = q.selectMaterialById(patrimonio.idmaterial.toLong()).executeAsOneOrNull()?.toModel()
            val subGrupo = material?.let { q.selectSubGrupoById(it.idsubgrupo.toLong()).executeAsOneOrNull()?.toModel() }
            val grupo = subGrupo?.let { q.selectGrupoById(it.idgrupo.toLong()).executeAsOneOrNull()?.toModel() }
            val modelo = q.selectModeloById(patrimonio.idmodelo.toLong()).executeAsOneOrNull()?.toModel()
            val marca = modelo?.let { q.selectMarcaById(it.idmarca.toLong()).executeAsOneOrNull()?.toModel() }
            val fornecedor = q.selectFornecedorById(patrimonio.idfornecedor.toLong()).executeAsOneOrNull()?.toModel()

            PatrimonioDetalhado(
                patrimonio = patrimonio,
                ente = ente,
                unidadeGestora = ug,
                secretaria = secretaria,
                setor = setor,
                local = local,
                grupo = grupo,
                subGrupo = subGrupo,
                material = material,
                marca = marca,
                modelo = modelo,
                fornecedor = fornecedor
            )
        }

    // --- Georreferenciamento de Local ---
    suspend fun atualizarCoordenadaLocal(localId: Long, latitude: Double, longitude: Double) =
        withContext(Dispatchers.IO) {
            q.updateLocalCoordenada(
                latitude = latitude,
                longitude = longitude,
                flag = 1L,
                idlocal = localId
            )
        }

    // --- CRUD Grupo ---
    suspend fun salvarGrupo(id: Long?, descricao: String) = withContext(Dispatchers.IO) {
        val normalized = descricao.trim().uppercase()
        if (id != null && id != 0L) {
            q.updateGrupo(descgrupo = normalized, flag = 1L, idgrupo = id)
        } else {
            q.insertNewGrupo(descgrupo = normalized, flag = 1L)
        }
    }

    suspend fun deletarGrupo(grupo: Grupo) = withContext(Dispatchers.IO) {
        q.deleteGrupo(grupo.idgrupo)
    }

    // --- CRUD SubGrupo ---
    suspend fun salvarSubGrupo(id: Long?, idGrupo: Int, descricao: String) = withContext(Dispatchers.IO) {
        val normalized = descricao.trim().uppercase()
        if (id != null && id != 0L) {
            q.updateSubGrupo(idgrupo = idGrupo.toLong(), descsubgrupo = normalized, flag = 1L, idsubgrupo = id)
        } else {
            q.insertNewSubGrupo(idgrupo = idGrupo.toLong(), descsubgrupo = normalized, flag = 1L)
        }
    }

    suspend fun deletarSubGrupo(subGrupo: SubGrupo) = withContext(Dispatchers.IO) {
        q.deleteSubGrupo(subGrupo.idsubgrupo)
    }

    // --- CRUD Material ---
    suspend fun salvarMaterial(id: Long?, idSubGrupo: Int, descricao: String) = withContext(Dispatchers.IO) {
        val normalized = descricao.trim().uppercase()
        if (id != null && id != 0L) {
            q.updateMaterial(idsubgrupo = idSubGrupo.toLong(), descmaterial = normalized, flag = 1L, idmaterial = id)
        } else {
            q.insertNewMaterial(idsubgrupo = idSubGrupo.toLong(), descmaterial = normalized, flag = 1L)
        }
    }

    suspend fun deletarMaterial(material: Material) = withContext(Dispatchers.IO) {
        q.deleteMaterial(material.idmaterial)
    }

    // --- CRUD Marca ---
    suspend fun salvarMarca(id: Long?, descricao: String) = withContext(Dispatchers.IO) {
        val normalized = descricao.trim().uppercase()
        if (id != null && id != 0L) {
            q.updateMarca(descmarca = normalized, flag = 1L, idmarca = id)
        } else {
            q.insertNewMarca(descmarca = normalized, flag = 1L)
        }
    }

    suspend fun deletarMarca(marca: Marca) = withContext(Dispatchers.IO) {
        q.deleteMarca(marca.idmarca)
    }

    // --- CRUD Modelo ---
    suspend fun salvarModelo(id: Long?, idMarca: Int, descricao: String) = withContext(Dispatchers.IO) {
        val normalized = descricao.trim().uppercase()
        if (id != null && id != 0L) {
            q.updateModelo(idmarca = idMarca.toLong(), descmodelo = normalized, flag = 1L, idmodelo = id)
        } else {
            q.insertNewModelo(idmarca = idMarca.toLong(), descmodelo = normalized, flag = 1L)
        }
    }

    suspend fun deletarModelo(modelo: Modelo) = withContext(Dispatchers.IO) {
        q.deleteModelo(modelo.idmodelo)
    }

    // --- CRUD Patrimônio ---
    suspend fun salvarPatrimonio(patrimonio: Patrimonio) = withContext(Dispatchers.IO) {
        val apiSituacao = SituacaoPatrimonio.fromCodigo(patrimonio.situacaopatrimonio)?.apiValue
            ?: patrimonio.situacaoApi
        q.insertOrReplacePatrimonio(
            idpatrimonio = patrimonio.idpatrimonio.trim(),
            idmaterial = patrimonio.idmaterial.toLong(),
            idmodelo = patrimonio.idmodelo.toLong(),
            idlocal = patrimonio.idlocal.toLong(),
            idfornecedor = patrimonio.idfornecedor.toLong(),
            numeroarquivo = patrimonio.numeroarquivo.toLong(),
            situacaopatrimonio = patrimonio.situacaopatrimonio.toLong(),
            serialpatrimonio = patrimonio.serialpatrimonio?.trim()?.uppercase(),
            statusbaixa = patrimonio.statusbaixa.toLong(),
            obspatrimonio = patrimonio.obspatrimonio?.trim(),
            imagem = patrimonio.remoteObjectKey ?: patrimonio.imagem,
            local_file_path = patrimonio.localFilePath,
            remote_object_key = patrimonio.remoteObjectKey,
            sha256 = patrimonio.sha256,
            media_sync_status = patrimonio.mediaSyncStatus,
            latitude = patrimonio.latitude,
            longitude = patrimonio.longitude,
            situacao_api = apiSituacao,
            ente_id = patrimonio.enteId,
            unidade_gestora_id = patrimonio.unidadeGestoraId,
            conta_pcasp = patrimonio.contaPcasp?.trim()?.takeIf { it.isNotEmpty() },
            tipo_incorporacao = patrimonio.tipoIncorporacao,
            data_aquisicao = patrimonio.dataAquisicao?.trim()?.takeIf { it.isNotEmpty() },
            numero_empenho = patrimonio.numeroEmpenho?.trim()?.takeIf { it.isNotEmpty() },
            nota_fiscal = patrimonio.notaFiscal?.trim()?.takeIf { it.isNotEmpty() },
            estado_conservacao = patrimonio.estadoConservacao,
            classificacao_inservibilidade = patrimonio.classificacaoInservibilidade,
            depreciavel = if (patrimonio.depreciavel) 1L else 0L,
            flag = 1L,
            version = patrimonio.version
        )
    }

    suspend fun atualizarMidiaLocalPatrimonio(
        bemId: String,
        localFilePath: String?,
        remoteObjectKey: String?,
        sha256: String?,
        mediaSyncStatus: String
    ) = withContext(Dispatchers.IO) {
        q.updatePatrimonioLocalMedia(
            local_file_path = localFilePath,
            remote_object_key = remoteObjectKey,
            sha256 = sha256,
            media_sync_status = mediaSyncStatus,
            idpatrimonio = bemId.trim()
        )
    }

    suspend fun marcarMidiaPatrimonioSincronizada(
        bemId: String,
        remoteObjectKey: String?,
        version: Long
    ) = withContext(Dispatchers.IO) {
        q.markPatrimonioMediaSynced(
            remote_object_key = remoteObjectKey,
            value = remoteObjectKey,
            version = version,
            idpatrimonio = bemId.trim()
        )
    }

    /**
     * Exclusão local permitida APENAS para rascunhos locais nunca sincronizados (`flag == 1 && version == 0L`).
     * Bens tombados já sincronizados só podem sair por Baixa Formalizada.
     */
    suspend fun deletarPatrimonio(patrimonio: Patrimonio): Result<Unit> = withContext(Dispatchers.IO) {
        if (patrimonio.flag == 0 || patrimonio.version > 0L) {
            return@withContext Result.failure(
                IllegalStateException("Bens tombados já sincronizados não podem ser excluídos. Utilize o fluxo de Baixa Formalizada.")
            )
        }
        q.deletePatrimonio(patrimonio.idpatrimonio)
        Result.success(Unit)
    }

    // --- Operação Baixa Formalizada ---
    suspend fun possuiBaixa(numero: String, serial: String): Boolean = withContext(Dispatchers.IO) {
        val porNumero = numero.isNotBlank() && q.selectBaixaByPatrimonio(numero.trim()).executeAsOneOrNull() != null
        val porSerial = serial.isNotBlank() && q.selectBaixaBySerial(serial.trim()).executeAsOneOrNull() != null
        porNumero || porSerial
    }

    suspend fun registrarBaixa(
        patrimonio: Patrimonio,
        modalidade: ModalidadeBaixa = ModalidadeBaixa.INUTILIZACAO,
        processoAdministrativo: String = "",
        laudoAta: String? = null,
        valorContabilBaixado: Double? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val userId = q.selectCurrentUsuario().executeAsOneOrNull()?.idusuario.orEmpty()
            q.transaction {
                q.insertNewBaixa(
                    databaixa = currentDateIso(),
                    horabaixa = currentTimeHhMmSs(),
                    usuario_id = userId,
                    idpatrimonio = patrimonio.idpatrimonio,
                    modalidade = modalidade.apiValue,
                    processo_administrativo = processoAdministrativo.trim(),
                    laudo_ata = laudoAta?.trim()?.takeIf { it.isNotEmpty() },
                    valor_contabil_baixado = valorContabilBaixado,
                    flag = 1L
                )
                q.updatePatrimonioStatusBaixa(
                    statusbaixa = 1L,
                    flag = 1L,
                    idpatrimonio = patrimonio.idpatrimonio
                )
            }
        }
    }

    suspend fun deletarBaixa(baixa: Baixa) = withContext(Dispatchers.IO) {
        q.transaction {
            q.deleteBaixa(baixa.idbaixa)
            q.updatePatrimonioStatusBaixaOnly(statusbaixa = 0L, idpatrimonio = baixa.idpatrimonio)
        }
    }

    // --- Operação Transferência (com EM_TRANSITO, motivo e GPS) ---
    suspend fun possuiTransferencia(numero: String, serial: String): Boolean = withContext(Dispatchers.IO) {
        val porNumero = numero.isNotBlank() && q.selectTransferenciaByPatrimonio(numero.trim()).executeAsOneOrNull() != null
        val porSerial = serial.isNotBlank() && q.selectTransferenciaBySerial(serial.trim()).executeAsOneOrNull() != null
        porNumero || porSerial
    }

    suspend fun registrarTransferencia(
        patrimonio: Patrimonio,
        setorDestino: Setor,
        localDestino: Local,
        motivo: String? = null,
        latitudeDestino: Double? = null,
        longitudeDestino: Double? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val userId = q.selectCurrentUsuario().executeAsOneOrNull()?.idusuario.orEmpty()
            val localOrigem = q.selectLocalById(patrimonio.idlocal.toLong()).executeAsOneOrNull()
            val idSetorOrigem = localOrigem?.idsetor ?: 0L
            q.transaction {
                q.insertNewTransferencia(
                    idsetororigem = idSetorOrigem,
                    idsetordestino = setorDestino.idsetor,
                    local_origem_id = patrimonio.idlocal.toLong(),
                    local_destino_id = localDestino.idlocal,
                    idpatrimonio = patrimonio.idpatrimonio,
                    datatransferencia = currentDateIso(),
                    horatransferencia = currentTimeHhMmSs(),
                    usuario_id = userId,
                    situacao = SituacaoTransferencia.EM_TRANSITO.apiValue,
                    motivo = motivo?.trim()?.takeIf { it.isNotEmpty() },
                    lat_origem = localOrigem?.latitude ?: patrimonio.latitude,
                    lon_origem = localOrigem?.longitude ?: patrimonio.longitude,
                    lat_destino = latitudeDestino ?: localDestino.latitude,
                    lon_destino = longitudeDestino ?: localDestino.longitude,
                    flag = 1L
                )
            }
        }
    }

    suspend fun atualizarSituacaoTransferenciaLocal(
        transferencia: Transferencia,
        novaSituacao: SituacaoTransferencia,
        novaVersion: Long = transferencia.version,
        pendenteSync: Boolean = true
    ) = withContext(Dispatchers.IO) {
        q.transaction {
            q.updateTransferenciaSituacao(
                situacao = novaSituacao.apiValue,
                flag = if (pendenteSync) 1L else 0L,
                version = novaVersion,
                idtransferencia = transferencia.idtransferencia
            )
            if (novaSituacao == SituacaoTransferencia.RECEBIDA && transferencia.localDestinoId > 0L) {
                q.updatePatrimonioLocal(
                    idlocal = transferencia.localDestinoId,
                    flag = if (pendenteSync) 1L else 0L,
                    idpatrimonio = transferencia.idpatrimonio
                )
            }
        }
    }

    suspend fun deletarTransferencia(transferencia: Transferencia) = withContext(Dispatchers.IO) {
        q.transaction {
            q.updatePatrimonioFlag(flag = 0L, idpatrimonio = transferencia.idpatrimonio)
            q.deleteTransferencia(transferencia.idtransferencia)
        }
    }

    // --- Termos de Responsabilidade ---
    suspend fun emitirTermoLocal(
        bemId: String,
        guardiaoUserId: String,
        guardiaoNome: String? = null
    ) = withContext(Dispatchers.IO) {
        q.insertNewTermo(
            idpatrimonio = bemId.trim(),
            guardiao_user_id = guardiaoUserId.trim(),
            guardiao_nome = guardiaoNome?.trim(),
            situacao = "VIGENTE",
            data_emissao = currentDateIso(),
            data_encerramento = null,
            flag = 1L
        )
    }

    suspend fun encerrarTermoLocal(termoId: Long) = withContext(Dispatchers.IO) {
        q.encerrarTermoLocal(
            data_encerramento = currentDateIso(),
            flag = 1L,
            idtermo = termoId
        )
    }

    // --- Inventário Físico-Financeiro ---
    suspend fun criarInventarioLocal(
        unidadeGestoraId: Long,
        exercicio: Int,
        numeroPortaria: String
    ) = withContext(Dispatchers.IO) {
        q.insertNewInventario(
            unidade_gestora_id = unidadeGestoraId,
            exercicio = exercicio.toLong(),
            numero_portaria = numeroPortaria.trim(),
            situacao = "ABERTO",
            data_inicio = currentDateIso(),
            data_encerramento = null,
            flag = 1L
        )
    }

    suspend fun atualizarSituacaoInventarioLocal(
        inventario: InventarioAnual,
        novaSituacao: String,
        dataEncerramento: String? = null
    ) = withContext(Dispatchers.IO) {
        q.updateInventarioSituacao(
            situacao = novaSituacao,
            data_encerramento = dataEncerramento,
            flag = 1L,
            version = inventario.version,
            idinventario = inventario.id
        )
    }

    suspend fun registrarItemInventarioLocal(
        inventarioId: Long,
        bemId: String,
        resultado: ResultadoInventario,
        observacao: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        fotoLocalPath: String? = null,
        fotoSha256: String? = null
    ) = withContext(Dispatchers.IO) {
        val cleanBem = bemId.trim()
        val existing = q.selectInventarioItemByBem(inventarioId, cleanBem).executeAsOneOrNull()
        val timestamp = "${currentDateIso()} ${currentTimeHhMmSs()}"
        if (existing != null) {
            q.insertOrReplaceInventarioItem(
                iditem = existing.iditem,
                idinventario = inventarioId,
                idpatrimonio = cleanBem,
                resultado = resultado.apiValue,
                observacao = observacao?.trim()?.takeIf { it.isNotEmpty() },
                latitude = latitude,
                longitude = longitude,
                foto_local_path = fotoLocalPath ?: existing.foto_local_path,
                foto_sha256 = fotoSha256 ?: existing.foto_sha256,
                registrado_em = timestamp,
                version = existing.version,
                flag = 1L
            )
        } else {
            q.insertNewInventarioItem(
                idinventario = inventarioId,
                idpatrimonio = cleanBem,
                resultado = resultado.apiValue,
                observacao = observacao?.trim()?.takeIf { it.isNotEmpty() },
                latitude = latitude,
                longitude = longitude,
                foto_local_path = fotoLocalPath,
                foto_sha256 = fotoSha256,
                registrado_em = timestamp,
                flag = 1L
            )
        }
    }

    // --- Anexos Documentais (Silo S3 Offline-First) ---
    fun observarAnexosPorPatrimonio(bemId: String): Flow<List<BemAnexo>> =
        q.selectAnexosByPatrimonio(bemId.trim())
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { list -> list.map { it.toModel() } }

    suspend fun listarAnexosPorPatrimonio(bemId: String): List<BemAnexo> = withContext(Dispatchers.IO) {
        q.selectAnexosByPatrimonio(bemId.trim()).executeAsList().map { it.toModel() }
    }

    suspend fun adicionarAnexoLocal(
        bemId: String,
        tipoAnexo: TipoAnexo,
        descricao: String?,
        nomeOriginal: String,
        contentType: String,
        tamanhoBytes: Long,
        localFilePath: String,
        sha256: String
    ) = withContext(Dispatchers.IO) {
        val userId = q.selectCurrentUsuario().executeAsOneOrNull()?.idusuario
        q.insertNewBemAnexo(
            idpatrimonio = bemId.trim(),
            tipo_anexo = tipoAnexo.apiValue,
            descricao = descricao?.trim()?.takeIf { it.isNotEmpty() },
            nome_original = nomeOriginal,
            content_type = contentType,
            tamanho_bytes = tamanhoBytes,
            local_file_path = localFilePath,
            sha256 = sha256,
            uploaded_by = userId,
            uploaded_at = "${currentDateIso()}T${currentTimeHhMmSs()}"
        )
    }

    suspend fun salvarAnexosRemotos(bemId: String, anexos: List<BemAnexo>) = withContext(Dispatchers.IO) {
        val cleanBem = bemId.trim()
        val existentes = q.selectAnexosByPatrimonio(cleanBem).executeAsList()
        val localPathsByRemoteId = existentes.mapNotNull { row ->
            row.remote_id?.let { rid -> row.local_file_path?.let { p -> rid to p } }
        }.toMap()
        val localPathsByKey = existentes.mapNotNull { row ->
            row.remote_object_key?.let { key -> row.local_file_path?.let { p -> key to p } }
        }.toMap()

        q.transaction {
            q.deleteSyncedBemAnexosByPatrimonio(cleanBem)
            anexos.forEach { a ->
                val cachedPath = a.remoteId?.let { localPathsByRemoteId[it] }
                    ?: a.remoteObjectKey?.let { localPathsByKey[it] }
                    ?: a.localFilePath
                q.insertOrReplaceBemAnexo(
                    idanexo = a.remoteId ?: a.id,
                    remote_id = a.remoteId,
                    idpatrimonio = cleanBem,
                    tipo_anexo = a.tipoAnexo,
                    descricao = a.descricao,
                    nome_original = a.nomeOriginal,
                    content_type = a.contentType,
                    tamanho_bytes = a.tamanhoBytes,
                    local_file_path = cachedPath,
                    remote_object_key = a.remoteObjectKey,
                    sha256 = a.sha256,
                    media_sync_status = MediaSyncStatus.SYNCED,
                    uploaded_by = a.uploadedBy,
                    uploaded_at = a.uploadedAt,
                    version = a.version
                )
            }
        }
    }

    suspend fun atualizarAnexoLocalPath(anexoId: Long, localFilePath: String) = withContext(Dispatchers.IO) {
        q.updateBemAnexoLocalPath(local_file_path = localFilePath, idanexo = anexoId)
    }

    suspend fun deletarAnexoLocal(anexoId: Long) = withContext(Dispatchers.IO) {
        q.deleteBemAnexo(anexoId)
    }

    // --- Ajustes Contábeis (Reavaliação & Impairment NBC TSP 07) ---
    suspend fun listarAjustesValorPorPatrimonio(bemId: String): List<AjusteValorContabil> =
        withContext(Dispatchers.IO) {
            q.selectAjustesValorByPatrimonio(bemId.trim()).executeAsList().map { it.toModel() }
        }

    suspend fun salvarAjustesValorRemotos(bemId: String, ajustes: List<AjusteValorContabil>) =
        withContext(Dispatchers.IO) {
            val cleanBem = bemId.trim()
            q.transaction {
                q.deleteAjustesValorByPatrimonio(cleanBem)
                ajustes.forEach { a ->
                    q.insertOrReplaceAjusteValor(
                        idajuste = a.id,
                        idpatrimonio = cleanBem,
                        tipo = a.tipo,
                        data_evento = a.dataEvento,
                        valor_contabil_anterior = a.valorContabilAnterior,
                        valor_novo = a.valorNovo,
                        diferenca = a.diferenca,
                        nova_vida_util_meses = a.novaVidaUtilMeses?.toLong(),
                        novo_valor_residual = a.novoValorResidual,
                        processo_administrativo = a.processoAdministrativo,
                        laudo_avaliacao = a.laudoAvaliacao,
                        responsavel_tecnico = a.responsavelTecnico,
                        usuario_id = a.usuarioId,
                        criado_em = a.criadoEm,
                        version = a.version
                    )
                }
            }
        }

    // --- Bens Imóveis (PostGIS MultiPolygon + Vistoria Fundiária Offline) ---
    fun observarImoveis(): Flow<List<BemImovel>> =
        q.selectAllBemImoveis().asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    fun pesquisarImoveis(termo: String): Flow<List<BemImovel>> =
        if (termo.isBlank()) observarImoveis()
        else q.searchBemImoveis(termo.trim()).asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    suspend fun buscarImovelPorBemId(bemId: String): BemImovel? = withContext(Dispatchers.IO) {
        q.selectBemImovelById(bemId.trim()).executeAsOneOrNull()?.toModel()
    }

    suspend fun salvarImoveisRemotos(imoveis: List<BemImovel>) = withContext(Dispatchers.IO) {
        val pendingIds = q.selectPendingBemImoveis().executeAsList().map { it.idpatrimonio }.toSet()
        q.transaction {
            q.deleteSyncedBemImoveis()
            imoveis.forEach { im ->
                if (im.bemId !in pendingIds) {
                    q.insertOrReplaceBemImovel(
                        idpatrimonio = im.bemId,
                        tipo_imovel = im.tipoImovel,
                        depreciavel_padrao = if (im.depreciavelPadrao) 1L else 0L,
                        matricula_cartorio = im.matriculaCartorio,
                        cartorio_registro = im.cartorioRegistro,
                        comarca = im.comarca,
                        inscricao_imobiliaria = im.inscricaoImobiliaria,
                        codigo_car = im.codigoCar,
                        codigo_sigef = im.codigoSigef,
                        situacao_fundiaria = im.situacaoFundiaria,
                        endereco_completo = im.enderecoCompleto,
                        municipio_ibge = im.municipioIbge,
                        area_terreno_m2 = im.areaTerrenoM2,
                        area_construida_m2 = im.areaConstruidaM2,
                        area_geodesica_m2 = im.areaGeodesicaM2,
                        geojson_poligono = im.geojsonPoligono,
                        version = im.version,
                        flag = 0L
                    )
                }
            }
        }
    }

    suspend fun atualizarGeometriaImovelLocal(
        bemId: String,
        geojsonPoligono: String,
        areaGeodesicaEstimadaM2: Double?
    ) = withContext(Dispatchers.IO) {
        q.updateBemImovelGeometriaLocal(
            geojson_poligono = geojsonPoligono,
            value = areaGeodesicaEstimadaM2,
            idpatrimonio = bemId.trim()
        )
    }

    suspend fun marcarImovelSincronizado(
        bemId: String,
        version: Long,
        areaGeodesicaM2: Double?
    ) = withContext(Dispatchers.IO) {
        q.markBemImovelSynced(
            version = version,
            value = areaGeodesicaM2,
            idpatrimonio = bemId.trim()
        )
    }
}
