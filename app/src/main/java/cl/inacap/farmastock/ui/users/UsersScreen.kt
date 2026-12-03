package cl.inacap.farmastock.ui.users

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.farmastock.R
import cl.inacap.farmastock.domain.model.Role
import cl.inacap.farmastock.domain.model.User
import cl.inacap.farmastock.domain.model.UserActionResult
import cl.inacap.farmastock.ui.components.FarmaTopBar
import cl.inacap.farmastock.ui.home.labelRes

@StringRes
private fun UserActionResult.messageRes(): Int = when (this) {
    UserActionResult.SUCCESS -> R.string.users_created
    UserActionResult.INVALID_INPUT -> R.string.err_users_invalid
    UserActionResult.EMAIL_TAKEN -> R.string.err_users_email_taken
    UserActionResult.CANNOT_DISABLE_SELF -> R.string.err_users_self
    UserActionResult.NO_CONNECTION -> R.string.err_users_connection
    UserActionResult.FORBIDDEN -> R.string.err_users_forbidden
    UserActionResult.UNKNOWN -> R.string.err_users_unknown
}

@Composable
fun UsersRoute(onBack: () -> Unit, viewModel: UsersViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    UsersScreen(
        state = state,
        onBack = onBack,
        onNewUser = viewModel::onNewUser,
        onCancelForm = viewModel::onCancelForm,
        onNameChange = viewModel::onNameChange,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onRoleChange = viewModel::onRoleChange,
        onCreate = viewModel::onCreate,
        onToggleActive = viewModel::onToggleActive
    )
}

@Composable
fun UsersScreen(
    state: UsersUiState,
    onBack: () -> Unit,
    onNewUser: () -> Unit,
    onCancelForm: () -> Unit,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onRoleChange: (Role) -> Unit,
    onCreate: () -> Unit,
    onToggleActive: (User) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { FarmaTopBar(title = stringResource(R.string.users_title), onBack = onBack) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewUser,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.users_new)) }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.justCreated) {
                item { Text(stringResource(R.string.users_created), color = MaterialTheme.colorScheme.primary) }
            }
            state.actionError?.let { error ->
                item { Text(stringResource(error.messageRes()), color = MaterialTheme.colorScheme.error) }
            }
            items(state.users, key = { it.id }) { user ->
                val isSelf = user.id == state.currentUserId
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (user.active) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                user.name + if (isSelf) " " + stringResource(R.string.users_you) else "",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                stringResource(user.role.labelRes()) + " · " +
                                    stringResource(if (user.active) R.string.users_active else R.string.users_inactive),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (user.active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        }
                        Switch(checked = user.active, onCheckedChange = { onToggleActive(user) }, enabled = !isSelf)
                    }
                }
            }
        }
    }

    state.form?.let { form ->
        AlertDialog(
            onDismissRequest = onCancelForm,
            title = { Text(stringResource(R.string.users_new)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(form.name, onNameChange, singleLine = true, label = { Text(stringResource(R.string.users_name)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        form.email, onEmailChange, singleLine = true, label = { Text(stringResource(R.string.users_email)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        form.password, onPasswordChange, singleLine = true, label = { Text(stringResource(R.string.users_password)) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth()
                    )
                    Text(stringResource(R.string.users_role), style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Role.entries.forEach { role ->
                            FilterChip(selected = form.role == role, onClick = { onRoleChange(role) }, label = { Text(stringResource(role.labelRes())) })
                        }
                    }
                    form.error?.let { Text(stringResource(it.messageRes()), color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = { TextButton(onClick = onCreate, enabled = !form.isSaving) { Text(stringResource(R.string.users_create)) } },
            dismissButton = { TextButton(onClick = onCancelForm) { Text(stringResource(R.string.cancel)) } }
        )
    }
}
