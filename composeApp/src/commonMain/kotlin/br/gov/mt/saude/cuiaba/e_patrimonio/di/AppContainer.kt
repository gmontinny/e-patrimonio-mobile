package br.gov.mt.saude.cuiaba.e_patrimonio.di

import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.EPatrimonioApiClient
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.AuthRepository
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.PatrimonioRepository
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.ServerConfigRepository
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.SyncRepository
import br.gov.mt.saude.cuiaba.e_patrimonio.db.EPatrimonioDatabase
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.DatabaseDriverFactory
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.KeyValueStorage
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.PlatformContext
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.PlatformFileStorage
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.SecureTokenStorage
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.createPlatformHttpClient
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.isNetworkAvailable

class AppContainer(val platformContext: PlatformContext) {

    val database: EPatrimonioDatabase = EPatrimonioDatabase(
        DatabaseDriverFactory(platformContext).createDriver()
    )

    val serverConfigRepository: ServerConfigRepository = ServerConfigRepository(
        storage = KeyValueStorage(platformContext)
    )

    val secureTokenStorage: SecureTokenStorage = SecureTokenStorage(platformContext)

    val fileStorage: PlatformFileStorage = PlatformFileStorage(platformContext)

    private val httpClient = createPlatformHttpClient()

    val apiClient: EPatrimonioApiClient = EPatrimonioApiClient(
        httpClient = httpClient,
        serverConfigRepository = serverConfigRepository,
        tokenStorage = secureTokenStorage
    )

    val authRepository: AuthRepository = AuthRepository(
        database = database,
        apiClient = apiClient,
        fileStorage = fileStorage
    )

    val syncRepository: SyncRepository = SyncRepository(
        database = database,
        apiClient = apiClient,
        fileStorage = fileStorage
    )

    val patrimonioRepository: PatrimonioRepository = PatrimonioRepository(
        database = database
    )

    fun isOnline(): Boolean = isNetworkAvailable(platformContext)
}
