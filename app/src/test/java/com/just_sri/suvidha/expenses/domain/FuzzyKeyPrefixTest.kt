package com.just_sri.suvidha.expenses.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FuzzyKeyPrefixTest {
    private data class Person(val name: String, val key: String?)

    private val inputPeople: List<Person> = listOf(Person("Asha", "144c2a5cdeadbeef"), Person("Ravi", "5af259aa00"), Person("Noor", null))

    @Test
    fun keyPrefixFindsFriend() {
        val actualNames: List<String> = Fuzzy.rankByNameOrKey("144C", inputPeople, { it.name }, { it.key }).map { it.name }
        assertEquals(listOf("Asha"), actualNames)
    }

    @Test
    fun shortQueryDoesNotMatchKeys() {
        val actualNames: List<String> = Fuzzy.rankByNameOrKey("5af", inputPeople, { it.name }, { it.key }).map { it.name }
        assertEquals(emptyList<String>(), actualNames)
    }

    @Test
    fun nameMatchComesBeforeKeyMatchWithoutDuplicates() {
        val inputPerson: Person = Person("abcd", "abcd1234")
        val actualPeople: List<Person> = Fuzzy.rankByNameOrKey("abcd", listOf(inputPerson), { it.name }, { it.key })
        assertEquals(listOf(inputPerson), actualPeople)
    }
}
