package io.github.luannamorim.myday.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.luannamorim.myday.data.db.MyDayDatabase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MyDayDatabase =
        Room.databaseBuilder(context, MyDayDatabase::class.java, MyDayDatabase.NAME).build()

    @Provides fun provideActivityDao(db: MyDayDatabase) = db.activityDao()

    @Provides fun providePhraseDao(db: MyDayDatabase) = db.phraseDao()
}
