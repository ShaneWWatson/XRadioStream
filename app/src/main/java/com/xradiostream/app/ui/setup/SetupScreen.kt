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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xradiostream.app.R
import com.xradiostream.app.data.StreamConfig
import com.xradiostream.app.theme.XRadioStreamTheme

/**
 * A screen that allows the user to configure the radio stream settings.
 *
 * Validation runs when the user saves:
 * - host must be a domain name with a letter TLD, a dotted IPv4 address, or `localhost`
 * - port must be a number from 1 to 65535 (input is limited to 5 digits)
 * - mount path must not be blank
 *
 * A preview of the final URL is shown once all three are valid, and a warning is shown while
 * HTTP is selected.
 *
 * @param initial The starting configuration to display in the fields.
 * @param onSave Callback triggered when the user saves a valid configuration.
 */
@Composable
fun SetupScreen(initial: StreamConfig = StreamConfig(), onSave: (StreamConfig) -> Unit) {
    var useHttps by remember { mutableStateOf(initial.useHttps) }
    var host by remember { mutableStateOf(initial.host) }
    var port by remember { mutableStateOf(initial.port) }
    var mountPath by remember { mutableStateOf(initial.mountPath) }
    var showHostError by remember { mutableStateOf(false) }
    var showPortError by remember { mutableStateOf(false) }
    var showMountError by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val portValid = port.toIntOrNull()?.let { it in 1..65535 } ?: false
    val hostRegex = remember {
        Regex(
            "^(?:[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?\\.)+[a-zA-Z]{2,}|(?:\\d{1,3}\\.){3}\\d{1,3}|localhost$",
        )
    }
    val hostValid = host.isNotBlank() && hostRegex.matches(host.trim())

    val previewUrl = if (hostValid && portValid && mountPath.isNotBlank()) {
        val cleanPath = mountPath.removePrefix("/")
        "${if (useHttps) "https" else "http"}://$host:$port/$cleanPath"
    } else {
        null
    }

    val attemptSave = {
        focusManager.clearFocus()
        showHostError = !hostValid
        showPortError = !portValid
        showMountError = mountPath.isBlank()
        if (!showHostError && !showPortError && !showMountError) {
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
                        Color(0xFF0F172A),
                        Color(0xFF1E1B4B),
                        Color(0xFF020617),
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                    text = "STREAM SETUP",
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8),
                    letterSpacing = 2.sp,
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF1E293B),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    // Protocol toggle
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "PROTOCOL",
                            fontSize = 11.sp,
                            letterSpacing = 1.5.sp,
                            color = Color(0xFF64748B),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, Color(0xFF334155), RoundedCornerShape(8.dp)),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(
                                        if (!useHttps) Color(0xFF4F46E5) else Color.Transparent,
                                    )
                                    .clickable { useHttps = false },
                            ) {
                                Text(
                                    text = "HTTP",
                                    color = Color.White,
                                    fontWeight = if (!useHttps) FontWeight.SemiBold else FontWeight.Normal,
                                    fontSize = 14.sp,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(Color(0xFF334155)),
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(
                                        if (useHttps) Color(0xFF4F46E5) else Color.Transparent,
                                    )
                                    .clickable { useHttps = true },
                            ) {
                                Text(
                                    text = "HTTPS",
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
                                    text = "⚠️",
                                    fontSize = 14.sp,
                                )
                                Text(
                                    text = "Insecure connection. Use HTTPS if supported by your provider.",
                                    color = Color(0xFFFACC15),
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                )
                            }
                        }
                    }

                    // Address field
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "STREAM ADDRESS",
                            fontSize = 11.sp,
                            letterSpacing = 1.5.sp,
                            color = Color(0xFF64748B),
                        )
                        OutlinedTextField(
                            value = host,
                            onValueChange = {
                                host = it
                                showHostError = false
                            },
                            placeholder = { Text("e.g. 192.168.1.1", color = Color(0xFF475569)) },
                            isError = showHostError,
                            supportingText = if (showHostError) {
                                { Text("Enter a valid host or IP address", color = Color(0xFFEF4444)) }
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
                            text = "PORT",
                            fontSize = 11.sp,
                            letterSpacing = 1.5.sp,
                            color = Color(0xFF64748B),
                        )
                        OutlinedTextField(
                            value = port,
                            onValueChange = { new ->
                                port = new.filter { it.isDigit() }.take(5)
                                showPortError = false
                            },
                            placeholder = { Text("e.g. 8000", color = Color(0xFF475569)) },
                            isError = showPortError,
                            supportingText = if (showPortError) {
                                { Text("Enter a valid port (1–65535)", color = Color(0xFFEF4444)) }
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
                            text = "MOUNT POINT / PATH",
                            fontSize = 11.sp,
                            letterSpacing = 1.5.sp,
                            color = Color(0xFF64748B),
                        )
                        OutlinedTextField(
                            value = mountPath,
                            onValueChange = {
                                mountPath = it
                                showMountError = false
                            },
                            placeholder = { Text("e.g. stream", color = Color(0xFF475569)) },
                            isError = showMountError,
                            supportingText = if (showMountError) {
                                { Text("Path is required", color = Color(0xFFEF4444)) }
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
                            color = Color(0xFF0F172A),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "STREAM URL PREVIEW",
                                    fontSize = 10.sp,
                                    letterSpacing = 1.sp,
                                    color = Color(0xFF64748B),
                                )
                                Text(
                                    text = previewUrl ?: "",
                                    color = Color(0xFF818CF8),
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
                                spotColor = Color(0xFF6366F1),
                                ambientColor = Color(0xFF6366F1),
                            )
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF818CF8), Color(0xFF4F46E5)),
                                ),
                            )
                            .clickable { attemptSave() }
                            .padding(vertical = 16.dp),
                    ) {
                        Text(
                            text = "Start Listening",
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
    focusedBorderColor = Color(0xFF6366F1),
    unfocusedBorderColor = Color(0xFF334155),
    errorBorderColor = Color(0xFFEF4444),
    cursorColor = Color(0xFF6366F1),
    focusedContainerColor = Color(0xFF0F172A),
    unfocusedContainerColor = Color(0xFF0F172A),
    errorContainerColor = Color(0xFF0F172A),
)

/** Android Studio preview of [SetupScreen] with empty fields. */
@Preview(showBackground = true)
@Composable
fun SetupScreenPreview() {
    XRadioStreamTheme {
        SetupScreen(onSave = {})
    }
}
