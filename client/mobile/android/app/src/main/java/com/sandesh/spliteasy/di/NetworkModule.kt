package com.sandesh.spliteasy.di

import com.sandesh.spliteasy.BuildConfig
import com.sandesh.spliteasy.data.remote.api.AuthApi
import com.sandesh.spliteasy.data.remote.api.GroupsApi
import com.sandesh.spliteasy.data.repository.AuthRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import javax.inject.Provider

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
            .addConverterFactory(
                json.asConverterFactory(
                    "application/json".toMediaType(),
                ),
            )
            .build()
    }

    @Provides
    @Singleton
    fun provideAuthApi(retrofit: Retrofit): AuthApi {
        return retrofit.create(AuthApi::class.java)
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authRepository: Provider<AuthRepository>,
    ): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                val token = authRepository.get().session.value?.token

                val authenticatedRequest =
                    if (token != null && request.header("Authorization") == null) {
                        request.newBuilder()
                            .header("Authorization", "Bearer $token")
                            .build()
                    } else {
                        request
                    }

                chain.proceed(authenticatedRequest)
            }
            .build()
    }


    @Provides
    @Singleton
    fun provideGroupsApi(retrofit: Retrofit): GroupsApi {
        return retrofit
            .create(GroupsApi::class.java)
    }
}
