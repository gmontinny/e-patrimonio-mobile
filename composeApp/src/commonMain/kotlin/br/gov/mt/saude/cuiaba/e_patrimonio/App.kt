package br.gov.mt.saude.cuiaba.e_patrimonio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Usuario
import br.gov.mt.saude.cuiaba.e_patrimonio.di.AppContainer
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.login.LoginScreen
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.login.LoginViewModel
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.main.MainShell
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.splash.SplashScreen
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.theme.EPatrimonioTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlin.time.Duration.Companion.milliseconds

private sealed interface SessionState {
    data object Loading : SessionState
    data object Unauthenticated : SessionState
    data class Authenticated(val usuario: Usuario) : SessionState
}

@Composable
fun App(container: AppContainer) {
    EPatrimonioTheme {
        var splashElapsed by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            delay(1500.milliseconds)
            splashElapsed = true
        }

        val sessionFlow = remember(container) {
            container.authRepository
                .observarUsuarioAtual()
                .map { user ->
                    if (user != null) SessionState.Authenticated(user)
                    else SessionState.Unauthenticated
                }
        }
        val sessionState by sessionFlow.collectAsState(initial = SessionState.Loading)

        if (!splashElapsed || sessionState is SessionState.Loading) {
            SplashScreen()
        } else {
            when (val session = sessionState) {
                SessionState.Loading -> SplashScreen()
                SessionState.Unauthenticated -> {
                    val loginViewModel: LoginViewModel = viewModel {
                        LoginViewModel(
                            authRepository = container.authRepository,
                            serverConfigRepository = container.serverConfigRepository
                        )
                    }
                    LoginScreen(viewModel = loginViewModel)
                }
                is SessionState.Authenticated -> {
                    MainShell(container = container, usuario = session.usuario)
                }
            }
        }
    }
}
