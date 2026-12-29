package br.gov.mt.saude.cuiaba.e_patrimonio

import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import br.gov.mt.saude.cuiaba.e_patrimonio.di.AppContainer
import br.gov.mt.saude.cuiaba.e_patrimonio.platform.PlatformContext
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController = ComposeUIViewController {
    val container = remember { AppContainer(PlatformContext()) }
    App(container = container)
}
