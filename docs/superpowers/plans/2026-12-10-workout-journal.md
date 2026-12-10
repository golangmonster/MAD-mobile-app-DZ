# Workout Journal Implementation Plan

> **For agentic workers:** Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** Local-only Android/iOS workout planning and result tracking with exact-name statistics.

**Architecture:** Shared domain/data module, shared Compose presentation and thin mobile entry points. SQLite transactions persist immutable journal state; recurrence is lazily materialized.

**Tech Stack:** Kotlin 2.2.21, Compose Multiplatform 1.9.3, SQLDelight 2.1.0, coroutines, serialization, kotlinx-datetime. Pin dependencies in Gradle catalog.

**Spec:** docs/superpowers/specs/2026-12-10-workout-journal-design.md

## Global Constraints

- Android and iOS only; JVM target for tests/compilation only.
- Offline, no accounts/backend/backup/catalogue.
- Names are exact, types remain separate; no normalization.
- Existing history is immutable under schedule edits.
- Work in the user-requested current directory; no automatic git commit or external publication.

## Review Focus

- Weekly recurrence across year/month boundaries and before its start.
- Schedule split/stop must preserve results and one-day exceptions.
- Decimal comma, nonfinite, zero and negative measurements must be handled correctly.
- Failed SQLite save must leave prior data and visible state intact.
- Navigation and editing must not silently erase saved actual sets.

## Task 1: Domain and build configuration

Files: Gradle root/catalog/wrapper; `core/src/commonMain/kotlin/ru/workout/journal/domain/`; `core/src/commonTest/kotlin/ru/workout/journal/JournalTest.kt`.

Interfaces: `Journal`, `Workout`, `Exercise`, `SetEntry`, `Measurement`, `Series`; `Journal.workoutsOn(LocalDate)`, `savePlan`, `saveActual`, `finish`, `removeWorkout`, `stopSeries`, `copyWorkout`; `statistics(Journal, ExerciseKey, Metric)`.

- [ ] Write domain tests for recurrence, exact grouping, validation and copy independence; run RED before implementation.
- [ ] Implement immutable transformations with protected history and explicit occurrence exclusions.
- [ ] Run `./gradlew :core:jvmTest -PskipAndroid=true`; expected no failures.

## Task 2: Persistence

Files: `core/src/commonMain/sqldelight/ru/workout/journal/db/Journal.sq`, `data/JournalRepository.kt`, platform DriverFactory files, JVM integration tests.

Interfaces: `JournalStorage.load()/save(Journal)`, `JournalRepository.state: StateFlow<Journal>`, `mutate((Journal)->Journal)`.

- [ ] Test real SQLite round-trip and save-error behavior, then implement transactional persistence.
- [ ] Ensure serialized state retains actual results, series cutoff and deletion exceptions.
- [ ] Run full core test suite, expected all pass.

## Task 3: Shared UI

Files: `shared/.../App.kt`, `JournalViewModel.kt`, `ui/theme/`, `ui/screens/{Schedule,Editor,Workout,Progress}Screen.kt`, `ui/components/`.

Interfaces: ViewModel consumes repository; screens consume immutable state + callbacks. Inputs remain strings until validation. Draft changes require explicit save/discard.

- [ ] Build approved olive/neutral design: schedule, editor, actual entry, progress.
- [ ] Implement create/edit/delete/copy, weekly schedule actions, previous results, completion, dynamic metrics.
- [ ] Compile `:shared:compileKotlinJvm -PskipAndroid=true`; no desktop launcher.

## Task 4: Mobile entry points and delivery

Files: `androidApp/`, `iosApp/` including Xcode project and shared scheme; README, architecture/run instructions; `scripts/`.

- [ ] Configure platform SQLite factories, safe areas, input keyboard, back navigation, Android backup and iOS backup exclusion.
- [ ] Run core tests, Android debug assembly/lint and iOS simulator build where available. Report missing tools accurately.
- [ ] Independent final review, fix material findings with regression tests.
- [ ] Document exact build/run commands and verified limits, keep changes uncommitted for user review.
