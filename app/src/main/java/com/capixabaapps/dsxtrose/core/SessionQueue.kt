package com.capixabaapps.dsxtrose.core

import java.util.concurrent.Executors
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Uma thread por sessão para JNI e produção de PCM. O fechamento drena os comandos
 * aceitos mesmo se o Compose cancelar quem aguardava o resultado.
 */
internal class SessionQueue(private val report: (Throwable) -> Unit) {
    private val commands = Channel<suspend () -> Unit>(Channel.UNLIMITED)

    fun start(release: () -> Unit) {
        val worker = Executors.newSingleThreadExecutor { Thread(it, "DSperate") }.asCoroutineDispatcher()
        CoroutineScope(worker).launch {
            try {
                owner.withLock {
                    try {
                        for (command in commands) command()
                    } finally {
                        runCatching(release).onFailure(report)
                    }
                }
            } finally {
                worker.close()
            }
        }
    }

    fun <T> submit(action: suspend () -> T): Deferred<T> {
        val result = CompletableDeferred<T>()
        val accepted = commands.trySend {
            try {
                result.complete(action())
            } catch (error: Exception) {
                result.completeExceptionally(error)
            }
        }
        if (accepted.isFailure) result.cancel()
        return result
    }

    fun post(action: suspend () -> Unit) {
        commands.trySend { runCatching { action() }.onFailure(report) }
    }

    fun close() { commands.close() }

    private companion object {
        // Uma nova tela aguarda a liberação do JIT e da bateria da anterior.
        val owner = Mutex()
    }
}
