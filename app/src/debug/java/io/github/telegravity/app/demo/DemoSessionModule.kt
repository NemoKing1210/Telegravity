package io.github.telegravity.app.demo

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Debug-only binding: release builds have no [DemoSessionProvider] on the graph. */
@Module
@InstallIn(SingletonComponent::class)
abstract class DemoSessionModule {

    @Binds
    @Singleton
    abstract fun bindDemoSessionProvider(impl: DemoSessionProviderImpl): DemoSessionProvider
}
