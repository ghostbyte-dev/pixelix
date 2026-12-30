package com.daniebeler.pfpixelix.domain.service.file

import androidx.datastore.core.ReadScope
import androidx.datastore.core.Storage
import androidx.datastore.core.StorageConnection
import androidx.datastore.core.WriteScope
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.core.okio.WebLocalStorage
import kotlinx.browser.localStorage
import okio.Buffer
import kotlin.io.encoding.Base64

/**
 * [WebLocalStorage] with its own Base64 encoding on write.
 *
 * DataStore 1.3.0 calls the `ByteString.base64()` overload that Okio 3.18+ only keeps for binary
 * compatibility. For segmented byte strings (4096 bytes and more) that overload returns an empty
 * string, so e.g. storing two Pixelfed sessions would silently erase all of them.
 * The stored format is identical, so this can be replaced by [WebLocalStorage] once that is fixed.
 */
internal class LocalStorage<T>(
    private val name: String,
    private val serializer: OkioSerializer<T>
) : Storage<T> {
    private val delegate = WebLocalStorage(serializer = serializer, name = name)

    override fun createConnection(): StorageConnection<T> =
        Connection(delegate.createConnection())

    private inner class Connection(
        private val connection: StorageConnection<T>
    ) : StorageConnection<T> by connection {
        override suspend fun writeScope(block: suspend WriteScope<T>.() -> Unit) {
            connection.writeScope { block(Scope(this)) }
        }
    }

    private inner class Scope(scope: WriteScope<T>) : WriteScope<T>, ReadScope<T> by scope {
        override suspend fun writeData(value: T) {
            val buffer = Buffer()
            serializer.writeTo(value, buffer)
            localStorage.setItem(name, Base64.encode(buffer.readByteArray()))
        }
    }
}
