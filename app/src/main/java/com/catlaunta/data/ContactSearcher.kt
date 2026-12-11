package com.catlaunta.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ContactHit(
    val name: String,
    val number: String,
)

/** Optional contact matches for the search screen (permission-gated). */
object ContactSearcher {

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS,
        ) == PackageManager.PERMISSION_GRANTED

    suspend fun search(context: Context, query: String): List<ContactHit> =
        withContext(Dispatchers.IO) {
            if (!hasPermission(context) || query.isBlank()) return@withContext emptyList()
            runCatching {
                val projection = arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                )
                val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
                val args = arrayOf("%${query.trim()}%")
                val results = mutableListOf<ContactHit>()
                context.contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    projection,
                    selection,
                    args,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC",
                )?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    )
                    val numberIndex = cursor.getColumnIndex(
                        ContactsContract.CommonDataKinds.Phone.NUMBER,
                    )
                    while (cursor.moveToNext() && results.size < 5) {
                        val name = if (nameIndex >= 0) cursor.getString(nameIndex) else null
                        val number = if (numberIndex >= 0) cursor.getString(numberIndex) else null
                        if (!name.isNullOrBlank() && SearchRanker.contactMatches(name, query)) {
                            results += ContactHit(name = name, number = number.orEmpty())
                        }
                    }
                }
                results.distinctBy { it.name }
            }.getOrDefault(emptyList())
        }
}
