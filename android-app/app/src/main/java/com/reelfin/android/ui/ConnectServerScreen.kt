package com.reelfin.android.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reelfin.android.data.AuthRequest
import com.reelfin.android.data.JellyfinClient
import com.reelfin.android.data.QuickConnectAuthRequest
import com.reelfin.android.data.ServerSession
import com.reelfin.android.data.SessionManager
import com.reelfin.android.tv.LocalIsTv
import com.reelfin.android.ui.theme.CarbonSurface
import com.reelfin.android.ui.theme.CinemaAmber
import com.reelfin.android.ui.theme.HairlineBorder
import com.reelfin.android.ui.theme.ObsidianBg
import com.reelfin.android.ui.theme.TextMuted
import com.reelfin.android.ui.theme.TextPrimary
import com.reelfin.android.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun ConnectServerScreen(
    sessionManager: SessionManager,
    canSkipToSmb: Boolean,
    onChangeMode: () -> Unit,
    onSkipToSmb: () -> Unit,
    onConnected: (ServerSession) -> Unit
) {
    val scope = rememberCoroutineScope()
    val isTv = LocalIsTv.current
    val deviceId = remember { sessionManager.getOrCreateDeviceId() }
    var useQuickConnect by remember(isTv) { mutableStateOf(isTv) }
    var serverUrl by remember { mutableStateOf(sessionManager.getLastServerUrl()) }
    var username by remember { mutableStateOf(sessionManager.getLastUsername()) }
    var password by remember { mutableStateOf("") }
    var quickConnectCode by remember { mutableStateOf<String?>(null) }
    var quickConnectSecret by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(quickConnectSecret) {
        val secret = quickConnectSecret ?: return@LaunchedEffect
        val normalized = runCatching { JellyfinClient.normalizeUrl(serverUrl) }.getOrNull() ?: return@LaunchedEffect
        val service = JellyfinClient.createService(normalized)
        val auth = JellyfinClient.authHeader(deviceId)
        val info = runCatching { service.getPublicInfo(auth) }.getOrNull()
        while (quickConnectSecret == secret) {
            delay(3000)
            val status = runCatching { service.checkQuickConnect(auth, secret) }.getOrNull()
            if (status?.authenticated == true) {
                val res = runCatching {
                    service.authenticateQuickConnect(auth, QuickConnectAuthRequest(secret))
                }.getOrNull()
                if (res != null) {
                    onConnected(
                        ServerSession(
                            serverUrl = normalized,
                            serverName = info?.serverName ?: "Jellyfin",
                            userId = res.user.id,
                            username = res.user.name,
                            accessToken = res.accessToken,
                            deviceId = deviceId
                        )
                    )
                    return@LaunchedEffect
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF131520), ObsidianBg, ObsidianBg)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        GlassIconButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Change source mode",
            onClick = onChangeMode,
            modifier = Modifier
                .padding(if (isTv) 28.dp else 16.dp)
                .align(Alignment.TopStart)
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .widthIn(max = if (isTv) 540.dp else 600.dp)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CinemaAmber.copy(alpha = 0.14f))
                    .border(1.dp, CinemaAmber.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text("Connect Jellyfin", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            Text(
                text = if (isTv) {
                    "Use Quick Connect to sign in effortlessly from your phone or computer — no TV typing needed."
                } else {
                    "Sign in once to your Jellyfin server. Your credentials stay saved securely on this device."
                },
                color = TextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 6.dp, bottom = 24.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CarbonSurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                    .padding(4.dp)
            ) {
                val modes = if (isTv) {
                    listOf(true to "Quick Connect", false to "Password")
                } else {
                    listOf(false to "Password", true to "Quick Connect")
                }
                modes.forEach { (isQc, label) ->
                    val selected = useQuickConnect == isQc
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) CinemaAmber else Color.Transparent)
                            .bouncyClickable(
                                scaleDown = 0.96f,
                                focusShape = RoundedCornerShape(10.dp),
                                focusScale = 1.02f
                            ) {
                                useQuickConnect = isQc
                                errorMessage = null
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) ObsidianBg else TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            ModernTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it },
                placeholder = "Server URL (e.g. http://192.168.1.7:8097)"
            )

            if (!useQuickConnect) {
                Spacer(Modifier.height(12.dp))
                ModernTextField(
                    value = username,
                    onValueChange = { username = it },
                    placeholder = "Username"
                )
                Spacer(Modifier.height(12.dp))
                ModernTextField(
                    value = password,
                    onValueChange = { password = it },
                    placeholder = "Password",
                    isPassword = true
                )
            } else if (quickConnectCode != null) {
                Spacer(Modifier.height(16.dp))
                Surface(
                    color = CarbonSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CinemaAmber.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(if (isTv) 24.dp else 20.dp)
                    ) {
                        Text("Approve in Jellyfin → Quick Connect", color = TextSecondary, fontSize = if (isTv) 14.sp else 12.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = quickConnectCode!!,
                            color = CinemaAmber,
                            fontSize = if (isTv) 44.sp else 34.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 8.sp
                        )
                    }
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = Color(0xFFFCA5A5),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            Spacer(Modifier.height(22.dp))
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        errorMessage = null
                        if (!useQuickConnect) {
                            runCatching {
                                val normalized = JellyfinClient.normalizeUrl(serverUrl)
                                val service = JellyfinClient.createService(normalized)
                                val auth = JellyfinClient.authHeader(deviceId)
                                val info = service.getPublicInfo(auth)
                                val res = service.authenticateByName(auth, AuthRequest(username.trim(), password))
                                ServerSession(
                                    serverUrl = normalized,
                                    serverName = info.serverName,
                                    userId = res.user.id,
                                    username = res.user.name,
                                    accessToken = res.accessToken,
                                    deviceId = deviceId
                                )
                            }.onSuccess { onConnected(it) }
                                .onFailure { errorMessage = it.message ?: "Failed to sign in." }
                        } else {
                            runCatching {
                                val normalized = JellyfinClient.normalizeUrl(serverUrl)
                                val service = JellyfinClient.createService(normalized)
                                service.initiateQuickConnect(JellyfinClient.authHeader(deviceId))
                            }.onSuccess {
                                quickConnectCode = it.code
                                quickConnectSecret = it.secret
                            }.onFailure {
                                errorMessage = it.message ?: "Quick Connect unavailable on this server."
                            }
                        }
                        busy = false
                    }
                },
                enabled = !busy && serverUrl.isNotBlank() && (useQuickConnect || username.isNotBlank()),
                colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = ObsidianBg),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = when {
                        busy -> "Connecting..."
                        useQuickConnect -> if (quickConnectCode != null) "Refresh Code" else "Get Quick Connect Code"
                        else -> "Sign In"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            if (canSkipToSmb) {
                Spacer(Modifier.height(10.dp))
                TextButton(
                    onClick = onSkipToSmb,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Skip for now & set up SMB Shares", color = TextSecondary, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
internal fun ModernTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isPassword: Boolean = false
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = TextMuted, fontSize = 14.sp) },
        singleLine = true,
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        shape = RoundedCornerShape(14.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = CarbonSurface,
            unfocusedContainerColor = CarbonSurface,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            cursorColor = CinemaAmber
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
    )
}
