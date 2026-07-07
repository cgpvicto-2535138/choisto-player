package com.choisto.player.ui.common

import com.choisto.player.data.network.SubsonicException
import java.io.IOException

/** Minimal async UI state used by most screens. */
sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Success<T>(val data: T) : LoadState<T>
    data class Error(val message: String) : LoadState<Nothing>
}

/** Converts a [Result] into a [LoadState] for UI consumption. */
fun <T> Result<T>.toLoadState(): LoadState<T> = fold(
    onSuccess = { LoadState.Success(it) },
    onFailure = { LoadState.Error(it.toUserMessage()) },
)

/** Maps an exception to a short, user-facing French message. */
fun Throwable.toUserMessage(): String = when (this) {
    is SubsonicException -> when {
        isAuthError -> "Identifiants refusés par le serveur."
        else -> message ?: "Erreur du serveur."
    }
    is IOException -> "Serveur injoignable. Vérifie l'URL et ta connexion."
    else -> message ?: "Une erreur est survenue."
}
