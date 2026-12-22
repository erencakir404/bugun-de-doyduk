package com.erencakir.bugundedoyduk.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.erencakir.bugundedoyduk.domain.ModerationPolicy

@Composable
fun ReportContentDialog(
    targetLabel: String,
    authorName: String,
    canBlockAuthor: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (reason: String, blockAuthor: Boolean) -> Unit
) {
    var selectedReason by remember { mutableStateOf(ModerationPolicy.REPORT_REASONS.first()) }
    var evidenceText by remember { mutableStateOf("") }
    var evidenceError by remember { mutableStateOf<String?>(null) }
    var blockAuthor by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            com.erencakir.bugundedoyduk.ui.security.SecureChildWindowEffect()
            Text(
                text = "Yemek Dışı Olumsuz Davranış Bildir",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "$targetLabel (${authorName.ifBlank { "Kullanıcı" }}) için yalnızca yemek tarifleri dışı olumsuz davranışları sebep/kanıt belirterek bildirebilirsin. En az ${ModerationPolicy.MIN_DISTINCT_REPORTERS_FOR_AUTO_BAN} farklı e-posta hesabından kanıtlı şikayet gelince hesap otomatik banlanır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ModerationPolicy.REPORT_REASONS.forEach { reason ->
                    val isSelected = selectedReason == reason
                    Surface(
                        onClick = { selectedReason = reason },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { selectedReason = reason }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = evidenceText,
                    onValueChange = {
                        evidenceText = it.take(200)
                        evidenceError = null
                    },
                    label = { Text("Kanıt / Sebep Açıklaması (zorunlu)") },
                    placeholder = { Text("Örn: Yemek tarifi dışında hakaret / reklam içeriyor...") },
                    isError = evidenceError != null,
                    supportingText = {
                        Text(
                            evidenceError
                                ?: "En az ${ModerationPolicy.MIN_REPORT_DETAIL_LENGTH} karakter yazılmalıdır (${evidenceText.trim().length}/${ModerationPolicy.MIN_REPORT_DETAIL_LENGTH}+)"
                        )
                    },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                if (canBlockAuthor) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { blockAuthor = !blockAuthor }
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = blockAuthor,
                            onCheckedChange = { blockAuthor = it }
                        )
                        Text(
                            text = "Bu kullanıcının tüm tarif ve yorumlarını benim için engelle",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val err = ModerationPolicy.validateReportEvidence(selectedReason, evidenceText)
                    if (err != null) {
                        evidenceError = err
                    } else {
                        val combined = "$selectedReason — Kanıt/Sebep: ${evidenceText.trim()}"
                        onSubmit(combined, blockAuthor)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("Kanıtlı Şikayet Et")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Vazgeç")
            }
        }
    )
}
