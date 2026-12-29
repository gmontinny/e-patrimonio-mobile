package br.gov.mt.saude.cuiaba.e_patrimonio.ui.transferencia

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Local
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Secretaria
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Setor
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Transferencia
import br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.EPatrimonioApiClient
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.PatrimonioDetalhado
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.PatrimonioRepository
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoPoint
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.geo.GeoValidator
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.SituacaoTransferencia
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class TransferenciaViewModel(
    private val repository: PatrimonioRepository,
    private val apiClient: EPatrimonioApiClient? = null
) : ViewModel() {

    private val _buscaNumero = MutableStateFlow("")
    val buscaNumero: StateFlow<String> = _buscaNumero.asStateFlow()

    private val _buscaSerial = MutableStateFlow("")
    val buscaSerial: StateFlow<String> = _buscaSerial.asStateFlow()

    private val _patrimonioEncontrado = MutableStateFlow<PatrimonioDetalhado?>(null)
    val patrimonioEncontrado: StateFlow<PatrimonioDetalhado?> = _patrimonioEncontrado.asStateFlow()

    val secretarias: StateFlow<List<Secretaria>> = repository.observarSecretarias()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedSecretariaDestino = MutableStateFlow<Secretaria?>(null)
    val selectedSecretariaDestino: StateFlow<Secretaria?> = _selectedSecretariaDestino.asStateFlow()

    private val _setoresDestino = MutableStateFlow<List<Setor>>(emptyList())
    val setoresDestino: StateFlow<List<Setor>> = _setoresDestino.asStateFlow()

    private val _selectedSetorDestino = MutableStateFlow<Setor?>(null)
    val selectedSetorDestino: StateFlow<Setor?> = _selectedSetorDestino.asStateFlow()

    private val _locaisDestino = MutableStateFlow<List<Local>>(emptyList())
    val locaisDestino: StateFlow<List<Local>> = _locaisDestino.asStateFlow()

    private val _selectedLocalDestino = MutableStateFlow<Local?>(null)
    val selectedLocalDestino: StateFlow<Local?> = _selectedLocalDestino.asStateFlow()

    private val _motivo = MutableStateFlow("")
    val motivo: StateFlow<String> = _motivo.asStateFlow()

    private val _latitudeDestino = MutableStateFlow<Double?>(null)
    val latitudeDestino: StateFlow<Double?> = _latitudeDestino.asStateFlow()

    private val _longitudeDestino = MutableStateFlow<Double?>(null)
    val longitudeDestino: StateFlow<Double?> = _longitudeDestino.asStateFlow()

    private val _pesquisaQuery = MutableStateFlow("")
    val pesquisaQuery: StateFlow<String> = _pesquisaQuery.asStateFlow()

    private val _pesquisaPorNumero = MutableStateFlow(true)
    val pesquisaPorNumero: StateFlow<Boolean> = _pesquisaPorNumero.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    val transferencias: StateFlow<List<Transferencia>> = combine(_pesquisaQuery, _pesquisaPorNumero) { q, byNum ->
        q to byNum
    }.flatMapLatest { (q, byNum) ->
        repository.pesquisarTransferencias(q, byNum)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val transferenciasEmTransito: StateFlow<List<Transferencia>> = repository.observarTransferenciasEmTransito()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun clearFeedback() { _feedback.value = null }
    fun setBuscaNumero(value: String) { _buscaNumero.value = value }
    fun setBuscaSerial(value: String) { _buscaSerial.value = value }
    fun setMotivo(value: String) { _motivo.value = value }
    fun setPesquisaQuery(value: String) { _pesquisaQuery.value = value }
    fun setPesquisaPorNumero(byNum: Boolean) { _pesquisaPorNumero.value = byNum }

    fun onCoordenadaDestinoCapturada(point: GeoPoint) {
        if (!GeoValidator.isValid(point.latitude, point.longitude)) {
            _feedback.value = "Coordenadas de destino inválidas."
            return
        }
        _latitudeDestino.value = point.latitude
        _longitudeDestino.value = point.longitude
        _feedback.value = "GPS destino: ${GeoValidator.formatPair(point.latitude, point.longitude)}"
    }

    fun aplicarCodigoEscaneado(codigo: String) {
        _buscaNumero.value = codigo.trim()
        buscarPatrimonio()
    }

    fun buscarPatrimonio() {
        val numero = _buscaNumero.value.trim()
        val serial = _buscaSerial.value.trim()
        if (numero.isEmpty() && serial.isEmpty()) {
            _feedback.value = "Informe o nº de patrimônio ou o nº de serial."
            return
        }
        viewModelScope.launch {
            val found = repository.buscarPatrimonioPorNumeroOuSerial(numero, serial)
            if (found == null) {
                _patrimonioEncontrado.value = null
                _feedback.value = "Patrimônio não encontrado."
            } else if (found.statusbaixa == 1) {
                _patrimonioEncontrado.value = null
                _feedback.value = "Patrimônio #${found.idpatrimonio} já está baixado e não pode ser transferido."
            } else {
                _patrimonioEncontrado.value = repository.resolverDetalhesPatrimonio(found)
            }
        }
    }

    fun onSecretariaDestinoSelected(secretaria: Secretaria) {
        _selectedSecretariaDestino.value = secretaria
        _selectedSetorDestino.value = null
        _selectedLocalDestino.value = null
        _setoresDestino.value = emptyList()
        _locaisDestino.value = emptyList()
        viewModelScope.launch {
            _setoresDestino.value = repository.listarSetoresPorSecretaria(secretaria.idsecretaria.toInt())
        }
    }

    fun onSetorDestinoSelected(setor: Setor) {
        _selectedSetorDestino.value = setor
        _selectedLocalDestino.value = null
        _locaisDestino.value = emptyList()
        viewModelScope.launch {
            _locaisDestino.value = repository.listarLocaisPorSetor(setor.idsetor.toInt())
        }
    }

    fun onLocalDestinoSelected(local: Local) {
        _selectedLocalDestino.value = local
        if (_latitudeDestino.value == null && local.latitude != null && local.longitude != null) {
            _latitudeDestino.value = local.latitude
            _longitudeDestino.value = local.longitude
        }
    }

    fun confirmarTransferencia() {
        val detalhe = _patrimonioEncontrado.value
        val setor = _selectedSetorDestino.value
        val local = _selectedLocalDestino.value
        if (detalhe == null) {
            _feedback.value = "Localize um patrimônio primeiro."
            return
        }
        if (setor == null || local == null) {
            _feedback.value = "Selecione Secretaria, Setor e Local de destino."
            return
        }
        viewModelScope.launch {
            repository.registrarTransferencia(
                patrimonio = detalhe.patrimonio,
                setorDestino = setor,
                localDestino = local,
                motivo = _motivo.value,
                latitudeDestino = _latitudeDestino.value,
                longitudeDestino = _longitudeDestino.value
            ).fold(
                onSuccess = {
                    _feedback.value = "Transferência EM TRÂNSITO registrada para o patrimônio #${detalhe.patrimonio.idpatrimonio}!"
                    limpar()
                },
                onFailure = { err ->
                    _feedback.value = err.message ?: "Falha ao registrar transferência."
                }
            )
        }
    }

    fun receberTransferencia(transferencia: Transferencia) {
        viewModelScope.launch {
            if (apiClient != null && transferencia.version > 0L) {
                runCatching {
                    apiClient.receberTransferencia(
                        bemId = transferencia.idpatrimonio,
                        transferenciaId = transferencia.idtransferencia,
                        version = transferencia.version
                    )
                }.fold(
                    onSuccess = { updated ->
                        repository.atualizarSituacaoTransferenciaLocal(
                            transferencia = transferencia,
                            novaSituacao = SituacaoTransferencia.RECEBIDA,
                            novaVersion = updated.version,
                            pendenteSync = false
                        )
                        _feedback.value = "Transferência #${transferencia.idtransferencia} RECEBIDA e sincronizada!"
                    },
                    onFailure = {
                        repository.atualizarSituacaoTransferenciaLocal(
                            transferencia = transferencia,
                            novaSituacao = SituacaoTransferencia.RECEBIDA,
                            pendenteSync = true
                        )
                        _feedback.value = "Recebimento salvo offline (pendente de transmissão)."
                    }
                )
            } else {
                repository.atualizarSituacaoTransferenciaLocal(
                    transferencia = transferencia,
                    novaSituacao = SituacaoTransferencia.RECEBIDA,
                    pendenteSync = true
                )
                _feedback.value = "Transferência #${transferencia.idtransferencia} marcada como RECEBIDA (offline)."
            }
        }
    }

    fun recusarTransferencia(transferencia: Transferencia) {
        viewModelScope.launch {
            if (apiClient != null && transferencia.version > 0L) {
                runCatching {
                    apiClient.recusarTransferencia(
                        bemId = transferencia.idpatrimonio,
                        transferenciaId = transferencia.idtransferencia,
                        version = transferencia.version
                    )
                }.fold(
                    onSuccess = { updated ->
                        repository.atualizarSituacaoTransferenciaLocal(
                            transferencia = transferencia,
                            novaSituacao = SituacaoTransferencia.RECUSADA,
                            novaVersion = updated.version,
                            pendenteSync = false
                        )
                        _feedback.value = "Transferência #${transferencia.idtransferencia} RECUSADA."
                    },
                    onFailure = {
                        repository.atualizarSituacaoTransferenciaLocal(
                            transferencia = transferencia,
                            novaSituacao = SituacaoTransferencia.RECUSADA,
                            pendenteSync = true
                        )
                        _feedback.value = "Recusa salva offline (pendente de transmissão)."
                    }
                )
            } else {
                repository.atualizarSituacaoTransferenciaLocal(
                    transferencia = transferencia,
                    novaSituacao = SituacaoTransferencia.RECUSADA,
                    pendenteSync = true
                )
                _feedback.value = "Transferência #${transferencia.idtransferencia} marcada como RECUSADA (offline)."
            }
        }
    }

    fun deletarTransferencia(transferencia: Transferencia) {
        viewModelScope.launch {
            repository.deletarTransferencia(transferencia)
            _feedback.value = "Transferência removida."
        }
    }

    fun limpar() {
        _buscaNumero.value = ""
        _buscaSerial.value = ""
        _patrimonioEncontrado.value = null
        _selectedSecretariaDestino.value = null
        _selectedSetorDestino.value = null
        _selectedLocalDestino.value = null
        _setoresDestino.value = emptyList()
        _locaisDestino.value = emptyList()
        _motivo.value = ""
        _latitudeDestino.value = null
        _longitudeDestino.value = null
    }
}
