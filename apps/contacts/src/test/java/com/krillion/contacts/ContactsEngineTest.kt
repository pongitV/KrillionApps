package com.krillion.contacts

import com.krillion.contacts.model.ContactItem
import com.krillion.contacts.model.ContactsDatabase
import com.krillion.contacts.model.ContactsEngine
import com.krillion.contacts.model.ContactsJsonCodec
import com.krillion.contacts.model.LabeledValue
import com.krillion.contacts.model.VCardCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ContactsEngineTest {
    @Test
    fun filtersSortsAndExtractsInitialsCleanly() {
        val alice = ContactItem(
            id = "c1",
            displayName = "Alice Silva",
            phones = listOf(LabeledValue("Mobile", "+55 11 99999-1111")),
            groups = setOf("Work"),
            isFavorite = true,
        )
        val bruno = ContactItem(
            id = "c2",
            displayName = "Bruno Costa",
            emails = listOf(LabeledValue("Work", "bruno@example.org")),
            organization = "Krillion",
        )
        val all = ContactsEngine.filterContacts(listOf(bruno, alice), query = "99999")
        assertEquals(listOf("c1"), all.map { it.id })
        assertEquals("AS", ContactsEngine.initials("Alice Maria Silva"))
        assertEquals(listOf("c2"), ContactsEngine.filterContacts(listOf(bruno, alice), query = "krillion").map { it.id })
    }

    @Test
    fun findsDuplicatesAndMergesPreservingAllFields() {
        val a = ContactItem(
            id = "1",
            displayName = "Ana Souza",
            phones = listOf(LabeledValue("Mobile", "+55 41 98888-0001")),
            groups = setOf("Friends"),
            updatedAt = 100L,
        )
        val b = ContactItem(
            id = "2",
            displayName = "Ana Souza",
            phones = listOf(LabeledValue("Work", "+55 41 97777-0002")),
            emails = listOf(LabeledValue("Personal", "ana@mail.com")),
            organization = "Studio",
            isFavorite = true,
            updatedAt = 200L,
        )
        val clusters = ContactsEngine.findDuplicateClusters(listOf(a, b))
        assertEquals(1, clusters.size)
        val merged = ContactsEngine.mergeContacts(clusters.first())
        assertEquals(2, merged.phones.size)
        assertEquals("ana@mail.com", merged.emails.first().value)
        assertTrue(merged.isFavorite)
        assertEquals(setOf("Friends"), merged.groups)
    }

    @Test
    fun roundTripsVCardAndJsonCodecs() {
        val contact = ContactItem(
            id = "k1",
            displayName = "Lucas Vincensi",
            phones = listOf(LabeledValue("CELL", "+55 11 91234-5678")),
            emails = listOf(LabeledValue("HOME", "lucas@krillion.org")),
            customFields = listOf(LabeledValue("Signal", "@lucas")),
            organization = "Krillion",
            jobTitle = "Maintainer",
            birthday = "1999-05-12",
            notes = "Open source; contributor",
            groups = setOf("Dev", "Core"),
            isFavorite = true,
        )
        val vcf = VCardCodec.exportVCard(listOf(contact))
        val parsedVcf = VCardCodec.importVCard(vcf)
        assertEquals(1, parsedVcf.size)
        assertEquals("Lucas Vincensi", parsedVcf.first().displayName)
        assertEquals("Krillion", parsedVcf.first().organization)
        assertEquals("Open source; contributor", parsedVcf.first().notes)
        assertEquals(setOf("Dev", "Core"), parsedVcf.first().groups)
        assertEquals("@lucas", parsedVcf.first().customFields.first().value)

        val db = ContactsDatabase(contacts = listOf(contact), groups = listOf("Dev", "Core"))
        val decodedJson = ContactsJsonCodec.decode(ContactsJsonCodec.encode(db))
        assertEquals(1, decodedJson.contacts.size)
        assertEquals("Maintainer", decodedJson.contacts.first().jobTitle)
        assertEquals("@lucas", decodedJson.contacts.first().customFields.first().value)
        assertTrue(ContactsEngine.toMarkdown(contact).contains("# Lucas Vincensi"))

        val upcoming = ContactsEngine.upcomingBirthdays(
            contacts = listOf(contact),
            today = LocalDate.of(2026, 5, 1),
            withinDays = 30,
        )
        assertEquals(1, upcoming.size)
        assertEquals(11L, upcoming.first().second)
    }
}
