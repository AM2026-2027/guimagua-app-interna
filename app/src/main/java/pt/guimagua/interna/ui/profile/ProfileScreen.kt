package pt.guimagua.interna.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pt.guimagua.interna.R
import pt.guimagua.interna.domain.model.StaffUser
import pt.guimagua.interna.domain.model.UserRole
import pt.guimagua.interna.ui.auth.labelRes
import pt.guimagua.interna.ui.auth.messageRes
import pt.guimagua.interna.ui.components.FormErrorMessage
import pt.guimagua.interna.ui.theme.GuimaguaTheme

@Composable
fun ProfileRoute(
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.isSignedOut) {
        if (uiState.isSignedOut) onSignedOut()
    }
    ProfileScreen(uiState = uiState, onSignOut = viewModel::onSignOut, modifier = modifier)
}

/** Dados da conta autenticada e saída da sessão. */
@Composable
fun ProfileScreen(
    uiState: ProfileUiState,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.tab_profile),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        when {
            uiState.isLoading -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            uiState.failure != null -> FormErrorMessage(stringResource(uiState.failure.messageRes()))
            uiState.user != null -> ProfileDetails(uiState.user)
        }
        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.sign_out))
        }
    }
}

@Composable
private fun ProfileDetails(user: StaffUser) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text = user.name, style = MaterialTheme.typography.titleLarge)
        HorizontalDivider()
        ProfileField(label = stringResource(R.string.profile_username), value = user.username)
        ProfileField(label = stringResource(R.string.profile_role), value = stringResource(user.role.labelRes()))
    }
}

@Composable
private fun ProfileField(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileScreenPreview() {
    GuimaguaTheme {
        ProfileScreen(
            uiState = ProfileUiState(
                isLoading = false,
                user = StaffUser(
                    id = "uid",
                    email = "empresa+bruno.castro@gmail.com",
                    name = "Bruno Castro",
                    role = UserRole.TECHNICIAN,
                    username = "bruno.castro",
                    phone = "912345678",
                    specialties = emptyList(),
                    isActive = true,
                    mustChangePassword = false,
                ),
            ),
            onSignOut = {},
        )
    }
}
