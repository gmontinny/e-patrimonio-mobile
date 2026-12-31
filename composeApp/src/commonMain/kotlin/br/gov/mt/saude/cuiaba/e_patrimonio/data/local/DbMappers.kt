package br.gov.mt.saude.cuiaba.e_patrimonio.data.local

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
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.PermissaoUsuario
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Secretaria
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Setor
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.SubGrupo
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.SyncQueueItem
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.TermoResponsabilidade
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Transferencia
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.UnidadeGestora
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Usuario
import br.gov.mt.saude.cuiaba.epatrimonio.db.Ajuste_valor_contabil as DbAjusteValor
import br.gov.mt.saude.cuiaba.epatrimonio.db.Baixa as DbBaixa
import br.gov.mt.saude.cuiaba.epatrimonio.db.Bem_anexo as DbBemAnexo
import br.gov.mt.saude.cuiaba.epatrimonio.db.Bem_imovel as DbBemImovel
import br.gov.mt.saude.cuiaba.epatrimonio.db.Ente as DbEnte
import br.gov.mt.saude.cuiaba.epatrimonio.db.Fornecedor as DbFornecedor
import br.gov.mt.saude.cuiaba.epatrimonio.db.Grupo as DbGrupo
import br.gov.mt.saude.cuiaba.epatrimonio.db.Inventario_anual as DbInventarioAnual
import br.gov.mt.saude.cuiaba.epatrimonio.db.Inventario_item as DbInventarioItem
import br.gov.mt.saude.cuiaba.epatrimonio.db.Local as DbLocal
import br.gov.mt.saude.cuiaba.epatrimonio.db.Marca as DbMarca
import br.gov.mt.saude.cuiaba.epatrimonio.db.Material as DbMaterial
import br.gov.mt.saude.cuiaba.epatrimonio.db.Modelo as DbModelo
import br.gov.mt.saude.cuiaba.epatrimonio.db.Patrimonio as DbPatrimonio
import br.gov.mt.saude.cuiaba.epatrimonio.db.Permissao_usuario as DbPermissaoUsuario
import br.gov.mt.saude.cuiaba.epatrimonio.db.Secretaria as DbSecretaria
import br.gov.mt.saude.cuiaba.epatrimonio.db.Setor as DbSetor
import br.gov.mt.saude.cuiaba.epatrimonio.db.Subgrupo as DbSubGrupo
import br.gov.mt.saude.cuiaba.epatrimonio.db.Sync_queue as DbSyncQueue
import br.gov.mt.saude.cuiaba.epatrimonio.db.Termo_responsabilidade as DbTermo
import br.gov.mt.saude.cuiaba.epatrimonio.db.Transferencia as DbTransferencia
import br.gov.mt.saude.cuiaba.epatrimonio.db.Unidade_gestora as DbUnidadeGestora
import br.gov.mt.saude.cuiaba.epatrimonio.db.Usuario as DbUsuario

fun DbUsuario.toModel() = Usuario(
    idusuario = idusuario,
    nomusuario = nomusuario,
    cpfusuario = cpfusuario,
    emailusuario = emailusuario,
    imagemusuario = imagemusuario,
    localAvatarPath = local_avatar_path,
    statususuario = statususuario.toInt(),
    tipousuario = tipousuario.toInt(),
    datausuario = datausuario,
    roleId = role_id,
    roleNome = role_nome,
    version = version
)

fun DbPermissaoUsuario.toModel() = PermissaoUsuario(
    recursoNome = recurso_nome,
    recursoId = recurso_id,
    inserir = inserir != 0L,
    consultar = consultar != 0L,
    alterar = alterar != 0L,
    excluir = excluir != 0L,
    version = version
)

fun DbEnte.toModel() = Ente(
    id = idente,
    nome = nome,
    uf = uf,
    codigoIbge = codigo_ibge,
    esfera = esfera,
    cnpj = cnpj,
    version = version
)

fun DbUnidadeGestora.toModel() = UnidadeGestora(
    id = idug,
    enteId = idente,
    codigo = codigo,
    nome = nome,
    version = version
)

fun DbGrupo.toModel() = Grupo(
    idgrupo = idgrupo,
    descgrupo = descgrupo,
    flag = flag.toInt(),
    version = version
)

fun DbSubGrupo.toModel() = SubGrupo(
    idsubgrupo = idsubgrupo,
    idgrupo = idgrupo.toInt(),
    descsubgrupo = descsubgrupo,
    flag = flag.toInt(),
    version = version
)

fun DbMaterial.toModel() = Material(
    idmaterial = idmaterial,
    idsubgrupo = idsubgrupo.toInt(),
    descmaterial = descmaterial,
    flag = flag.toInt(),
    version = version
)

fun DbMarca.toModel() = Marca(
    idmarca = idmarca,
    descmarca = descmarca,
    flag = flag.toInt(),
    version = version
)

fun DbModelo.toModel() = Modelo(
    idmodelo = idmodelo,
    idmarca = idmarca.toInt(),
    descmodelo = descmodelo,
    flag = flag.toInt(),
    version = version
)

fun DbSecretaria.toModel() = Secretaria(
    idsecretaria = idsecretaria,
    nomsecretaria = nomsecretaria,
    sigla = sigla,
    unidadeGestoraId = unidade_gestora_id,
    flag = flag.toInt(),
    version = version
)

fun DbSetor.toModel() = Setor(
    idsetor = idsetor,
    idsecretaria = idsecretaria.toInt(),
    nomsetor = nomsetor,
    flag = flag.toInt(),
    version = version
)

fun DbLocal.toModel() = Local(
    idlocal = idlocal,
    desclocal = desclocal,
    idsetor = idsetor.toInt(),
    latitude = latitude,
    longitude = longitude,
    flag = flag.toInt(),
    version = version
)

fun DbFornecedor.toModel() = Fornecedor(
    idfornecedor = idfornecedor,
    razaosocial = razaosocial,
    nomefantasia = nomefantasia,
    cnpjfornecedor = cnpjfornecedor,
    enderecofornecedor = enderecofornecedor,
    bairrofornecedor = bairrofornecedor,
    emailfornecedor = emailfornecedor,
    telefonefornecedor = telefonefornecedor,
    celularfornecedor = celularfornecedor,
    contatofornecedor = contatofornecedor,
    flag = flag.toInt(),
    version = version
)

fun DbPatrimonio.toModel() = Patrimonio(
    idpatrimonio = idpatrimonio,
    idmaterial = idmaterial.toInt(),
    idmodelo = idmodelo.toInt(),
    idlocal = idlocal.toInt(),
    idfornecedor = idfornecedor.toInt(),
    numeroarquivo = numeroarquivo.toInt(),
    situacaopatrimonio = situacaopatrimonio.toInt(),
    serialpatrimonio = serialpatrimonio,
    statusbaixa = statusbaixa.toInt(),
    obspatrimonio = obspatrimonio,
    imagem = imagem,
    localFilePath = local_file_path,
    remoteObjectKey = remote_object_key,
    sha256 = sha256,
    mediaSyncStatus = media_sync_status,
    latitude = latitude,
    longitude = longitude,
    situacaoApi = situacao_api,
    enteId = ente_id,
    unidadeGestoraId = unidade_gestora_id,
    contaPcasp = conta_pcasp,
    tipoIncorporacao = tipo_incorporacao,
    dataAquisicao = data_aquisicao,
    numeroEmpenho = numero_empenho,
    notaFiscal = nota_fiscal,
    estadoConservacao = estado_conservacao,
    classificacaoInservibilidade = classificacao_inservibilidade,
    depreciavel = depreciavel != 0L,
    flag = flag.toInt(),
    version = version
)

fun DbBaixa.toModel() = Baixa(
    idbaixa = idbaixa,
    databaixa = databaixa,
    horabaixa = horabaixa,
    usuarioId = usuario_id,
    idpatrimonio = idpatrimonio,
    modalidade = modalidade,
    processoAdministrativo = processo_administrativo,
    laudoAta = laudo_ata,
    valorContabilBaixado = valor_contabil_baixado,
    flag = flag.toInt(),
    version = version
)

fun DbTransferencia.toModel() = Transferencia(
    idtransferencia = idtransferencia,
    idsetororigem = idsetororigem.toInt(),
    idsetordestino = idsetordestino.toInt(),
    localOrigemId = local_origem_id,
    localDestinoId = local_destino_id,
    idpatrimonio = idpatrimonio,
    datatransferencia = datatransferencia,
    horatransferencia = horatransferencia,
    usuarioId = usuario_id,
    situacao = situacao,
    motivo = motivo,
    latOrigem = lat_origem,
    lonOrigem = lon_origem,
    latDestino = lat_destino,
    lonDestino = lon_destino,
    flag = flag.toInt(),
    version = version
)

fun DbTermo.toModel() = TermoResponsabilidade(
    id = idtermo,
    bemId = idpatrimonio,
    guardiaoUserId = guardiao_user_id,
    guardiaoNome = guardiao_nome,
    situacao = situacao,
    dataEmissao = data_emissao,
    dataEncerramento = data_encerramento,
    version = version,
    flag = flag.toInt()
)

fun DbInventarioAnual.toModel() = InventarioAnual(
    id = idinventario,
    unidadeGestoraId = unidade_gestora_id,
    exercicio = exercicio.toInt(),
    numeroPortaria = numero_portaria,
    situacao = situacao,
    dataInicio = data_inicio,
    dataEncerramento = data_encerramento,
    version = version,
    flag = flag.toInt()
)

fun DbInventarioItem.toModel() = InventarioItem(
    id = iditem,
    inventarioId = idinventario,
    bemId = idpatrimonio,
    resultado = resultado,
    observacao = observacao,
    latitude = latitude,
    longitude = longitude,
    fotoLocalPath = foto_local_path,
    fotoSha256 = foto_sha256,
    registradoEm = registrado_em,
    version = version,
    flag = flag.toInt()
)

fun DbBemAnexo.toModel() = BemAnexo(
    id = idanexo,
    remoteId = remote_id,
    bemId = idpatrimonio,
    tipoAnexo = tipo_anexo,
    descricao = descricao,
    nomeOriginal = nome_original,
    contentType = content_type,
    tamanhoBytes = tamanho_bytes,
    localFilePath = local_file_path,
    remoteObjectKey = remote_object_key,
    sha256 = sha256,
    mediaSyncStatus = media_sync_status,
    uploadedBy = uploaded_by,
    uploadedAt = uploaded_at,
    version = version
)

fun DbBemImovel.toModel() = BemImovel(
    bemId = idpatrimonio,
    tipoImovel = tipo_imovel,
    depreciavelPadrao = depreciavel_padrao != 0L,
    matriculaCartorio = matricula_cartorio,
    cartorioRegistro = cartorio_registro,
    comarca = comarca,
    inscricaoImobiliaria = inscricao_imobiliaria,
    codigoCar = codigo_car,
    codigoSigef = codigo_sigef,
    situacaoFundiaria = situacao_fundiaria,
    enderecoCompleto = endereco_completo,
    municipioIbge = municipio_ibge,
    areaTerrenoM2 = area_terreno_m2,
    areaConstruidaM2 = area_construida_m2,
    areaGeodesicaM2 = area_geodesica_m2,
    geojsonPoligono = geojson_poligono,
    version = version,
    flag = flag.toInt()
)

fun DbAjusteValor.toModel() = AjusteValorContabil(
    id = idajuste,
    bemId = idpatrimonio,
    tipo = tipo,
    dataEvento = data_evento,
    valorContabilAnterior = valor_contabil_anterior,
    valorNovo = valor_novo,
    diferenca = diferenca,
    novaVidaUtilMeses = nova_vida_util_meses?.toInt(),
    novoValorResidual = novo_valor_residual,
    processoAdministrativo = processo_administrativo,
    laudoAvaliacao = laudo_avaliacao,
    responsavelTecnico = responsavel_tecnico,
    usuarioId = usuario_id,
    criadoEm = criado_em,
    version = version
)

fun DbSyncQueue.toModel() = SyncQueueItem(
    id = id,
    entityType = entity_type,
    entityId = entity_id,
    operation = operation,
    payloadJson = payload_json,
    version = version,
    status = status,
    errorMessage = error_message,
    httpStatus = http_status?.toInt(),
    correlationId = correlation_id,
    createdAt = created_at,
    updatedAt = updated_at
)
