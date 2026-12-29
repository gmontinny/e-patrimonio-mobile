package br.gov.mt.saude.cuiaba.e_patrimonio.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import br.gov.mt.saude.cuiaba.e_patrimonio.data.local.toModel
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.PermissaoUsuario
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Usuario
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.EPatrimonioApiClient
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.JwtPayloadDecoder
import br.gov.mt.saude.cuiaba.e_patrimonio.db.EPatrimonioDatabase
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.RbacPermissions
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.validation.CpfCnpjValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class AuthRepository(
    private val database: EPatrimonioDatabase,
    private val apiClient: EPatrimonioApiClient
) {
    private val queries = database.ePatrimonioQueries

    fun observarUsuarioAtual(): Flow<Usuario?> =
        queries.selectCurrentUsuario()
            .asFlow()
            .mapToOneOrNull(Dispatchers.IO)
            .map { it?.toModel() }

    fun observarPermissoes(): Flow<RbacPermissions> =
        queries.selectAllPermissoesUsuario()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { list ->
                val models = list.map { it.toModel() }
                RbacPermissions.fromList(
                    list = models,
                    isOfflineFallback = models.isEmpty()
                )
            }

    /**
     * Autentica via `POST /api/v1/auth/login`, armazena JWT + Refresh Token de forma cifrada,
     * extrai o UUID (`sub`) do token e baixa o perfil + matriz RBAC do usuário.
     * Nenhuma senha em texto puro é persistida localmente.
     */
    suspend fun autenticar(cpfInput: String, senha: String): Result<Usuario> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cpfDigits = CpfCnpjValidator.cleanDigits(cpfInput)
                val tokens = apiClient.login(cpfDigits, senha)
                val claims = JwtPayloadDecoder.decode(tokens.accessToken)
                    ?: throw IllegalStateException("Token JWT retornado pelo servidor é inválido.")

                val userId = claims.subject
                val account = runCatching { apiClient.getAccount(userId) }.getOrNull()
                val permissoes = runCatching { apiClient.getPermissoes(userId) }.getOrDefault(emptyList())

                val usuario = Usuario(
                    idusuario = account?.id ?: userId,
                    nomusuario = account?.nome?.takeIf { it.isNotBlank() } ?: "Servidor MT",
                    cpfusuario = account?.cpf?.takeIf { it.isNotBlank() } ?: CpfCnpjValidator.formatCpf(cpfDigits),
                    emailusuario = account?.email.orEmpty(),
                    imagemusuario = account?.imagem,
                    statususuario = if (account?.active != false) 1 else 0,
                    tipousuario = 1,
                    datausuario = account?.dataCadastro.orEmpty(),
                    roleId = account?.roleId,
                    roleNome = account?.roleNome,
                    version = account?.version ?: 0L
                )

                queries.transaction {
                    queries.deleteAllUsuarios()
                    queries.upsertUsuario(
                        idusuario = usuario.idusuario,
                        nomusuario = usuario.nomusuario,
                        cpfusuario = usuario.cpfusuario,
                        emailusuario = usuario.emailusuario,
                        imagemusuario = usuario.imagemusuario,
                        statususuario = usuario.statususuario.toLong(),
                        tipousuario = usuario.tipousuario.toLong(),
                        datausuario = usuario.datausuario,
                        role_id = usuario.roleId,
                        role_nome = usuario.roleNome,
                        version = usuario.version
                    )
                    queries.deleteAllPermissoesUsuario()
                    permissoes.forEach { p ->
                        queries.upsertPermissaoUsuario(
                            recurso_nome = p.recursoNome,
                            recurso_id = p.recursoId,
                            inserir = if (p.inserir) 1L else 0L,
                            consultar = if (p.consultar) 1L else 0L,
                            alterar = if (p.alterar) 1L else 0L,
                            excluir = if (p.excluir) 1L else 0L,
                            version = p.version
                        )
                    }
                }
                usuario
            }
        }

    /**
     * Modo offline: reutiliza o último perfil autenticado se existir, ou cria um perfil local temporário
     * sem armazenar senha em texto puro.
     */
    suspend fun entrarModoOffline(cpfFormatado: String): Usuario = withContext(Dispatchers.IO) {
        val existing = queries.selectCurrentUsuario().executeAsOneOrNull()?.toModel()
        if (existing != null) return@withContext existing

        val offlineUser = Usuario(
            idusuario = "offline-local-user",
            nomusuario = "Operador de Campo (Offline)",
            cpfusuario = cpfFormatado,
            emailusuario = "modo.offline@mt.gov.br",
            imagemusuario = null,
            statususuario = 1,
            tipousuario = 1,
            datausuario = "",
            roleId = null,
            roleNome = "OFFLINE_FIELD",
            version = 0L
        )
        queries.transaction {
            queries.deleteAllUsuarios()
            queries.upsertUsuario(
                idusuario = offlineUser.idusuario,
                nomusuario = offlineUser.nomusuario,
                cpfusuario = offlineUser.cpfusuario,
                emailusuario = offlineUser.emailusuario,
                imagemusuario = offlineUser.imagemusuario,
                statususuario = offlineUser.statususuario.toLong(),
                tipousuario = offlineUser.tipousuario.toLong(),
                datausuario = offlineUser.datausuario,
                role_id = offlineUser.roleId,
                role_nome = offlineUser.roleNome,
                version = offlineUser.version
            )
        }
        offlineUser
    }

    suspend fun obterPermissoesSnapshot(): List<PermissaoUsuario> = withContext(Dispatchers.IO) {
        queries.selectAllPermissoesUsuario().executeAsList().map { it.toModel() }
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        runCatching { apiClient.logout() }
        queries.transaction {
            queries.deleteAllUsuarios()
            queries.deleteAllPermissoesUsuario()
        }
    }
}
