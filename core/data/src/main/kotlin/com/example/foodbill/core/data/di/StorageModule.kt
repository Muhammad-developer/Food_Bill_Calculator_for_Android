package com.example.foodbill.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.example.foodbill.core.data.database.FoodBillDatabase
import com.example.foodbill.core.data.database.dao.BillDao
import com.example.foodbill.core.data.database.dao.PersonDao
import com.example.foodbill.core.data.database.migration.Migration1To2
import com.example.foodbill.core.data.database.migration.Migration2To3
import com.example.foodbill.core.data.database.seed.SeedPeopleCallback
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object StorageModule {

    private const val PREFERENCES_NAME = "settings"

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FoodBillDatabase =
        Room.databaseBuilder(context, FoodBillDatabase::class.java, FoodBillDatabase.NAME)
            .addMigrations(Migration1To2, Migration2To3)
            .addCallback(SeedPeopleCallback())
            .build()

    @Provides
    @Singleton
    fun providePreferences(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(PREFERENCES_NAME) }

    @Provides
    fun providePersonDao(database: FoodBillDatabase): PersonDao = database.personDao()

    @Provides
    fun provideBillDao(database: FoodBillDatabase): BillDao = database.billDao()
}
