# DEAR — Android

**DEAR** (*"A little closer, wherever you are."*) is a private, local-first messaging application built natively for Android with **Kotlin**, **Jetpack Compose**, **Material Design 3**, **Room**, and **DataStore**.

## Features

- **Authentication & Demo Workspace**: Sign in, create an account with live `@username` availability checking and profile photo selection, reset a local password, or explore immediately with the demo account (`elena@dear.local` / `DearDemo123!`).
- **Messaging & Saved Notes**: Direct 1:1 conversations, group chats, and a personal `(You)` saved-notes space with reply quotes, emoji reactions, in-chat message editing/deletion, `@mention` autocomplete and clickable chips, in-chat search, and persistent drafts.
- **Media & Document Sharing**: Zero-permission Android Photo Picker (`PickVisualMedia`) and Storage Access Framework (`OpenMultipleDocuments`) copy photos, videos (up to 20 MB), and documents into private app storage, complete with fullscreen image lightbox, native video playback, and `FileProvider` sharing.
- **24-Hour Statuses**: Publish text, photo, or video statuses with gradient backdrops, segment navigation, likes, and a "Who liked" sheet.
- **Contacts & Groups**: Manage contacts, star favourites, send/accept/decline contact requests, discover users by `@username`, and create or edit groups with member management.
- **Offline Queue & Preferences**: Network connectivity monitoring queues outgoing messages locally in the Room outbox while offline and syncs on reconnect. Toggle Dark Obsidian Glass or Clean Light theme, notification chimes, message previews, online presence sharing, read receipts, and contact request privacy in Settings.

## Architecture

- `com.example.data.local` — Room database (`DearDatabase`) with 10 entities (`users`, `presence`, `contacts`, `contact_requests`, `groups`, `conversations`, `messages`, `statuses`, `drafts`, `outbox`) and DataStore preferences (`PrefsStore`).
- `com.example.data.repository` — `DearRepository` managing seed data, local authentication, messaging, groups, statuses, and offline outbox flushing.
- `com.example.ui.viewmodel` — `DearViewModel` exposing `StateFlow<DearUiState>` and simulated peer presence/typing/reply behavior.
- `com.example.ui.screens` & `com.example.ui.components` — Adaptive Jetpack Compose UI supporting compact phones and wide tablet layouts.
