package com.mosman.wird.audio

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Runs one long native call at a time, and can really stop it.
 *
 * ⚠ Cancelling a coroutine does nothing to C code that is already running. The recitation check's
 * six-minute limit gave up waiting while Whisper carried on, and recording again loaded a second
 * copy of the model beside it. So cancelling now also raises a flag that the native side reads
 * ([setAbort]), and the next run waits for the last one to let go.
 */
class AbortableRun(private val setAbort: (Boolean) -> Unit) {

    private val turn = Mutex()

    suspend fun <T> run(block: suspend () -> T): T = turn.withLock {
        setAbort(false)
        coroutineScope {
            // Unconfined and undispatched: the flag goes up on whichever thread cancels, even when
            // every worker thread is busy in native code, and even if we were cancelled already.
            val watcher = launch(Dispatchers.Unconfined, CoroutineStart.UNDISPATCHED) {
                try {
                    awaitCancellation()
                } finally {
                    setAbort(true)
                }
            }
            try {
                block()
            } finally {
                watcher.cancel()
            }
        }
    }
}
