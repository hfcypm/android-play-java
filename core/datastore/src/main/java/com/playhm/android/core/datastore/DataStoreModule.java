package com.playhm.android.core.datastore;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import dagger.Binds;
import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;
import javax.inject.Singleton;

@Module
@InstallIn(SingletonComponent.class)
public abstract class DataStoreModule {
    @Binds
    @Singleton
    public abstract PlayHmPreferencesDataSource bindPreferencesDataSource(
        DefaultPlayHmPreferencesDataSource impl
    );

    @Provides
    @Singleton
    @NonNull
    public static SharedPreferences provideSharedPreferences(@ApplicationContext @NonNull Context context) {
        return context.getSharedPreferences(
            DefaultPlayHmPreferencesDataSource.PREFS_NAME,
            Context.MODE_PRIVATE
        );
    }
}
