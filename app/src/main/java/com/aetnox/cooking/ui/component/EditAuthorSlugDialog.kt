package com.aetnox.cooking.ui.component

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aetnox.cooking.data.remote.ApiException
import com.aetnox.cooking.data.remote.BackendRepository
import com.aetnox.cooking.ui.theme.AlertDialog
import com.aetnox.cooking.ui.theme.Button
import com.aetnox.cooking.ui.theme.CookinLoadingIndicator
import androidx.compose.material3.OutlinedTextField
import com.aetnox.cooking.ui.theme.TextButton
import com.aetnox.cooking.ui.util.AppLocaleManager
import kotlinx.coroutines.launch

private val SLUG_REGEX = Regex("^[a-z0-9][a-z0-9-]{2,29}$")

@Composable
fun EditAuthorSlugDialog(
    currentSlug: String,
    onDismiss: () -> Unit,
    onSlugUpdated: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var newSlug by rememberSaveable { mutableStateOf(currentSlug) }
    var isSaving by rememberSaveable { mutableStateOf(false) }
    var serverError by rememberSaveable { mutableStateOf<String?>(null) }

    val trimmedSlug = newSlug.trim().lowercase()
    val isValidFormat = SLUG_REGEX.matches(trimmedSlug)
    val isChanged = trimmedSlug != currentSlug.trim().lowercase()

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = {
            Text(
                text = AppLocaleManager.tr("Изменить имя пользователя", "Edit Username"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = AppLocaleManager.tr(
                        "Имя автора (публичный адрес /u/slug) можно менять не чаще 1 раза в 30 дней. От 3 до 30 латинских букв, цифр и дефиса.",
                        "Author username (/u/slug) can be changed once every 30 days. 3 to 30 lowercase ASCII letters, digits, and hyphens."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = newSlug,
                    onValueChange = {
                        newSlug = it.lowercase().filter { c -> c in 'a'..'z' || c in '0'..'9' || c == '-' }
                        serverError = null
                    },
                    label = { Text(AppLocaleManager.tr("Новое имя", "New username")) },
                    prefix = { Text("@") },
                    singleLine = true,
                    enabled = !isSaving,
                    isError = !isValidFormat && newSlug.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!isValidFormat && newSlug.isNotBlank()) {
                    Text(
                        text = AppLocaleManager.tr(
                            "От 3 до 30 символов: a-z, 0-9 и дефис (начинается с буквы или цифры)",
                            "3–30 characters: a-z, 0-9 and hyphens (must start with letter or digit)"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                serverError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = isValidFormat && isChanged && !isSaving,
                onClick = {
                    isSaving = true
                    serverError = null
                    scope.launch {
                        val repo = BackendRepository(context.applicationContext)
                        val res = repo.updateAuthorSlug(trimmedSlug)
                        isSaving = false
                        res.onSuccess {
                            Toast.makeText(
                                context,
                                AppLocaleManager.tr("Имя профиля успешно обновлено", "Username updated successfully"),
                                Toast.LENGTH_SHORT
                            ).show()
                            onSlugUpdated()
                            onDismiss()
                        }.onFailure { err ->
                            val apiErr = err as? ApiException
                            serverError = when (apiErr?.errorCode) {
                                "SLUG_COOLDOWN" -> AppLocaleManager.tr(
                                    "Смену имени можно выполнять не чаще 1 раза в 30 дней.",
                                    "Username can only be changed once every 30 days."
                                )
                                "SLUG_TAKEN" -> AppLocaleManager.tr(
                                    "Это имя пользователя уже занято другим автором.",
                                    "This username is already taken by another author."
                                )
                                "INVALID_SLUG" -> AppLocaleManager.tr(
                                    "Недопустимый формат имени профиля.",
                                    "Invalid username format."
                                )
                                else -> err.message ?: AppLocaleManager.tr("Ошибка при смене имени", "Error changing username")
                            }
                        }
                    }
                }
            ) {
                if (isSaving) {
                    CookinLoadingIndicator(modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(AppLocaleManager.tr("Сохранить", "Save"))
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSaving,
                onClick = onDismiss
            ) {
                Text(AppLocaleManager.tr("Отмена", "Cancel"))
            }
        }
    )
}
