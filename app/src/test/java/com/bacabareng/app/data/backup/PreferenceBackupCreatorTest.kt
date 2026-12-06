package com.bacabareng.app.data.backup

import bacabareng.core.common.preference.Preference
import bacabareng.core.common.preference.PreferenceStore
import bacabareng.domain.source.model.StubSource
import bacabareng.domain.source.service.SourceManager
import com.bacabareng.app.data.backup.create.creators.PreferenceBackupCreator
import com.bacabareng.app.source.Source
import com.bacabareng.app.source.online.HttpSource
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

@Execution(ExecutionMode.CONCURRENT)
class PreferenceBackupCreatorTest {

    private val allPreferences = mapOf<String, Any>(
        "theme" to "dark",
        "__PRIVATE_track_token_1" to "oauth-json-with-access-and-refresh-token",
        "__PRIVATE_pref_mangasync_password_1" to "access-token-copied-to-password-column",
        "track_token_9" to "unprefixed-token-key",
        "__PRIVATE_pref_mangasync_username_1" to "someuser",
        "__APP_STATE_last_app_closed" to 123L,
    )

    private val creator = PreferenceBackupCreator(
        sourceManager = FakeSourceManager,
        preferenceStore = FakePreferenceStore(allPreferences),
    )

    @Test
    fun `createApp with private settings still excludes credential keys`() {
        val keys = creator.createApp(includePrivatePreferences = true).map { it.key }

        keys shouldContainExactlyInAnyOrder listOf(
            "theme",
            "__PRIVATE_pref_mangasync_username_1",
        )
    }

    @Test
    fun `createApp without private settings excludes private and credential keys`() {
        val keys = creator.createApp(includePrivatePreferences = false).map { it.key }

        keys shouldContainExactlyInAnyOrder listOf("theme")
    }

    @Test
    fun `isCredentialKey matches token keys with and without the private prefix`() {
        PreferenceBackupCreator.isCredentialKey("__PRIVATE_track_token_1") shouldBe true
        PreferenceBackupCreator.isCredentialKey("track_token_1") shouldBe true
        PreferenceBackupCreator.isCredentialKey("__PRIVATE_pref_mangasync_password_1") shouldBe true
        PreferenceBackupCreator.isCredentialKey("pref_mangasync_password_1") shouldBe true
        PreferenceBackupCreator.isCredentialKey("__PRIVATE_pref_mangasync_username_1") shouldBe false
        PreferenceBackupCreator.isCredentialKey("theme") shouldBe false
    }

    private class FakePreferenceStore(
        private val values: Map<String, *>,
    ) : PreferenceStore {
        override fun getString(key: String, defaultValue: String): Preference<String> =
            throw UnsupportedOperationException()

        override fun getLong(key: String, defaultValue: Long): Preference<Long> =
            throw UnsupportedOperationException()

        override fun getInt(key: String, defaultValue: Int): Preference<Int> =
            throw UnsupportedOperationException()

        override fun getFloat(key: String, defaultValue: Float): Preference<Float> =
            throw UnsupportedOperationException()

        override fun getBoolean(key: String, defaultValue: Boolean): Preference<Boolean> =
            throw UnsupportedOperationException()

        override fun getStringSet(key: String, defaultValue: Set<String>): Preference<Set<String>> =
            throw UnsupportedOperationException()

        override fun <T> getObjectFromString(
            key: String,
            defaultValue: T,
            serializer: (T) -> String,
            deserializer: (String) -> T,
        ): Preference<T> = throw UnsupportedOperationException()

        override fun <T> getObjectFromInt(
            key: String,
            defaultValue: T,
            serializer: (T) -> Int,
            deserializer: (Int) -> T,
        ): Preference<T> = throw UnsupportedOperationException()

        override fun <T> getObjectSetFromStringSet(
            key: String,
            defaultValue: Set<T>,
            serializer: (T) -> String,
            deserializer: (String) -> T?,
        ): Preference<Set<T>> = throw UnsupportedOperationException()

        override fun getAll(): Map<String, *> = values
    }

    private object FakeSourceManager : SourceManager {
        override val sources: Flow<List<Source>> = emptyFlow()

        override suspend fun get(sourceKey: Long): Source? =
            throw UnsupportedOperationException()

        override suspend fun getOrStub(sourceKey: Long): Source =
            throw UnsupportedOperationException()

        override suspend fun getAll(): List<Source> = emptyList()

        override suspend fun getOnlineSources(): List<HttpSource> =
            throw UnsupportedOperationException()

        override suspend fun getStubSources(): List<StubSource> =
            throw UnsupportedOperationException()
    }
}
