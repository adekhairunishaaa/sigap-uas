package com.sigap.app.util

import androidx.annotation.StringRes
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.sigap.app.R
import retrofit2.HttpException
import java.io.IOException

/** State standar untuk loading / sukses / error di setiap layar. */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(@StringRes val messageRes: Int) : UiState<Nothing>
}

/** Event sekali-pakai (mis. toast) agar tidak muncul ulang saat layar diputar. */
class Event<out T>(private val content: T) {
    private var handled = false
    fun getIfNotHandled(): T? = if (handled) null else { handled = true; content }
}

/** Menerjemahkan exception teknis menjadi pesan yang jelas untuk pengguna. */
fun Throwable.toMessageRes(): Int = when (this) {
    is FirebaseAuthWeakPasswordException -> R.string.err_weak_password
    is FirebaseAuthUserCollisionException -> R.string.err_email_used
    is FirebaseAuthInvalidUserException,
    is FirebaseAuthInvalidCredentialsException -> R.string.err_invalid_credentials
    is FirebaseTooManyRequestsException -> R.string.err_too_many
    is FirebaseNetworkException, is IOException -> R.string.err_network
    is HttpException -> R.string.err_server
    is FirebaseFirestoreException -> when (code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> R.string.err_permission
        FirebaseFirestoreException.Code.UNAVAILABLE -> R.string.err_network
        else -> R.string.err_generic
    }
    else -> R.string.err_generic
}
