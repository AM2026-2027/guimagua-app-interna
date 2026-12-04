package pt.guimagua.interna.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pt.guimagua.interna.R
import pt.guimagua.interna.domain.auth.NewPasswordError
import pt.guimagua.interna.domain.auth.PasswordRules
import pt.guimagua.interna.ui.components.FormErrorMessage
import pt.guimagua.interna.ui.components.PasswordField
import pt.guimagua.interna.ui.theme.GuimaguaTheme

@Composable
fun ChangePasswordRoute(
    onNavigate: (SessionDestination) -> Unit,
    viewModel: ChangePasswordViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.destination) {
        uiState.destination?.let { destination ->
            onNavigate(destination)
            viewModel.onNavigationHandled()
        }
    }
    ChangePasswordScreen(
        uiState = uiState,
        onNewPasswordChange = viewModel::onNewPasswordChange,
        onConfirmationChange = viewModel::onConfirmationChange,
        onTogglePasswordVisibility = viewModel::onTogglePasswordVisibility,
        onSubmit = viewModel::onSubmit,
        onSignOut = viewModel::onSignOut,
    )
}

/** Palavra-passe obrigatória no primeiro acesso ou depois de uma reposição pelo admin (D-16). */
@Composable
fun ChangePasswordScreen(
    uiState: ChangePasswordUiState,
    onNewPasswordChange: (String) -> Unit,
    onConfirmationChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSubmit: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val submit = {
        focusManager.clearFocus()
        onSubmit()
    }

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.change_password_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.change_password_intro),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(R.string.change_password_rules, PasswordRules.MIN_LENGTH),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            uiState.failure?.let { FormErrorMessage(stringResource(it.messageRes())) }

            PasswordField(
                value = uiState.newPassword,
                onValueChange = onNewPasswordChange,
                label = stringResource(R.string.change_password_new_label),
                isVisible = uiState.isPasswordVisible,
                onToggleVisibility = onTogglePasswordVisibility,
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isSubmitting,
                errorMessage = uiState.newPasswordError?.let { passwordErrorText(it) },
                imeAction = ImeAction.Next,
                onImeAction = { focusManager.moveFocus(FocusDirection.Down) },
            )
            PasswordField(
                value = uiState.confirmation,
                onValueChange = onConfirmationChange,
                label = stringResource(R.string.change_password_confirm_label),
                isVisible = uiState.isPasswordVisible,
                onToggleVisibility = onTogglePasswordVisibility,
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isSubmitting,
                errorMessage = uiState.confirmationError?.let { passwordErrorText(it) },
                imeAction = ImeAction.Done,
                onImeAction = submit,
            )

            Button(
                onClick = submit,
                enabled = !uiState.isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                if (uiState.isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(stringResource(R.string.change_password_submit))
                }
            }
            TextButton(
                onClick = onSignOut,
                enabled = !uiState.isSubmitting,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.sign_out))
            }
        }
    }
}

@Composable
private fun passwordErrorText(error: NewPasswordError): String =
    if (error == NewPasswordError.TOO_SHORT) {
        stringResource(error.messageRes(), PasswordRules.MIN_LENGTH)
    } else {
        stringResource(error.messageRes())
    }

@Preview(showBackground = true)
@Composable
private fun ChangePasswordScreenPreview() {
    GuimaguaTheme {
        ChangePasswordScreen(
            uiState = ChangePasswordUiState(error = NewPasswordError.CONFIRMATION_MISMATCH),
            onNewPasswordChange = {},
            onConfirmationChange = {},
            onTogglePasswordVisibility = {},
            onSubmit = {},
            onSignOut = {},
        )
    }
}
