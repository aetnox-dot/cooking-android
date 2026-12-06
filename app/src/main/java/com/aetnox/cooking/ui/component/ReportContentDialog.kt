package com.aetnox.cooking.ui.component

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aetnox.cooking.data.remote.BackendRepository
import com.aetnox.cooking.ui.theme.Button
import com.aetnox.cooking.ui.theme.TextButton
import com.aetnox.cooking.ui.util.AppLocaleManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportContentDialog(
    targetType: String,
    targetId: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reasons = remember(targetType) {
        buildList {
            add("spam" to AppLocaleManager.tr("Спам", "Spam"))
            add("inappropriate" to AppLocaleManager.tr("Неприемлемый контент", "Inappropriate"))
            add("copyright" to AppLocaleManager.tr("Авторские права", "Copyright"))
            add("unsafe_food" to AppLocaleManager.tr("Опасный рецепт", "Unsafe recipe"))
            if (targetType == "ai_output") {
                add("ai_harmful" to AppLocaleManager.tr("Некорректный ответ ИИ", "Harmful AI output"))
            }
            add("other" to AppLocaleManager.tr("Другое", "Other"))
        }
    }
    var selectedReason by remember { mutableStateOf(if (targetType == "ai_output") "ai_harmful" else "spam") }
    var details by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSending) onDismiss() },
        title = { Text(AppLocaleManager.tr("Пожаловаться", "Report Content")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    reasons.forEach { (code, label) ->
                        FilterChip(
                            selected = selectedReason == code,
                            onClick = { selectedReason = code },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { if (it.length <= 1000) details = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(AppLocaleManager.tr("Подробности (необязательно)", "Details (optional)")) },
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isSending && targetId.isNotBlank(),
                onClick = {
                    isSending = true
                    scope.launch {
                        val res = BackendRepository(context.applicationContext).submitReport(
                            targetType = targetType,
                            targetId = targetId,
                            reason = selectedReason,
                            details = details
                        )
                        isSending = false
                        res.onSuccess {
                            Toast.makeText(
                                context,
                                AppLocaleManager.tr("Жалоба отправлена", "Report submitted"),
                                Toast.LENGTH_SHORT
                            ).show()
                            onDismiss()
                        }.onFailure { err ->
                            Toast.makeText(
                                context,
                                err.message ?: AppLocaleManager.tr("Не удалось отправить", "Failed to submit"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            ) {
                Text(AppLocaleManager.tr("Отправить", "Submit"))
            }
        },
        dismissButton = {
            TextButton(enabled = !isSending, onClick = onDismiss) {
                Text(AppLocaleManager.tr("Отмена", "Cancel"))
            }
        }
    )
}
