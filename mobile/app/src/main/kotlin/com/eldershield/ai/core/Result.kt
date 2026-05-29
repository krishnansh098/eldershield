package com.eldershield.ai.core

sealed interface Outcome<out T> {
    data class Success<T>(val data: T) : Outcome<T>
    data class Failure(val error: AppError) : Outcome<Nothing>
}

sealed class AppError(open val message: String) {
    data object Offline : AppError("You appear to be offline.")
    data object Timeout : AppError("The server took too long to respond.")
    data class Server(val code: Int, override val message: String) : AppError(message)
    data class Unknown(override val message: String) : AppError(message)
}

inline fun <T, R> Outcome<T>.map(transform: (T) -> R): Outcome<R> = when (this) {
    is Outcome.Success -> Outcome.Success(transform(data))
    is Outcome.Failure -> this
}
