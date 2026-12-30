package br.gov.mt.saude.cuiaba.e_patrimonio.ui.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.validation.CpfCnpjValidator
import br.gov.mt.saude.cuiaba.e_patrimonio.resources.Res
import br.gov.mt.saude.cuiaba.e_patrimonio.resources.brasao_mt
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.CpfVisualTransformation
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.MtFlagAccentBar
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.ServerConfigDialog
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.theme.EPatrimonioTheme
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.theme.LocalInstitutionalPalette
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.ui.tooling.preview.Preview

@Composable
fun LoginScreen(viewModel: LoginViewModel) {
    val state by viewModel.uiState.collectAsState()
    val serverUrl by viewModel.serverUrl.collectAsState()
    var showServerDialog by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var forgotCpfDigits by remember { mutableStateOf("") }

    if (showServerDialog) {
        ServerConfigDialog(
            currentUrl = serverUrl,
            onSave = {
                viewModel.updateServerUrl(it)
                showServerDialog = false
            },
            onResetDefault = {
                viewModel.resetServerUrl()
                showServerDialog = false
            },
            onDismiss = { showServerDialog = false }
        )
    }

    if (showForgotDialog) {
        val cpfTransformation = remember { CpfVisualTransformation() }
        AlertDialog(
            onDismissRequest = {
                showForgotDialog = false
                viewModel.clearRecoveryFeedback()
            },
            title = { Text("Recuperação de Senha") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Informe seu CPF cadastrado. Se houver uma conta ativa, o servidor enviará instruções de redefinição para o e-mail institucional.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = forgotCpfDigits,
                        onValueChange = {
                            forgotCpfDigits = CpfCnpjValidator.cleanDigits(it).take(11)
                            viewModel.clearRecoveryFeedback()
                        },
                        label = { Text("CPF") },
                        placeholder = { Text("000.000.000-00") },
                        visualTransformation = cpfTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        enabled = !state.isRecoveringPassword,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!state.recoveryError.isNullOrBlank()) {
                        Text(
                            text = state.recoveryError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (!state.recoveryMessage.isNullOrBlank()) {
                        Text(
                            text = state.recoveryMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.solicitarRecuperacaoSenha(forgotCpfDigits) },
                    enabled = !state.isRecoveringPassword
                ) {
                    if (state.isRecoveringPassword) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text("Enviar Instruções")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showForgotDialog = false
                        viewModel.clearRecoveryFeedback()
                    }
                ) {
                    Text("Fechar")
                }
            }
        )
    }

    LoginScreenContent(
        state = state,
        serverUrl = serverUrl,
        onCpfChanged = viewModel::onCpfChanged,
        onSenhaChanged = viewModel::onSenhaChanged,
        onLogin = viewModel::login,
        onEntrarOffline = viewModel::entrarOffline,
        onOpenServerDialog = { showServerDialog = true },
        onOpenForgotPassword = {
            forgotCpfDigits = state.cpfDigits
            viewModel.clearRecoveryFeedback()
            showForgotDialog = true
        }
    )
}

@Composable
fun LoginScreenContent(
    state: LoginUiState,
    serverUrl: String,
    onCpfChanged: (String) -> Unit,
    onSenhaChanged: (String) -> Unit,
    onLogin: () -> Unit,
    onEntrarOffline: () -> Unit,
    onOpenServerDialog: () -> Unit,
    onOpenForgotPassword: () -> Unit = {}
) {
    var showPassword by remember { mutableStateOf(false) }
    val cpfTransformation = remember { CpfVisualTransformation() }
    val focusManager = LocalFocusManager.current
    val palette = LocalInstitutionalPalette.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.brandGradientStart, palette.brandGradientEnd)
                )
            )
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                MtFlagAccentBar()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onOpenServerDialog) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Configurar servidor",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.size(6.dp))
                            Text("Servidor API")
                        }
                    }

                    Image(
                        painter = painterResource(Res.drawable.brasao_mt),
                        contentDescription = "Brasão do Governo do Estado de Mato Grosso",
                        modifier = Modifier.size(96.dp),
                        contentScale = ContentScale.Fit
                    )

                    Text(
                        text = palette.appTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = "${palette.institutionalName}\nGestão Patrimonial Pública",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    OutlinedTextField(
                        value = state.cpfDigits,
                        onValueChange = onCpfChanged,
                        label = { Text("CPF (somente números)") },
                        placeholder = { Text("000.000.000-00") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        visualTransformation = cpfTransformation,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        singleLine = true,
                        isError = state.cpfError != null,
                        supportingText = state.cpfError?.let { { Text(it) } },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isLoading
                    )

                    OutlinedTextField(
                        value = state.senha,
                        onValueChange = onSenhaChanged,
                        label = { Text("Senha") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showPassword) "Ocultar senha" else "Mostrar senha"
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                onLogin()
                            }
                        ),
                        singleLine = true,
                        isError = state.senhaError != null,
                        supportingText = state.senhaError?.let { { Text(it) } },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isLoading
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onOpenForgotPassword,
                            enabled = !state.isLoading
                        ) {
                            Text("Esqueci minha senha")
                        }
                    }

                    if (state.errorMessage != null) {
                        Text(
                            text = state.errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (state.infoMessage != null) {
                        Text(
                            text = state.infoMessage,
                            color = MaterialTheme.colorScheme.secondary,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = onLogin,
                        enabled = !state.isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text("ENTRAR", fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = onEntrarOffline,
                        enabled = !state.isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudOff,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(8.dp))
                        Text("Continuar em Modo Offline")
                    }

                    Text(
                        text = "API: $serverUrl",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun LoginScreenPreview() {
    EPatrimonioTheme {
        LoginScreenContent(
            state = LoginUiState(cpfDigits = "12345678901"),
            serverUrl = "http://10.0.2.2:8080/api/v1/",
            onCpfChanged = {},
            onSenhaChanged = {},
            onLogin = {},
            onEntrarOffline = {},
            onOpenServerDialog = {},
            onOpenForgotPassword = {}
        )
    }
}
