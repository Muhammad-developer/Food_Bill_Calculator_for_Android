package com.example.foodbill.core.domain.repository

import com.example.foodbill.core.domain.model.Person
import kotlinx.coroutines.flow.Flow

interface PeopleRepository {

    fun observePeople(): Flow<List<Person>>

    suspend fun addPerson(name: String): Person
}
