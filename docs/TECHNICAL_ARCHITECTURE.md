# Technical Architecture

Status: Initial implementation plan (2026-12-03)

## Platform

- Native Android application.
- Kotlin + Jetpack Compose + Material 3.
- Minimum Android API 26.
- Single Activity; portrait-first, responsive layout.
- MVVM at the app boundary; immutable UI state exposed by StateFlow.
- Pure Kotlin game domain layer, independent of Android and Compose.
- DataStore Preferences for settings and best score; a versioned local save representation for resumable runs.

## Module and package boundaries

Initial single-module project, with package boundaries that can be split later if the project grows:

- domain/model: colours, bottle, shape, tray piece, board, score, booster, game state.
- domain/engine: legal-action checks, pouring, placement, simultaneous line clear, scoring, refill and shape generation, game-over evaluation.
- domain/balance: central tuning constants and level progression.
- data: persistence and save-state serialization.
- ui/game: gameplay screen and state collection.
- ui/components: bottle, glass cell, shape preview, board, tray, HUD and booster controls.
- ui/animation: shatter, pour, solidify and placement effects.
- ui/tutorial, ui/settings, ui/overlays: tutorial, settings, pause, level-up and end-of-run surfaces.

## State ownership

GameViewModel is the UI-facing coordinator. It dispatches user intents to the pure game engine and publishes immutable GameUiState. It must not contain the rules themselves.

The game engine receives an immutable GameState and an explicit command, then returns a typed result containing the next state and domain events. This makes all game rules deterministic and straightforward to unit test.

UI animation state is separate from saved game state. Particles, transient highlights and drag previews are not persisted.

## Rendering and interaction

Compose Canvas is appropriate for the custom board, glass tiles, bottle liquid and glass-material effects. Compose layout components handle the HUD, menus, accessible controls and responsive sizing.

Use the highest-level Compose interaction API that satisfies each interaction. Custom pointer input is reserved for drag placement and board-coordinate mapping; normal controls use semantic clickable/button components. Support tap-to-select as an alternative to drag.

Shatter effects are short-lived presentation events emitted by the domain engine; the UI animates them without changing the authoritative board state.

## Persistence

Persist:
- current run state (board, bottles, tray, score, level, line count, combo, booster charges, RNG/generator state);
- best score;
- audio, haptics and reduced-motion preferences;
- tutorial completion.

Use versioned serialization and a safe fallback if an older save cannot be migrated. Save after committed player actions and when the app backgrounds. Do not save transient animation frames.

## Determinism and fairness

Random generation must be injected through a seeded random source/state. The same initial seed and command sequence must produce the same result. This allows reproducible bug reports and meaningful unit tests.

The refill and shape generators are domain services. Both receive enough current state to avoid unfair batches or unrecoverable deadlocks while retaining randomness.

## Quality strategy

- Unit tests for every domain rule and edge case.
- Property-style tests for board bounds, no overlap, cell conservation during pours, and simultaneous line clearing.
- ViewModel tests for command-to-state flow.
- Compose UI tests for primary controls, tutorial, settings and accessibility semantics.
- CI should run a single coherent build/test workflow per meaningful milestone, not on every tiny edit.
- Release builds and large artifacts should be handled separately from routine source changes.

## Initial dependency policy

Use stable AndroidX and Compose releases, managed through the Compose BOM. Avoid alpha/beta dependencies in the production baseline. Keep the dependency list small; do not add a game engine for this 2D board-and-particle game.
