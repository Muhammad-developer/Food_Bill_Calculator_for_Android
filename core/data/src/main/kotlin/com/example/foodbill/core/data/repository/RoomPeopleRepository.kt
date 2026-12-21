package com.example.foodbill.core.data.repository

import com.example.foodbill.core.data.database.dao.PersonDao
import com.example.foodbill.core.data.mapper.toDomain
import com.example.foodbill.core.domain.model.Person
import com.example.foodbill.core.domain.repository.PeopleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.Collator
import java.util.Locale
import javax.inject.Inject

internal class RoomPeopleRepository @Inject constructor(
    private val personDao: PersonDao,
) : PeopleRepository {

    private val collator: Collator = Collator.getInstance(Locale.forLanguageTag("ru")).apply {
        strength = Collator.PRIMARY
    }

    override fun observePeople(): Flow<List<Person>> =
        personDao.observeAll().map { rows ->
            rows.map { it.toDomain() }.sortedWith(compareBy(collator) { it.name })
        }

    override suspend fun addPerson(name: String): Person {
        val normalized = requireNotNull(Person.normalizeName(name)) { "Person name must not be blank" }
        return personDao.insertIfAbsent(normalized).toDomain()
    }
}
