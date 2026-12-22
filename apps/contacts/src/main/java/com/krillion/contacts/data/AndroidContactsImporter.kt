package com.krillion.contacts.data

import android.content.Context
import android.provider.ContactsContract
import com.krillion.contacts.model.ContactItem
import com.krillion.contacts.model.LabeledValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Leitor opcional e somente leitura de contatos do sistema via [ContactsContract].
 * Invocado exclusivamente quando o usuário solicita importar contatos da agenda Android.
 */
object AndroidContactsImporter {
    suspend fun readDeviceContacts(context: Context): List<ContactItem> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val resultMap = LinkedHashMap<Long, MutableContactBuilder>()

        resolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            arrayOf(
                ContactsContract.Contacts._ID,
                ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
                ContactsContract.Contacts.STARRED,
            ),
            null,
            null,
            "${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} ASC",
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.Contacts._ID)
            val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
            val starIdx = cursor.getColumnIndex(ContactsContract.Contacts.STARRED)
            while (cursor.moveToNext()) {
                val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty().trim() else ""
                if (name.isEmpty()) continue
                val starred = starIdx >= 0 && cursor.getInt(starIdx) == 1
                resultMap[id] = MutableContactBuilder(displayName = name, isFavorite = starred)
            }
        }

        if (resultMap.isEmpty()) return@withContext emptyList()

        resolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.TYPE,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            val cidIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val typeIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.TYPE)
            while (cursor.moveToNext()) {
                val cid = if (cidIdx >= 0) cursor.getLong(cidIdx) else continue
                val num = if (numIdx >= 0) cursor.getString(numIdx).orEmpty().trim() else ""
                if (num.isEmpty()) continue
                val typeCode = if (typeIdx >= 0) cursor.getInt(typeIdx) else ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                val label = when (typeCode) {
                    ContactsContract.CommonDataKinds.Phone.TYPE_HOME -> "Home"
                    ContactsContract.CommonDataKinds.Phone.TYPE_WORK -> "Work"
                    else -> "Mobile"
                }
                resultMap[cid]?.phones?.add(LabeledValue(label = label, value = num))
            }
        }

        resolver.query(
            ContactsContract.CommonDataKinds.Email.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Email.CONTACT_ID,
                ContactsContract.CommonDataKinds.Email.ADDRESS,
                ContactsContract.CommonDataKinds.Email.TYPE,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            val cidIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Email.CONTACT_ID)
            val addrIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Email.ADDRESS)
            val typeIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Email.TYPE)
            while (cursor.moveToNext()) {
                val cid = if (cidIdx >= 0) cursor.getLong(cidIdx) else continue
                val addr = if (addrIdx >= 0) cursor.getString(addrIdx).orEmpty().trim() else ""
                if (addr.isEmpty()) continue
                val typeCode = if (typeIdx >= 0) cursor.getInt(typeIdx) else ContactsContract.CommonDataKinds.Email.TYPE_HOME
                val label = if (typeCode == ContactsContract.CommonDataKinds.Email.TYPE_WORK) "Work" else "Personal"
                resultMap[cid]?.emails?.add(LabeledValue(label = label, value = addr))
            }
        }

        resultMap.values.map { builder ->
            ContactItem(
                displayName = builder.displayName,
                phones = builder.phones.distinctBy { it.value },
                emails = builder.emails.distinctBy { it.value.lowercase() },
                isFavorite = builder.isFavorite,
            )
        }
    }

    private class MutableContactBuilder(
        val displayName: String,
        val isFavorite: Boolean,
        val phones: MutableList<LabeledValue> = mutableListOf(),
        val emails: MutableList<LabeledValue> = mutableListOf(),
    )
}
