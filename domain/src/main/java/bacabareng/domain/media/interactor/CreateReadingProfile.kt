package bacabareng.domain.media.interactor

import bacabareng.core.common.util.system.logcat
import bacabareng.domain.media.model.ReadingProfileSettings
import bacabareng.domain.media.model.ReadingProfileSettingsParser
import bacabareng.domain.media.repository.ReadingProfileRepository
import dev.zacsweers.metro.Inject
import logcat.LogPriority
import kotlin.time.Clock

@Inject
class CreateReadingProfile(
    private val profileRepository: ReadingProfileRepository,
) {

    suspend fun await(name: String, settings: ReadingProfileSettings): Result {
        if (name.isBlank()) return Result.InvalidName
        val settingsJson = settings.toJson()
        if (ReadingProfileSettingsParser.parse(settingsJson) == null) return Result.InvalidSettings
        return try {
            val id = profileRepository.insert(
                name = name.trim(),
                settingsJson = settingsJson,
                isDefault = false,
                createdAt = Clock.System.now(),
            )
            Result.Success(id)
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            Result.InternalError(e)
        }
    }

    sealed interface Result {
        data class Success(val profileId: Long) : Result
        data object InvalidName : Result
        data object InvalidSettings : Result
        data class InternalError(val error: Throwable) : Result
    }
}
