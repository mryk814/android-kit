package com.mryk814.androidkit.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

enum class DiagnosticsStatus {
    IDLE,
    CHECKING,
    CONNECTED,
    DISCONNECTED,
    FAILED,
}

@Immutable
data class ConnectionDiagnosticsState(
    val status: DiagnosticsStatus = DiagnosticsStatus.IDLE,
    val statusMessage: String? = null,
    val unsentCount: Int = 0,
    val failedCount: Int = 0,
)

/**
 * 設定画面向けの共通疎通・送信診断セクション。
 * 疎通確認ボタン・結果表示・未送信件数表示・ログ書き出しコールバックを 1 か所にまとめる。
 *
 * @param checkLabel 確認ボタンの文言。確認と同時に保存するアプリは「確かめて保存」のように渡す。
 */
@Composable
fun ConnectionDiagnosticsSection(
    state: ConnectionDiagnosticsState,
    onCheckConnection: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "接続と送信の状態",
    checkLabel: String = "疎通を確認",
    onResendUnsent: (() -> Unit)? = null,
    onExportLogs: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val isChecking = state.status == DiagnosticsStatus.CHECKING
    val statusText = state.statusMessage ?: when (state.status) {
        DiagnosticsStatus.IDLE -> "未確認"
        DiagnosticsStatus.CHECKING -> "確かめています"
        DiagnosticsStatus.CONNECTED -> IshouLabels.CONNECTED
        DiagnosticsStatus.DISCONNECTED -> IshouLabels.DISCONNECTED
        DiagnosticsStatus.FAILED -> IshouLabels.REJECTED
    }
    // 「つながる」は墨で書く。primary（道具の一色）はアプリによって朱で、通らない時の色と見分けがつかなくなる。
    val statusColor = when (state.status) {
        DiagnosticsStatus.CONNECTED -> scheme.onSurface
        DiagnosticsStatus.DISCONNECTED, DiagnosticsStatus.FAILED -> scheme.error
        DiagnosticsStatus.IDLE, DiagnosticsStatus.CHECKING -> scheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = scheme.surface,
        contentColor = scheme.onSurface,
        border = BorderStroke(1.dp, scheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = scheme.onSurface,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = statusColor,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                )
                Button(
                    onClick = onCheckConnection,
                    enabled = !isChecking,
                ) {
                    // 確かめている間は押せなくするだけで、文言は変えない（状態の行が「確かめています」と出す）。
                    Text(checkLabel)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val outboxSummary = buildString {
                    append("${IshouLabels.UNSENT} ${state.unsentCount}件")
                    if (state.failedCount > 0) {
                        append(" / ${IshouLabels.REJECTED} ${state.failedCount}件")
                    }
                }
                Text(
                    text = outboxSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (onResendUnsent != null && (state.unsentCount > 0 || state.failedCount > 0)) {
                    OutlinedButton(onClick = onResendUnsent) {
                        Text(IshouLabels.RESEND)
                    }
                }
            }

            if (onExportLogs != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    OutlinedButton(onClick = onExportLogs) {
                        Text("ログを書き出す")
                    }
                }
            }
        }
    }
}
