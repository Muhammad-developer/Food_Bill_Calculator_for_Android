package com.example.foodbill.core.report.di

import com.example.foodbill.core.domain.repository.BillReportExporter
import com.example.foodbill.core.report.PngBillReportExporter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal interface ReportModule {

    @Binds
    fun bindBillReportExporter(exporter: PngBillReportExporter): BillReportExporter
}
