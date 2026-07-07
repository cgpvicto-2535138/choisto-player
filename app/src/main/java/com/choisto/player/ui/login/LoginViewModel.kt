package com.choisto.player.ui.login

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.choisto.player.AppContainer
import com.choisto.player.data.network.DiscoveredServer
import com.choisto.player.data.network.NavidromeDiscovery
import com.choisto.player.data.repository.AuthRepository
import com.choisto.player.ui.common.toUserMessage
import kotlinx.coroutines.launch

data class LoginFormState(
    val server: String = "",
    val username: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val isScanning: Boolean = false,
    val discovered: List<DiscoveredServer> = emptyList(),
) {
    val canSubmit: Boolean
        get() = server.isNotBlank() && username.isNotBlank() && password.isNotBlank() && !isLoading
}

/**
 * Drives the login form. On success the [AuthRepository.credentials] flow emits, which switches
 * the root UI to the main app — so there's no manual navigation here.
 */
class LoginViewModel(
    private val authRepository: AuthRepository,
    private val discovery: NavidromeDiscovery,
) : ViewModel() {

    var state by mutableStateOf(LoginFormState())
        private set

    init {
        scanNetwork()
    }

    fun onServerChange(value: String) { state = state.copy(server = value, error = null) }
    fun onUsernameChange(value: String) { state = state.copy(username = value, error = null) }
    fun onPasswordChange(value: String) { state = state.copy(password = value, error = null) }

    /** Pre-fills the URL field from a server the user tapped in the discovery list. */
    fun onSelectServer(server: DiscoveredServer) {
        state = state.copy(server = server.url, error = null)
    }

    /** Scans the local network for Navidrome servers, adding each as it is found. */
    fun scanNetwork() {
        if (state.isScanning) return
        state = state.copy(isScanning = true, discovered = emptyList())
        viewModelScope.launch {
            try {
                discovery.discover().collect { found ->
                    if (state.discovered.none { it.url == found.url }) {
                        state = state.copy(
                            discovered = (state.discovered + found).sortedBy { it.host },
                        )
                    }
                }
            } finally {
                state = state.copy(isScanning = false)
            }
        }
    }

    fun login() {
        if (!state.canSubmit) return
        state = state.copy(isLoading = true, error = null)
        viewModelScope.launch {
            val result = authRepository.login(state.server, state.username, state.password)
            state = if (result.isSuccess) {
                state.copy(isLoading = false)
            } else {
                state.copy(
                    isLoading = false,
                    error = result.exceptionOrNull()?.toUserMessage() ?: "Échec de la connexion.",
                )
            }
        }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { LoginViewModel(container.authRepository, container.serverDiscovery) }
        }
    }
}
