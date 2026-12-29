package br.gov.mt.saude.cuiaba.e_patrimonio.ui.sync

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.SyncQueueItem
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.SyncRepository
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.PendingSyncSummary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SyncCenterViewModel(
    private val syncRepository: SyncRepository
) : ViewModel() {

    val pendingSummary: StateFlow<PendingSyncSummary> = syncRepository.observarPendencias()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PendingSyncSummary())

    val queueItems: StateFlow<List<SyncQueueItem>> = syncRepository.observarFilaSincronizacao()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun limparConcluidos(onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            syncRepository.limparConcluidosDaFila()
            onFeedback("Histórico de itens concluídos limpo.")
        }
    }

    fun aceitarVersaoServidor(item: SyncQueueItem, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            syncRepository.aceitarVersaoServidor(item).fold(
                onSuccess = { onFeedback("Versão do servidor aplicada para ${item.entityId}.") },
                onFailure = { onFeedback(it.message ?: "Falha ao baixar versão do servidor.") }
            )
        }
    }

    fun descartarRegistroFila(item: SyncQueueItem, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            syncRepository.descartarItemDaFila(item)
            onFeedback("Registro removido da fila.")
        }
    }
}
