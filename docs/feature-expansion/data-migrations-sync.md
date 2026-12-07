# Data, Migrations & Sync — Stage 3

Stage 3 lays the persistence foundation for the 30-feature expansion
(design: `05-data-model-and-migrations.md`). Schema v21–v24, all
additive. Nothing in this stage changes what the user sees yet — the
anime/drama screens, universal search and sync transport land in later
stages. What it does change: the database can now hold anime, drama,
cross-provider identity, collections, activity and reading profiles,
and backups carry them too.

## Schema versions

| Version | Content |
|---|---|
| v21 | Sync columns (`updated_at`, `row_version`, `updated_by`) on manga/chapter/history/manga_track + `sync_outbox`, `sync_applied_op`, `sync_state`; 3 views recreated byte-identical |
| v22 | `external_id_mapping`, `media_title`, `media_relation` + `manga.normalized_title`; views recreated unchanged |
| v23 | 8 anime/drama tables + indexes. No Anoboy/Jucelebrity data migration in SQL; no view touch |
| v24 | `collection_rule`, `media_enrichment`, `media_availability`, `activity_event`, `manga_genre`, `reading_profile`, `media_profile` + indexes; no view touch |
| v25 | F03 evaluation indexes only (`manga_source_id_index`, `manga_library_status_index`, `chapter_manga_unread_index`); `collection_rule` unchanged — see "v25" section below. No view touch |

Every new table has a matching `.sq` file, so `Schema.create` (fresh
install) and `Schema.migrate` (upgrade) produce identical schemas —
verified by `MigrationCreateEqualsMigrateTest` and, locally, by the
`/tmp/verify_migrations.py` harness (create == migrate, 79 objects at
v24).

## Contract deviations (reported to the coordinator)

1. **Design §8.3 assumed `migrate(driver, 0, 20)` works.** It does not:
   `1.sqm` updates `manga_sync` and `2.sqm` alters `mangas` — the 1–20
   chain assumes the legacy Mihon schema already exists and fails on an
   empty database. The migration test fixture therefore builds v20 from
   a frozen snapshot (`data/src/test/resources/.../v20-schema.sql`,
   extracted from the v20 `.sq` files) and sets `PRAGMA user_version =
   20`. The chain under test is 20 → 24.
2. **D-08 scope note.** The test-dependency commit also added
   `kotlinx-coroutines-test` and the JUnit Platform launcher, mirroring
   the domain/app modules — the design §8.2 named only the test bundle
   and the SQLite driver.
3. **`updated_by` is NULL, not the device id.** `installationId` lives
   in the app module (`BasePreferences`); the data module cannot see
   it. Repositories pass `updated_by = null` (unknown writer, never an
   empty string) until Stage 4 wires the device id. No outbox rows are
   written in Stage 3, so the deterministic `op_id` rule (R10) is not
   violated.
   **FIXED Stage 5 (Agent 08, F07):** `installationId` is now bound into
   the data module via `SyncDeviceIdProvider` (provided from
   `BasePreferences.installationId` in `SyncBindings.kt`); repositories
   write `updated_by` = device id and an outbox row with a deterministic
   `SyncOpId.build` op id on every user-state change — see
   `docs/feature-expansion/stage5-completion-f07.md`.

## Versioning rules (§4.7)

- A user-state change bumps `row_version` +1 and writes `updated_at` /
  `updated_by` in the same statement. A metadata refresh never bumps.
- New rows post-v21 start at `row_version = 1`; old rows backfill to 0
  with `updated_at`/`updated_by` NULL.
- `remote_memo BLOB NOT NULL` without DEFAULT (manga pattern).
- NULL = unknown, never 0. `remote_episode_count` NULL means "unknown",
  never "0 episodes".

## Completion rule (§4.5a)

A series is completed iff `remote_episode_count` is known and > 0 and
every regular episode is watched. Specials never count. Completion is
derived by the repository on every watched-flag change and every status
write — never stored as a synced value. If the provider later corrects
the count upward, a completed series returns to WATCHING automatically
(with a `status_change` row in `activity_event`).

## Titles, identity, merge (§3.3–§3.5)

- `TitleNormalizer` (domain, pure, `NORMALIZER_VERSION = 1`): lowercase,
  punctuation → space, collapse spaces, drop trailing filler words
  (manga/manhwa/manhua/anime/drama), empty → NULL. Two titles that
  normalize the same are **candidates**, never proof.
- Same work needs strong proof (§3.4): a shared `(provider,
  external_id)` with confidence ≥ 0.8 on both sides or a verified
  mapping, or a verified `same_work` relation. Merge never deletes: it
  creates the relation + cross-copies mappings (`provenance =
  'merge:<relation_id>'`); unlinking deletes exactly those rows.
- The main title is mirrored into `media_title` (`title_kind='main'`)
  in the same transaction as the series insert and by the backfill job
  for manga.

## Backfill (app job, not SQL)

`BackfillWorker` (enqueued once from `App.onCreate`, KEEP) fills
`manga.normalized_title` (+ mirrors the main title into `media_title`)
and `manga_genre` in chunks of 500. Both statements are idempotent, so
re-running after a crash or kill is a no-op. It never blocks app start.

## Anoboy / Jucelebrity linking (§7.5, D-06)

`LinkMangaToSeries` creates an `anime_series`/`drama_show` (provider
`anoboy`/`jucelebrity`, `remote_id` = manga URL) + mappings + a
verified `same_work` relation. Offered one-by-one when the entry is
opened, with user confirmation. The old manga row is never deleted or
hidden automatically. The UI prompt hook belongs to Agent 10.

## Backup (§6)

- Top-level Proto fields: 107 anime, 108 drama, 109 collections, 110
  activity, 111 reading profiles; `BackupManga` 114 externalIds, 115
  titles. Numbers are permanent once used (§6.1).
- Activity events and profile assignments store a stable `identityKey`
  (`manga:<source>:<url>` / `anime|drama:<provider>:<remoteId>`) beside
  the local id, because local ids do not survive a restore; the
  restorer resolves the key and skips what it cannot resolve.
- NOT backed up (§6.3): enrichment, availability, outbox. A restore of
  a pre-v24 backup decodes with empty new lists (tested).
- Full file-level round-trip (export → wipe DB → import → compare)
  needs an Android Context/Uri and is a device/CI job, not a JVM unit
  test; `BackupRoundTripTest` proves every new field survives the wire
  format at the model level.

## v25 — F03 Smart Collections evaluation (Stage 5, Batch 1, Agent 08)

No new `smart_collection` table was created, deliberately: the Stage 2
contract (05 §4.8/§5.4) already names `collection_rule` (v24) as the
dynamic-collection table, and Stage 3 implemented it with a CRUD
repository, backup top-level Proto field 109 and a restorer. A second
table with the same columns would be a second source of truth for the
same feature. What F03 still lacked was the evaluation side, and that
is what v25 delivers:

- **Indexes (25.sqm, 25 → 26, additive only):** `manga_source_id_index`
  (source predicate), `manga_library_status_index` (partial on library
  rows — the status column alone is too low-cardinality to index),
  `chapter_manga_unread_index` on `(manga_id, user_read)` (unread
  EXISTS). Already covered, so not added: favorite
  (`manga_user_favorite_at_index`), genre (`manga_genre_genre_index`),
  recency (`chapter_state_date_fetch_index`).
- **Rule JSON schema v1** (`CollectionRuleDefinition`, domain, pure):
  `{"v":1,"all":[...],"any":[...]}`; `all` is AND, `any` is OR, both
  present means both groups must hold, neither means the whole library.
  Allowed fields: `status`/`source`/`genre`/`favorite` with `=`,
  `unread` with `>`/`=`, `updated_recently` (days) with `<=`. Parsing
  never throws: malformed JSON, a wrong version, an unknown field or
  operator, or a wrong value type parses to null, and the repository
  evaluates that to an empty collection — never a crash, never the
  whole library by accident.
- **SQL evaluation** (`collection_rule_evaluation.sq` + `CollectionRuleRepository.evaluate`):
  one indexed query per predicate returning manga ids; the repository
  intersects (`all`) / unions (`any`) those id sets in Kotlin. Library
  scope is `user_favorite_at IS NOT NULL` throughout, so
  `favorite = false` is empty by definition and a rule pointing at a
  deleted or unknown source matches nothing instead of crashing.
  Unread counts chapters exactly the way `libraryView` does (excluded
  scanlators do not count); genre reads `manga_genre` (v24 backfill),
  never the serialized `manga.remote_genre` list, which SQL cannot
  filter. `score` is NOT an evaluable field in v1: manga has no user
  score column (scores live per tracker in `manga_track`) — a tracker
  join for scoring is a Batch 2 decision, not a silent invention here.
- **Repository CRUD completed:** `getById` and `update` (the `.sq`
  queries existed since v24 but no repository method called them);
  `update` bumps `row_version` per §4.7. `updated_by` stays null (M2:
  the data module still cannot see `installationId`).
  **FIXED Stage 5 (Agent 08, F07):** `updated_by` is now the device id
  and `update` writes an outbox row (no-op writes skip both, m5).
- **Backup:** unchanged. Rules were already backed up under Proto 109
  (`BackupCollectionRule`) since v24; v25 adds no backup-relevant
  column, so no new Proto number was allocated.

## v25 — F05 Reading Profiles (Stage 5, Batch 2, Agent 02)

No schema change and no new Proto number. The v24 tables
`reading_profile` / `media_profile` already exist (05 §4.8/§5.4), the
backup already covers them under Proto 111 (`BackupReadingProfile` +
`ReadingProfileRestorer`), and v25 adds no backup-relevant column — so
nothing new was allocated. What F05 still lacked was the meaning of
`settings_json`, the apply logic, and the UI, and that is what this
slice delivers:

- **Settings JSON schema v1** (`ReadingProfileSettings`, domain, pure):
  `{"v":1,"readingMode":2,"imageScaleType":1,"zoomStart":1,
  "cropBorders":false,"cropBordersWebtoon":false,"webtoonSidePadding":0,
  "navigationModePager":0,"navigationModeWebtoon":0}`. Every field is
  optional; a missing field means "follow the global reader
  preference", and only set fields are stored, so a profile never
  freezes the global value a field happened to have when it was saved.
  Ranges: readingMode 1..5 (0 is DEFAULT = "no override", never
  stored), imageScaleType 1..6, zoomStart 1..4, webtoonSidePadding
  0..25, navigation modes 0..5. Parsing never throws: malformed JSON, a
  wrong version, an unknown field, a wrong value type, an object, array,
  or null where a primitive is expected, or an out-of-range value parses
  to null, and the caller treats that as "no profile" — the title reads
  with the globals, never a crash.
- **In v1 (honest per-title path exists):** reading mode, image scale
  type, zoom start, crop borders (paged + webtoon), webtoon side
  padding, tap-zone navigation mode (pager + webtoon). All are resolved
  per open manga in `ReaderSettingsViewModel` (`paged` /
  `simpleLongStrip` / `longStrip` / `readingMode` flows) and offered for
  pick/unpick in the reader settings sheet.
- **Out of v1 (no honest per-title path — documented, not faked):**
  reader theme, custom brightness, color filter (+ value/mode),
  grayscale, inverted colors, fullscreen, keep-screen-on, draw-under-
  cutout, page transitions, double-tap animation speed, long-tap /
  volume-key reading, auto-scroll (+ interval), dual-page split /
  invert / rotate, landscape zoom, navigate-to-pan, webtoon double-tap
  zoom, webtoon disable-zoom-out, tap-zone invert modes, preload /
  load-ahead, and everything WebGPU-only (the WebGPU viewers read their
  own settings flows, which v1 does not overlay). Per-manga orientation
  stays a `viewerFlags` override only, outside profiles.
- **Precedence (binding invariant):** per-manga reading mode
  (`viewerFlags`, non-zero) wins over the profile, which wins over the
  globals; every other field is profile-over-global. Deleting a profile
  drops its assignments with it (FK cascade on
  `media_profile.profile_id`), so its titles fall back to the user's
  global preferences — never to a factory default the user did not ask
  for. A profile never writes `viewerFlags` and never overwrites a
  per-manga override silently.
- **Repository completed:** `getById`, `update` (new `updateProfile`
  query in `reading_profile.sq` — rename + settings in one statement;
  the old `updateSettings` query is untouched), `getAssignmentFor`
  (existing `getByEntity`), `unassign` (existing `deleteByEntity`).
  `updated_by` stays null (M2, same as F03). **FIXED Stage 5 (Agent 08,
  F07):** `updated_by` is now the device id and `update` writes an
  outbox row (no-op writes skip both, m5). `is_default` /
  `getDefault` / `setDefault` exist in the schema but v1 does not use
  them: a title with no assignment reads with the globals, and wiring a
  default profile is a later decision, not a silent one here.
- **UI:** profiles list + editor (name + the eight v1 fields, each with
  a "follow global" choice) under Settings → Reader → Reading
  profiles, and a profile picker in the reader settings sheet (Reading
  mode tab). No new tab. The settings rows in the reader sheet still
  edit the globals; the hint under the picker says so when a profile is
  assigned — the other rows on that page change the global settings,
  and tapping a reading mode makes a per-title setting — and the
  per-title editing of profile fields from the reader is out of v1
  (edit via the Profiles screen).
- **Resolution API vs reader wiring (known split, not a bug):**
  `GetEffectiveReadingSettings`, `GetAssignedProfileSettings`, and
  `ReadingProfileSettingsResolver` are the public resolution API, fully
  tested, but no production code calls them yet: the reader
  (`ReaderSettingsViewModel`) implements the same precedence inline
  (assigned-profile flow + per-manga reading mode in the `readingMode`
  flow). The two paths are locked to each other by test
  (`ReadingProfileSettingsTest` proves the resolver's precedence;
  `ReadingProfileInteractorsTest` proves the interactors resolve the
  same way through the repository). Unifying the reader onto the
  resolver is deliberately deferred — touching the ViewModel is out of
  scope for this fix round — and the interactors stay as the API the
  future manga-detail profile picker will use.
- **Known limitation:** the profile list and the assignment shown in
  the reader are loaded once when the reader starts, so a profile
  edited or deleted from Settings while the reader is open only shows
  up when another title is opened.
- **Backup:** unchanged (Proto 111 already covers profiles +
  assignments; the restorer resolves assignments by `identityKey`).

## Tests

| Test | What it proves |
|---|---|
| `MigrationV20ToV21Test`, `MigrationV21ToV22Test`, `MigrationV22ToV23Test`, `MigrationV23ToV24Test` | Each step keeps the F-01–F-12 fixture intact; new tables start empty; constraints (UNIQUE, FK cascade, partial unique indexes) hold |
| `MigrationV24ToV25Test` | 24 → 25 keeps the fixture intact; the three v25 indexes exist; manual categories untouched; a v1 rule round-trips; the evaluation queries run on the migrated schema |
| `MigrationChainTest` | 20 → 25 in one step and step by step land on the same data |
| `MigrationCreateEqualsMigrateTest` | Fresh create == migrated schema (tables, columns via PRAGMA table_info, indexes, views, triggers) |
| `CollectionRuleDefinitionTest` | Rule JSON v1 parses (all/any/both/neither); malformed JSON, wrong version, unknown field/operator, wrong value type, wrong operator per field, negative counts, blank genre all parse to null |
| `SmartCollectionEvaluationTest` | Each predicate operator in SQL (status/source/genre/favorite/unread/recency); AND/OR/empty-rule composition; invalid JSON → empty; deleted/unknown source → empty, no crash; unread == libraryView `totalCount > readCount`; evaluation never writes `manga_category`; update bumps `row_version` |
| `MigrationFailureTest` | A throwing transaction rolls back completely; re-migrating is a no-op |
| `SyncVersioningTest` | §4.7: conditional bumps, upsert 1→2, duplicate op_id rejected |
| `MediaDomainTest` | TitleNormalizer, CompletionRule, SyncOpId format + blank-id refusal, merge evidence |
| `SeriesStatusTest` | §4.5a: the status_change audit event is actually written (B2), and a fresh series is promoted when its first episode is watched (M4); M-N1: WATCHING→COMPLETED also writes its event (3 events total) |
| `ActivityRestorerTest` | M-N2: restoring the same local (syncOpId=null) event twice stores it once — content dedup on (eventType, occurredAt, detailJson); distinct events are both kept; a synced event twice is still one row |
| `BackupRoundTripTest` | New backup fields survive ProtoBuf encode/decode; old backups decode with empty new lists |
| `ReadingProfileSettingsTest` | Settings JSON v1 round-trips; version-only JSON is empty; partial settings keep unset fields null; malformed JSON, wrong version, unknown field, out-of-range value, wrong value type, and object/array/null values where a primitive is expected all parse to null without throwing; resolution precedence (profile over global, per-manga mode over profile, flag 0 = no override, no profile = global) |
| `ReadingProfileInteractorsTest` | Create/update/assign/unassign/delete with a fake repository (`runTest`): blank name refused, duplicate name is an internal error, unknown profile is NotFound for assign, update, and delete, reassign moves the title, unassign and delete return titles to the globals, corrupt stored JSON falls back to global without a crash, deleting a profile never invents a factory default |
| `EpisodeTrackingTest` | F14 interactors with a fake repository (`runTest`): specials never move the percent or completion, episodes 12.5/0 sort numerically with specials separate, rewatch is recorded on a watched episode and refused (no write) on an unwatched one, unwatching lowers progress, COMPLETED is refused while incomplete and accepted once complete, episodes without `numberSort` sort last without crashing, an unknown remote total yields counts with no percent and never completes |
| `EpisodeRewatchTest` | F14 rewatch query against real SQLDelight (`runTest`): `incrementRewatch` moves only the per-episode count + last-watched time (watched flag and series-level rewatch count untouched, rewatch history survives an unwatch); `setUserStatus` refuses COMPLETED while episodes remain unwatched |

## Follow-up debt (recorded in the fix round, not worked here)

- **M-N1 — WATCHING→COMPLETED writes no audit event (re-review, Agent 12).**
  The second branch of `reevaluateStatus` (anime + drama) moved status to
  COMPLETED and filled `finishedAt` without `insertStatusChangeEvent`;
  `SeriesStatusTest` locked in exactly 2 events "by design". §4.5a literally
  requires an event trail only for the COMPLETED→WATCHING demotion, so this
  is not a contract violation — but it is asymmetric with B2's goal
  ("writes its audit trail"): NONE→COMPLETED is audited, WATCHING→COMPLETED
  (the completion transition that matters most) is not, and the timeline
  will show a series jumping to COMPLETED with no trace. Fix: one
  `insertStatusChangeEvent(..., "completed", ...)` call in branch 2 +
  expectation becomes 3 events. Fix before Stage 3 is declared fully done /
  before Stage 4 touches activity.
  **FIXED Stage 4 (Agent 08):** branch 2 now calls
  `insertStatusChangeEvent(..., WatchStatus.COMPLETED, "all_episodes_watched", ...)`
  in both repositories; `SeriesStatusTest` expects 3 events. §4.5a still
  literally requires an event only for the demotion — the added event is
  a documented symmetry fix, not a contract change.
- **M-N2 — Restore duplicates local activity events on every re-restore
  (re-review, Agent 12, proven by sqlite3 simulation).** `ActivityRestorer`
  relies on `ON CONFLICT(sync_op_id)` dedup, but `insertStatusChangeEvent`
  writes `syncOpId=null`, and NULL never conflicts in a SQLite UNIQUE.
  Backup copies that `syncOpId=null`; a second restore inserts a duplicate
  row — no throw, no error, only a doubling timeline. This duplicates
  exactly the events B2 just started writing. Needs a dedup strategy
  (e.g. deterministic `syncOpId` for local events, or dedup on
  `(eventType, mediaKind, localId, occurredAt, detailJson)` in
  `ActivityRestorer`). Fix before Stage 3 is declared fully done /
  before Stage 4 touches activity/restore.
  **FIXED Stage 4 (Agent 08) — strategy (b), content dedup in
  `ActivityRestorer`:** `restore` seeds a per-media seen-set from
  `getEventsByMedia` and skips any event whose
  `(eventType, occurredAt, detailJson)` is already stored (also skipping
  duplicates inside one backup). Strategy (a) was rejected:
  `SyncOpId.build` refuses a blank device id (R10) and the data module
  has no `installationId` until Stage 4 wires it (M2), so no honest
  deterministic `syncOpId` exists for local events yet — inventing a
  parallel `local:...` op-id namespace would collide with Stage 4's
  `SyncOpId.build` scheme. Proven by new JVM test
  `ActivityRestorerTest` (restore twice → 1 row; distinct events → 2
  rows; synced event twice → 1 row), run locally with kotlinc 2.5.0.
- **m-N1 — `insertStatusChangeEvent` KDoc reason is wrong (anime + drama).**
  The comment claims "a conflicting sync_op_id returns no row" following
  `ActivityRepositoryImpl`, but at this call site `syncOpId=null` so a
  conflict can never happen; `executeAsOneOrNull()` here is harmless but
  misleading. Fix the sentence (the `ActivityRepositoryImpl` comment itself
  is correct, its `syncOpId` can be filled).
  **FIXED Stage 4 (Agent 08):** the KDoc in both repositories now states
  the conflict cannot happen here because `syncOpId=null` and NULL never
  conflicts, so the insert always returns its row.
- **m-N2 — Manual `setUserStatus` also writes no event.** User-driven
  status changes (including manual COMPLETED) leave no audit trail. Noted
  only; not part of this round.
- **M2 — `updated_by` is always NULL, no outbox writes.** Stage 4
  prerequisite: bind `installationId` into the data module, write
  outbox rows on user-state changes, and use `SyncOpId.build` for
  deterministic op ids (see "Contract deviations" §3 above).
  **FIXED Stage 5 (Agent 08, F07):** done — see §3 deviation 3 above
  and `docs/feature-expansion/stage5-completion-f07.md`.
- **M3 — §8.5 gaps.** Still untested: restoring a real legacy
  `.tachibk` Mihon backup file; the S5 rule that sync tokens never
  ride along in a backup; the TMDB purge test.
- **m2 — CompletionRule equality semantics.** The contract-literal
  reading of the equality rule is still open; decide it against §4.5a
  before relying on it in sync.
  **DECIDED Stage 5 (Agent 08, F07):** keep `==` (contract-literal).
  `>=` would claim completion when local and remote watched counts
  disagree in size — a disagreement signalling stale data, not
  completion; conservative `==` refuses completion on mismatched counts
  and lets a refresh reconcile.
- **m3 — `LinkMangaToSeries` has no caller.** The linking use case
  exists but no UI hook calls it (Agent 10 owns the hook).
- **m5 — `row_version` rises on a no-op write.** The manga `update`
  bumps the version whenever a user-state field is passed, even when
  the value is unchanged; decide whether a no-op write should bump.
  **DECIDED Stage 5 (Agent 08, F07):** a no-op write must NOT bump
  `row_version` and must NOT write an outbox row (§4.7.1: the version
  rises on a *mutation*). Implemented at repository level (read current
  state first, pass only actually-changed fields to the query).
- **m6 — New backup options are missing from the Entry UI list.**
  The restore options added in Stage 3 are not offered in the UI
  (Agent 10 owns the list).
- **m7 — One test method, many assertions.** Several migration tests
  assert a dozen things in a single method; noted as style, not a
  defect — splitting them is optional churn.

Counts (from disk): data module 13 test files (10 migration + 2 anime +
1 media); domain module `MediaDomainTest` 4 test classes
(TitleNormalizer 7, CompletionRule 2, SyncOpId 2, MediaMerger 4 = 15
tests) + `CollectionRuleDefinitionTest` (10 tests) +
`EpisodeTrackingTest` (10 tests, F14, Stage 6 Batch 2). Execution is CI's
job — the local Gradle daemon is blocked (DECISIONS #20) and no test is
claimed green without a CI run.

## Stage 6 Batch 1 — M1: WatchTracker port decision (Agent 08, 2026-12-07)

**Decision: option (b) — two method sets per media, no `WatchTrack` model.**
`WatchTracker` (`domain/provider/WatchTracker.kt`) exposes the draft §6.3 method
names as per-media overloads — `updateProgress` / `bind` / `refresh` taking
`AnimeTrack` or `DramaTrack` directly. No new `WatchTrack` data class, no
`MediaId` in any write-path parameter, no change to `AnimeTrack` / `DramaTrack` /
`AnimeRepository` / `DramaRepository` / any `.sqm`.

**Why (b) over (a) single `WatchTrack` + `MediaId` + mappers:**
- 03 §4.3 (ADR-002/ADR-005) binds `MediaId` to read-only projection: it is
  "never a parameter" of a domain write operation. A single `WatchTrack`
  carrying `MediaId` into `updateProgress`/`bind`/`refresh` is exactly that.
- 03 §11 rejected list: one polymorphic write repository is rejected because
  polymorphic writes hide per-aggregate invariants. Same for a polymorphic
  watch-track write. The §6.3 draft sketch conflicts with §4.3/§11; the note
  under the draft delegates the decision and recommends two data classes
  mirroring `Track` — this port follows the recommendation, resolving the
  contradiction in favour of the binding rules.
- The write models already exist as siblings (ADR-001) with own tables
  (`anime_track` / `drama_track`, `UNIQUE(series_id, tracker_id)`) and own
  repository methods (`getTracks`/`upsertTrack` per media). A unified
  `WatchTrack` would only add a boundary mapper that splits it back apart, with
  no second use case (P3).
- Divergence is real, not hypothetical: drama episodes carry `broadcastOrder`,
  drama shows carry country/show type/network, anime carries format/studios.
  Per-media overloads let a future drama-specific mapping diverge without
  touching anime.

**Read path MAY be polymorphic (MediaItem precedent):** `search` returns
`WatchTrackSearch` (`domain/provider/WatchTrackSearch.kt`), a read-only
candidate carrying its `MediaKind`. Reads aggregate; writes do not.

**Draft deviations recorded (not hidden):**
- Draft says `MediaType`; code canonicalised it as `MediaKind`
  (`domain/media/Media.kt`, used by `MetadataProvider`). Port uses `MediaKind`.
- Draft `search` returns `List<TrackSearch>`; that class lives in `:app` and
  implements the manga `Track` interface (`last_chapter_read`, wrong layer and
  wrong unit for episodes). Replaced by domain `WatchTrackSearch`.
- Draft sketch shows `AnimeTrack` with `status: WatchStatus` + `totalEpisodes`:
  on disk the track status is the native tracker `Int` (05 §4.2.4) and there is
  no `totalEpisodes` field — the total lives on `AnimeSeries.remoteEpisodeCount`.
  The port does not change the model; mapping `WatchStatus` <-> `Long` stays in
  the port, completion stays with the caller via `CompletionRule` (§4.5a).
- `mapToRemoteStatus(WatchStatus.NONE)` throws `IllegalArgumentException` —
  NONE has no remote counterpart; `getWatchStatusList()` never contains NONE.
- `updateProgress` is idempotent by contract (same value twice = one remote
  effect) and must never auto-complete: the track carries no total, so the
  adapter cannot infer completion; the caller decides with `CompletionRule`.

**Tests:** `WatchTrackerTest` (11 tests, `domain/src/test/.../provider/`), all
`runTest`, 0 `runBlocking`, fictitious tracker only (mapping 11/22/33/44/55,
tracker id 99, `tracker.example` URLs — no real provider mapping, no network).
Local run via kotlinc 2.5.0 + JUnit Platform 6.1.3 harness: 11/11 green;
revert-to-red proven (idempotency guard removed in a /tmp copy → exactly the
idempotency test fails, `expected:<1> but was:<2>`). CI still has to prove:
full `:domain` compilation, Metro graph, full suite.

**Celah cakupan untuk Batch 4 (adapter nyata) — dicatat ronde fix review Agent 12, tanpa test baru:**
- m2 — idempotensi hanya diuji pada overload anime (`updateProgress`, `WatchTrackerTest.kt:220-228`);
  `bind` (`:250-257`) dan `refresh` (`:260-266`) juga hanya anime. Overload drama ketiga jalur
  itu tanpa test; cakupan drama diputuskan saat adapter pertama ada.
- m3 — monotonisitas progres hanya pernyataan KDoc (`WatchTracker.kt:69-70`): fake menerima
  penurunan nilai (hanya guard kesamaan di `WatchTrackerTest.kt:65,75`), tanpa test yang
  mem-pin bahwa sync tidak pernah menurunkan progres. Adapter nyata harus membuktikannya.
- m4 — `WatchTrackSearch.totalEpisodes = null` tidak diuji: test `search`
  (`WatchTrackerTest.kt:269-278`) hanya memakai total 12. Yang dipin hanya
  `CompletionRule.isCompleted(remoteEpisodeCount = null, ...)` (`:246`) — total null tidak
  pernah complete. Kandidat dengan total null perlu test saat adapter ada.

## Stage 6 Batch 2 — F14 Episode Tracking (Agent 08, 2026-12-07)

Domain only, no UI (Fase B builds the UI on top of this). New domain API:
`GetAnimeEpisodeList`, `GetAnimeWatchProgress`, `MarkAnimeEpisodeWatched`,
`MarkAnimeEpisodeRewatched` (returns `RewatchResult.Rewatched` /
`RewatchResult.NotWatched`), `SetAnimeWatchStatus` (returns the effective
status — a refused COMPLETED comes back as the current status, never as a
pretended success). Repository additions: `getEpisodeById` and
`markEpisodeRewatched` + the `incrementRewatch` query in
`anime_episode.sq`. No schema change, no `.sqm`, no WatchTracker wiring.

**Rewatch decision — separate method, additive only.** `markEpisodeWatched`
keeps its existing semantics (SeriesStatusTest depends on it): a rewatch is
a different user action, so `markEpisodeRewatched` increments only the
episode's `user_rewatch_count` and refreshes `user_watched_at` (05 §4.5 —
"menandai episode yang sudah ditonton sebagai 'ditonton lagi' menaikkan
`user_rewatch_count` episode itu (bukan mengubah `user_watched` — yang
sudah 1 tetap 1)"). Because the watched flag is untouched, progress and the
series status cannot move here, and no status re-evaluation runs. The
series-level `user_rewatch_count` is deliberately NOT touched: no rule
defines when one episode rewatch counts as a series rewatch, and
rewatching episode 1 ten times is not rewatching the series ten times.
The interactor enforces the precondition (already-watched episodes only)
and returns `NotWatched` without writing; the repository documents it.
Rejected alternative: silently folding a rewatch increment into
`markEpisodeWatched` — that would change the meaning of the call every
existing caller (and test) relies on.

**Anoboy migration decision — NO automatic migration in this batch.**
`chapter.read` rows stay exactly where they are; no manga/chapter table is
read, written, or deleted by F14, so old Anoboy data cannot be lost
(acceptance criterion 4). Reasons: §16/D-06 forbids linking without user
confirmation, and an automatic sweep cannot link honestly — a `read=true`
chapter is only a candidate, and the link itself needs provider identity
(`remote_id` = manga URL) plus a verified `same_work` relation; title-only
matching is forbidden (F18 invariant). Guessing the mapping would risk
false links and progress written to series the user never linked. The
path stays D-06 one-by-one linking via `LinkMangaToSeries`, offered when
the entry is opened with user confirmation. If a future batch wants bulk
linking, it is a confirmed bulk-link screen, not a silent migration; that
batch would need an additive `.sqm` + migration test +
verifySqlDelightMigration, none of which this batch invents.

**m2/m3/m4 (Batch 4) — explicitly still pending, not handled here.**
F14 is local-only episode tracking and does not touch `WatchTracker`,
`markEpisodeWatched`/`setUserStatus` sync wiring, or any tracker adapter:
m2 (drama overload coverage), m3 (progress monotonicity in sync), and m4
(`totalEpisodes = null` in search candidates) all remain open for Batch 4
when the first real adapter exists. Nothing in this batch silently fixes,
works around, or forgets them.

**Tests:** `EpisodeTrackingTest` (10 tests, `domain/src/test/.../anime/`),
all `runTest`, 0 `runBlocking`, fake repository only. Local run via
kotlinc 2.5.0 + JUnit Platform 6.1.3 harness (`/tmp/f14/build.sh`,
`/tmp/f14/stubs/androidx/compose/runtime/Immutable.kt` is a harness-only
annotation stand-in): 10/10 green; revert-to-red proven (the
`countsTowardProgress` guard removed in a /tmp copy → exactly the 2
specials tests fail, 8 pass). `EpisodeRewatchTest` (2 tests,
`data/src/test/.../anime/`) needs real SQLDelight codegen and was NOT run
locally — CI proves it, like every other data-module test. CI still has to
prove: full `:domain`/`:data`/`:app` compilation (including the two
`TODO("not needed")` overrides added to the `FakeAnimeRepository` in
`ActivityRestorerTest`, required because the interface gained two methods),
Metro graph, full suite.

## Stage 6 Batch 2 — F14 UI + F15 Anime Watchlist (Agent 02, 2026-12-07)

Fase B builds the UI on top of the Fase A domain API, unchanged. New
domain API: `GetAnimeWatchlist` (filter by local status, sort by title
or recently updated; each entry carries its tracker links separately)
+ `AnimeRepository.getWatchlist()` backed by the new `getWatchlist`
query in `anime_series.sq` (`user_status != 0`). No schema change, no
`.sqm`, no WatchTracker wiring. Status changes reuse
`SetAnimeWatchStatus` — including its strict completion rule — and
never write to a tracker.

**Watchlist entry point — More (Lainnya), not the Library tab, no 6th
tab.** `More → Anime watchlist` (06 §2.9 option D: More as the
secondary hub, 0 tab changes). The Library tab stays manga: adding an
anime section there would conflate the manga library with the anime
watchlist, and a 6th tab is forbidden by the Stage 6 navigation
decision. A row opens the F14 episode screen for that series.

**Honest limits, documented in the UI and here, not hidden.**
- No live episode feed: the episode list and the progress are re-read
  when the screen opens and after every action (evaluation-on-read,
  same shape as the smart-collection contents screen). The screens say
  so in the CHANGELOG entry; they never pretend to update live.
- No anime catalog or anime detail screen (that is Batch 3/F11): a
  series only reaches the watchlist when it is already in the local
  database (D-06 link or provider insert). A series with no status yet
  appears in the linked section of the watchlist (fix round below),
  and no fake catalog was built.
- The progress percent is measured against the provider total when it
  is known; when it is not, the header shows local counts only — never
  an invented percent. Specials are listed apart and never move the
  percent or completion.
- A rewatch button is shown for every episode; tapping it on an
  unwatched episode reports honestly that nothing was recorded instead
  of writing. A refused COMPLETED (episodes remain unwatched) reports
  why instead of showing the series as finished.
- Tracker status is shown as a separate line per tracker link
  (`Pelacak: <title>`); the tracker-native status integer is not
  interpreted into a label — that mapping is F12 work — and the local
  status is never merged with it. Changing the local status never
  writes to a tracker (`upsertTrack` is never called by either screen).

**Tests:** `AnimeWatchlistTest` (12 tests, `domain/src/test/.../anime/`),
`AnimeWatchlistQueryTest` (3 tests, `data/src/test/.../anime/`,
needs real SQLDelight codegen — NOT run locally, CI proves it),
`AnimeEpisodesViewModelTest` (9 tests) + `AnimeWatchlistViewModelTest`
(11 tests), both `app/src/test/.../ui/anime/`, all `runTest`, 0
`runBlocking`, fake repository only. Local run via kotlinc 2.5.0 +
JUnit Platform 6.1.3 harness (`~/workspace/f15-harness/build.sh`;
stubs in `~/workspace/f15-harness/stubs/` are harness-only stand-ins
for the Compose `@Immutable` annotation,
`androidx.lifecycle.ViewModel` + `viewModelScope`, and the Metro/MetroX
annotations — the production files import the real ones). CI still has to prove: full
`:domain`/`:data`/`:app` compilation (including the `getWatchlist`
override added to the `FakeAnimeRepository` in
`ActivityRestorerTest`, required because the interface gained one
method), Metro graph (including the assisted `AnimeEpisodesViewModel`
factory), SQLDelight codegen for `getWatchlist`, full suite, and the
Compose screens on a device or emulator.

## Stage 6 Batch 2 — fix round atas review Agent 12 (Agent 02, 2026-12-07)

Review independen atas Batch 2: FAILED — 1 Blocker (B1) + 7 Minor
(M1–M7) + 3 Notes. Fix round ini menutup B1, M1, M2, M3, M7 dengan
kode + test, dan mendokumentasikan M4, M5, M6 sebagai batas cakupan /
catatan kontrak / item pembuktian — tanpa perubahan kode untuk
ketiganya. Opsi (a) reviewer (beri status saat penautan) DITOLAK:
penautan (`LinkMangaToSeries`) tidak punya pemanggil UI — 0 referensi
di luar definisinya — jadi memberi status di sana tidak membuka jalan
masuk apa pun. Opsi (c) (defer ke Batch 3) DITOLAK: Batch 2 harus
menutup F15 (1). Yang dibangun adalah opsi (b): seksi tertaut.

**B1 — seksi "serial tertaut" di layar watchlist.** Fakta diverifikasi
ulang dari disk sebelum memperbaiki: `LinkMangaToSeries` 0 pemanggil
UI; `AnimeRepositoryImpl.insertSeries` menulis `userStatus = NONE`;
satu-satunya penyisip produksi lain adalah `SeriesRestorers` (restore
backup — memanggil `setUserStatus` dengan status cadangan, jadi serial
restore berstatus langsung masuk watchlist, serial restore tanpa status
masuk seksi tertaut); `setFavorite` anime hanya dipanggil restore;
`AnimeEpisodesRoute` hanya dirujuk `AppNavGraph.kt:144` +
`AnimeWatchlistScreen.kt:36` — layar episode hanya terjangkau dari
watchlist, sementara watchlist hanya menampilkan `user_status != 0`.
Keputusan nama/bentuk: query baru `getWithoutStatus` di
`anime_series.sq` (`WHERE user_status = 0`, urut judul) — dinamai dari
predikatnya, bukan `getLinked`, karena serialnya bisa juga tiba lewat
restore dan tidak ada catatan penautan yang membedakan keduanya;
metode repo `AnimeRepository.getWithoutStatus()`; interactor
`GetAnimeWatchlist.awaitLinked(sort)` mengembalikan
`AnimeWatchlistEntry` yang sama (termasuk tracker links) dengan sort
yang sama. ViewModel memuat seksi tertaut hanya saat tidak ada filter
status aktif — filter menamai satu status, dan serial tanpa status
tidak cocok dengan satu pun. Layar menampilkan seksi kedua ("Tertaut
— belum ada status" + penjelasan) di bawah watchlist, memakai baris
yang sama: ketuk membuka layar episode, tempat pengguna memberi status
pertama, dan serial pindah ke watchlist saat itu juga. String
`anime_watchlist_empty` dan kalimat CHANGELOG ("Anime only appears
here once it has been linked…") diperbaiki agar menyatakan kebenaran
baru ini. Penautan UI di layar detail TETAP Batch 3/F11 — tidak
dibangun di sini. Kriteria F15 (1) kini bisa dieksekusi untuk setiap
serial yang ada di DB.

**M1 — 2 string tak terpakai, kini dipakai, 0 dihapus.**
`anime_episodes_not_found` menjadi pesan layar NotFound episode
(`AnimeEpisodesNotFoundScreen`: Scaffold + AppBar + EmptyScreen),
bukan `pop()` diam-diam; `anime_episodes` menjadi judul AppBar layar
itu. Tidak ada string yang dihapus — keduanya mendapat pemakaian yang
wajar.

**M2 — pin ujung-ke-ujung:** `setUserStatus(COMPLETED)` diterima →
`GetAnimeWatchlist(status = COMPLETED)` memuat serial itu
(`AnimeWatchlistTest`).

**M3 — pin transisi di level interactor:** transisi via
`setUserStatus` (bukan hanya preset status) → muncul di watchlist;
NONE → hilang (`AnimeWatchlistTest`). Di level data, perilaku yang
sama sudah dipin `AnimeWatchlistQueryTest` (test kedua yang lama).

**M7 — label NONE jujur:** pilihan NONE di chip status layar episode
dan di dropdown watchlist memakai `watchStatusChoiceStringRes` —
label "Hapus dari watchlist" (`anime_watch_status_remove`) — bukan
"Belum ada status". Label tampilan status saat ini
(`watchStatusStringRes`, dipakai header episode + baris watchlist +
chip filter) tidak berubah: di sana NONE adalah deskripsi keadaan
yang jujur, bukan pilihan aksi.

**M4 — batas cakupan yang diterima, tanpa perubahan kode.** Rewatch
(`markEpisodeRewatched`) TIDAK meniru re-evaluasi status
`markEpisodeWatched`: rewatch hanya menaikkan
`user_rewatch_count` episode + `user_watched_at`, dan status serial
tidak bergerak. Perilaku itu dipin `SeriesStatusTest` (data, SQLDelight
nyata) — dan fake di test domain memang tidak meniru re-evaluasi
`markEpisodeWatched`. Bila suatu batch memutuskan rewatch harus
mengevaluasi ulang status, itu perubahan kontrak, bukan fix round.

**M5 — catatan kontrak pra-ada untuk pemilik kontrak (Batch 4),
tanpa perubahan kode.** `fractionWatched` =
`watchedRegular / remoteTotal` (`GetAnimeWatchProgress`): bila total
remote dikoreksi ke bawah sampai di bawah jumlah yang sudah ditonton,
fraksinya bisa > 1.0 (mis. total 12 → 10 sementara 11 sudah
ditonton); `CompletionRule` memakai kesamaan ketat. JANGAN ubah
`CompletionRule` atau logika persen diam-diam di fix round ini —
pemilik kontrak (Batch 4) yang memutuskan apakah fraksi dijepit,
aturan dilonggarkan, atau keduanya dibiarkan apa adanya.

**M6 — item pembuktian CI/device, tanpa perubahan kode.** Cabang
NotFound hanya menangkap `NoSuchElementException`; tipe exception
yang dilempar `awaitAsOne()` produksi di jalur
`getSeriesById`/`getEpisodeById` tidak terverifikasi dari disk, jadi
penanganan exception TIDAK diubah berdasarkan spekulasi. CI/device
harus membuktikan jalur serial-hilang itu benar-benar mendarat di
layar NotFound, bukan crash. — DIBATALKAN oleh fix round #2 di bawah:
tipe exception ternyata TERVERIFIKASI dari disk (bytecode
`QueryExtensionsKt.awaitAsOne`, sqldelight-async-extensions-jvm-2.4.1:
`awaitAsOneOrNull() ?: throw NullPointerException(...)`), dan
`AnimeRepositoryImpl.getSeriesById` kini melempar
`NoSuchElementException` secara eksplisit, dipin
`AnimeSeriesByIdTest` terhadap SQLDelight nyata. Klaim "tidak
terverifikasi dari disk" di atas salah dan digantikan catatan itu.

**Tests (fix round):** `AnimeWatchlistTest` 8 → 12 (B1 ×2, M2 ×1,
M3 ×1), `AnimeWatchlistQueryTest` 2 → 3 (B1 query),
`AnimeWatchlistViewModelTest` 7 → 11 (B1 ×4: seksi tertaut, pindah
seksi saat diberi status, filter menyembunyikan seksi tertaut,
restore berstatus vs tanpa status); `EpisodeTrackingTest` (10) dan
`AnimeEpisodesViewModelTest` (9) tidak berubah. `@Test` kanonik 435 →
444. Lokal via kotlinc 2.5.0 + JUnit Platform 6.1.3 harness
(`~/workspace/f15-harness/build.sh`): 42/42 hijau untuk 4 kelas
harness (10 + 12 + 9 + 11). Revert-to-red B1 terbukti: varian
`awaitLinked` yang membaca `getWatchlist()` alih-alih
`getWithoutStatus()` (`~/workspace/f15-harness/red/GetAnimeWatchlist.kt`)
→ **5 test B1 gagal, 37 lolos, dari 42** — bukan "tepat 2 gagal,
36 lolos" seperti tertulis di sini sebelumnya (2+36=38 ≠ 42,
aritmetika salah; dikoreksi fix round #2). Kelima test yang gagal,
semuanya test B1: `AnimeWatchlistTest` — `awaitLinked lists only the
series without a status, in title order`, `AnimeWatchlistTest` —
`giving a linked series a status moves it from the linked list to the
watchlist`, `AnimeWatchlistViewModelTest` — `linked section lists the
series without a status, not the watchlist`,
`AnimeWatchlistViewModelTest` — `giving a linked series a status
moves it from the linked section to the watchlist`, dan
`AnimeWatchlistViewModelTest` — `a restored series with a status
lands on the watchlist, one without stays linked`. CI masih harus membuktikan:
kompilasi Gradle penuh `:domain`/`:data`/`:app` (termasuk codegen
SQLDelight untuk `getWithoutStatus` + metode baru di semua
implementasi `AnimeRepository` + Metro graph), `AnimeWatchlistQueryTest`
(3 test) + `EpisodeRewatchTest` + `SeriesStatusTest` terhadap SQLDelight
nyata, suite lengkap 444, dan layar Compose (seksi tertaut, layar
NotFound, label NONE) di device/emulator.

## Stage 6 Batch 2 — fix round #2 atas re-review Agent 12 (Agent 08, 2026-12-07)

Re-review independen atas fix round: FAILED — 1 Blocker baru (B2) +
1 Note (N1). Fix round ini menutup keduanya; tidak ada push, commit
lokal saja. Catch `NoSuchElementException` di
`AnimeEpisodesViewModel.refresh()` TIDAK diubah — catch-nya sudah
benar, yang salah adalah exception yang dilempar produksi.

**B2 — `getSeriesById` produksi melempar NPE, bukan
`NoSuchElementException`.** Fakta terverifikasi reviewer dari bytecode
`QueryExtensionsKt.awaitAsOne` (sqldelight-async-extensions-jvm-2.4.1
di cache Gradle proyek): `awaitAsOneOrNull() ?: throw
NullPointerException("ResultSet returned null for " + query)` — baris
kosong → NPE, bukan `NoSuchElementException`. NPE itu lolos dari
`viewModelScope.launch` tanpa handler → crash, sementara layar
NotFound hanya tercapai lewat catch `NoSuchElementException` di
`refresh()`. Fake test (`FakeAnimeRepository.getSeriesById` memakai
`series.getValue(id)`) melempar `NoSuchElementException` — fake dan
produksi bertentangan kontrak exception-nya; test "missing series
shows NotFound" hanya lolos karena fake. Perbaikan:
`AnimeRepositoryImpl.getSeriesById` kini memakai `awaitAsOneOrNull()
?: throw NoSuchElementException("No anime series with id $id")` —
tipe exception dipin di sisi produksi, bukan di catch. Pemeriksaan
semua pemanggil `getSeriesById` (anime) dari disk sebelum mengubah:
`GetAnimeEpisodeList.await` + `GetAnimeWatchProgress.await` (jalur
layar episode — kini mendarat di NotFound, itu tujuannya);
`setUserStatus` + `setFavorite` internal (pemanggilnya
`SetAnimeWatchStatus` dan `SeriesRestorers` — keduanya tidak
menangkap NPE maupun `NoSuchElementException`, dan keduanya
memanggil dengan id yang ada berdasarkan konstruksi, jadi perubahan
tipe exception unchecked ini tidak mengubah alur mereka);
`ProfileBackupCreators` (backup creation, id dari media yang ada —
sama, tidak ada catch yang bergantung pada NPE); test data
(`SeriesStatusTest`, `EpisodeRewatchTest`, `AnimeWatchlistQueryTest`
— semuanya memanggil dengan id yang ada); fake domain/app
(`getValue` sudah `NoSuchElementException` — kini konsisten dengan
produksi); `ActivityRestorerTest` (fake `TODO`, tidak pernah
dipanggil). TIDAK ADA pemanggil yang bergantung pada NPE — tidak ada
`catch (NullPointerException)` di jalur ini di seluruh repo (satu
catch NPE di `Pager.kt` reader dan satu pengecekan NPE di
`GetLibraryManga` manga tidak terkait). Pin: test data baru
`AnimeSeriesByIdTest` (pola `SeriesStatusTest`/
`AnimeWatchlistQueryTest` — fixture `MigrationTestFixture`,
`buildV20` + migrate 21→25, `runTest`):
`getSeriesById(999L)` → `assertThrows<NoSuchElementException>` —
`assertThrows` gagal bila yang dilempar NPE, jadi test ini merah
bila ada yang mengembalikan `awaitAsOne()`. Test data tidak jalan di
harness lokal; CI yang membuktikannya terhadap SQLDelight nyata.

**N1 — angka revert-to-red fix round salah.** Dokumen mengklaim
"tepat 2 test B1 domain gagal, 36 lolos"; verifikasi independen
reviewer: **5 gagal, 37 lolos dari 42** (2+36=38 ≠ 42). Angka +
daftar lima test yang benar kini tertulis di bagian fix round di
atas; tidak ada kode yang berubah untuk N1.

**Tindak lanjut Stage 7 (DICATAT, tidak diperbaiki di batch ini).**
Cermin drama punya pola yang sama: `DramaRepositoryImpl.getShowById`
(`data/.../drama/DramaRepositoryImpl.kt:33`) juga memakai
`awaitAsOne()`, jadi show drama yang hilang juga melempar NPE
produksi. Scope Batch 2 adalah anime — JANGAN perbaiki di sini;
Stage 7 memutuskan apakah `getShowById` (dan `getEpisodeById` anime,
`AnimeRepositoryImpl.kt:163`, yang juga masih `awaitAsOne()` dan
dipakai `MarkAnimeEpisodeRewatched` — di luar jalur `refresh()`
yang sudah dipin B2) mendapat perlakuan yang sama.
**Tambahan re-review final (N2/N3, Agent 12):** jalur `markWatched`
juga rawan — `markEpisodeWatched` (`AnimeRepositoryImpl.kt:205-215`)
memakai sinkron `.executeAsOne().seriesId`, dan `executeAsOne()` juga
`executeAsOneOrNull() ?: throw NullPointerException(...)` (bytecode
runtime-jvm-2.4.1 terverifikasi) — jadi `ViewModel.markWatched()`
(tanpa `try/catch`) crash dengan cara yang sama bila episode lenyap
antara load daftar dan tap aksi; fake-nya melempar
`NoSuchElementException` (mismatch yang sama seperti B2). Begitu pula
`ViewModel.setStatus()` (tanpa pelindung): serial dihapus di tengah
sesi → `setUserStatus` → `getSeriesById` kini melempar
`NoSuchElementException` (dulu NPE) → tetap crash tak tertangkap di
`viewModelScope.launch`, `refresh()` tidak pernah jalan. Bukan regresi
(crashes juga sebelumnya, hanya tipenya berubah) dan jendela rasnya
lebih sempit dari B2 — tapi Stage 7 wajib menutup ketiganya
(`getShowById`, `getEpisodeById`/`markWatched`, `setStatus`) bersamaan,
bukan satu-satu.

**Tests (fix round #2):** `AnimeSeriesByIdTest` baru, 1 test (data,
SQLDelight nyata — TIDAK jalan lokal, CI membuktikan).
`@Test` kanonik 444 → **445**. CI masih harus membuktikan: kompilasi
Gradle penuh `:data` (perubahan `getSeriesById` + test baru),
`AnimeSeriesByIdTest` terhadap SQLDelight nyata (termasuk merah bila
`awaitAsOne()` dikembalikan), suite lengkap 445, dan jalur
serial-hilang di device/emulator benar-benar mendarat di layar
NotFound, bukan crash.

## Stage 6 Batch 3 — Fase A: F11 lokal + F13 lokal, domain/data saja (Agent 08, 2026-12-07)

Domain/data saja, tanpa UI (Fase B Agent 02). Tidak ada push, commit
lokal saja. Tidak ada migrasi: `air_date` + indeksnya sudah ada
(v23), `media_relation` sudah ada (v22), dan tidak ada query baca
baru yang butuh tabel baru. Skema tetap v25.

**Keputusan (a) — detail memakai SATU interactor gabungan, lewat
komposisi, bukan lewat interactor-interactor terpisah yang dipanggil
UI satu per satu.** `GetAnimeDetail.await(seriesId)` mengembalikan
`AnimeDetail(episodes, progress, linkedManga)` dan menyusunnya dari
`GetAnimeEpisodeList` (series + seasons + episode per season),
`GetAnimeWatchProgress` (progres — dipakai ulang, tidak dihitung
ulang), dan `MediaRepository.getLinkedMedia` (manga tertaut). Alasan:
detail adalah satu pembacaan layar — UI tidak boleh mengorkestrasi
tiga pemanggilan dan menebak mana yang gagal duluan; dan progres
hanya boleh punya satu sumber kebenaran. Harga yang dibayar: seasons
+ episode dibaca dua kali dari DB lokal (sekali lewat episode list,
sekali lewat progres) — bacaan lokal murah, dan duplikasi logika
progres akan lebih mahal daripada duplikasi bacaan. `GetAnimeDetail`
tidak memegang `AnimeRepository` langsung; ia hanya memegang ketiga
potongan itu.

**Jalur baca manga tertaut — diputuskan dari disk.** `MediaRepository`
tidak punya "daftar media tertaut satu series", jadi ditambah metode
baca aditif `getLinkedMedia(id)` (interface + `MediaRepositoryImpl`).
TIDAK perlu query baru di `media_relation.sq`: `getFromEntity` /
`getToEntity` sudah ada dan sudah menutup kedua arah. Filter yang
dipakai sama dengan `isSameWork`: `relation_type = 'same_work'` DAN
`verified_at` tidak null; arah dibaca dua-duanya (D-06 menulis
manga -> series, tapi tautan yang ditulis terbalik adalah tautan yang
sama), hasil di-`distinct()`. `findCandidatesByNormalizedTitle` TIDAK
PERNAH dipakai untuk menaut — judul-saja sebagai dasar tautan tetap
dilarang (invarian F18); kandidat hanya untuk ditampilkan saat user
memilih manual. Penautan sendiri tetap HANYA dari
`LinkMangaToSeries` yang sudah ada (user memilih + konfirmasi).
`chapter.read` tetap utuh — tidak ada migrasi Anoboy otomatis
(keputusan F14, D-06).

**Manga tertaut dikembalikan sebagai identitas saja (`List<MediaId>`,
bukan judul).** Judul diselesaikan pemanggil (Fase B) lewat
`MangaRepository`: menyelesaikannya di interactor butuh
`getMangaById`, yang melempar NPE (`awaitAsOne()`) untuk tautan
menggantung — manga yang dihapus setelah ditaut akan membuat seluruh
pembacaan detail crash — dan tidak ada pembacaan manga nullable.
Tautan menggantung adalah urusan render UI (lewati saja), bukan
alasan menggagalkan detail. Menambah pembacaan nullable ke
`MangaRepository` berada di luar scope (repo manga, dekat F02).

**Keputusan kalender — rentang repo half-open `[from, to)`, rentang
interactor inklusif dalam tanggal.** `getUpcomingEpisodes(from, to)`
di `anime_episode.sq` memakai `air_date >= :from AND air_date < :to`
(dengan judul series di-JOIN, urutan `air_date, id`); `getUndatedEpisodes`
mengembalikan episode tanpa `air_date` (urutan judul series, id).
`GetAnimeCalendar.await(from: LocalDate, to: LocalDate, zone)` —
zona perangkat sebagai default, parameter untuk test — mengubah
rentang tanggal menjadi `[startOfDay(from), startOfDay(to + 1
hari))`: dari sudut pemanggil rentang tanggal itu inklusif
`[from, to]`, tetapi episode yang tayang tepat tengah malam tidak
pernah mendarat di dua jendela. Hari tanpa tayangan tidak dimunculkan;
bucket TBA (`undated`) selalu dimunculkan apa adanya — "TBA", jangan
tebak tanggal, jangan render 1970. Kasus uji zona waktu yang dipin:
tayang 01:30 JST 8 Des = 16:30 UTC 7 Des = 23:30 WIB 7 Des —
kelompoknya 7 Des di WIB, 8 Des di JST.

**Batasan jujur F11/F13 lokal (apa yang TIDAK bisa dijawab tanpa
provider).** F11 lokal hanya menjawab atas data yang sudah ada di DB
lokal: detail series + episode + progres + manga tertaut. Yang TIDAK
bisa dijawab: pencarian "One Piece" → detail studio/genre/musim
(kriteria (1) F11 — butuh katalog provider AniList/Jikan/TMDB/
MangaBaka, semuanya tertahan); metadata studio/genre di luar yang
sudah tersimpan lokal. F13 lokal hanya menjawab atas `air_date` lokal:
kalender episode yang sudah ada di DB + bucket TBA. Yang TIDAK bisa
dijawab: daftar musiman provider (kriteria (1) F13 — pilih musim
2026 Dingin → daftar anime musim itu), dan cache musim terakhir saat
offline (kriteria (4) — tidak ada cache musim karena tidak ada data
musim yang pernah diambil). TVmaze tidak menutup celah ini: ia DRAMA-
only. Kriteria F13 yang dipenuhi lokal: (2) TBA dan (3) tanggal benar
di zona perangkat. Tidak ada fetch jaringan, tidak ada cache musim
yang dipura-pura ada.

**N2/N3 + `getShowById` — TETAP TERTUNDA ke Stage 7, dengan alasan
tertulis (bukan setengah-setengah).** Fase A ini tidak menyentuh
`getEpisodeById` / `markEpisodeWatched` / `setUserStatus` (N2/N3)
maupun `DramaRepositoryImpl.getShowById` — `GetAnimeDetail` hanya
memakai jalur baca yang sudah dipin B2 (`getSeriesById`), dan
`GetAnimeCalendar` hanya memakai dua query baca baru. Alasan menunda:
dokumen Batch 2 sudah memin bahwa ketiganya wajib ditutup BERSAMAAN
di Stage 7 (exception eksplisit di repo + pelindung di ViewModel
`markWatched`/`setStatus` + `getShowById` drama), bukan satu-satu —
memperbaiki `markEpisodeWatched` saja di sini tanpa pelindung
ViewModel akan tetap crash dari jalur lain dan terlihat seperti sudah
selesai padahal belum. Stage 7 yang menutup ketiganya bersamaan.

**Tests (Fase A):** `@Test` kanonik 445 → **460** (milik Fase A
saja — 15 test baru di 4 file, dihitung ulang dari disk). Total di
disk saat verifikasi terakhir sebelum commit dokumen ini (~21:12 WIB)
adalah 529; selisih 69 `@Test` adalah pekerjaan paralel agen lain di
tree yang sama (Discover/rekomendasi, TMDB, sync, smart collection)
— bukan milik Fase A dan tidak disentuh. Angka total disk bergerak
selama agen lain bekerja; angka Fase A (445 → 460) yang kanonik. Baru: domain `AnimeCalendarTest` (6 test,
termasuk JST/WIB + batas half-open + TBA) dan `AnimeDetailTest`
(4 test, termasuk progres reguler saja + filter non-manga + series
hilang → `NoSuchElementException`); data `AnimeCalendarQueryTest`
(3 test: jendela half-open + judul series + bucket undated) dan
`MediaLinkedTest` (2 test: kedua arah + pengecualian unverified /
tipe lain). 0 `runBlocking` di test baru. Test TIDAK dilemahkan /
dihapus. Fake `AnimeRepository` di `EpisodeTrackingTest`,
`AnimeWatchlistTest`, `FakeAnimeRepository` (app), dan
`ActivityRestorerTest` diperbarui mengikuti dua metode repo baru
(mirroring kontrak half-open + undated di fake domain/app,
`TODO` di fake backup).

**Bukti lokal (harness persisten `~/workspace/f15-harness/build.sh`,
kotlinc 2.5.0, tanpa Gradle):** kompilasi slice domain + 52 test
lolos, 0 gagal — termasuk 10 test baru Fase A (6 kalender + 4
detail). `kotlinx-datetime-jvm-0.8.0.jar` diunduh dari Maven Central
ke `deps/` harness karena `GetAnimeCalendar` butuh `LocalDate`/
`TimeZone` dan jar itu tidak ada di cache Gradle. ktlint 1.8.0: 0
temuan pada setiap commit; secret-grep: 0 pada setiap commit.
**CI masih harus membuktikan:** kompilasi Gradle penuh (`:domain`
+ `:data` + `:app` — codegen SQLDelight untuk dua query baru,
`mapUpcomingEpisode`, `getLinkedMedia`), `AnimeCalendarQueryTest` +
`MediaLinkedTest` terhadap SQLDelight nyata, suite lengkap, dan
rantai migrasi (tidak ada `.sqm` baru — tidak ada yang perlu
di-`verifySqlDelightMigration`).
