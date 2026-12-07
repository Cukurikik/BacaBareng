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
  `updated_by` stays null (M2, same as F03). `is_default` /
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
- **M3 — §8.5 gaps.** Still untested: restoring a real legacy
  `.tachibk` Mihon backup file; the S5 rule that sync tokens never
  ride along in a backup; the TMDB purge test.
- **m2 — CompletionRule equality semantics.** The contract-literal
  reading of the equality rule is still open; decide it against §4.5a
  before relying on it in sync.
- **m3 — `LinkMangaToSeries` has no caller.** The linking use case
  exists but no UI hook calls it (Agent 10 owns the hook).
- **m5 — `row_version` rises on a no-op write.** The manga `update`
  bumps the version whenever a user-state field is passed, even when
  the value is unchanged; decide whether a no-op write should bump.
- **m6 — New backup options are missing from the Entry UI list.**
  The restore options added in Stage 3 are not offered in the UI
  (Agent 10 owns the list).
- **m7 — One test method, many assertions.** Several migration tests
  assert a dozen things in a single method; noted as style, not a
  defect — splitting them is optional churn.

Counts (from disk): data module 12 test files (10 migration + 1 anime +
1 media); domain module `MediaDomainTest` 4 test classes
(TitleNormalizer 7, CompletionRule 2, SyncOpId 2, MediaMerger 4 = 15
tests) + `CollectionRuleDefinitionTest` (10 tests). Execution is CI's
job — the local Gradle daemon is blocked (DECISIONS #20) and no test is
claimed green without a CI run.
