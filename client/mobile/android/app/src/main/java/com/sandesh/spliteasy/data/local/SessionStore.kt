package com.sandesh.spliteasy.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.core.util.AtomicFile
import com.sandesh.spliteasy.data.remote.dto.LoginResponse
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileNotFoundException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/*
 *  This store implementation can be replaced with data store library
 * */
@Singleton
class SessionStore
@Inject
constructor(
    @ApplicationContext context: Context,
    var json: Json,
) {

    private val file = AtomicFile(File(context.noBackupFilesDir, FILE_NAME))

    private val mutex = Mutex()
    private val key: SecretKey by lazy { loadOrCreateKey() }

    suspend fun save(session: LoginResponse) {
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.ENCRYPT_MODE, key)

                val plainText = json.encodeToString(session).encodeToByteArray()
                val cipherText = cipher.doFinal(plainText)

                require(cipher.iv.size == IV_SIZE)

                val output = file.startWrite()
                try {
                    output.write(cipher.iv)
                    output.write(cipherText)
                    file.finishWrite(output)
                } catch (error: Exception) {
                    file.failWrite(output)
                    throw error
                }
            }
        }
    }

    private fun loadOrCreateKey(): SecretKey {
        val keyStore =
            KeyStore.getInstance(KEYSTORE).apply {
                load(null)
            }

        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator =
            KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                KEYSTORE,
            )

        generator.init(
            KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )

        return generator.generateKey()
    }

    suspend fun read(): LoginResponse? {
        return withContext(Dispatchers.IO) {
            mutex.withLock {
                val bytes =
                    try {
                        file.readFully()
                    } catch (_: FileNotFoundException) {
                        return@withLock null
                    }

                require(bytes.size > IV_SIZE + TAG_SIZE_BITS / Byte.SIZE_BITS)

                val iv =
                    bytes.copyOfRange(
                        fromIndex = 0,
                        toIndex = IV_SIZE,
                    )

                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(
                    Cipher.DECRYPT_MODE,
                    key,
                    GCMParameterSpec(TAG_SIZE_BITS, iv),
                )

                val plaintext =
                    cipher.doFinal(
                        bytes,
                        IV_SIZE,
                        bytes.size - IV_SIZE,
                    )

                json.decodeFromString<LoginResponse>(plaintext.decodeToString())
            }
        }
    }

    suspend fun clear() {
        withContext(Dispatchers.IO) {
            mutex.withLock {
                file.delete()
            }
        }
    }

    private companion object {
        const val FILE_NAME = "session.enc"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_SIZE = 12
        const val KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "spliteasy_session"
        const val TAG_SIZE_BITS = 128
    }
}
