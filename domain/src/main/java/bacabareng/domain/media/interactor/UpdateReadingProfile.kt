package bacabareng.domain.media.interactor

import bacabareng.core.common.util.system.logcat
import bacabareng.domain.media.model.ReadingProfile
import bacabareng.domain.media.model.ReadingProfileSettings
import bacabareng.domain.media.model.ReadingProfileSettingsParser
import bacabareng.domain.media.repository.ReadingProfileRepository
import dev.zacsweers.metro.Inject
import logcat.LogPriority
import kotlin.time.Clock

@Inject
class UpdateReadingProfile(
    private val profileRepository: ReadingProfileRepository,
) {

    suspend fun await(profile: ReadingProfile, name: String, settings: ReadingProfileSettings): Result {
        if (name.isBlank()) return Result.InvalidName
        val settingsJson = settings.toJson()
        if (ReadingProfileSettingsParser.parse(settingsJson) == null) return Result.InvalidSettings
        return try {
            if (profileRepository.getById(profile.id) == null) return Result.NotFound
            profileRepository.update(
                id = profile.id,
                name = name.trim(),
                settingsJson = settingsJson,
                updatedAt = Clock.System.now(),
            )
            Result.Success
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            Result.InternalError(e)
        }
    }

    sealed interface Result {
        data object Success : Result
        data object InvalidName : Result
        data object InvalidSettings : Result
        data object NotFound : Result
        data class InternalError(val error: Throwable) : Result
    }
}
