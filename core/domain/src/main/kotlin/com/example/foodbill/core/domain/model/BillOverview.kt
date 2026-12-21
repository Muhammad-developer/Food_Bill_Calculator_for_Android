package com.example.foodbill.core.domain.model

data class BillOverview(
    val people: List<Person>,
    val bill: Bill,
    val summary: BillSummary,
)
