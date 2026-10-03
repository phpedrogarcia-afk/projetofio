package com.projetofio.app.ui.profile

import com.projetofio.app.ui.onboardingDialogSubtitle
import com.projetofio.app.ui.onboardingDialogTestTag
import com.projetofio.app.ui.onboardingDialogTitle
import com.projetofio.app.ui.onboardingDismissButtonDescription
import com.projetofio.app.ui.onboardingDismissButtonTestTag
import com.projetofio.app.ui.onboardingDismissButtonText
import com.projetofio.app.ui.onboardingEmailLabel
import com.projetofio.app.ui.onboardingEmailTestTag
import com.projetofio.app.ui.onboardingErrorTestTag
import com.projetofio.app.ui.onboardingFieldDescription
import com.projetofio.app.ui.onboardingFirstNameLabel
import com.projetofio.app.ui.onboardingFirstNameTestTag
import com.projetofio.app.ui.onboardingLastNameLabel
import com.projetofio.app.ui.onboardingLastNameTestTag
import com.projetofio.app.ui.onboardingSubmitButtonDescription
import com.projetofio.app.ui.onboardingSubmitButtonTestTag
import com.projetofio.app.ui.onboardingSubmitButtonText
import com.projetofio.app.ui.onboardingValidationErrorMessage
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.projetofio.app.ui.theme.CosmicBackground
import com.projetofio.app.ui.theme.CosmicGoldBorder
import com.projetofio.app.ui.theme.CosmicGoldSoft
import com.projetofio.app.ui.theme.CosmicOnBackground
import com.projetofio.app.ui.theme.CosmicOnSurfaceVariant
import com.projetofio.app.ui.theme.FioRadius
import com.projetofio.app.ui.theme.FioSpace
import com.projetofio.app.ui.theme.FioThemeContext

@Composable
internal fun OnboardingDialog(
    initialProfile: UserProfile? = null,
    onDismiss: () -> Unit,
    onSaveProfile: (UserProfile) -> Unit,
) {
    val cosmic = FioThemeContext.current.isCosmic
    var firstName by remember { mutableStateOf(initialProfile?.firstName ?: "") }
    var lastName by remember { mutableStateOf(initialProfile?.lastName ?: "") }
    var email by remember { mutableStateOf(initialProfile?.email ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val canSubmit = firstName.isNotBlank() && lastName.isNotBlank() && email.isNotBlank()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .testTag(onboardingDialogTestTag())
                .fillMaxWidth(0.92f)
                .padding(vertical = FioSpace.s4)
                .background(
                    brush = if (cosmic) {
                        Brush.verticalGradient(
                            listOf(
                                Color(0xF00F292C),
                                Color(0xF5081E21),
                            ),
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.surface,
                                MaterialTheme.colorScheme.surface,
                            ),
                        )
                    },
                    shape = RoundedCornerShape(24.dp),
                )
                .border(
                    width = 1.dp,
                    brush = if (cosmic) {
                        Brush.verticalGradient(
                            listOf(
                                CosmicGoldBorder.copy(alpha = 0.8f),
                                CosmicGoldSoft.copy(alpha = 0.4f),
                            ),
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.outlineVariant,
                                MaterialTheme.colorScheme.outlineVariant,
                            ),
                        )
                    },
                    shape = RoundedCornerShape(24.dp),
                )
                .padding(horizontal = FioSpace.s5, vertical = FioSpace.s5),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Header
                Text(
                    text = onboardingDialogTitle(initialProfile == null),
                    style = MaterialTheme.typography.displaySmall,
                    color = if (cosmic) CosmicGoldSoft else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(FioSpace.s2))
                Text(
                    text = onboardingDialogSubtitle(initialProfile == null),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (cosmic) CosmicOnBackground else MaterialTheme.colorScheme.onSurface,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )

                Spacer(Modifier.height(FioSpace.s4))

                // Input fields
                val textFieldColors = if (cosmic) {
                    OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CosmicGoldSoft,
                        unfocusedBorderColor = CosmicGoldBorder.copy(alpha = 0.5f),
                        focusedLabelColor = CosmicGoldSoft,
                        unfocusedLabelColor = CosmicOnSurfaceVariant,
                        focusedTextColor = CosmicOnBackground,
                        unfocusedTextColor = CosmicOnBackground,
                        cursorColor = CosmicGoldSoft,
                    )
                } else {
                    OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        cursorColor = MaterialTheme.colorScheme.primary,
                    )
                }

                OutlinedTextField(
                    value = firstName,
                    onValueChange = {
                        firstName = it
                        errorMessage = null
                    },
                    label = { Text(onboardingFirstNameLabel()) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = textFieldColors,
                    shape = RoundedCornerShape(FioRadius.md),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(onboardingFirstNameTestTag())
                        .semantics { contentDescription = onboardingFieldDescription(onboardingFirstNameLabel()) },
                )

                Spacer(Modifier.height(FioSpace.s3))

                OutlinedTextField(
                    value = lastName,
                    onValueChange = {
                        lastName = it
                        errorMessage = null
                    },
                    label = { Text(onboardingLastNameLabel()) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = textFieldColors,
                    shape = RoundedCornerShape(FioRadius.md),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(onboardingLastNameTestTag())
                        .semantics { contentDescription = onboardingFieldDescription(onboardingLastNameLabel()) },
                )

                Spacer(Modifier.height(FioSpace.s3))

                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        errorMessage = null
                    },
                    label = { Text(onboardingEmailLabel()) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    colors = textFieldColors,
                    shape = RoundedCornerShape(FioRadius.md),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(onboardingEmailTestTag())
                        .semantics { contentDescription = onboardingFieldDescription(onboardingEmailLabel()) },
                )

                errorMessage?.let { error ->
                    Spacer(Modifier.height(FioSpace.s2))
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .testTag(onboardingErrorTestTag())
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }

                Spacer(Modifier.height(FioSpace.s5))

                // Submit button
                Button(
                    onClick = {
                        if (!canSubmit) {
                            errorMessage = onboardingValidationErrorMessage()
                        } else {
                            onSaveProfile(
                                UserProfile(
                                    firstName = firstName.trim(),
                                    lastName = lastName.trim(),
                                    email = email.trim(),
                                    createdAt = initialProfile?.createdAt ?: java.time.Instant.now(),
                                ),
                            )
                        }
                    },
                    enabled = canSubmit,
                    shape = RoundedCornerShape(32.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (cosmic) {
                            if (canSubmit) Color(0xD91E4447) else Color(0x660B2023)
                        } else MaterialTheme.colorScheme.primary,
                        contentColor = if (cosmic) {
                            if (canSubmit) CosmicGoldSoft else CosmicOnSurfaceVariant.copy(alpha = 0.50f)
                        } else MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = if (cosmic) Color(0x660B2023) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        disabledContentColor = if (cosmic) CosmicOnSurfaceVariant.copy(alpha = 0.50f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.40f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag(onboardingSubmitButtonTestTag())
                        .semantics {
                            contentDescription = onboardingSubmitButtonDescription(initialProfile == null)
                        },
                ) {
                    Text(
                        text = onboardingSubmitButtonText(initialProfile == null),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.5.sp,
                        ),
                    )
                }

                Spacer(Modifier.height(FioSpace.s2))

                // Non-blocking dismiss button
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(onboardingDismissButtonTestTag())
                        .semantics {
                            contentDescription = onboardingDismissButtonDescription(initialProfile == null)
                        },
                ) {
                    Text(
                        text = onboardingDismissButtonText(initialProfile == null),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (cosmic) CosmicOnSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}