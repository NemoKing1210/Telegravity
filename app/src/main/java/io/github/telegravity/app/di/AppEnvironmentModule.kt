package io.github.telegravity.app.di

import android.content.Context
import android.os.Build
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.telegravity.app.BuildConfig
import io.github.telegravity.core.telegram.TelegramAppInfo
import io.github.telegravity.core.telegram.TelegramCredentials
import io.github.telegravity.core.telegram.session.FileTdLibPathsProvider
import io.github.telegravity.core.telegram.session.TdLibPathsProvider
import java.io.File
import java.util.Locale
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppEnvironmentModule {
    @Provides
    @Singleton
    fun provideTelegramCredentials(): TelegramCredentials = TelegramCredentials(
        apiId = BuildConfig.TELEGRAM_API_ID,
        apiHash = BuildConfig.TELEGRAM_API_HASH
    )

    @Provides
    @Singleton
    fun provideTdLibPathsProvider(@ApplicationContext context: Context): TdLibPathsProvider =
        FileTdLibPathsProvider(File(context.filesDir, "tdlib"))

    @Provides
    @Singleton
    fun provideTelegramAppInfo(): TelegramAppInfo = TelegramAppInfo(
        versionName = BuildConfig.VERSION_NAME,
        systemLanguage = Locale.getDefault().language,
        deviceModel = Build.MODEL ?: "Android TV",
        systemVersion = "Android ${Build.VERSION.RELEASE}"
    )
}
