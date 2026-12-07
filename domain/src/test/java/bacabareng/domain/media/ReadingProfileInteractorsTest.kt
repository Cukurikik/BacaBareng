package bacabareng.domain.media

import bacabareng.domain.media.interactor.AssignReadingProfile
import bacabareng.domain.media.interactor.CreateReadingProfile
import bacabareng.domain.media.interactor.DeleteReadingProfile
import bacabareng.domain.media.interactor.GetAssignedProfileSettings
import bacabareng.domain.media.interactor.GetAssignedReadingProfile
import bacabareng.domain.media.interactor.GetEffectiveReadingSettings
import bacabareng.domain.media.interactor.GetReadingProfiles
import bacabareng.domain.media.interactor.UnassignReadingProfile
import bacabareng.domain.media.interactor.UpdateReadingProfile
import bacabareng.domain.media.model.MediaProfileAssignment
import bacabareng.domain.media.model.ReadingProfile
import bacabareng.domain.media.model.ReadingProfileSettings
import bacabareng.domain.media.model.ResolvedReadingSettings
import bacabareng.domain.media.repository.ReadingProfileRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class ReadingProfileInteractorsTest {

    private val global = ResolvedReadingSettings(
        readingMode = 2,
        imageScaleType = 1,
        zoomStart = 1,
        cropBorders = false,
        cropBordersWebtoon = false,
        webtoonSidePadding = 0,
        navigationModePager = 0,
        navigationModeWebtoon = 0,
    )

    private class FakeReadingProfileRepository : ReadingProfileRepository {
        private var nextId = 1L
        val profiles = mutableMapOf<Long, ReadingProfile>()
        val assignments = mutableListOf<MediaProfileAssignment>()

        override suspend fun getAll(): List<ReadingProfile> {
            return profiles.values.sortedBy { it.name }
        }

        override suspend fun getById(id: Long): ReadingProfile? = profiles[id]

        override suspend fun getAssignments(profileId: Long): List<MediaProfileAssignment> {
            return assignments.filter { it.profileId == profileId }
        }

        override suspend fun getAssignmentFor(mediaKind: String, localId: Long): MediaProfileAssignment? {
            return assignments.firstOrNull { it.mediaKind == mediaKind && it.localId == localId }
        }

        override suspend fun insert(
            name: String,
            settingsJson: String,
            isDefault: Boolean,
            createdAt: Instant,
        ): Long {
            if (profiles.values.any { it.name == name }) error("UNIQUE constraint failed: name")
            val id = nextId++
            profiles[id] = ReadingProfile(id, name, settingsJson, isDefault, createdAt, null, 1, null)
            return id
        }

        override suspend fun update(id: Long, name: String, settingsJson: String, updatedAt: Instant) {
            val existing = profiles[id] ?: return
            if (profiles.values.any { it.id != id && it.name == name }) {
                error("UNIQUE constraint failed: name")
            }
            profiles[id] = existing.copy(
                name = name,
                settingsJson = settingsJson,
                updatedAt = updatedAt,
                rowVersion = existing.rowVersion + 1,
            )
        }

        override suspend fun assign(mediaKind: String, localId: Long, profileId: Long) {
            assignments.removeAll { it.mediaKind == mediaKind && it.localId == localId }
            assignments.add(MediaProfileAssignment(mediaKind, localId, profileId))
        }

        override suspend fun unassign(mediaKind: String, localId: Long) {
            assignments.removeAll { it.mediaKind == mediaKind && it.localId == localId }
        }

        override suspend fun delete(id: Long) {
            profiles.remove(id)
            assignments.removeAll { it.profileId == id }
        }
    }

    private fun setup(): TestSetup {
        val repository = FakeReadingProfileRepository()
        return TestSetup(
            repository = repository,
            create = CreateReadingProfile(repository),
            update = UpdateReadingProfile(repository),
            delete = DeleteReadingProfile(repository),
            assign = AssignReadingProfile(repository),
            unassign = UnassignReadingProfile(repository),
            getProfiles = GetReadingProfiles(repository),
            getAssigned = GetAssignedProfileSettings(GetAssignedReadingProfile(repository)),
            getAssignedProfile = GetAssignedReadingProfile(repository),
            getEffective = GetEffectiveReadingSettings(
                GetAssignedProfileSettings(GetAssignedReadingProfile(repository)),
            ),
        )
    }

    private data class TestSetup(
        val repository: FakeReadingProfileRepository,
        val create: CreateReadingProfile,
        val update: UpdateReadingProfile,
        val delete: DeleteReadingProfile,
        val assign: AssignReadingProfile,
        val unassign: UnassignReadingProfile,
        val getProfiles: GetReadingProfiles,
        val getAssigned: GetAssignedProfileSettings,
        val getAssignedProfile: GetAssignedReadingProfile,
        val getEffective: GetEffectiveReadingSettings,
    )

    @Test
    fun `blank name is refused`() = runTest {
        val setup = setup()
        setup.create.await("   ", ReadingProfileSettings(readingMode = 4)) shouldBe
            CreateReadingProfile.Result.InvalidName
    }

    @Test
    fun `created profile is listed with its settings`() = runTest {
        val setup = setup()
        val result = setup.create.await("Malam", ReadingProfileSettings(readingMode = 4))
        val id = (result as CreateReadingProfile.Result.Success).profileId
        val profiles = setup.getProfiles.await()
        profiles.size shouldBe 1
        profiles.first().id shouldBe id
        profiles.first().name shouldBe "Malam"
        setup.getAssigned.await("manga", 7) shouldBe null
    }

    @Test
    fun `duplicate name is an internal error, not a second profile`() = runTest {
        val setup = setup()
        val first = setup.create.await("Malam", ReadingProfileSettings())
        (first is CreateReadingProfile.Result.Success) shouldBe true
        val second = setup.create.await("Malam", ReadingProfileSettings())
        (second is CreateReadingProfile.Result.InternalError) shouldBe true
        setup.getProfiles.await().size shouldBe 1
    }

    @Test
    fun `assigning an unknown profile is not found`() = runTest {
        val setup = setup()
        setup.assign.await("manga", 7, profileId = 99) shouldBe AssignReadingProfile.Result.NotFound
        setup.getAssigned.await("manga", 7) shouldBe null
    }

    @Test
    fun `assigning a profile makes it the title's effective settings`() = runTest {
        val setup = setup()
        val id = (
            setup.create.await("Malam", ReadingProfileSettings(readingMode = 4)) as
                CreateReadingProfile.Result.Success
            ).profileId
        setup.assign.await("manga", 7, id) shouldBe AssignReadingProfile.Result.Success
        setup.getAssigned.await("manga", 7) shouldBe ReadingProfileSettings(readingMode = 4)
        val effective = setup.getEffective.await("manga", 7, global, mangaReadingModeFlag = 0)
        effective.readingMode shouldBe 4
        effective.imageScaleType shouldBe 1
        // Another title is untouched.
        setup.getEffective.await("manga", 8, global, mangaReadingModeFlag = 0) shouldBe global
    }

    @Test
    fun `per-manga reading mode wins over the assigned profile`() = runTest {
        val setup = setup()
        val id = (
            setup.create.await("Malam", ReadingProfileSettings(readingMode = 4)) as
                CreateReadingProfile.Result.Success
            ).profileId
        setup.assign.await("manga", 7, id)
        val effective = setup.getEffective.await("manga", 7, global, mangaReadingModeFlag = 1)
        effective.readingMode shouldBe 1
    }

    @Test
    fun `reassigning a title moves it to the new profile`() = runTest {
        val setup = setup()
        val first = (
            setup.create.await("Satu", ReadingProfileSettings(readingMode = 4)) as
                CreateReadingProfile.Result.Success
            ).profileId
        val second = (
            setup.create.await("Dua", ReadingProfileSettings(readingMode = 1)) as
                CreateReadingProfile.Result.Success
            ).profileId
        setup.assign.await("manga", 7, first)
        setup.assign.await("manga", 7, second)
        setup.getEffective.await("manga", 7, global, mangaReadingModeFlag = 0).readingMode shouldBe 1
        setup.repository.getAssignments(first) shouldBe emptyList()
    }

    @Test
    fun `unassigning returns the title to the global preferences`() = runTest {
        val setup = setup()
        val id = (
            setup.create.await("Malam", ReadingProfileSettings(readingMode = 4)) as
                CreateReadingProfile.Result.Success
            ).profileId
        setup.assign.await("manga", 7, id)
        setup.unassign.await("manga", 7) shouldBe UnassignReadingProfile.Result.Success
        setup.getAssigned.await("manga", 7) shouldBe null
        setup.getEffective.await("manga", 7, global, mangaReadingModeFlag = 0) shouldBe global
    }

    @Test
    fun `updating a profile changes what its titles read with`() = runTest {
        val setup = setup()
        val id = (
            setup.create.await("Malam", ReadingProfileSettings(readingMode = 4)) as
                CreateReadingProfile.Result.Success
            ).profileId
        setup.assign.await("manga", 7, id)
        val profile = setup.getProfiles.awaitProfile(id)!!
        setup.update.await(profile, "Malam baru", ReadingProfileSettings(readingMode = 1)) shouldBe
            UpdateReadingProfile.Result.Success
        setup.getEffective.await("manga", 7, global, mangaReadingModeFlag = 0).readingMode shouldBe 1
        setup.getProfiles.awaitProfile(id)?.name shouldBe "Malam baru"
    }

    @Test
    fun `updating with a blank name is refused`() = runTest {
        val setup = setup()
        val id = (
            setup.create.await("Malam", ReadingProfileSettings()) as
                CreateReadingProfile.Result.Success
            ).profileId
        val profile = setup.getProfiles.awaitProfile(id)!!
        setup.update.await(profile, " ", ReadingProfileSettings()) shouldBe
            UpdateReadingProfile.Result.InvalidName
    }

    @Test
    fun `updating an unknown profile is not found`() = runTest {
        val setup = setup()
        val ghost = ReadingProfile(
            id = 99,
            name = "Hantu",
            settingsJson = """{"v":1}""",
            isDefault = false,
            createdAt = Instant.fromEpochMilliseconds(0),
            updatedAt = null,
            rowVersion = 1,
            updatedBy = null,
        )
        setup.update.await(ghost, "Hantu baru", ReadingProfileSettings()) shouldBe
            UpdateReadingProfile.Result.NotFound
        setup.getProfiles.await() shouldBe emptyList()
    }

    @Test
    fun `deleting an unknown profile is not found`() = runTest {
        val setup = setup()
        setup.delete.await(99) shouldBe DeleteReadingProfile.Result.NotFound
        setup.getProfiles.await() shouldBe emptyList()
    }

    @Test
    fun `deleting a profile returns its titles to the global preferences`() = runTest {
        val setup = setup()
        val id = (
            setup.create.await("Malam", ReadingProfileSettings(readingMode = 4)) as
                CreateReadingProfile.Result.Success
            ).profileId
        setup.assign.await("manga", 7, id)
        setup.delete.await(id) shouldBe DeleteReadingProfile.Result.Success
        setup.getAssigned.await("manga", 7) shouldBe null
        setup.getEffective.await("manga", 7, global, mangaReadingModeFlag = 0) shouldBe global
        setup.getProfiles.await() shouldBe emptyList()
    }

    @Test
    fun `assigned profile is still returned when its settings are corrupt`() = runTest {
        val setup = setup()
        val id = setup.repository.insert(
            name = "Rusak",
            settingsJson = "{broken",
            isDefault = false,
            createdAt = Instant.fromEpochMilliseconds(0),
        )
        setup.assign.await("manga", 7, id)
        // The profile itself is returned so the UI can show it as broken;
        // only its settings resolve to null.
        setup.getAssignedProfile.await("manga", 7)?.id shouldBe id
        setup.getAssigned.await("manga", 7) shouldBe null
    }

    @Test
    fun `corrupt stored settings fall back to global, not a crash`() = runTest {
        val setup = setup()
        val id = setup.repository.insert(
            name = "Rusak",
            settingsJson = "{broken",
            isDefault = false,
            createdAt = Instant.fromEpochMilliseconds(0),
        )
        setup.assign.await("manga", 7, id)
        setup.getAssigned.await("manga", 7) shouldBe null
        setup.getEffective.await("manga", 7, global, mangaReadingModeFlag = 0) shouldBe global
    }

    @Test
    fun `deleting an assigned profile never invents a factory default`() = runTest {
        val setup = setup()
        val globalWithWebtoon = global.copy(readingMode = 4)
        val id = (
            setup.create.await("Malam", ReadingProfileSettings(readingMode = 1)) as
                CreateReadingProfile.Result.Success
            ).profileId
        setup.assign.await("manga", 7, id)
        setup.delete.await(id)
        // The title falls back to the user's global (webtoon here), not to
        // the app's factory default (right-to-left, flag 2).
        setup.getEffective.await("manga", 7, globalWithWebtoon, mangaReadingModeFlag = 0) shouldBe
            globalWithWebtoon
    }
}
