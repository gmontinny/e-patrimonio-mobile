package br.gov.mt.saude.cuiaba.e_patrimonio.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Classificação de largura Material 3 para layouts adaptativos (Smartphone, Tablet Retrato, Tablet Paisagem).
 */
enum class AdaptiveWindowSizeClass {
    COMPACT,   // < 600dp (Smartphones)
    MEDIUM,    // 600dp..839dp (Tablets retrato / Foldables)
    EXPANDED   // >= 840dp (Tablets paisagem / Desktop)
}

fun calculateWindowSizeClass(maxWidth: Dp): AdaptiveWindowSizeClass = when {
    maxWidth < 600.dp -> AdaptiveWindowSizeClass.COMPACT
    maxWidth < 840.dp -> AdaptiveWindowSizeClass.MEDIUM
    else -> AdaptiveWindowSizeClass.EXPANDED
}

/**
 * Layout Master-Detail adaptativo:
 * - Em telas Expanded (>= 840dp): exibe painel esquerdo (lista/pesquisa) e painel direito (formulário/detalhe) lado a lado.
 * - Em telas Compact/Medium: exibe conforme o controle de alternância fornecido pelo chamador.
 */
@Composable
fun MasterDetailLayout(
    showDetailOnCompact: Boolean,
    masterPane: @Composable () -> Unit,
    detailPane: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    masterWeight: Float = 0.42f,
    detailWeight: Float = 0.58f
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val windowClass = calculateWindowSizeClass(maxWidth)
        if (windowClass == AdaptiveWindowSizeClass.EXPANDED) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(masterWeight)
                        .fillMaxHeight()
                ) {
                    masterPane()
                }
                VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                Box(
                    modifier = Modifier
                        .weight(detailWeight)
                        .fillMaxHeight()
                ) {
                    detailPane()
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                if (showDetailOnCompact) {
                    detailPane()
                } else {
                    masterPane()
                }
            }
        }
    }
}

/**
 * Barra discreta de status de conectividade e pendências offline-first.
 */
@Composable
fun ConnectivitySyncBanner(
    isOnline: Boolean,
    pendingCount: Int,
    conflictCount: Int = 0,
    onOpenSyncCenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isOnline && pendingCount == 0 && conflictCount == 0) return

    val (containerColor, contentColor, icon, text) = when {
        conflictCount > 0 -> Quadruple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            Icons.Default.Warning,
            "$conflictCount conflito(s) de sincronização precisam de revisão"
        )
        !isOnline && pendingCount > 0 -> Quadruple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            Icons.Default.CloudOff,
            "Modo Offline • $pendingCount pendência(s) aguardando envio"
        )
        !isOnline -> Quadruple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Default.CloudOff,
            "Modo Offline ativo — alterações serão salvas localmente"
        )
        pendingCount > 0 -> Quadruple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            Icons.Default.CloudUpload,
            "$pendingCount registro(s) pendente(s) para transmissão ao servidor"
        )
        else -> Quadruple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Default.CloudDone,
            "Sincronizado"
        )
    }

    Surface(
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium
                )
            }
            TextButton(onClick = onOpenSyncCenter) {
                Text(
                    text = "Ver fila",
                    color = contentColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
