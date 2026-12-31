package com.sandesh.spliteasy.di

import com.sandesh.spliteasy.BuildConfig
import com.sandesh.spliteasy.data.remote.SessionInterceptor
import com.sandesh.spliteasy.data.remote.api.AuthApi
import com.sandesh.spliteasy.data.remote.api.FirstUseApi
import com.sandesh.spliteasy.data.remote.api.GroupsApi
import com.sandesh.spliteasy.data.remote.api.LedgerApi
import com.sandesh.spliteasy.data.remote.api.SocialApi
import com.sandesh.spliteasy.data.remote.api.TransactionsApi
import com.sandesh.spliteasy.data.repository.AuthRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Provider
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json {
        return Json {
            ignoreUnknownKeys = true
        }
    }

    @Provides
    @Singleton
    fun provideRetrofit(json: Json, okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    @Provides
    @Singleton
    fun provideAuthApi(retrofit: Retrofit): AuthApi {
        return retrofit.create(AuthApi::class.java)
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(authRepository: Provider<AuthRepository>): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(
                SessionInterceptor(
                    apiBaseUrl = BuildConfig.API_BASE_URL.toHttpUrl(),
                    currentToken = { authRepository.get().session.value?.token },
                    invalidateSession = { token, notify ->
                        authRepository.get().invalidateSession(token, notify)
                    },
                )
            )
            .build()

    @Provides
    @Singleton
    fun provideGroupsApi(retrofit: Retrofit): GroupsApi {
        return retrofit.create(GroupsApi::class.java)
    }

    @Provides
    @Singleton
    fun provideTransactionsApi(retrofit: Retrofit): TransactionsApi =
        retrofit.create(TransactionsApi::class.java)

    @Provides
    @Singleton
    fun provideSocialApi(retrofit: Retrofit): SocialApi = retrofit.create(SocialApi::class.java)

    @Provides
    @Singleton
    fun provideLedgerApi(retrofit: Retrofit): LedgerApi = retrofit.create(LedgerApi::class.java)

    @Provides
    @Singleton
    fun provideFirstUseApi(retrofit: Retrofit): FirstUseApi =
        retrofit.create(FirstUseApi::class.java)
}
