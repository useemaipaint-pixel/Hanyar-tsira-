package com.example.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.firestore.UiState
import com.example.data.model.AdminAccount
import com.example.data.model.PlatformBootstrap
import com.example.i18n.LocalStrings
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.IceBlueSurface
import com.example.ui.theme.NavyHeader
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RedSoft
import com.example.ui.theme.RoyalBlue
import com.google.firebase.auth.FirebaseUser

@Composable
fun AdminAuthGateScreen(
    currentUser: FirebaseUser,
    bootstrapState: UiState<PlatformBootstrap?>,
    myAdminState: UiState<AdminAccount?>,
    authError: String?,
    onClaimSuperAdmin: (passcode: String, confirm: String) -> Unit,
    onUnlock: (passcode: String, account: AdminAccount) -> Unit,
    onBackToUserApp: () -> Unit,
) {
    val strings = LocalStrings.current
    BackHandler { onBackToUserApp() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NavyHeader, DeepNavy, IceBlueSurface)))
            .safeDrawingPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onBackToUserApp,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("admin_gate_back_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.switchToUserApp)
                }
            }

            Spacer(Modifier.height(24.dp))

            Card(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_hanyar_tsira_logo),
                        contentDescription = strings.appName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(140.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = strings.adminControlPanel,
                        style = MaterialTheme.typography.labelLarge,
                        color = RoyalBlue,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(14.dp))

                    when {
                        bootstrapState is UiState.Loading || myAdminState is UiState.Loading -> {
                            CircularProgressIndicator(color = RoyalBlue)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Verifying administrator permissions...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        bootstrapState is UiState.Error -> {
                            Text(
                                text = bootstrapState.message,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                            )
                        }
                        bootstrapState is UiState.Success && (bootstrapState.data == null || !bootstrapState.data.claimed) -> {
                            // First-time platform Super Admin claim flow (zero hardcoded credentials)
                            var passcode by remember { mutableStateOf("") }
                            var confirm by remember { mutableStateOf("") }
                            var showPass by remember { mutableStateOf(false) }

                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                tint = RoyalBlue,
                                modifier = Modifier.size(36.dp),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = strings.setupSuperAdminTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = strings.setupSuperAdminDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Google Account: ${currentUser.email ?: currentUser.displayName ?: currentUser.uid}",
                                style = MaterialTheme.typography.labelMedium,
                                color = DeepNavy,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(16.dp))

                            OutlinedTextField(
                                value = passcode,
                                onValueChange = { passcode = it },
                                label = { Text(strings.adminPasscodeLabel) },
                                singleLine = true,
                                visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                leadingIcon = { Icon(Icons.Filled.Lock, null) },
                                trailingIcon = {
                                    IconButton(onClick = { showPass = !showPass }) {
                                        Icon(if (showPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, null)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("setup_super_admin_passcode"),
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = confirm,
                                onValueChange = { confirm = it },
                                label = { Text(strings.confirmPasscodeLabel) },
                                singleLine = true,
                                visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                leadingIcon = { Icon(Icons.Filled.Lock, null) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("setup_super_admin_confirm"),
                            )

                            if (!authError.isNullOrBlank()) {
                                Spacer(Modifier.height(12.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(RedSoft, RoundedCornerShape(12.dp))
                                        .padding(10.dp),
                                ) {
                                    Text(authError, color = DeepNavy, style = MaterialTheme.typography.bodySmall)
                                }
                            }

                            Spacer(Modifier.height(18.dp))
                            Button(
                                onClick = { onClaimSuperAdmin(passcode, confirm) },
                                colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("claim_super_admin_btn"),
                            ) {
                                Icon(Icons.Filled.AdminPanelSettings, null)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.createSuperAdminBtn, fontWeight = FontWeight.Bold)
                            }
                        }
                        else -> {
                            val account = (myAdminState as? UiState.Success)?.data
                            if (account == null) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(40.dp),
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Administrator Access Required",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Your account (${currentUser.email ?: currentUser.uid}) has not been assigned an administrator role. Share your User ID below with a Super Admin to be added.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "UID: ${currentUser.uid}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DeepNavy,
                                )
                                Spacer(Modifier.height(16.dp))
                                Button(
                                    onClick = onBackToUserApp,
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(strings.switchToUserApp)
                                }
                            } else {
                                var passcode by remember { mutableStateOf("") }
                                var showPass by remember { mutableStateOf(false) }

                                Text(
                                    text = strings.adminLoginTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "${account.displayName} • ${account.parsedRole().label}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = RoyalBlue,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = strings.adminLoginDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(16.dp))
                                OutlinedTextField(
                                    value = passcode,
                                    onValueChange = { passcode = it },
                                    label = { Text(strings.adminPasscodeLabel) },
                                    singleLine = true,
                                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    leadingIcon = { Icon(Icons.Filled.Lock, null) },
                                    trailingIcon = {
                                        IconButton(onClick = { showPass = !showPass }) {
                                            Icon(if (showPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, null)
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_unlock_passcode"),
                                )
                                if (!authError.isNullOrBlank()) {
                                    Spacer(Modifier.height(12.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(RedSoft, RoundedCornerShape(12.dp))
                                            .padding(10.dp),
                                    ) {
                                        Text(authError, color = DeepNavy, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Spacer(Modifier.height(18.dp))
                                Button(
                                    onClick = { onUnlock(passcode, account) },
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("unlock_admin_btn"),
                                ) {
                                    Text(strings.unlockAdminBtn, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
