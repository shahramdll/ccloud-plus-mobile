---
trigger: always_on
description: CCloud+ architecture boundaries, persistence, networking, language and coding conventions
---

# CCloud+ project conventions

## Language

- Every artifact in this repository is written in English: code, identifiers, comments, KDoc, commit messages, Gradle and config files, `.qoder` rule files, wiki/knowledge config and documentation. Never introduce Persian (or any other non-English) prose into these artifacts.
- The only exception is user-facing UI copy, which stays as hardcoded Persian literals inside composables (see UI below). That is product text shown to the user, not project documentation.
- Conversation with the user is held in Persian. Chat language and artifact language are independent: never let the Persian conversation leak into files, and never answer in English just because the files are English.
- When translating between the two, keep well-known technical terms, API names, class names and Compose modifier names untranslated.

## Architecture

- One Gradle module (`:app`), one host Activity (`MainActivity`) plus `VideoPlayerActivity`; all other screens are Compose destinations inside the single `NavHost`.
- Respect the package contract: `core/` (config, error, network, theme, utils) <- `data/` (model, repository) <- `ui/`. `player/` may depend on `core` and `data/model` only.
- Do not add frameworks the project does not have: no Hilt/Koin, no Room/DataStore, no Retrofit, no repository interfaces. ViewModels are obtained with `viewModel()`.
- A new route is declared in `AppScreens` (route, `resourceId`, icon, `showBottomBar`, `showSidebar`) and then registered in `AppNavigation`. Never hardcode route strings inside a screen.

## State and persistence

- There is no database. Persist user state through `core/utils/StorageUtils` (JSON files under `filesDir`). Add a typed load/save pair there instead of introducing a new storage stack.
- Persisted models are `@Serializable` and must stay backward compatible: new fields always get defaults.

## Networking

- All HTTP goes through `core/network/OkHttpClientProvider`; endpoints are constants in `core/config/ApiConfig`; repositories extend `BaseRepository`.
- Never hardcode a base URL or endpoint inside a repository or a screen.

## UI

- UI copy is hardcoded Persian literals inside composables. Keep that convention; do not half-migrate a single screen to `strings.xml`.
- Reuse the design-system primitives in `ui/components` (`GlassBox`, `GlassButton`, `MediaCard`, `SectionHeader`-style rows) and the tokens in `CCloudColors` / `CCloudTypography`. Prefer those tokens over `MaterialTheme.colorScheme` roles in new UI.
- The app is RTL globally. Write layouts for RTL and use start/end instead of left/right where possible.
- Any `isTv` branch must leave the non-TV path intact: phone and tablet are supported targets, not legacy.

## Code style

- Kotlin 2.0; 4-space indent; `object` singletons for stateless utils/managers; `@Serializable` data classes for models.
- Match the formatting and comment density of the file you are editing rather than reformatting it.
- Extend an existing component with a parameter before creating a near-duplicate composable.

## Safety

- Never read, print, copy or commit keystore passwords, `*.jks` contents, API keys or tokens into docs, logs or chat.
- Do not change `signingConfigs`, `applicationId` or `versionCode` unless the task explicitly asks for a release change.
