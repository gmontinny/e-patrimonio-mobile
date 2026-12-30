package br.gov.mt.saude.cuiaba.e_patrimonio.ui.sync

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.SyncQueueItem
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.SyncRepository
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.PendingSyncSummary
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.EmptyListState
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.StatusBadge
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.theme.EPatrimonioTheme
import org.jetbrains.compose.ui.tooling.preview.Preview

@Composable
fun SyncCenterScreen(
    viewModel: SyncCenterViewModel,
    serverUrl: String,
    tilesUrl: String,
    isOnline: Boolean,
    onSincronizarClick: () -> Unit,
    onTransmitirClick: () -> Unit,
    onConfigurarServidorClick: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val summary by viewModel.pendingSummary.collectAsState()
    val queue by viewModel.queueItems.collectAsState()

    SyncCenterContent(
        summary = summary,
        queue = queue,
        serverUrl = serverUrl,
        tilesUrl = tilesUrl,
        isOnline = isOnline,
        onSincronizarClick = onSincronizarClick,
        onTransmitirClick = onTransmitirClick,
        onConfigurarServidorClick = onConfigurarServidorClick,
        onLimparConcluidos = { viewModel.limparConcluidos(onShowMessage) },
        onAceitarServidor = { viewModel.aceitarVersaoServidor(it, onShowMessage) },
        onDescartarItem = { viewModel.descartarRegistroFila(it, onShowMessage) }
    )
}

@Composable
fun SyncCenterContent(
    summary: PendingSyncSummary,
    queue: List<SyncQueueItem>,
    serverUrl: String,
    tilesUrl: String,
    isOnline: Boolean,
    onSincronizarClick: () -> Unit,
    onTransmitirClick: () -> Unit,
    onConfigurarServidorClick: () -> Unit,
    onLimparConcluidos: () -> Unit,
    onAceitarServidor: (SyncQueueItem) -> Unit,
    onDescartarItem: (SyncQueueItem) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Central de Sincronização Offline-First",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        StatusBadge(
                            text = if (isOnline) "Online" else "Offline",
                            containerColor = if (isOnline) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.errorContainer,
                            contentColor = if (isOnline) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onErrorContainer
                        )
                    }

                    Text(
                        text = "API v1: $serverUrl\nTiles MT: $tilesUrl",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryPill(
                            label = "Pendentes",
                            value = summary.total.toString(),
                            highlight = summary.total > 0,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryPill(
                            label = "Conflitos 409",
                            value = summary.conflitos.toString(),
                            isError = summary.conflitos > 0,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryPill(
                            label = "Erros",
                            value = summary.erros.toString(),
                            isError = summary.erros > 0,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = "Detalhe local: Patrimônios (${summary.patrimonios}) • Mídias Silo (${summary.midias}) • Imóveis (${summary.imoveis}) • " +
                            "Transferências (${summary.transferencias}) • Baixas (${summary.baixas}) • Termos (${summary.termos}) • " +
                            "Inventários (${summary.inventarios + summary.inventarioItens}) • " +
                            "Catálogo (${summary.grupos + summary.subGrupos + summary.materiais + summary.marcas + summary.modelos})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onTransmitirClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Transmitir Agora")
                        }
                        OutlinedButton(
                            onClick = onSincronizarClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Baixar Servidor")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = onConfigurarServidorClick) {
                            Text("Configurar URLs")
                        }
                        TextButton(onClick = onLimparConcluidos) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Limpar Concluídos")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Histórico e Ocorrências da Fila Outbox (${queue.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (queue.isEmpty()) {
            item {
                EmptyListState("Nenhuma ocorrência registrada na fila de sincronização.")
            }
        } else {
            items(queue, key = { it.id }) { item ->
                SyncQueueItemCard(
                    item = item,
                    onAceitarServidor = { onAceitarServidor(item) },
                    onDescartar = { onDescartarItem(item) }
                )
            }
        }
    }
}

@Composable
private fun SummaryPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    isError: Boolean = false
) {
    val container = when {
        isError -> MaterialTheme.colorScheme.errorContainer
        highlight -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val content = when {
        isError -> MaterialTheme.colorScheme.onErrorContainer
        highlight -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.primary
    }
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = container)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = content)
            Text(label, style = MaterialTheme.typography.labelSmall, color = content)
        }
    }
}

@Composable
private fun SyncQueueItemCard(
    item: SyncQueueItem,
    onAceitarServidor: () -> Unit,
    onDescartar: () -> Unit
) {
    val isConflict = item.status == SyncRepository.STATUS_CONFLICT
    val isError = item.status == SyncRepository.STATUS_ERROR
    val isDone = item.status == SyncRepository.STATUS_DONE

    val icon = when {
        isConflict -> Icons.Default.Warning
        isError -> Icons.Default.Error
        else -> Icons.Default.CheckCircle
    }
    val badgeBg = when {
        isConflict -> MaterialTheme.colorScheme.tertiaryContainer
        isError -> MaterialTheme.colorScheme.errorContainer
        isDone -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val badgeFg = when {
        isConflict -> MaterialTheme.colorScheme.onTertiaryContainer
        isError -> MaterialTheme.colorScheme.onErrorContainer
        isDone -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(icon, contentDescription = null, tint = badgeFg, modifier = Modifier.size(20.dp))
                    Text(
                        text = "${item.entityType} #${item.entityId}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                StatusBadge(
                    text = buildString {
                        append(item.status)
                        if (item.httpStatus != null) append(" (${item.httpStatus})")
                    },
                    containerColor = badgeBg,
                    contentColor = badgeFg
                )
            }

            Text(
                text = buildString {
                    append("Operação: ${item.operation} • Versão local: v${item.version}")
                    if (!item.correlationId.isNullOrBlank()) {
                        append("\nX-Correlation-Id: ${item.correlationId}")
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!item.errorMessage.isNullOrBlank()) {
                Text(
                    text = item.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (isConflict || isError) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (isConflict && (item.entityType == SyncRepository.ENTITY_PATRIMONIO || item.entityType == SyncRepository.ENTITY_IMOVEL)) {
                        TextButton(onClick = onAceitarServidor) {
                            Text("Aceitar versão do servidor", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    TextButton(onClick = onDescartar) {
                        Text("Dispensar")
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun SyncCenterScreenPreview() {
    EPatrimonioTheme {
        Surface {
            SyncCenterContent(
                summary = PendingSyncSummary(
                    patrimonios = 3,
                    transferencias = 1,
                    baixas = 1,
                    inventarioItens = 5,
                    conflitos = 1,
                    erros = 1
                ),
                queue = listOf(
                    SyncQueueItem(
                        id = 1,
                        entityType = SyncRepository.ENTITY_PATRIMONIO,
                        entityId = "102030",
                        operation = "UPDATE",
                        version = 2,
                        status = SyncRepository.STATUS_CONFLICT,
                        httpStatus = 409,
                        errorMessage = "Versão desatualizada no servidor (optimistic lock)."
                    ),
                    SyncQueueItem(
                        id = 2,
                        entityType = SyncRepository.ENTITY_TRANSFERENCIA,
                        entityId = "45",
                        operation = "CREATE",
                        version = 1,
                        status = SyncRepository.STATUS_ERROR,
                        httpStatus = 422,
                        errorMessage = "Setor de destino inválido para a unidade gestora."
                    ),
                    SyncQueueItem(
                        id = 3,
                        entityType = SyncRepository.ENTITY_BAIXA,
                        entityId = "12",
                        operation = "CREATE",
                        version = 1,
                        status = SyncRepository.STATUS_DONE,
                        httpStatus = 200
                    )
                ),
                serverUrl = "http://10.0.2.2:8080/api/v1/",
                tilesUrl = "http://10.0.2.2:3000",
                isOnline = true,
                onSincronizarClick = {},
                onTransmitirClick = {},
                onConfigurarServidorClick = {},
                onLimparConcluidos = {},
                onAceitarServidor = {},
                onDescartarItem = {}
            )
        }
    }
}
