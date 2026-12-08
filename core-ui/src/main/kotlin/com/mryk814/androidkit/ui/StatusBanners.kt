package com.mryk814.androidkit.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * サーバーへ届かない状態を知らせるバナー。
 * `MaterialTheme.colorScheme` ベースで描画するため、暗室ダークテーマ等でも破綻しない。
 */
@Composable
fun OfflineStatusBanner(
    modifier: Modifier = Modifier,
    message: String = IshouLabels.DISCONNECTED,
    detail: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = scheme.surfaceVariant,
        contentColor = scheme.onSurfaceVariant,
        border = BorderStroke(1.dp, scheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onSurface,
            )
            if (!detail.isNullOrBlank()) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Outbox に残っている未送信・受け取られなかった件数と「送り直す」ボタンを示すバナー。
 */
@Composable
fun UnsentOutboxBanner(
    unsentCount: Int,
    onResendClick: () -> Unit,
    modifier: Modifier = Modifier,
    failedCount: Int = 0,
    isSending: Boolean = false,
) {
    if (unsentCount <= 0 && failedCount <= 0) return

    val scheme = MaterialTheme.colorScheme
    val hasFailed = failedCount > 0
    val containerColor = if (hasFailed) scheme.errorContainer else scheme.surfaceVariant
    val contentColor = if (hasFailed) scheme.onErrorContainer else scheme.onSurface
    val borderColor = if (hasFailed) scheme.error.copy(alpha = 0.45f) else scheme.outlineVariant

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (unsentCount > 0) {
                    Text(
                        text = "${IshouLabels.UNSENT} ${unsentCount}件",
                        style = MaterialTheme.typography.labelLarge,
                        color = contentColor,
                    )
                }
                if (failedCount > 0) {
                    Text(
                        text = "${IshouLabels.REJECTED} ${failedCount}件",
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor,
                    )
                }
            }
            OutlinedButton(
                onClick = onResendClick,
                enabled = !isSending,
            ) {
                Text(if (isSending) "送っています" else IshouLabels.RESEND)
            }
        }
    }
}
