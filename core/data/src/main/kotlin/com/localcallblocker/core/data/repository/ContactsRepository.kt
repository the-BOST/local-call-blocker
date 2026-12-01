package com.localcallblocker.core.data.repository

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Reads phone numbers from the address book. Numbers are preloaded into the rule
 * snapshot's contact set so CONTACT matching needs no ContentResolver query on
 * the (main-thread, time-boxed) evaluation path.
 *
 * If READ_CONTACTS is not granted, queries return empty (never throws).
 */
class ContactsRepository(private val context: Context) {

    fun getContactNumbers(): List<String> {
        val numbers = ArrayList<String>()
        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                null,
                null,
                null,
            )?.use { cursor ->
                val col = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                if (col >= 0) {
                    while (cursor.moveToNext()) {
                        cursor.getString(col)?.takeIf { it.isNotBlank() }?.let(numbers::add)
                    }
                }
            }
        } catch (e: SecurityException) {
            // Permission not granted yet — treat as an empty address book.
        }
        return numbers
    }

    /**
     * Emits the current contact numbers, then re-emits whenever the book changes.
     *
     * When READ_CONTACTS is not granted, [getContactNumbers] returns empty and
     * registering the observer would throw SecurityException — so we skip
     * registration gracefully. Contacts are then picked up on the next snapshot
     * rebuild (rule/settings change or app restart) once the permission is
     * granted.
     */
    fun observeContactNumbers(): Flow<List<String>> = callbackFlow {
        trySend(getContactNumbers())
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(getContactNumbers())
            }
        }
        val registered = try {
            context.contentResolver.registerContentObserver(
                ContactsContract.Contacts.CONTENT_URI,
                true,
                observer,
            )
            true
        } catch (e: SecurityException) {
            // Permission not granted yet — no observer, empty contact set.
            false
        }
        awaitClose {
            if (registered) runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }
}
