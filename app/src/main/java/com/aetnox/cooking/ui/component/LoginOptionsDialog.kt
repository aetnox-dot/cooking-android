package com.aetnox.cooking.ui.component

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.aetnox.cooking.R
import com.aetnox.cooking.ui.theme.AlertDialog
import com.aetnox.cooking.ui.theme.Button
import com.aetnox.cooking.ui.theme.Checkbox
import com.aetnox.cooking.ui.theme.CookinLoadingIndicator
import com.aetnox.cooking.ui.util.AppLocaleManager

@Composable
fun LoginOptionsDialog(
    isSigningIn: Boolean,
    onDismissRequest: () -> Unit,
    onGoogleSignIn: () -> Unit
) {
    val context = LocalContext.current
    var policyAccepted by remember { mutableStateOf(false) }

    val privacyUrl = "https://cooking.aetnox.workers.dev/privacy"
    val termsUrl = "https://cooking.aetnox.workers.dev/terms"
    val isEn = AppLocaleManager.isEnglish
    val linkColor = MaterialTheme.colorScheme.primary

    val privacyLabel = AppLocaleManager.tr("Политику конфиденциальности", "Privacy Policy")
    val termsLabel = AppLocaleManager.tr("Условия использования", "Terms of Service")
    val acceptPrefix = AppLocaleManager.tr("Я принимаю ", "I agree to the ")
    val andText = AppLocaleManager.tr(" и ", " and ")

    val annotatedPolicyString = remember(isEn, linkColor) {
        buildAnnotatedString {
            append(acceptPrefix)
            pushStringAnnotation(tag = "URL", annotation = privacyUrl)
            withStyle(style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline, fontWeight = FontWeight.SemiBold)) {
                append(privacyLabel)
            }
            pop()
            append(andText)
            pushStringAnnotation(tag = "URL", annotation = termsUrl)
            withStyle(style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline, fontWeight = FontWeight.SemiBold)) {
                append(termsLabel)
            }
            pop()
            append(".")
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSigningIn) onDismissRequest() },
        title = {
            Text(
                text = AppLocaleManager.tr("Варианты входа", "Sign-in options"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Google Button
                Button(
                    onClick = onGoogleSignIn,
                    enabled = policyAccepted && !isSigningIn,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                        disabledContainerColor = Color.White.copy(alpha = 0.5f),
                        disabledContentColor = Color.Black.copy(alpha = 0.5f)
                    )
                ) {
                    if (isSigningIn) {
                        CookinLoadingIndicator(modifier = Modifier.size(20.dp), color = Color.Black)
                    } else {
                        Image(
                            painter = painterResource(R.drawable.ic_google_logo),
                            contentDescription = "Google",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(AppLocaleManager.tr("Войти через Google", "Sign in with Google"))
                    }
                }

                // Checkbox Policy
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = policyAccepted,
                        onCheckedChange = { policyAccepted = it },
                        enabled = !isSigningIn
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    ClickableText(
                        text = annotatedPolicyString,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        onClick = { offset ->
                            annotatedPolicyString.getStringAnnotations(tag = "URL", start = offset, end = offset)
                                .firstOrNull()?.let { annotation ->
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(annotation.item)))
                                    } catch (_: Exception) {
                                        Toast.makeText(
                                            context,
                                            AppLocaleManager.tr("Не удалось открыть ссылку", "Could not open link"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                        }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismissRequest,
                enabled = !isSigningIn
            ) {
                Text(AppLocaleManager.tr("Отмена", "Cancel"))
            }
        }
    )
}
