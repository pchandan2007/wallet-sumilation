package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.ui.components.PinField
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.DeepTealDark
import com.example.util.BiometricHelper
import com.example.util.Formatters
import com.example.viewmodel.WalletUiState

@Composable
fun AuthScreen(
    state: WalletUiState,
    onLogin: (phone: String, pin: String) -> Unit,
    onRegister: (name: String, phone: String, pin: String, confirmPin: String) -> Unit,
    onBiometricSuccess: () -> Unit,
    onBiometricError: (String) -> Unit,
    onSwitchRememberedAccount: () -> Unit,
    onClearError: () -> Unit
) {
    val context = LocalContext.current
    val biometricReady = remember(context, state.rememberedUser, state.biometricEnabled) {
        state.rememberedUser != null && state.biometricEnabled && BiometricHelper.isBiometricAvailable(context)
    }

    var isRegisterTab by remember { mutableStateOf(state.rememberedUser == null) }
    var name by remember { mutableStateOf("") }
    var phone by remember(state.rememberedUser) { mutableStateOf(state.rememberedUser?.phone ?: "") }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Signature top teal header backdrop
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(
                    Brush.linearGradient(listOf(DeepTealDark, DeepTeal))
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_finpocket_logo),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(R.string.splash_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SegmentedButton(
                            selected = !isRegisterTab,
                            onClick = {
                                isRegisterTab = false
                                onClearError()
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.testTag("tab_login")
                        ) {
                            Text("Sign In")
                        }
                        SegmentedButton(
                            selected = isRegisterTab,
                            onClick = {
                                isRegisterTab = true
                                onClearError()
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.testTag("tab_register")
                        ) {
                            Text("Create Wallet")
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (!isRegisterTab && state.rememberedUser != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = state.rememberedUser.name,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = Formatters.maskPhone(state.rememberedUser.phone),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = {
                                    phone = ""
                                    onSwitchRememberedAccount()
                                }) {
                                    Text("Switch")
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    AnimatedVisibility(visible = state.isLockedOut) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LockClock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Too many wrong PIN attempts. Locked for ${state.lockoutRemainingSeconds}s.",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = state.authErrorMessage != null && !state.isLockedOut) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Text(
                                text = state.authErrorMessage ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (isRegisterTab) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = {
                                name = it
                                onClearError()
                            },
                            label = { Text("Full Name") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_name_input"),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { input ->
                            if (input.length <= 13) {
                                phone = input
                                onClearError()
                            }
                        },
                        label = { Text("Phone Number") },
                        placeholder = { Text("e.g. 9876543210") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_phone_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    PinField(
                        value = pin,
                        onValueChange = {
                            pin = it
                            onClearError()
                        },
                        label = if (isRegisterTab) "Create 4–6 Digit PIN" else "Wallet PIN",
                        enabled = !state.isLockedOut || isRegisterTab,
                        modifier = Modifier.testTag("auth_pin_input")
                    )

                    if (isRegisterTab) {
                        Spacer(modifier = Modifier.height(12.dp))
                        PinField(
                            value = confirmPin,
                            onValueChange = {
                                confirmPin = it
                                onClearError()
                            },
                            label = "Confirm PIN",
                            modifier = Modifier.testTag("register_confirm_pin_input")
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            if (isRegisterTab) {
                                onRegister(name, phone, pin, confirmPin)
                            } else {
                                onLogin(phone, pin)
                            }
                        },
                        enabled = !state.isAuthBusy && (!state.isLockedOut || isRegisterTab),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("auth_submit_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = when {
                                state.isAuthBusy -> "Verifying..."
                                isRegisterTab -> "Create My Wallet"
                                else -> "Unlock Wallet"
                            }
                        )
                    }

                    if (!isRegisterTab && biometricReady) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val biometricTitle = stringResource(R.string.biometric_prompt_title)
                        val biometricSubtitle = stringResource(R.string.biometric_prompt_subtitle)
                        val biometricNegative = stringResource(R.string.biometric_prompt_negative)
                        OutlinedButton(
                            onClick = {
                                val activity = context as? FragmentActivity
                                if (activity != null) {
                                    BiometricHelper.authenticate(
                                        activity = activity,
                                        title = biometricTitle,
                                        subtitle = biometricSubtitle,
                                        negativeButtonText = biometricNegative,
                                        onSuccess = onBiometricSuccess,
                                        onFailure = onBiometricError
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("biometric_login_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Fingerprint, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Unlock with Biometrics")
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Demo Account Ready: Phone 9876543210 • PIN 1111 (or create a brand-new wallet above).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}
