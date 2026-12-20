package com.sajanrana.mrplayer.di

import android.content.Context
import com.sajanrana.mrplayer.data.db.BookmarkDao
import com.sajanrana.mrplayer.data.db.LibraryDao
import com.sajanrana.mrplayer.data.db.MrPlayerDatabase
import com.sajanrana.mrplayer.data.db.PlaylistDao
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MrPlayerDatabase =
        MrPlayerDatabase.get(context)

    @Provides
    @Singleton
    fun provideLibraryDao(db: MrPlayerDatabase): LibraryDao = db.libraryDao()

    @Provides
    @Singleton
    fun provideBookmarkDao(db: MrPlayerDatabase): BookmarkDao = db.bookmarkDao()

    @Provides
    @Singleton
    fun providePlaylistDao(db: MrPlayerDatabase): PlaylistDao = db.playlistDao()
}
