package com.ipvio.stream

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Response

/**
 * T-587: sends the request, reads the answer with [read] and closes it. Blocks the thread like `execute()`, so call it on a
 * background thread, but ends with the coroutine: when the title is left, the connection is closed and the thread is free. Before,
 * the request went on to the end or the timeout. The caller then gets a CancellationException, never an IOException, so a
 * cancelled request is not taken for a failed one. A name look-up that is under way cannot be stopped.
 */
suspend fun <T> Call.readCancellable(read: (Response) -> T): T = suspendCancellableCoroutine { cont ->
    cont.invokeOnCancellation { cancel() }
    cont.resumeWith(runCatching { execute().use(read) })
}
