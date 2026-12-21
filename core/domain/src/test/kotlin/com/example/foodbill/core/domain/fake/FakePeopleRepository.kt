package com.example.foodbill.core.domain.fake

import com.example.foodbill.core.domain.model.Person
import com.example.foodbill.core.domain.repository.PeopleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakePeopleRepository(initial: List<String> = emptyList()) : PeopleRepository {

    private val people = MutableStateFlow(initial.mapIndexed { index, name -> Person(index + 1L, name) })

    override fun observePeople(): Flow<List<Person>> = people

    override suspend fun addPerson(name: String): Person {
        people.value.firstOrNull { it.name == name }?.let { return it }
        val person = Person(people.value.size + 1L, name)
        people.update { it + person }
        return person
    }
}
