package com.aetnox.cooking.ui.component

import android.os.Build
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
import com.aetnox.cooking.BuildConfig
import com.aetnox.cooking.data.remote.BackendRepository
import com.aetnox.cooking.ui.theme.Button
import com.aetnox.cooking.ui.theme.TextButton
import com.aetnox.cooking.ui.util.AppLocaleManager
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.Locale

private val CONTENT_TARGET_TYPES = setOf("recipe", "collection", "author")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportContentDialog(
    targetType: String,
    targetId: String? = null,
    reportContext: JsonObject? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isContentTarget = targetType in CONTENT_TARGET_TYPES

    val reasons = remember(targetType) {
        if (isContentTarget) {
            listOf(
                "spam" to AppLocaleManager.tr("Спам", "Spam"),
                "inappropriate" to AppLocaleManager.tr("Неприемлемый контент", "Inappropriate"),
                "copyright" to AppLocaleManager.tr("Авторские права", "Copyright"),
                "unsafe_food" to AppLocaleManager.tr("Опасный рецепт", "Unsafe recipe"),
                "misleading" to AppLocaleManager.tr("Вводящая в заблуждение", "Misleading"),
                "harassment" to AppLocaleManager.tr("Оскорбления", "Harassment"),
                "privacy" to AppLocaleManager.tr("Приватность", "Privacy"),
                "other" to AppLocaleManager.tr("Другое", "Other")
            )
        } else {
            listOf(
                "ai_hallucination" to AppLocaleManager.tr("Выдумка ИИ", "AI hallucination"),
                "ai_harmful" to AppLocaleManager.tr("Опасный ответ ИИ", "Harmful AI output"),
                "ai_broken" to AppLocaleManager.tr("ИИ не сработал", "Broken AI / error"),
                "ai_bad_format" to AppLocaleManager.tr("Сломанный формат", "Bad format"),
                "translation_error" to AppLocaleManager.tr("Ошибка перевода", "Translation error"),
                "bug" to AppLocaleManager.tr("Ошибка приложения", "App bug"),
                "other" to AppLocaleManager.tr("Другое", "Other")
            )
        }
    }

    val defaultReason = remember(targetType) {
        when (targetType) {
            "translation" -> "translation_error"
            "app_bug" -> "bug"
            "ai_output", "ai_search", "ai_assistant", "ai_parse" -> "ai_hallucination"
            "other" -> "other"
            else -> "spam"
        }
    }

    val dialogTitle = remember(targetType) {
        when (targetType) {
            "ai_output", "ai_search", "ai_assistant", "ai_parse" ->
                AppLocaleManager.tr("Пожаловаться на ИИ", "Report AI")
            "translation" ->
                AppLocaleManager.tr("Ошибка перевода", "Report Translation")
            "app_bug" ->
                AppLocaleManager.tr("Сообщить об ошибке", "Report Bug")
            else ->
                AppLocaleManager.tr("Пожаловаться", "Report Content")
        }
    }

    var selectedReason by remember(targetType) { mutableStateOf(defaultReason) }
    var details by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSending) onDismiss() },
        title = { Text(dialogTitle) },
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
                    onValueChange = { if (it.length <= 2000) details = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(AppLocaleManager.tr("Подробности (необязательно)", "Details (optional)")) },
                    supportingText = if (details.length > 1500) {
                        { Text("${details.length}/2000", style = MaterialTheme.typography.labelSmall) }
                    } else null,
                    maxLines = 4
                )
                if (reportContext != null && !isContentTarget) {
                    Text(
                        text = AppLocaleManager.tr(
                            "К жалобе автоматически прикрепится контекст (диалог/рецепт и версия приложения).",
                            "Context (dialog/recipe and app version) will be attached to the report."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSending && (!isContentTarget || !targetId.isNullOrBlank()),
                onClick = {
                    isSending = true
                    scope.launch {
                        val enrichedContext = enrichReportContext(reportContext)
                        val res = BackendRepository(context.applicationContext).submitReport(
                            targetType = targetType,
                            targetId = targetId,
                            reason = selectedReason,
                            details = details,
                            context = enrichedContext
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

private fun enrichReportContext(base: JsonObject?): JsonObject {
    val deviceInfo = "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})"
    val localeCode = Locale.getDefault().toLanguageTag()

    val full = buildJsonObject {
        base?.forEach { (k, v) -> put(k, v) }
        if (base == null || "app_version" !in base) {
            put("app_version", BuildConfig.VERSION_NAME)
        }
        if (base == null || "device_info" !in base) {
            put("device_info", deviceInfo)
        }
        if (base == null || "locale" !in base) {
            put("locale", localeCode)
        }
    }

    // Лимит сериализованного JSON на сервере — 16 КБ
    if (full.toString().toByteArray(Charsets.UTF_8).size <= 16_000) {
        return full
    }
    return buildJsonObject {
        base?.get("ai_feature")?.let { put("ai_feature", it) }
        base?.get("ai_error")?.let { put("ai_error", it) }
        base?.get("author_slug")?.let { put("author_slug", it) }
        base?.get("recipe")?.let { put("recipe", it) }
        put("app_version", BuildConfig.VERSION_NAME)
        put("device_info", deviceInfo)
        put("locale", localeCode)
    }
}
