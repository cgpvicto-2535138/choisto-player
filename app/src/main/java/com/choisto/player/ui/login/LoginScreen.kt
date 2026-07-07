package com.choisto.player.ui.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.choisto.player.R
import com.choisto.player.data.network.DiscoveredServer
import com.choisto.player.ui.LocalAppContainer
import com.choisto.player.ui.theme.NocturneElevSurface as ElevSurface
import com.choisto.player.ui.theme.NocturneError as ErrorRed
import com.choisto.player.ui.theme.NocturneOnViolet as OnViolet
import com.choisto.player.ui.theme.NocturneScreenBg as ScreenBg
import com.choisto.player.ui.theme.NocturneTextFaint as TextFaint
import com.choisto.player.ui.theme.NocturneTextMuted as TextMuted
import com.choisto.player.ui.theme.NocturneTextPrimary as TextPrimary
import com.choisto.player.ui.theme.NocturneViolet as Violet
import com.choisto.player.ui.theme.NocturneVioletDeep as VioletDeep
import com.choisto.player.ui.theme.NocturneVioletMid as VioletMid

/**
 * Login, restyled onto the Nocturne palette so first launch reads as the same
 * product as the rest of the app instead of a plain white/glass one-off.
 */
@Composable
fun LoginScreen() {
    val container = LocalAppContainer.current
    val viewModel: LoginViewModel = viewModel(factory = LoginViewModel.factory(container))
    val state = viewModel.state

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        cursorColor = Violet,
        focusedBorderColor = Violet,
        unfocusedBorderColor = Violet.copy(alpha = 0.35f),
        focusedLabelColor = Violet,
        unfocusedLabelColor = TextMuted,
        focusedPlaceholderColor = TextFaint,
        unfocusedPlaceholderColor = TextFaint,
    )

    Scaffold(containerColor = ScreenBg) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(VioletDeep.copy(alpha = 0.35f), ScreenBg),
                        radius = 900f,
                    ),
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Le vrai logo (même asset que l'écran « À propos ») plutôt qu'un
                // monogramme générique : première impression = identité de marque.
                Image(
                    painter = painterResource(R.drawable.logo_ring),
                    contentDescription = null,
                    modifier = Modifier.size(96.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text("Choisto Player", color = TextPrimary, fontSize = MaterialTheme.typography.headlineSmall.fontSize, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(6.dp))
                Text("Connecte-toi à ton serveur Navidrome", color = TextMuted, fontSize = MaterialTheme.typography.bodyMedium.fontSize)

                Spacer(Modifier.height(32.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(ElevSurface.copy(alpha = 0.9f))
                        .padding(24.dp),
                ) {
                    if (state.isScanning || state.discovered.isNotEmpty()) {
                        DiscoverySection(
                            isScanning = state.isScanning,
                            servers = state.discovered,
                            selectedUrl = state.server,
                            onSelect = viewModel::onSelectServer,
                            onRescan = viewModel::scanNetwork,
                        )
                        Spacer(Modifier.height(16.dp))
                    }

                    OutlinedTextField(
                        value = state.server,
                        onValueChange = viewModel::onServerChange,
                        label = { Text("URL du serveur") },
                        placeholder = { Text("http://mon-serveur:4533") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = state.username,
                        onValueChange = viewModel::onUsernameChange,
                        label = { Text("Nom d'utilisateur") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = state.password,
                        onValueChange = viewModel::onPasswordChange,
                        label = { Text("Mot de passe") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (state.error != null) {
                        Spacer(Modifier.height(12.dp))
                        Text(text = state.error, color = ErrorRed, fontSize = MaterialTheme.typography.bodyMedium.fontSize)
                    }

                    Spacer(Modifier.height(24.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(listOf(VioletDeep, VioletMid)))
                            .clickable(enabled = state.canSubmit, onClick = viewModel::login),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = OnViolet)
                        } else {
                            Text(
                                "Se connecter",
                                color = if (state.canSubmit) OnViolet else OnViolet.copy(alpha = 0.5f),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoverySection(
    isScanning: Boolean,
    servers: List<DiscoveredServer>,
    selectedUrl: String,
    onSelect: (DiscoveredServer) -> Unit,
    onRescan: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Serveurs sur le réseau",
                fontSize = MaterialTheme.typography.labelLarge.fontSize,
                color = TextMuted,
                modifier = Modifier.weight(1f),
            )
            if (isScanning) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Violet)
            } else {
                Text(
                    "Réanalyser",
                    fontSize = MaterialTheme.typography.labelLarge.fontSize,
                    color = Violet,
                    modifier = Modifier.clickable(onClick = onRescan),
                )
            }
        }

        servers.forEach { server ->
            Spacer(Modifier.height(8.dp))
            ServerRow(server = server, selected = server.url == selectedUrl, onClick = { onSelect(server) })
        }

        if (servers.isEmpty() && isScanning) {
            Spacer(Modifier.height(8.dp))
            Text("Recherche en cours…", fontSize = MaterialTheme.typography.bodySmall.fontSize, color = TextFaint)
        }
    }
}

@Composable
private fun ServerRow(
    server: DiscoveredServer,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) Violet.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = Icons.Rounded.Dns, contentDescription = null, tint = TextMuted, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(server.host, fontSize = MaterialTheme.typography.bodyMedium.fontSize, fontWeight = FontWeight.Medium, color = TextPrimary)
            Text(server.label, fontSize = MaterialTheme.typography.bodySmall.fontSize, color = TextMuted)
        }
        if (selected) {
            Icon(imageVector = Icons.Rounded.Check, contentDescription = "Sélectionné", tint = Violet, modifier = Modifier.size(20.dp))
        }
    }
}
