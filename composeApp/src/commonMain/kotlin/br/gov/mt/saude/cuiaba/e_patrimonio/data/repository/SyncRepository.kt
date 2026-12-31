package br.gov.mt.saude.cuiaba.e_patrimonio.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import br.gov.mt.saude.cuiaba.e_patrimonio.data.local.toModel
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.SyncQueueItem
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.ApiException
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.BemResponseDto
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.CreateBaixaRequestDto
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.CreateBemRequestDto
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.CreateInventarioRequestDto
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.CreateTransferenciaRequestDto
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.EPatrimonioApiClient
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.EmitirTermoRequestDto
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.EncerrarInventarioRequestDto
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.EncerrarTermoRequestDto
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.ImovelResponseDto
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.RegistrarItemInventarioRequestDto
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.UpdateBemRequestDto
import br.gov.mt.saude.cuiaba.e_patrimonio.db.EPatrimonioDatabase
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.MediaSyncStatus
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.PendingSyncSummary
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.SituacaoPatrimonio
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.SituacaoTransferencia
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.util.MediaHashUtils
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.PlatformFileStorage
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.currentDateIso
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.currentEpochMillis
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.generateCorrelationId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonNull

/**
 * Motor de sincronização Offline-First sobre a API v1 (`/api/v1/...`):
 * - Pull paginado (`PagedModel` em lotes) evitando OOM e preservando pendências locais (`flag = 1`) e mídia local.
 * - Push em ordem determinística:
 *   1. Catálogos e Locais GPS
 *   2. Bens patrimoniais (sem Base64)
 *   3. Fotos principais e anexos documentais (multipart no Silo S3)
 *   4. Geometria de Bens Imóveis (PostGIS MultiPolygon)
 *   5. Transferências e Termos de Responsabilidade
 *   6. Inventários e Itens Coletados
 *   7. Baixas Formalizadas
 * - Rastreabilidade distribuída com `X-Correlation-Id` gravado em `sync_queue`.
 */
class SyncRepository(
    private val database: EPatrimonioDatabase,
    private val apiClient: EPatrimonioApiClient,
    private val fileStorage: PlatformFileStorage
) {
    private val q = database.ePatrimonioQueries

    fun observarPendencias(): Flow<PendingSyncSummary> = combine(
        combine(
            q.countPendingGrupos().asFlow().mapToOne(Dispatchers.IO),
            q.countPendingSubGrupos().asFlow().mapToOne(Dispatchers.IO),
            q.countPendingMateriais().asFlow().mapToOne(Dispatchers.IO),
            q.countPendingMarcas().asFlow().mapToOne(Dispatchers.IO),
            q.countPendingModelos().asFlow().mapToOne(Dispatchers.IO)
        ) { a -> a },
        combine(
            q.countPendingBaixas().asFlow().mapToOne(Dispatchers.IO),
            q.countPendingTransferencias().asFlow().mapToOne(Dispatchers.IO),
            q.countPendingPatrimonios().asFlow().mapToOne(Dispatchers.IO),
            q.countPendingTermos().asFlow().mapToOne(Dispatchers.IO),
            q.countPendingInventarios().asFlow().mapToOne(Dispatchers.IO)
        ) { b -> b },
        combine(
            q.countPendingInventarioItens().asFlow().mapToOne(Dispatchers.IO),
            q.countPendingPatrimonioMedia().asFlow().mapToOne(Dispatchers.IO),
            q.countPendingBemAnexos().asFlow().mapToOne(Dispatchers.IO),
            q.countPendingBemImoveis().asFlow().mapToOne(Dispatchers.IO),
            combine(
                q.countConflictSyncQueue().asFlow().mapToOne(Dispatchers.IO),
                q.countErrorSyncQueue().asFlow().mapToOne(Dispatchers.IO)
            ) { conf, err -> conf to err }
        ) { invItens, pendingFotos, pendingAnexos, pendingImoveis, (conflitos, erros) ->
            longArrayOf(invItens, pendingFotos + pendingAnexos, pendingImoveis, conflitos, erros)
        }
    ) { a, b, c ->
        PendingSyncSummary(
            grupos = a[0].toInt(),
            subGrupos = a[1].toInt(),
            materiais = a[2].toInt(),
            marcas = a[3].toInt(),
            modelos = a[4].toInt(),
            baixas = b[0].toInt(),
            transferencias = b[1].toInt(),
            patrimonios = b[2].toInt(),
            termos = b[3].toInt(),
            inventarios = b[4].toInt(),
            inventarioItens = c[0].toInt(),
            midias = c[1].toInt(),
            imoveis = c[2].toInt(),
            conflitos = c[3].toInt(),
            erros = c[4].toInt()
        )
    }

    fun observarFilaSincronizacao(): Flow<List<SyncQueueItem>> =
        q.selectAllSyncQueue().asFlow().mapToList(Dispatchers.IO).map { list -> list.map { it.toModel() } }

    suspend fun obterResumoPendencias(): PendingSyncSummary = withContext(Dispatchers.IO) {
        val pendingMidias = q.countPendingPatrimonioMedia().executeAsOne().toInt() +
            q.countPendingBemAnexos().executeAsOne().toInt()
        PendingSyncSummary(
            grupos = q.countPendingGrupos().executeAsOne().toInt(),
            subGrupos = q.countPendingSubGrupos().executeAsOne().toInt(),
            materiais = q.countPendingMateriais().executeAsOne().toInt(),
            marcas = q.countPendingMarcas().executeAsOne().toInt(),
            modelos = q.countPendingModelos().executeAsOne().toInt(),
            baixas = q.countPendingBaixas().executeAsOne().toInt(),
            transferencias = q.countPendingTransferencias().executeAsOne().toInt(),
            patrimonios = q.countPendingPatrimonios().executeAsOne().toInt(),
            termos = q.countPendingTermos().executeAsOne().toInt(),
            inventarios = q.countPendingInventarios().executeAsOne().toInt(),
            inventarioItens = q.countPendingInventarioItens().executeAsOne().toInt(),
            midias = pendingMidias,
            imoveis = q.countPendingBemImoveis().executeAsOne().toInt(),
            conflitos = q.countConflictSyncQueue().executeAsOne().toInt(),
            erros = q.countErrorSyncQueue().executeAsOne().toInt()
        )
    }

    suspend fun limparConcluidosDaFila() = withContext(Dispatchers.IO) {
        q.deleteDoneSyncQueueItems()
    }

    suspend fun descartarItemDaFila(item: SyncQueueItem) = withContext(Dispatchers.IO) {
        q.deleteSyncQueueItem(item.id)
    }

    /**
     * Aceita a versão atual do servidor para um registro em conflito (HTTP 409) e remove o conflito da fila.
     */
    suspend fun aceitarVersaoServidor(item: SyncQueueItem): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            when (item.entityType) {
                ENTITY_PATRIMONIO -> {
                    val remote = apiClient.getBem(item.entityId)
                    val existing = q.selectPatrimonioById(remote.id).executeAsOneOrNull()?.toModel()
                    upsertBemFromRemote(remote, existing)
                }
                ENTITY_IMOVEL -> {
                    val remote = apiClient.getImovel(item.entityId)
                    upsertImovelFromRemote(remote)
                }
            }
            q.deleteSyncQueueItem(item.id)
        }
    }

    suspend fun sincronizarDoServidor(
        onProgress: (stepMessage: String, progress: Float) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val totalSteps = 13f
            var step = 0

            onProgress("Importando Entes e Unidades Gestoras...", (++step) / totalSteps)
            val entes = runCatching { apiClient.listEntes() }.getOrDefault(emptyList())
            q.transaction {
                q.deleteAllEntes()
                q.deleteAllUnidadesGestoras()
                entes.forEach { e ->
                    q.insertOrReplaceEnte(e.id, e.nome, e.uf, e.codigoIbge, e.esfera, e.cnpj, e.version)
                }
            }
            entes.forEach { e ->
                val ugs = runCatching { apiClient.listUnidadesGestoras(e.id) }.getOrDefault(emptyList())
                q.transaction {
                    ugs.forEach { ug ->
                        q.insertOrReplaceUnidadeGestora(ug.id, ug.enteId, ug.codigo, ug.nome, ug.version)
                    }
                }
            }

            onProgress("Importando Grupos...", (++step) / totalSteps)
            val grupos = apiClient.listGrupos()
            val pendingGrupoIds = q.selectPendingGrupos().executeAsList().map { it.idgrupo }.toSet()
            q.transaction {
                q.deleteSyncedGrupos()
                grupos.forEach { g ->
                    if (g.id !in pendingGrupoIds) {
                        q.insertOrReplaceGrupo(g.id, g.descricao, 0L, g.version)
                    }
                }
            }

            onProgress("Importando SubGrupos...", (++step) / totalSteps)
            val subGrupos = apiClient.listSubgrupos()
            val pendingSubGrupoIds = q.selectPendingSubGrupos().executeAsList().map { it.idsubgrupo }.toSet()
            q.transaction {
                q.deleteSyncedSubGrupos()
                subGrupos.forEach { sg ->
                    if (sg.id !in pendingSubGrupoIds) {
                        q.insertOrReplaceSubGrupo(sg.id, sg.grupoId, sg.descricao, 0L, sg.version)
                    }
                }
            }

            onProgress("Importando Materiais...", (++step) / totalSteps)
            val materiais = apiClient.listMateriais()
            val pendingMaterialIds = q.selectPendingMateriais().executeAsList().map { it.idmaterial }.toSet()
            q.transaction {
                q.deleteSyncedMateriais()
                materiais.forEach { m ->
                    if (m.id !in pendingMaterialIds) {
                        q.insertOrReplaceMaterial(m.id, m.subgrupoId, m.descricao, 0L, m.version)
                    }
                }
            }

            onProgress("Importando Secretarias...", (++step) / totalSteps)
            val secretarias = apiClient.listSecretarias()
            q.transaction {
                q.deleteSyncedSecretarias()
                secretarias.forEach { s ->
                    q.insertOrReplaceSecretaria(
                        idsecretaria = s.id,
                        nomsecretaria = s.descricao,
                        sigla = s.sigla,
                        unidade_gestora_id = s.unidadeGestoraId,
                        flag = 0L,
                        version = s.version
                    )
                }
            }

            onProgress("Importando Setores...", (++step) / totalSteps)
            val setores = apiClient.listSetores()
            q.transaction {
                q.deleteSyncedSetores()
                setores.forEach { s ->
                    q.insertOrReplaceSetor(s.id, s.secretariaId ?: 0L, s.descricao, 0L, s.version)
                }
            }

            onProgress("Importando Locais e Coordenadas...", (++step) / totalSteps)
            val locais = apiClient.listLocais()
            val pendingLocalIds = q.selectPendingLocais().executeAsList().map { it.idlocal }.toSet()
            q.transaction {
                q.deleteSyncedLocais()
                locais.forEach { l ->
                    if (l.id !in pendingLocalIds) {
                        q.insertOrReplaceLocal(l.id, l.descricao, l.setorId, l.latitude, l.longitude, 0L, l.version)
                    }
                }
            }

            onProgress("Importando Marcas...", (++step) / totalSteps)
            val marcas = apiClient.listMarcas()
            val pendingMarcaIds = q.selectPendingMarcas().executeAsList().map { it.idmarca }.toSet()
            q.transaction {
                q.deleteSyncedMarcas()
                marcas.forEach { m ->
                    if (m.id !in pendingMarcaIds) {
                        q.insertOrReplaceMarca(m.id, m.descricao, 0L, m.version)
                    }
                }
            }

            onProgress("Importando Modelos...", (++step) / totalSteps)
            val modelos = apiClient.listModelos()
            val pendingModeloIds = q.selectPendingModelos().executeAsList().map { it.idmodelo }.toSet()
            q.transaction {
                q.deleteSyncedModelos()
                modelos.forEach { m ->
                    if (m.id !in pendingModeloIds) {
                        q.insertOrReplaceModelo(m.id, m.marcaId, m.descricao, 0L, m.version)
                    }
                }
            }

            onProgress("Importando Fornecedores...", (++step) / totalSteps)
            val fornecedores = apiClient.listFornecedores()
            q.transaction {
                q.deleteSyncedFornecedores()
                fornecedores.forEach { f ->
                    q.insertOrReplaceFornecedor(
                        f.id, f.razaoSocial, f.nomeFantasia, f.cnpj,
                        f.endereco, f.bairro, f.email,
                        f.telefone, f.celular, f.contato, 0L, f.version
                    )
                }
            }

            // Pull paginado incremental de Bens Patrimoniais (evitando OOM em grandes bases)
            val bensStepIndex = ++step
            onProgress("Importando Bens Patrimoniais (paginado)...", bensStepIndex / totalSteps)
            val existingBensById = q.selectAllPatrimonios().executeAsList().associate { it.idpatrimonio to it.toModel() }
            val pendingBemIds = q.selectPendingPatrimonios().executeAsList().map { it.idpatrimonio }.toSet()
            val pendingMediaIds = q.selectPatrimoniosPendingMediaUpload().executeAsList().map { it.idpatrimonio }.toSet()
            val syncedIdsToKeep = pendingBemIds + pendingMediaIds
            val recentBensForDetails = mutableListOf<BemResponseDto>()

            q.deleteSyncedPatrimonios()
            var page = 0
            var totalBensImported = 0
            while (page < 250) {
                val paged = apiClient.listBensPage(page = page, size = EPatrimonioApiClient.DEFAULT_SYNC_PAGE_SIZE)
                if (paged.items.isNotEmpty()) {
                    q.transaction {
                        paged.items.forEach { b ->
                            if (b.id !in syncedIdsToKeep) {
                                upsertBemFromRemote(b, existingBensById[b.id])
                            }
                        }
                    }
                    totalBensImported += paged.items.size
                    if (recentBensForDetails.size < 100) {
                        val remaining = 100 - recentBensForDetails.size
                        recentBensForDetails.addAll(paged.items.take(remaining))
                    }
                    val totalHint = if (paged.totalElements > 0) " / ${paged.totalElements}" else ""
                    onProgress(
                        "Importando Bens Patrimoniais ($totalBensImported$totalHint)...",
                        bensStepIndex / totalSteps
                    )
                }
                if (!paged.hasNext || paged.items.isEmpty()) break
                page++
            }

            // Pull paginado de Bens Imóveis (PostGIS MultiPolygon -> cache offline)
            val imoveisStepIndex = ++step
            onProgress("Importando Bens Imóveis e Polígonos GeoJSON...", imoveisStepIndex / totalSteps)
            val pendingImovelIds = q.selectPendingBemImoveis().executeAsList().map { it.idpatrimonio }.toSet()
            val firstImoveisResult = runCatching {
                apiClient.listImoveisPage(page = 0, size = EPatrimonioApiClient.DEFAULT_SYNC_PAGE_SIZE)
            }.getOrNull()
            if (firstImoveisResult != null) {
                q.transaction {
                    q.deleteSyncedBemImoveis()
                    firstImoveisResult.items.forEach { im ->
                        if (im.bemId !in pendingImovelIds) {
                            upsertImovelFromRemote(im)
                        }
                    }
                }
                var imPage = 1
                var hasMoreImoveis = firstImoveisResult.hasNext
                while (hasMoreImoveis && imPage < 100) {
                    val nextPage = runCatching {
                        apiClient.listImoveisPage(page = imPage, size = EPatrimonioApiClient.DEFAULT_SYNC_PAGE_SIZE)
                    }.getOrNull() ?: break
                    if (nextPage.items.isEmpty()) break
                    q.transaction {
                        nextPage.items.forEach { im ->
                            if (im.bemId !in pendingImovelIds) {
                                upsertImovelFromRemote(im)
                            }
                        }
                    }
                    hasMoreImoveis = nextPage.hasNext
                    imPage++
                }
            }

            onProgress("Atualizando Transferências, Baixas e Termos...", (++step) / totalSteps)
            val pendingTransfIds = q.selectPendingTransferencias().executeAsList().map { it.idtransferencia }.toSet()
            val pendingBaixaBens = q.selectPendingBaixas().executeAsList().map { it.idpatrimonio }.toSet()
            q.transaction {
                q.deleteSyncedTransferencias()
                q.deleteSyncedBaixas()
            }
            recentBensForDetails.forEach { bem ->
                runCatching { apiClient.listTransferencias(bem.id) }.getOrDefault(emptyList()).forEach { t ->
                    if (t.id !in pendingTransfIds) {
                        val origemSetor = q.selectLocalById(t.localOrigemId).executeAsOneOrNull()?.idsetor ?: 0L
                        val destinoSetor = q.selectLocalById(t.localDestinoId).executeAsOneOrNull()?.idsetor ?: 0L
                        q.insertOrReplaceTransferencia(
                            idtransferencia = t.id,
                            idsetororigem = origemSetor,
                            idsetordestino = destinoSetor,
                            local_origem_id = t.localOrigemId,
                            local_destino_id = t.localDestinoId,
                            idpatrimonio = t.bemId,
                            datatransferencia = t.data,
                            horatransferencia = "",
                            usuario_id = t.usuarioId.orEmpty(),
                            situacao = t.situacao,
                            motivo = t.motivo,
                            lat_origem = t.latOrigem,
                            lon_origem = t.lonOrigem,
                            lat_destino = t.latDestino,
                            lon_destino = t.lonDestino,
                            flag = 0L,
                            version = t.version
                        )
                    }
                }
                if (bem.statusBaixa && bem.id !in pendingBaixaBens) {
                    runCatching { apiClient.getBaixa(bem.id) }.getOrNull()?.let { b ->
                        q.insertOrReplaceBaixa(
                            idbaixa = b.id,
                            databaixa = b.data,
                            horabaixa = b.hora,
                            usuario_id = b.usuarioId.orEmpty(),
                            idpatrimonio = b.bemId,
                            modalidade = b.modalidade,
                            processo_administrativo = b.processoAdministrativo,
                            laudo_ata = b.laudoAta,
                            valor_contabil_baixado = b.valorContabilBaixado,
                            flag = 0L,
                            version = b.version
                        )
                    }
                }
            }
        }
    }

    suspend fun transmitirPendentes(
        onProgress: (stepMessage: String, progress: Float) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val totalSteps = 12f
            var step = 0
            var totalEnviados = 0
            var totalFalhas = 0

            // 1. Catálogos: Grupos -> SubGrupos -> Materiais
            val grupos = q.selectPendingGrupos().executeAsList().map { it.toModel() }
            onProgress("Enviando Grupos (${grupos.size})...", (++step) / totalSteps)
            grupos.forEach { g ->
                runSyncItem(ENTITY_GRUPO, g.idgrupo.toString(), if (g.version == 0L) "CREATE" else "UPDATE", g.version) { corrId ->
                    val saved = if (g.version == 0L) apiClient.createGrupo(g.descgrupo, corrId)
                    else apiClient.updateGrupo(g.idgrupo, g.descgrupo, g.version, corrId)
                    q.markGrupoSynced(version = saved.version, idgrupo = g.idgrupo)
                }.fold(onSuccess = { totalEnviados++ }, onFailure = { totalFalhas++ })
            }

            val subGrupos = q.selectPendingSubGrupos().executeAsList().map { it.toModel() }
            onProgress("Enviando SubGrupos (${subGrupos.size})...", (++step) / totalSteps)
            subGrupos.forEach { sg ->
                runSyncItem(ENTITY_SUBGRUPO, sg.idsubgrupo.toString(), if (sg.version == 0L) "CREATE" else "UPDATE", sg.version) { corrId ->
                    val saved = if (sg.version == 0L) apiClient.createSubgrupo(sg.descsubgrupo, sg.idgrupo.toLong(), corrId)
                    else apiClient.updateSubgrupo(sg.idsubgrupo, sg.descsubgrupo, sg.version, corrId)
                    q.markSubGrupoSynced(version = saved.version, idsubgrupo = sg.idsubgrupo)
                }.fold(onSuccess = { totalEnviados++ }, onFailure = { totalFalhas++ })
            }

            val materiais = q.selectPendingMateriais().executeAsList().map { it.toModel() }
            onProgress("Enviando Materiais (${materiais.size})...", (++step) / totalSteps)
            materiais.forEach { m ->
                runSyncItem(ENTITY_MATERIAL, m.idmaterial.toString(), if (m.version == 0L) "CREATE" else "UPDATE", m.version) { corrId ->
                    val saved = if (m.version == 0L) apiClient.createMaterial(m.descmaterial, m.idsubgrupo.toLong(), corrId)
                    else apiClient.updateMaterial(m.idmaterial, m.descmaterial, m.version, corrId)
                    q.markMaterialSynced(version = saved.version, idmaterial = m.idmaterial)
                }.fold(onSuccess = { totalEnviados++ }, onFailure = { totalFalhas++ })
            }

            val marcas = q.selectPendingMarcas().executeAsList().map { it.toModel() }
            val modelos = q.selectPendingModelos().executeAsList().map { it.toModel() }
            onProgress("Enviando Marcas e Modelos (${marcas.size + modelos.size})...", (++step) / totalSteps)
            marcas.forEach { m ->
                runSyncItem(ENTITY_MARCA, m.idmarca.toString(), if (m.version == 0L) "CREATE" else "UPDATE", m.version) { corrId ->
                    val saved = if (m.version == 0L) apiClient.createMarca(m.descmarca, corrId)
                    else apiClient.updateMarca(m.idmarca, m.descmarca, m.version, corrId)
                    q.markMarcaSynced(version = saved.version, idmarca = m.idmarca)
                }.fold(onSuccess = { totalEnviados++ }, onFailure = { totalFalhas++ })
            }
            modelos.forEach { m ->
                runSyncItem(ENTITY_MODELO, m.idmodelo.toString(), if (m.version == 0L) "CREATE" else "UPDATE", m.version) { corrId ->
                    val saved = if (m.version == 0L) apiClient.createModelo(m.descmodelo, m.idmarca.toLong(), corrId)
                    else apiClient.updateModelo(m.idmodelo, m.descmodelo, m.version, corrId)
                    q.markModeloSynced(version = saved.version, idmodelo = m.idmodelo)
                }.fold(onSuccess = { totalEnviados++ }, onFailure = { totalFalhas++ })
            }

            val locais = q.selectPendingLocais().executeAsList().map { it.toModel() }
            onProgress("Enviando Coordenadas de Locais (${locais.size})...", (++step) / totalSteps)
            locais.forEach { l ->
                val lat = l.latitude
                val lon = l.longitude
                if (lat != null && lon != null) {
                    runSyncItem(ENTITY_LOCAL, l.idlocal.toString(), "PATCH_GEO", l.version) { corrId ->
                        val saved = apiClient.patchLocalCoordenada(l.idlocal, lat, lon, l.version, corrId)
                        q.markLocalSynced(version = saved.version, idlocal = l.idlocal)
                    }.fold(onSuccess = { totalEnviados++ }, onFailure = { totalFalhas++ })
                }
            }

            // 2. Patrimônios (Bens) — sem Base64 no payload JSON
            val bens = q.selectPendingPatrimonios().executeAsList().map { it.toModel() }
            onProgress("Enviando Bens Patrimoniais (${bens.size})...", (++step) / totalSteps)
            bens.forEach { p ->
                val isNew = p.version == 0L
                val apiSituacao = SituacaoPatrimonio.fromCodigo(p.situacaopatrimonio)?.apiValue ?: p.situacaoApi
                runSyncItem(ENTITY_PATRIMONIO, p.idpatrimonio, if (isNew) "CREATE" else "UPDATE", p.version) { corrId ->
                    val saved = if (isNew) {
                        apiClient.createBem(
                            CreateBemRequestDto(
                                id = p.idpatrimonio,
                                serial = p.serialpatrimonio,
                                situacao = apiSituacao,
                                observacao = p.obspatrimonio,
                                imagem = p.remoteObjectKey,
                                materialId = p.idmaterial.toLong(),
                                modeloId = p.idmodelo.toLong(),
                                fornecedorId = p.idfornecedor.toLong(),
                                localId = p.idlocal.toLong()
                            ),
                            correlationId = corrId
                        )
                    } else {
                        apiClient.updateBem(
                            id = p.idpatrimonio,
                            request = UpdateBemRequestDto(
                                situacao = apiSituacao,
                                serial = p.serialpatrimonio,
                                observacao = p.obspatrimonio,
                                imagem = p.remoteObjectKey,
                                version = p.version
                            ),
                            correlationId = corrId
                        )
                    }
                    q.markPatrimonioSynced(version = saved.version, idpatrimonio = p.idpatrimonio)
                }.fold(onSuccess = { totalEnviados++ }, onFailure = { totalFalhas++ })
            }

            // 3. Fotos e Anexos de Bens (Silo S3 — multipart/form-data)
            val bensPendentesFoto = q.selectPatrimoniosPendingMediaUpload().executeAsList()
            val anexosPendentes = q.selectPendingBemAnexos().executeAsList().map { it.toModel() }
            onProgress(
                "Enviando Fotos e Anexos ao Silo (${bensPendentesFoto.size + anexosPendentes.size})...",
                (++step) / totalSteps
            )
            bensPendentesFoto.forEach { p ->
                val localPath = p.local_file_path
                runSyncItem(ENTITY_MIDIA_BEM, p.idpatrimonio, "UPLOAD_FOTO", p.version) { corrId ->
                    val bytes = fileStorage.readMediaBytes(localPath)
                        ?: throw IllegalStateException("Arquivo local da foto não encontrado: $localPath")
                    val fileName = localPath.substringAfterLast('/').substringAfterLast('\\')
                        .ifBlank { "bem_${MediaHashUtils.sanitizeFileName(p.idpatrimonio)}.jpg" }
                    val contentType = MediaHashUtils.inferContentTypeFromFileName(fileName)
                    val updated = apiClient.uploadBemImagem(
                        bemId = p.idpatrimonio,
                        bytes = bytes,
                        fileName = fileName,
                        contentType = contentType,
                        correlationId = corrId
                    )
                    q.markPatrimonioMediaSynced(
                        remote_object_key = updated.imagem,
                        value = updated.imagem,
                        version = updated.version,
                        idpatrimonio = p.idpatrimonio
                    )
                }.fold(
                    onSuccess = { totalEnviados++ },
                    onFailure = {
                        q.updatePatrimonioLocalMedia(
                            local_file_path = p.local_file_path,
                            remote_object_key = p.remote_object_key,
                            sha256 = p.sha256,
                            media_sync_status = MediaSyncStatus.ERROR,
                            idpatrimonio = p.idpatrimonio
                        )
                        totalFalhas++
                    }
                )
            }
            anexosPendentes.forEach { anexo ->
                val localPath = anexo.localFilePath ?: return@forEach
                runSyncItem(ENTITY_ANEXO, "${anexo.bemId}#${anexo.id}", "UPLOAD_ANEXO", anexo.version) { corrId ->
                    val bytes = fileStorage.readMediaBytes(localPath)
                        ?: throw IllegalStateException("Arquivo local do anexo não encontrado: $localPath")
                    val uploaded = apiClient.uploadBemAnexo(
                        bemId = anexo.bemId,
                        bytes = bytes,
                        fileName = anexo.nomeOriginal,
                        contentType = anexo.contentType,
                        tipoAnexo = anexo.tipoAnexo,
                        descricao = anexo.descricao,
                        correlationId = corrId
                    )
                    q.markBemAnexoSynced(
                        remote_id = uploaded.id,
                        remote_object_key = uploaded.objectKey,
                        value = uploaded.sha256,
                        uploaded_by = uploaded.uploadedBy,
                        uploaded_at = uploaded.uploadedAt,
                        version = uploaded.version,
                        idanexo = anexo.id
                    )
                }.fold(
                    onSuccess = { totalEnviados++ },
                    onFailure = {
                        q.updateBemAnexoMediaStatus(MediaSyncStatus.ERROR, anexo.id)
                        totalFalhas++
                    }
                )
            }

            // 4. Bens Imóveis (geometria atualizada via caminhamento GPS)
            val imoveisPendentes = q.selectPendingBemImoveis().executeAsList().map { it.toModel() }
            onProgress("Enviando Geometria de Imóveis (${imoveisPendentes.size})...", (++step) / totalSteps)
            imoveisPendentes.forEach { im ->
                val geoJson = im.geojsonPoligono
                if (!geoJson.isNullOrBlank()) {
                    runSyncItem(ENTITY_IMOVEL, im.bemId, "PUT_GEOMETRIA", im.version) { corrId ->
                        val updated = apiClient.atualizarGeometriaImovel(im.bemId, geoJson, corrId)
                        q.markBemImovelSynced(
                            version = updated.version,
                            value = updated.areaGeodesicaM2,
                            idpatrimonio = im.bemId
                        )
                    }.fold(onSuccess = { totalEnviados++ }, onFailure = { totalFalhas++ })
                }
            }

            // 5. Transferências
            val transferencias = q.selectPendingTransferencias().executeAsList().map { it.toModel() }
            onProgress("Enviando Transferências (${transferencias.size})...", (++step) / totalSteps)
            transferencias.forEach { t ->
                runSyncItem(ENTITY_TRANSFERENCIA, "${t.idpatrimonio}#${t.idtransferencia}", t.situacao, t.version) { corrId ->
                    val saved = when {
                        t.version == 0L -> apiClient.createTransferencia(
                            bemId = t.idpatrimonio,
                            request = CreateTransferenciaRequestDto(
                                localDestinoId = t.localDestinoId,
                                latitudeDestino = t.latDestino,
                                longitudeDestino = t.lonDestino,
                                data = t.datatransferencia.takeIf { it.isNotBlank() },
                                motivo = t.motivo
                            ),
                            correlationId = corrId
                        )
                        t.situacao == SituacaoTransferencia.RECEBIDA.apiValue ->
                            apiClient.receberTransferencia(t.idpatrimonio, t.idtransferencia, t.version, corrId)
                        t.situacao == SituacaoTransferencia.RECUSADA.apiValue ->
                            apiClient.recusarTransferencia(t.idpatrimonio, t.idtransferencia, t.version, corrId)
                        else -> null
                    }
                    if (saved != null) {
                        q.markTransferenciaSynced(version = saved.version, idtransferencia = t.idtransferencia)
                    }
                }.fold(onSuccess = { totalEnviados++ }, onFailure = { totalFalhas++ })
            }

            // 6. Termos de Responsabilidade
            val termos = q.selectPendingTermos().executeAsList().map { it.toModel() }
            onProgress("Enviando Termos de Responsabilidade (${termos.size})...", (++step) / totalSteps)
            termos.forEach { termo ->
                runSyncItem(ENTITY_TERMO, "${termo.bemId}#${termo.id}", termo.situacao, termo.version) { corrId ->
                    val saved = if (termo.situacao == "ENCERRADO" && termo.version > 0L) {
                        apiClient.encerrarTermoVigente(
                            bemId = termo.bemId,
                            request = EncerrarTermoRequestDto(
                                dataEncerramento = termo.dataEncerramento,
                                version = termo.version
                            ),
                            correlationId = corrId
                        )
                    } else {
                        apiClient.emitirTermo(
                            bemId = termo.bemId,
                            request = EmitirTermoRequestDto(
                                guardiaoUserId = termo.guardiaoUserId,
                                dataEmissao = termo.dataEmissao.takeIf { it.isNotBlank() }
                            ),
                            correlationId = corrId
                        )
                    }
                    q.markTermoSynced(version = saved.version, idtermo = termo.id)
                }.fold(onSuccess = { totalEnviados++ }, onFailure = { totalFalhas++ })
            }

            // 7. Inventários e Itens Coletados
            val inventarios = q.selectPendingInventarios().executeAsList().map { it.toModel() }
            val itensInv = q.selectPendingInventarioItens().executeAsList().map { it.toModel() }
            onProgress("Enviando Inventários (${inventarios.size + itensInv.size})...", (++step) / totalSteps)
            inventarios.forEach { inv ->
                runSyncItem(ENTITY_INVENTARIO, inv.id.toString(), inv.situacao, inv.version) { corrId ->
                    val saved = when {
                        inv.version == 0L -> apiClient.createInventario(
                            CreateInventarioRequestDto(
                                unidadeGestoraId = inv.unidadeGestoraId,
                                exercicio = inv.exercicio,
                                numeroPortaria = inv.numeroPortaria,
                                dataInicio = inv.dataInicio.ifBlank { currentDateIso() }
                            ),
                            correlationId = corrId
                        )
                        inv.situacao == "EM_ANDAMENTO" -> apiClient.iniciarInventario(inv.id, inv.version, corrId)
                        inv.situacao == "ENCERRADO" -> apiClient.encerrarInventario(
                            inv.id,
                            EncerrarInventarioRequestDto(
                                dataEncerramento = inv.dataEncerramento?.takeIf { it.isNotBlank() } ?: currentDateIso(),
                                version = inv.version
                            ),
                            correlationId = corrId
                        )
                        else -> null
                    }
                    if (saved != null) {
                        q.markInventarioSynced(version = saved.version, idinventario = inv.id)
                    }
                }.fold(onSuccess = { totalEnviados++ }, onFailure = { totalFalhas++ })
            }
            itensInv.forEach { item ->
                runSyncItem(ENTITY_INVENTARIO_ITEM, "${item.inventarioId}:${item.bemId}", "CREATE", item.version) { corrId ->
                    val saved = apiClient.registrarInventarioItem(
                        inventarioId = item.inventarioId,
                        request = RegistrarItemInventarioRequestDto(
                            bemId = item.bemId,
                            resultado = item.resultado,
                            observacao = item.observacao
                        ),
                        correlationId = corrId
                    )
                    q.markInventarioItemSynced(version = saved.version, iditem = item.id)
                }.fold(onSuccess = { totalEnviados++ }, onFailure = { totalFalhas++ })
            }

            // 8. Baixas Formalizadas
            val baixas = q.selectPendingBaixas().executeAsList().map { it.toModel() }
            onProgress("Enviando Baixas (${baixas.size})...", (++step) / totalSteps)
            baixas.forEach { b ->
                runSyncItem(ENTITY_BAIXA, b.idpatrimonio, "CREATE", b.version) { corrId ->
                    val saved = apiClient.createBaixa(
                        bemId = b.idpatrimonio,
                        request = CreateBaixaRequestDto(
                            modalidade = b.modalidade,
                            processoAdministrativo = b.processoAdministrativo.ifBlank { "PROC-LOCAL-${b.idbaixa}" },
                            laudoAta = b.laudoAta,
                            valorContabilBaixado = b.valorContabilBaixado
                        ),
                        correlationId = corrId
                    )
                    q.markBaixaSynced(version = saved.version, idbaixa = b.idbaixa)
                }.fold(onSuccess = { totalEnviados++ }, onFailure = { totalFalhas++ })
            }

            if (totalFalhas > 0 && totalEnviados == 0) {
                throw IllegalStateException(
                    "Nenhum item pôde ser transmitido ($totalFalhas erro(s)). Consulte a Central de Sincronização para detalhes."
                )
            }
            totalEnviados
        }
    }

    private suspend fun runSyncItem(
        entityType: String,
        entityId: String,
        operation: String,
        version: Long,
        block: suspend (correlationId: String) -> Unit
    ): Result<Unit> {
        val now = currentEpochMillis()
        val corrId = generateCorrelationId()
        return try {
            block(corrId)
            q.insertSyncQueueItem(
                entity_type = entityType,
                entity_id = entityId,
                operation = operation,
                payload_json = "{}",
                version = version,
                status = STATUS_DONE,
                error_message = null,
                http_status = 200L,
                correlation_id = corrId,
                created_at = now,
                updated_at = now
            )
            Result.success(Unit)
        } catch (e: ApiException) {
            val status = if (e.isConflict) STATUS_CONFLICT else STATUS_ERROR
            q.insertSyncQueueItem(
                entity_type = entityType,
                entity_id = entityId,
                operation = operation,
                payload_json = "{}",
                version = version,
                status = status,
                error_message = e.message,
                http_status = e.httpStatus.toLong(),
                correlation_id = e.correlationId ?: corrId,
                created_at = now,
                updated_at = now
            )
            Result.failure(e)
        } catch (e: Exception) {
            q.insertSyncQueueItem(
                entity_type = entityType,
                entity_id = entityId,
                operation = operation,
                payload_json = "{}",
                version = version,
                status = STATUS_ERROR,
                error_message = e.message ?: "Erro de comunicação",
                http_status = null,
                correlation_id = corrId,
                created_at = now,
                updated_at = now
            )
            Result.failure(e)
        }
    }

    private fun upsertBemFromRemote(
        b: BemResponseDto,
        existing: br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Patrimonio?
    ) {
        val situacaoLocal = SituacaoPatrimonio.fromApi(b.situacao)
        val sameRemoteKey = !b.imagem.isNullOrBlank() && b.imagem == existing?.remoteObjectKey
        val preservedLocalPath = if (sameRemoteKey) existing?.localFilePath else null
        val preservedSha256 = if (sameRemoteKey) existing?.sha256 else null
        val mediaStatus = when {
            !b.imagem.isNullOrBlank() -> MediaSyncStatus.SYNCED
            else -> MediaSyncStatus.NONE
        }
        q.insertOrReplacePatrimonio(
            idpatrimonio = b.id,
            idmaterial = b.materialId,
            idmodelo = b.modeloId,
            idlocal = b.localId,
            idfornecedor = b.fornecedorId,
            numeroarquivo = 0L,
            situacaopatrimonio = situacaoLocal.codigo.toLong(),
            serialpatrimonio = b.serial,
            statusbaixa = if (b.statusBaixa) 1L else 0L,
            obspatrimonio = b.observacao,
            imagem = b.imagem,
            local_file_path = preservedLocalPath,
            remote_object_key = b.imagem,
            sha256 = preservedSha256,
            media_sync_status = mediaStatus,
            latitude = b.latitude,
            longitude = b.longitude,
            situacao_api = b.situacao,
            ente_id = existing?.enteId,
            unidade_gestora_id = existing?.unidadeGestoraId,
            conta_pcasp = existing?.contaPcasp,
            tipo_incorporacao = existing?.tipoIncorporacao,
            data_aquisicao = existing?.dataAquisicao,
            numero_empenho = existing?.numeroEmpenho,
            nota_fiscal = existing?.notaFiscal,
            estado_conservacao = existing?.estadoConservacao,
            classificacao_inservibilidade = existing?.classificacaoInservibilidade,
            depreciavel = if (existing?.depreciavel != false) 1L else 0L,
            flag = 0L,
            version = b.version
        )
    }

    private fun upsertImovelFromRemote(im: ImovelResponseDto) {
        val geoJsonStr = im.geometria?.takeIf { it !is JsonNull }?.toString()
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
            geojson_poligono = geoJsonStr,
            version = im.version,
            flag = 0L
        )
    }

    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_CONFLICT = "CONFLICT"
        const val STATUS_ERROR = "ERROR"
        const val STATUS_DONE = "DONE"

        const val ENTITY_GRUPO = "GRUPO"
        const val ENTITY_SUBGRUPO = "SUBGRUPO"
        const val ENTITY_MATERIAL = "MATERIAL"
        const val ENTITY_MARCA = "MARCA"
        const val ENTITY_MODELO = "MODELO"
        const val ENTITY_LOCAL = "LOCAL"
        const val ENTITY_PATRIMONIO = "PATRIMONIO"
        const val ENTITY_MIDIA_BEM = "MIDIA_BEM"
        const val ENTITY_ANEXO = "ANEXO"
        const val ENTITY_IMOVEL = "IMOVEL"
        const val ENTITY_TRANSFERENCIA = "TRANSFERENCIA"
        const val ENTITY_TERMO = "TERMO"
        const val ENTITY_BAIXA = "BAIXA"
        const val ENTITY_INVENTARIO = "INVENTARIO"
        const val ENTITY_INVENTARIO_ITEM = "INVENTARIO_ITEM"
    }
}
