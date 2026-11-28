# Account and Profile Isolation — Design Before Implementation

**Status:** Partially implemented in Graphify schema/DAO; end-to-end profile sessions and account switching remain unimplemented.  
**Reviewed:** 2026-11-28  
**Scope:** Android first; Google sign-in may be added later. The app must also work before sign-in without mixing one person's memory with another's.

## 1. Requirements and non-goals

- Each local profile has a separate memory space.
- Each authenticated Google identity maps to one stable profile, independent of display name or email changes.
- Signing out or switching profiles must never expose the previous profile's tasks, contacts, patterns, provider usage, credentials, preferences, or automation state.
- Existing pre-account data must not be silently attached to the first Google account that signs in.
- No personal data is uploaded merely because the user signs in.
- A user can inspect, export, and delete their profile data, subject to clear confirmation and documented consequences.
- App catalog facts that are truly device-global may be shared only after separating them from learned/personal metadata.

## 2. Identity model

Use an internal immutable `profileId` (UUID) as the local database scope key. Never use email, display name, phone number, or a mutable Google profile field as the primary key.

For Google sign-in, obtain the stable OpenID Connect subject (`sub`) from a verified authentication flow and store the provider identity as a mapping to the internal profile. Validate issuer, audience, signature/token state and nonce using a supported authentication library; do not trust a client-supplied email string as proof of identity.

Suggested conceptual tables:

- `profiles(profileId, createdAt, displayLabel, profileType, ...)`
- `external_identities(id, profileId, provider, issuer, subject, linkedAt)` with a unique constraint on (provider, issuer, subject)
- `profile_settings(profileId, ...)`

A local-only profile is created on first launch. Google sign-in can link or create a separate profile only after an explicit user choice. Do not silently merge local memory into a Google profile.

## 3. Data classification

**Profile-scoped personal data:** AppNode usage history, TaskNode commands/results, ContactNode records, PatternNode sequences, ProviderNode usage history, EdgeEntity relationships, provider credentials, voice preferences, automation schedules, notification/group preferences, and learned trust/reputation metadata.

**Potentially device-global reference data:** package names, installed app labels and static app capability catalog. If `AppIntelligenceEntity` contains only static package metadata, it can be moved to a separate device catalog. Its trust score, AI metadata, user labels, or learned capabilities are personal/learned and must be profile-scoped. Until the distinction is enforced, scope the whole entity by profile.

## 4. Room schema migration

Do not make a quick additive migration and assume isolation is solved. The implementation must:

1. Add a non-null `profileId` to every profile-scoped entity, including edge rows.
2. Add profile-aware DAO methods for every read, write, update, delete, count, Flow, search, suggestion and context-building query.
3. Make natural uniqueness constraints composite, e.g. (profileId, packageName), (profileId, sequenceHash), and (profileId, providerName).
4. Add indexes beginning with `profileId` for frequent scoped filters.
5. Ensure edge relationships cannot connect records across profiles; validate both endpoints in the repository/transaction layer.
6. Migrate old rows into a dedicated `legacy-local` profile, not the first Google account.
7. Perform migration transactionally and preserve data; add explicit rollback/failure handling and schema export.
8. Update every constructor/call site so profile scope is required, not optional with a global default.

Graphify schema v4 now includes an additive 3→4 migration that assigns existing rows to `legacy-local` and rebuilds profile-prefixed indexes. The migration has not yet been exercised against a real v3 fixture in CI. Do not enable account switching or use destructive migration in production.

## 5. Session and account switching

- A single ProfileSession source provides the active profile ID.
- Repositories receive an explicit profile-scoped session or profile ID; no DAO silently guesses the active user. The current implementation injects a fixed `legacy-local` ID at the known app entry points; it is not yet a dynamic session provider.
- On switch/sign-out, cancel in-flight tasks, stop profile-bound observers, clear in-memory Graphify context, invalidate cached contact/provider state and close profile-specific resources.
- Recreate flows only after the new profile is active.
- Do not log raw tokens, account subjects, phone numbers, or private memory.
- Credentials are stored separately using Android Keystore-backed encryption and keyed by profile; never copy credentials between profiles by default.

## 6. Encryption, retention, deletion

Database encryption is a separate design gate. Evaluate SQLCipher or an equivalent maintained solution, key management via Android Keystore, backup exclusion/backup policy, and key rotation/recovery. Device file-based encryption alone is not the same as app-level database encryption.

Define retention limits for task transcripts and contact history. Deletion must remove profile-scoped rows, edges, credentials, cached memory and pending work in one coordinated process. Explain that deletion of a local profile does not delete data already sent to an external AI provider.

## 7. Required tests before enabling multi-account

- Migration from v3 fixture preserves all rows in `legacy-local`.
- Two profiles can store identical natural keys without collision.
- Every DAO read/Flow/search/count returns only the requested profile.
- Every insert/update/delete requires profile scope.
- Edges cannot link nodes across profiles.
- Switching A → B → A never leaks cached or in-flight context.
- Signing out does not erase local data unless the user explicitly chooses deletion.
- A Google identity cannot be linked to two profiles without an explicit, safe conflict flow.
- Profile deletion removes all scoped data and secrets.
- Migration failure leaves the original database recoverable.

## 8. Implementation sequence

1. Inventory every entity, DAO, repository, direct database access and in-memory cache.
2. Implement Profile model/session and explicit local profile without Google sign-in.
3. Add profile-scoped schema and migration with fixture tests.
4. Scope all repository and DAO methods; add cross-profile negative tests.
5. Add encryption and deletion/retention controls.
6. Only then integrate Google sign-in and account switching.
7. Run instrumentation/migration tests in CI and validate on HONOR X6C.

## Current audit evidence

Before the latest change, Graphify v3 had AppNode, TaskNode, ContactNode, PatternNode, ProviderNode and EdgeEntity without profile keys. Graphify v4 now adds `profileId` to those six personal/learned entity types and scopes the inspected DAO queries and mutation operations. `AppIntelligenceEntity` remains global pending classification. This is storage-level groundwork, not proof that account switching is safe.


## 9. Additional stores and process entry points found in the call-site audit

Graphify is not the only persistence boundary. The audit also found:

- A separate Room database, `automations.db`, with an `AutomationEntity` and DAO whose queries currently have no profile key.
- `AutomationWorker` loads an automation by ID and has no profile identity in its input. It currently fails closed instead of executing commands, but future workers must carry and validate the originating profile.
- Provider API keys and provider selection are held in EncryptedSharedPreferences named `jarvis_encrypted_prefs`; voice preferences are held in `voice_prefs`. Encryption is present, but these preference namespaces are application-wide, not profile-specific.
- GraphifyRepository is independently constructed in AgentCore, PromptEngine, AnalysisEngine, MainActivity, and OverlayService. A future profile session must be injected consistently into all of them; creating a repository with only Context must no longer silently select global memory.
- In-memory TaskWorkingMemory, PromptEngine conversation context, provider instances, and Flow collectors must be cleared/cancelled on profile switch, not only database queries.

Extend the profile boundary to automation rows and preference/secret storage. For scheduled work, include an opaque profile ID in WorkManager input and unique-work names, verify that the profile still exists and is active/authorized before any execution, and cancel that profile's work on logout/deletion. Do not infer the profile from the currently active UI at worker execution time.

## 10. Provider and external-data boundaries

Provider credentials must be keyed by profile and protected with a profile-specific encryption key or envelope key protected by Android Keystore. Switching profiles must never reuse the previous profile's key or selected provider silently.

Cloud provider calls can send the system prompt and user command; Graphify context may also be included. The app must show which provider receives the request and provide a clear cloud/local distinction before enabling cloud-backed memory context. Account sign-in is not consent to send data to a provider.

The current provider implementations must also be audited for secret exposure in URLs, logs, crash reports, and exception messages. Prefer authorization headers supported by each API over query-string API keys where the API supports them.

## 11. Expanded acceptance tests

- Two profiles can create automations with the same human-readable name and separate IDs/state.
- A worker created by profile A cannot load or execute profile B's automation, even after active-profile switch.
- Profile A's provider key and model selection are not visible to profile B.
- Voice preferences are independently scoped if they represent personal settings; device-global accessibility/microphone permission state is not falsely represented as a profile setting.
- Repository instances in AgentCore, PromptEngine, AnalysisEngine, MainActivity, and OverlayService all receive the same explicit profile session.
- Switching profiles cancels old ProfileSession child jobs and drops old in-memory prompt/working memory before new context is loaded.
- Profile deletion removes its automation rows, pending unique work, secrets, and profile-scoped preferences.


## 12. Implemented storage-level profile scope (2026-11-28)

The development branch now contains:

- Graphify Room schema version 4 and migration 3→4.
- A non-null `profileId` on AppNode, TaskNode, ContactNode, PatternNode, ProviderNode and EdgeEntity. Existing rows receive `legacy-local`.
- Profile-filtered DAO reads, Flows, lookups, update statements and deletes for these entity types.
- Profile-prefixed indexes; the migration drops legacy TaskNode and EdgeEntity indexes whose definitions changed.
- `GraphifyRepository(context, profileId)` writes and reads within the supplied profile. Its compatibility default is still `legacy-local`, so all existing construction sites must be migrated to an explicit ProfileSession before multiple profiles are enabled.
- Android instrumentation tests for separate task/contact history, profile-filtered graph edges and rejecting a provider usage update with the wrong profile.

Remaining blockers: compile/CI validation of this commit, a real v3 migration fixture test, audit all repository/DAO call sites, CI execution of endpoint ownership rejection tests, uniqueness constraints for natural keys, profile-specific provider/voice preference storage, app-intelligence classification, and ProfileSession injection/cancellation. Google sign-in remains disabled until these are completed.


Repository edge insertion now validates both endpoints against profile-scoped DAO lookups before writing an edge. This prevents the repository's supported task/app/contact/pattern/provider edge types from linking records across profiles. An instrumentation test now covers rejection of a cross-profile task-to-contact edge. The check still needs CI execution and transactional review; it is not a foreign-key constraint.


Known GraphifyRepository construction sites in AgentCore, PromptEngine, AnalysisEngine, MainActivity and OverlayService now pass `ProfileSession.LOCAL_PROFILE_ID` explicitly. The current ProfileSession is a single local constant only; it does not implement sign-in, profile switching, or lifecycle cancellation.
