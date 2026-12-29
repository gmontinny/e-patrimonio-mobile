package br.gov.mt.saude.cuiaba.e_patrimonio.ui.baixa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Baixa
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.PatrimonioDetalhado
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.PatrimonioRepository
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.ModalidadeBaixa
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
class BaixaViewModel(
    private val repository: PatrimonioRepository
) : ViewModel() {

    private val _buscaNumero = MutableStateFlow("")
    val buscaNumero: StateFlow<String> = _buscaNumero.asStateFlow()

    private val _buscaSerial = MutableStateFlow("")
    val buscaSerial: StateFlow<String> = _buscaSerial.asStateFlow()

    private val _patrimonioEncontrado = MutableStateFlow<PatrimonioDetalhado?>(null)
    val patrimonioEncontrado: StateFlow<PatrimonioDetalhado?> = _patrimonioEncontrado.asStateFlow()

    private val _modalidade = MutableStateFlow(ModalidadeBaixa.INUTILIZACAO)
    val modalidade: StateFlow<ModalidadeBaixa> = _modalidade.asStateFlow()

    private val _processoAdministrativo = MutableStateFlow("")
    val processoAdministrativo: StateFlow<String> = _processoAdministrativo.asStateFlow()

    private val _laudoAta = MutableStateFlow("")
    val laudoAta: StateFlow<String> = _laudoAta.asStateFlow()

    private val _valorContabilInput = MutableStateFlow("")
    val valorContabilInput: StateFlow<String> = _valorContabilInput.asStateFlow()

    private val _pesquisaQuery = MutableStateFlow("")
    val pesquisaQuery: StateFlow<String> = _pesquisaQuery.asStateFlow()

    private val _pesquisaPorNumero = MutableStateFlow(true)
    val pesquisaPorNumero: StateFlow<Boolean> = _pesquisaPorNumero.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    val baixas: StateFlow<List<Baixa>> = combine(_pesquisaQuery, _pesquisaPorNumero) { q, byNum ->
        q to byNum
    }.flatMapLatest { (q, byNum) ->
        repository.pesquisarBaixas(q, byNum)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun clearFeedback() { _feedback.value = null }
    fun setBuscaNumero(value: String) { _buscaNumero.value = value }
    fun setBuscaSerial(value: String) { _buscaSerial.value = value }
    fun setModalidade(value: ModalidadeBaixa) { _modalidade.value = value }
    fun setProcessoAdministrativo(value: String) { _processoAdministrativo.value = value }
    fun setLaudoAta(value: String) { _laudoAta.value = value }
    fun setValorContabilInput(value: String) { _valorContabilInput.value = value }
    fun setPesquisaQuery(value: String) { _pesquisaQuery.value = value }
    fun setPesquisaPorNumero(byNum: Boolean) { _pesquisaPorNumero.value = byNum }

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
            if (repository.possuiBaixa(numero, serial)) {
                _patrimonioEncontrado.value = null
                _feedback.value = "Este patrimônio já possui baixa registrada!"
                return@launch
            }
            val found = repository.buscarPatrimonioPorNumeroOuSerial(numero, serial)
            if (found == null) {
                _patrimonioEncontrado.value = null
                _feedback.value = "Patrimônio não encontrado."
            } else {
                _patrimonioEncontrado.value = repository.resolverDetalhesPatrimonio(found)
            }
        }
    }

    fun confirmarBaixa() {
        val detalhe = _patrimonioEncontrado.value ?: return
        val processo = _processoAdministrativo.value.trim()
        if (processo.isEmpty()) {
            _feedback.value = "Informe o número do Processo Administrativo para formalizar a baixa."
            return
        }
        val valorContabil = _valorContabilInput.value
            .trim()
            .replace(",", ".")
            .takeIf { it.isNotEmpty() }
            ?.toDoubleOrNull()

        viewModelScope.launch {
            repository.registrarBaixa(
                patrimonio = detalhe.patrimonio,
                modalidade = _modalidade.value,
                processoAdministrativo = processo,
                laudoAta = _laudoAta.value,
                valorContabilBaixado = valorContabil
            ).fold(
                onSuccess = {
                    _feedback.value = "Baixa formalizada (${_modalidade.value.label}) registrada para o patrimônio #${detalhe.patrimonio.idpatrimonio}!"
                    limpar()
                },
                onFailure = { err ->
                    _feedback.value = err.message ?: "Falha ao registrar baixa."
                }
            )
        }
    }

    fun deletarBaixa(baixa: Baixa) {
        viewModelScope.launch {
            repository.deletarBaixa(baixa)
            _feedback.value = "Baixa removida e status do patrimônio revertido."
        }
    }

    fun limpar() {
        _buscaNumero.value = ""
        _buscaSerial.value = ""
        _patrimonioEncontrado.value = null
        _modalidade.value = ModalidadeBaixa.INUTILIZACAO
        _processoAdministrativo.value = ""
        _laudoAta.value = ""
        _valorContabilInput.value = ""
    }
}
