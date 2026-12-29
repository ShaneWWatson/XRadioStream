package com.xradiostream.app.ui.setup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xradiostream.app.R
import com.xradiostream.app.data.StreamConfig
import com.xradiostream.app.data.StreamConfigValidator
import com.xradiostream.app.theme.Indigo400
import com.xradiostream.app.theme.Indigo500
import com.xradiostream.app.theme.Indigo600
import com.xradiostream.app.theme.Indigo950
import com.xradiostream.app.theme.Red500
import com.xradiostream.app.theme.Slate400
import com.xradiostream.app.theme.Slate500
import com.xradiostream.app.theme.Slate600
import com.xradiostream.app.theme.Slate700
import com.xradiostream.app.theme.Slate800
import com.xradiostream.app.theme.Slate900
import com.xradiostream.app.theme.Slate950
import com.xradiostream.app.theme.XRadioStreamTheme
import com.xradiostream.app.theme.Yellow400

/**
 * A screen that allows the user to configure the radio stream settings.
 *
 * Validation runs via [StreamConfigValidator] when the user saves:
 * - host must be a domain name with a letter TLD, a dotted IPv4 address (`0..255`), or `localhost`
 * - port must be a number from 1 to 65535 (input is limited to 5 digits)
 * - mount path must be a non-empty valid RFC 3986 path without spaces, control characters, or `..`
 *
 * A preview of the final URL is shown once all three are valid, and a warning is shown while
 * HTTP is selected.
 *
 * @param initial The starting configuration to display in the fields.
 * @param onSave Callback triggered when the user saves a valid configuration.
 */
@Composable
fun SetupScreen(initial: StreamConfig = StreamConfig(), onSave: (StreamConfig) -> Unit) {
    var useHttps by rememberSaveable { mutableStateOf(initial.useHttps) }
    var host by rememberSaveable { mutableStateOf(initial.host) }
    var port by rememberSaveable { mutableStateOf(initial.port) }
    var mountPath by rememberSaveable { mutableStateOf(initial.mountPath) }
    var showHostError by rememberSaveable { mutableStateOf(false) }
    var showPortError by rememberSaveable { mutableStateOf(false) }
    var showMountError by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val hostValid = StreamConfigValidator.isValidHost(host)
    val portValid = StreamConfigValidator.isValidPort(port)
    val mountValid = StreamConfigValidator.isValidMountPath(mountPath)

    val previewUrl = if (hostValid && portValid && mountValid) {
        StreamConfig(
            useHttps = useHttps,
            host = host,
            port = port,
            mountPath = mountPath,
        ).url
    } else {
        null
    }

    val attemptSave = {
        focusManager.clearFocus()
        showHostError = !hostValid
        showPortError = !portValid
        showMountError = !mountValid
        if (hostValid && portValid && mountValid) {
            onSave(
                StreamConfig(
                    useHttps = useHttps,
                    host = host.trim(),
                    port = port.trim(),
                    mountPath = mountPath.trim(),
                ),
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Slate900,
                        Indigo950,
                        Slate950,
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.app_name),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = 1.5.sp,
                )
                Text(
                    text = stringResource(id = R.string.setup_subtitle),
                    fontSize = 12.sp,
                    color = Slate400,
                    letterSpacing = 2.sp,
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Slate800,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    // Protocol toggle
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(id = R.string.setup_protocol_label),
                            fontSize = 11.sp,
                            letterSpacing = 1.5.sp,
                            color = Slate500,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, Slate700, RoundedCornerShape(8.dp))
                                .selectableGroup(),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(
                                        if (!useHttps) Indigo600 else Color.Transparent,
                                    )
                                    .semantics {
                                        role = Role.RadioButton
                                        selected = !useHttps
                                    }
                                    .clickable { useHttps = false },
                            ) {
                                Text(
                                    text = stringResource(id = R.string.setup_protocol_http),
                                    color = Color.White,
                                    fontWeight = if (!useHttps) FontWeight.SemiBold else FontWeight.Normal,
                                    fontSize = 14.sp,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(Slate700),
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(
                                        if (useHttps) Indigo600 else Color.Transparent,
                                    )
                                    .semantics {
                                        role = Role.RadioButton
                                        selected = useHttps
                                    }
                                    .clickable { useHttps = true },
                            ) {
                                Text(
                                    text = stringResource(id = R.string.setup_protocol_https),
                                    color = Color.White,
                                    fontWeight = if (useHttps) FontWeight.SemiBold else FontWeight.Normal,
                                    fontSize = 14.sp,
                                )
                            }
                        }

                        AnimatedVisibility(visible = !useHttps) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "\u26A0\uFE0F",
                                    fontSize = 14.sp,
                                )
                                Text(
                                    text = stringResource(id = R.string.setup_http_warning),
                                    color = Yellow400,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                )
                            }
                        }
                    }

                    // Address field
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(id = R.string.setup_address_label),
                            fontSize = 11.sp,
                            letterSpacing = 1.5.sp,
                            color = Slate500,
                        )
                        OutlinedTextField(
                            value = host,
                            onValueChange = {
                                host = it
                                showHostError = false
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(id = R.string.setup_address_placeholder),
                                    color = Slate600,
                                )
                            },
                            isError = showHostError,
                            supportingText = if (showHostError) {
                                {
                                    Text(
                                        text = stringResource(id = R.string.setup_address_error),
                                        color = Red500,
                                    )
                                }
                            } else {
                                null
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Next,
                            ),
                            colors = outlinedFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    // Port field
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(id = R.string.setup_port_label),
                            fontSize = 11.sp,
                            letterSpacing = 1.5.sp,
                            color = Slate500,
                        )
                        OutlinedTextField(
                            value = port,
                            onValueChange = { new ->
                                port = new.filter { it.isDigit() }.take(5)
                                showPortError = false
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(id = R.string.setup_port_placeholder),
                                    color = Slate600,
                                )
                            },
                            isError = showPortError,
                            supportingText = if (showPortError) {
                                {
                                    Text(
                                        text = stringResource(id = R.string.setup_port_error),
                                        color = Red500,
                                    )
                                }
                            } else {
                                null
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Next,
                            ),
                            colors = outlinedFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    // Mount Path field
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(id = R.string.setup_mount_label),
                            fontSize = 11.sp,
                            letterSpacing = 1.5.sp,
                            color = Slate500,
                        )
                        OutlinedTextField(
                            value = mountPath,
                            onValueChange = {
                                mountPath = it
                                showMountError = false
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(id = R.string.setup_mount_placeholder),
                                    color = Slate600,
                                )
                            },
                            isError = showMountError,
                            supportingText = if (showMountError) {
                                {
                                    Text(
                                        text = stringResource(id = R.string.setup_mount_error),
                                        color = Red500,
                                    )
                                }
                            } else {
                                null
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(onDone = { attemptSave() }),
                            colors = outlinedFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    // URL preview
                    AnimatedVisibility(visible = previewUrl != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Slate900,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = stringResource(id = R.string.setup_url_preview_label),
                                    fontSize = 10.sp,
                                    letterSpacing = 1.sp,
                                    color = Slate500,
                                )
                                Text(
                                    text = previewUrl ?: "",
                                    color = Indigo400,
                                    fontSize = 13.sp,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                        }
                    }

                    // Save button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                8.dp,
                                RoundedCornerShape(12.dp),
                                spotColor = Indigo500,
                                ambientColor = Indigo500,
                            )
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Indigo400, Indigo600),
                                ),
                            )
                            .semantics { role = Role.Button }
                            .clickable { attemptSave() }
                            .padding(vertical = 16.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.setup_save_button),
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Custom colors for the [OutlinedTextField] components used in the setup screen.
 */
@Composable
private fun outlinedFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = Indigo500,
    unfocusedBorderColor = Slate700,
    errorBorderColor = Red500,
    cursorColor = Indigo500,
    focusedContainerColor = Slate900,
    unfocusedContainerColor = Slate900,
    errorContainerColor = Slate900,
)

/** Android Studio preview of [SetupScreen] with empty fields. */
@Preview(showBackground = true)
@Composable
fun SetupScreenPreview() {
    XRadioStreamTheme {
        SetupScreen(onSave = {})
    }
}
