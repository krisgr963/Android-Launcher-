package com.example.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.example.model.ContactMatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Optional, permission-gated contact lookup for one-tap call & SMS actions in Universal Search.
 */
object ContactsSearchHelper {

    fun hasReadContactsPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun searchContacts(
        context: Context,
        query: String,
        limit: Int = 5
    ): List<ContactMatch> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2 || !hasReadContactsPermission(context)) {
            return@withContext emptyList()
        }

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone._ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ? OR " +
            "${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
        val pattern = "%$trimmed%"
        val args = arrayOf(pattern, pattern)

        val seenNumbers = mutableSetOf<String>()
        val results = mutableListOf<ContactMatch>()

        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                selection,
                args,
                "${ContactsContract.CommonDataKinds.Phone.TIMES_CONTACTED} DESC, " +
                    "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone._ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

                while (cursor.moveToNext() && results.size < limit) {
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                    val rawNumber = if (numIdx >= 0) cursor.getString(numIdx)?.trim().orEmpty() else ""
                    if (name.isEmpty() || rawNumber.isEmpty()) continue
                    val normNumber = rawNumber.filter { it.isDigit() || it == '+' }
                    if (normNumber.isNotEmpty() && !seenNumbers.add(normNumber)) continue
                    val id = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else normNumber
                    results.add(
                        ContactMatch(
                            id = id,
                            displayName = name,
                            phoneNumber = rawNumber
                        )
                    )
                }
            }
        }
        results
    }
}
