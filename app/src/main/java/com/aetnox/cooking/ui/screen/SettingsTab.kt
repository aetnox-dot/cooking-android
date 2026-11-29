package com.aetnox.cooking.ui.screen

import androidx.compose.runtime.Composable
import com.aetnox.cooking.ui.viewmodel.BackupViewModel

/**
 * Единая вкладка «Настройки» — вызывает 10-секционный адаптивный экран настроек (BackupScreen).
 */
@Composable
fun SettingsTab(
    backupViewModel: BackupViewModel,
    onRestartOnboarding: (() -> Unit)? = null
) {
    BackupScreen(
        viewModel = backupViewModel,
        onNavigateBack = null,
        onRestartOnboarding = onRestartOnboarding
    )
}
