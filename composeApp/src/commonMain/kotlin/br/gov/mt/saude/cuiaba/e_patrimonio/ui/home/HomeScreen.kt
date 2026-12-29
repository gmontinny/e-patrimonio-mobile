package br.gov.mt.saude.cuiaba.e_patrimonio.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.DashboardStats
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.PendingSyncSummary
import br.gov.mt.saude.cuiaba.e_patrimonio.resources.Res
import br.gov.mt.saude.cuiaba.e_patrimonio.resources.brasao_mt
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.MtFlagAccentBar
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.theme.EPatrimonioTheme
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.theme.LocalInstitutionalPalette
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.ui.tooling.preview.Preview

@Composable
fun HomeScreen(
    userName: String,
    userRole: String = "",
    stats: DashboardStats,
    serverUrl: String,
    onSincronizarClick: () -> Unit,
    onTransmitirClick: () -> Unit,
    onNovoPatrimonioClick: () -> Unit,
    onLerCodigoClick: () -> Unit,
    onInventarioClick: () -> Unit = {},
    onSyncCenterClick: () -> Unit = {}
) {
    val palette = LocalInstitutionalPalette.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 760.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Cabeçalho Institucional MT
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    MtFlagAccentBar(height = 4.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Image(
                            painter = painterResource(Res.drawable.brasao_mt),
                            contentDescription = "Brasão do Governo de Mato Grosso",
                            modifier = Modifier.size(64.dp),
                            contentScale = ContentScale.Fit
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = palette.institutionalName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Bem-vindo(a), $userName",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = buildString {
                                    append("Gestão patrimonial offline-first com sincronização API v1")
                                    if (userRole.isNotBlank()) append(" • Perfil: $userRole")
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // Indicadores principais (grade adaptativa)
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard("Patrimônios", stats.totalPatrimonios.toString(), Modifier.weight(1f))
                    StatCard(
                        title = "Pendências Sync",
                        value = stats.pendingSummary.total.toString(),
                        highlight = stats.pendingSummary.total > 0,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard("Baixas", stats.totalBaixas.toString(), Modifier.weight(1f))
                    StatCard("Transferências", stats.totalTransferencias.toString(), Modifier.weight(1f))
                    StatCard("Grupos", stats.totalGrupos.toString(), Modifier.weight(1f))
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard("Patrimônios", stats.totalPatrimonios.toString(), Modifier.weight(1f))
                    StatCard(
                        title = "Pendências Sync",
                        value = stats.pendingSummary.total.toString(),
                        highlight = stats.pendingSummary.total > 0,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard("Baixas", stats.totalBaixas.toString(), Modifier.weight(1f))
                    StatCard("Transferências", stats.totalTransferencias.toString(), Modifier.weight(1f))
                    StatCard("Grupos", stats.totalGrupos.toString(), Modifier.weight(1f))
                }
            }

            // Cards operacionais lado a lado em tablet
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    QuickActionsCard(
                        onNovoPatrimonioClick = onNovoPatrimonioClick,
                        onLerCodigoClick = onLerCodigoClick,
                        onInventarioClick = onInventarioClick,
                        modifier = Modifier.weight(1f)
                    )
                    SyncStatusCard(
                        serverUrl = serverUrl,
                        stats = stats,
                        onSincronizarClick = onSincronizarClick,
                        onTransmitirClick = onTransmitirClick,
                        onSyncCenterClick = onSyncCenterClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                QuickActionsCard(
                    onNovoPatrimonioClick = onNovoPatrimonioClick,
                    onLerCodigoClick = onLerCodigoClick,
                    onInventarioClick = onInventarioClick,
                    modifier = Modifier.fillMaxWidth()
                )
                SyncStatusCard(
                    serverUrl = serverUrl,
                    stats = stats,
                    onSincronizarClick = onSincronizarClick,
                    onTransmitirClick = onTransmitirClick,
                    onSyncCenterClick = onSyncCenterClick,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun QuickActionsCard(
    onNovoPatrimonioClick: () -> Unit,
    onLerCodigoClick: () -> Unit,
    onInventarioClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Ações Rápidas de Campo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onNovoPatrimonioClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Patrimônio")
                }
                OutlinedButton(
                    onClick = onLerCodigoClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Ler Código")
                }
            }

            OutlinedButton(
                onClick = onInventarioClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("Coletor de Inventário Físico")
            }
        }
    }
}

@Composable
private fun SyncStatusCard(
    serverUrl: String,
    stats: DashboardStats,
    onSincronizarClick: () -> Unit,
    onTransmitirClick: () -> Unit,
    onSyncCenterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Sincronização com o Servidor",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Servidor API v1: $serverUrl",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (stats.pendingSummary.total > 0) {
                val p = stats.pendingSummary
                Text(
                    text = "Pendências locais para envio: ${p.total} " +
                        "(Patrimônios: ${p.patrimonios}, Baixas: ${p.baixas}, Transferências: ${p.transferencias}, " +
                        "Cadastros auxiliares: ${p.grupos + p.subGrupos + p.materiais + p.marcas + p.modelos})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSincronizarClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Sincronizar")
                }
                OutlinedButton(
                    onClick = onTransmitirClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Transmitir")
                }
            }

            OutlinedButton(
                onClick = onSyncCenterClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("Central de Sincronização e Pendências")
            }
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlight) MaterialTheme.colorScheme.tertiaryContainer
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = if (highlight) MaterialTheme.colorScheme.onTertiaryContainer
                else MaterialTheme.colorScheme.primary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = if (highlight) MaterialTheme.colorScheme.onTertiaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview
@Composable
private fun HomeScreenPreview() {
    EPatrimonioTheme {
        HomeScreen(
            userName = "Maria Silva",
            userRole = "GESTOR_PATRIMONIO",
            stats = DashboardStats(
                totalPatrimonios = 148,
                totalBaixas = 12,
                totalTransferencias = 9,
                totalGrupos = 18,
                pendingSummary = PendingSyncSummary(patrimonios = 3, baixas = 1)
            ),
            serverUrl = "http://10.0.2.2:8080/api/v1/",
            onSincronizarClick = {},
            onTransmitirClick = {},
            onNovoPatrimonioClick = {},
            onLerCodigoClick = {}
        )
    }
}
