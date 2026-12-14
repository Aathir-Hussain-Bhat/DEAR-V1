# DEAR

**Tagline:** *"A little closer, wherever you are."*

DEAR is a private, responsive Progressive Web App (PWA) messaging client designed for family and close friends. It runs completely client-side with zero external frameworks, persisting conversations, media, statuses, drafts, and queued offline messages in IndexedDB while keeping a clean service/adapter boundary ready for Firebase integration.

---

## Project Structure

```text
DEAR/
├── index.html                  # Complete core application (UI, Services, Mock Adapters, IndexedDB)
├── manifest.webmanifest        # PWA manifest (standalone display, theme/icons, relative scope)
├── sw.js                       # Service worker (app shell caching, offline fallback, safe updates)
├── offline.html                # Branded offline fallback page
├── icons/
│   ├── icon.svg                # Vector app icon
│   ├── icon-maskable.svg       # Vector maskable app icon
│   ├── icon-192.png            # Generated PNG icon (192x192)
│   ├── icon-512.png            # Generated PNG icon (512x512)
│   ├── icon-maskable-192.png   # Generated maskable PNG (192x192)
│   ├── icon-maskable-512.png   # Generated maskable PNG (512x512)
│   └── apple-touch-icon-180.png# Generated iOS touch icon (180x180)
└── scripts/
    └── generate-icons.mjs      # Zero-dependency Node script to generate PNG icons

Key Features

Messaging & Media

  - 1-on-1, Self-Notes & Group Chats: Direct conversations, Message Yourself
    (saved notes & media), and group circles with member management.
  - Rich Interactions: Reply quotes (click to jump), edit/delete own messages,
    copy text, emoji reactions (❤️, 👍, 😂, 😮, 😢, 🙏), and @username mention
    autocomplete + clickable profile links.
  - In-App File & Media Uploads: Attach photos, videos, PDFs, and documents up
    to 20 MB per file with progress bars, previews, video playback, enlarged
    image lightbox, and file downloads.
  - Search: Filter conversation lists and search messages/attachments inside
    active threads.

Statuses ("Let's Stay Connected")

  - Publish 24-hour Text, Photo, or Video statuses directly from the Home hero
    strip.
  - Interactive status viewer with expiry countdown, Like toggles, Who liked
    viewer, and own-status deletion.
  - Collapsible hero header on scroll/swipe to maximize chat list space on both
    portrait and landscape screens.

Contacts, Profiles & Auth (Local Simulation)

  - Authentication: Full-screen Login, 2-step Registration + Profile Setup,
    Forgot Password (local IndexedDB reset), Demo Account sign-in
    (elena@dear.local / DearDemo123!), and Logout.
  - Unique Usernames: Enforced via IndexedDB by_username unique index with
    real-time availability validation during registration and profile updates.
  - Profile Picture Viewer: Upload/resize custom profile photos or view any
    avatar in an animated, blurred-backdrop lightbox.
  - Add Contacts & Requests: Search users by @username, send/accept/decline
    contact requests, and star Favourites.

Progressive Web App (PWA) & Offline Support

  - Installable: Supports beforeinstallprompt on Android/Desktop Chrome/Edge,
    custom Install DEAR banner & Settings button, plus installation guidance for
    Safari/iOS.
  - Service Worker (sw.js):
      - Pre-caches app shell assets (index.html, manifest.webmanifest,
        offline.html, icons).
      - Cache-first for static assets, network-first for navigation/dynamic
        resources.
      - Strictly excludes non-GET, auth, API, and Firebase endpoints from shared
        caches.
      - Safe user-triggered updates (SKIP_WAITING).
  - Offline Queue & Drafts (IndexedDB v3):
      - Persists unfinished draft messages per conversation across restarts.
      - Queues messages sent offline in an outbox store and syncs idempotently
        when connectivity returns.
      - Distinct message status indicators: Pending, Failed (Retry), Sent,
        Delivered, and Read.

UX & Input Protections

  - Responsive desktop, landscape tablet, and portrait mobile layouts with a
    liquid-glass bottom navigation dock and visualViewport-adjusted keyboard
    composer.
  - Prevents unwanted pinch/double-tap zooming, browser context menus on UI
    elements, pull-to-refresh, and accidental F5 / Ctrl+R reloads.
  - Syncs internal screen transitions with the browser History API (popstate) so
    Back navigates within DEAR instead of closing the app.

Setup & Running Locally

1. Generate PNG App Icons

Run the included zero-dependency Node script once to generate all required PNG
icons in icons/:

node scripts/generate-icons.mjs

2. Serve Over Localhost or HTTPS

Service Workers and PWA installation require https:// or http://localhost
(opening via file:// or plain http:// LAN IP disables Service Worker
registration in browsers).

Using Node:

npx serve .

Or using Python:

python3 -m http.server 8080

Then open http://localhost:8080 (or the port shown by serve).

Installing DEAR as an App

  - Desktop (Chrome / Edge): Click the Install icon in the address bar, or open
    Shortcuts → Install DEAR App / Settings → Install App.
  - Android (Chrome / Edge): Tap the Install banner inside DEAR or open browser
    menu (⋮) → Install app.
  - iOS / iPadOS (Safari): Tap Share → Add to Home Screen.

Testing Offline Mode

1.  Open DEAR over http://localhost once while online so sw.js caches the app
    shell.
2.  In Chrome DevTools → Application → Service Workers, verify sw.js is
    activated and running.
3.  Switch DevTools Network tab to Offline (or turn off device Wi-Fi/data).
4.  Reload or relaunch the installed standalone app — DEAR loads cached
    conversations, media, and drafts.
5.  Type a draft (refresh/reopen to verify persistence) and send a message
    (shows Pending status and queued count).
6.  Switch back to Online — the queued message syncs automatically without
    duplication.

Architecture Notes (Firebase-Ready)

All UI views communicate exclusively through backend-agnostic services backed by
replaceable Mock*Adapter implementations:

  - AuthService → MockAuthAdapter
  - ProfileService → MockProfileAdapter
  - ContactService → MockContactAdapter
  - ChatService → MockChatAdapter
  - GroupService → MockGroupAdapter
  - PresenceService → MockPresenceAdapter
  - StatusService → MockStatusAdapter

Persistent local data is stored in IndexedDB (DearPrivateMessagingDB, version
3), while lightweight UI preferences (theme, notification toggles, privacy
settings, favourites) are stored in localStorage.

Current Scope & Limitations

  - Authentication, messaging, presence, and replies currently run as local
    browser simulations (IndexedDB + BroadcastChannel cross-tab sync).
  - Media attachments and video statuses are stored locally as Data URLs with
    a 20 MB per-file limit.
  - Multi-device real-time sync, cloud storage, and background Web Push
    notifications require connecting Firebase adapters in the next development
    phase.

