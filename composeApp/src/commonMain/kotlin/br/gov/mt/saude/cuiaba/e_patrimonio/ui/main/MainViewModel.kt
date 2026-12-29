package br.gov.mt.saude.cuiaba.e_patrimonio.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Usuario
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.AuthRepository
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.PatrimonioRepository
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.ServerConfigRepository
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.SyncRepository
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.DashboardStats
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.RbacPermissions
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.SyncState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val authRepository: AuthRepository,
    private val syncRepository: SyncRepository,
    private val patrimonioRepository: PatrimonioRepository,
    private val serverConfigRepository: ServerConfigRepository
) : ViewModel() {

    val usuario: StateFlow<Usuario?> = authRepository.observarUsuarioAtual()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val rbacPermissions: StateFlow<RbacPermissions> = authRepository.observarPermissoes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RbacPermissions(isOfflineFallback = true))

    val serverUrl: StateFlow<String> = serverConfigRepository.baseUrl
    val tilesUrl: StateFlow<String> = serverConfigRepository.tilesBaseUrl

    val dashboardStats: StateFlow<DashboardStats> = combine(
        patrimonioRepository.observarPatrimonios(),
        patrimonioRepository.observarBaixas(),
        patrimonioRepository.observarTransferencias(),
        patrimonioRepository.observarGrupos(),
        syncRepository.observarPendencias()
    ) { patrimonios, baixas, transferencias, grupos, pendencias ->
        DashboardStats(
            totalPatrimonios = patrimonios.size,
            totalBaixas = baixas.size,
            totalTransferencias = transferencias.size,
            totalGrupos = grupos.size,
            pendingSummary = pendencias
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardStats())

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    fun sincronizarAgora() {
        viewModelScope.launch {
            _syncState.value = SyncState.Loading("Conectando à API v1...", 0f)
            syncRepository.sincronizarDoServidor { stepMessage, progress ->
                _syncState.value = SyncState.Loading(stepMessage, progress)
            }.fold(
                onSuccess = {
                    _syncState.value = SyncState.Success("Sincronização concluída com sucesso!")
                },
                onFailure = { err ->
                    _syncState.value = SyncState.Error(
                        err.message ?: "Falha ao sincronizar com o servidor."
                    )
                }
            )
        }
    }

    fun transmitirAgora() {
        viewModelScope.launch {
            val resumo = syncRepository.obterResumoPendencias()
            if (resumo.total == 0) {
                _syncState.value = SyncState.Success("Não há dados pendentes para transmissão.")
                return@launch
            }
            _syncState.value = SyncState.Loading("Transmitindo pendências...", 0f)
            syncRepository.transmitirPendentes { stepMessage, progress ->
                _syncState.value = SyncState.Loading(stepMessage, progress)
            }.fold(
                onSuccess = { totalEnviados ->
                    _syncState.value = SyncState.Success(
                        message = "$totalEnviados registro(s) transmitido(s) com sucesso! Deseja sincronizar a base agora?",
                        suggestSyncAfterUpload = true
                    )
                },
                onFailure = { err ->
                    _syncState.value = SyncState.Error(
                        err.message ?: "Erro ao transmitir dados para o servidor."
                    )
                }
            )
        }
    }

    fun clearSyncState() {
        _syncState.value = SyncState.Idle
    }

    fun updateServerUrl(url: String) {
        serverConfigRepository.updateBaseUrl(url)
    }

    fun updateServerAndTilesUrl(apiUrl: String, tilesUrl: String) {
        serverConfigRepository.updateBaseUrl(apiUrl)
        serverConfigRepository.updateTilesBaseUrl(tilesUrl)
    }

    fun resetServerUrl() {
        serverConfigRepository.resetToDefault()
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
        }
    }
}
