package br.gov.mt.saude.cuiaba.e_patrimonio.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.AuthRepository
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.ServerConfigRepository
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.validation.CpfCnpjValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val cpfDigits: String = "",
    val senha: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val cpfError: String? = null,
    val senhaError: String? = null,
    val isRecoveringPassword: Boolean = false,
    val recoveryMessage: String? = null,
    val recoveryError: String? = null
)

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val serverConfigRepository: ServerConfigRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    val serverUrl: StateFlow<String> = serverConfigRepository.baseUrl

    fun onCpfChanged(raw: String) {
        val digits = CpfCnpjValidator.cleanDigits(raw).take(11)
        _uiState.update { it.copy(cpfDigits = digits, cpfError = null, errorMessage = null) }
    }

    fun onSenhaChanged(value: String) {
        _uiState.update { it.copy(senha = value, senhaError = null, errorMessage = null) }
    }

    fun updateServerUrl(url: String) {
        serverConfigRepository.updateBaseUrl(url).onFailure { err ->
            _uiState.update { it.copy(errorMessage = err.message) }
        }
    }

    fun resetServerUrl() {
        serverConfigRepository.resetToDefault()
    }

    fun clearRecoveryFeedback() {
        _uiState.update { it.copy(recoveryMessage = null, recoveryError = null) }
    }

    fun solicitarRecuperacaoSenha(cpfRaw: String) {
        val digits = CpfCnpjValidator.cleanDigits(cpfRaw)
        if (!CpfCnpjValidator.isValidCpf(digits)) {
            _uiState.update { it.copy(recoveryError = "Informe um CPF válido (11 dígitos).", recoveryMessage = null) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isRecoveringPassword = true, recoveryError = null, recoveryMessage = null) }
            authRepository.solicitarRecuperacaoSenha(digits).fold(
                onSuccess = { msg ->
                    _uiState.update {
                        it.copy(
                            isRecoveringPassword = false,
                            recoveryMessage = msg,
                            infoMessage = msg
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isRecoveringPassword = false,
                            recoveryError = err.message ?: "Não foi possível solicitar recuperação de senha."
                        )
                    }
                }
            )
        }
    }

    fun login() {
        val state = _uiState.value
        val cpfDigits = state.cpfDigits
        val senha = state.senha

        var cpfErr: String? = null
        var senhaErr: String? = null

        if (cpfDigits.isEmpty()) {
            cpfErr = "Informe o CPF."
        } else if (!CpfCnpjValidator.isValidCpf(cpfDigits)) {
            cpfErr = "CPF inválido."
        }

        if (senha.isBlank()) {
            senhaErr = "Informe a senha."
        }

        if (cpfErr != null || senhaErr != null) {
            _uiState.update { it.copy(cpfError = cpfErr, senhaError = senhaErr) }
            return
        }

        val cpfFormatado = CpfCnpjValidator.formatCpf(cpfDigits)
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val result = authRepository.autenticar(cpfFormatado, senha)
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isLoading = false) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message
                                ?: "Erro ao conectar no servidor. Verifique a URL da API ou use o modo offline."
                        )
                    }
                }
            )
        }
    }

    fun entrarOffline() {
        val cpfDigits = _uiState.value.cpfDigits
        val cpfFormatado = if (cpfDigits.length == 11) {
            CpfCnpjValidator.formatCpf(cpfDigits)
        } else {
            "000.000.000-00"
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.entrarModoOffline(cpfFormatado)
            _uiState.update { it.copy(isLoading = false) }
        }
    }
}
