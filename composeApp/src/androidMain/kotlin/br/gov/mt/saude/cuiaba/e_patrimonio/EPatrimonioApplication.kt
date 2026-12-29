package br.gov.mt.saude.cuiaba.e_patrimonio

import android.app.Application
import br.gov.mt.saude.cuiaba.e_patrimonio.di.AppContainer
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.PlatformContext

class EPatrimonioApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(PlatformContext(this))
    }
}
