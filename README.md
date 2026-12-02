# 🐶🔎 Fetchy

**Lost a photo? Just describe it.** 📸✨
Fetchy finds your photos and files by what's inside them, on your Android phone or your computer. Everything stays on your device. 🔒

> 🎯 Type or say what you're looking for, and Fetchy fetches it: *"people"*, *"the beach"*, *"a dog in the park"*.

<p align="center">
  <img src="docs/screenshots/first-launch.png" width="19%" alt="First launch: analysing the photos 🔄">
  <img src="docs/screenshots/folder-filter.png" width="19%" alt="Choosing folders 📁">
  <img src="docs/screenshots/search-results.png" width="19%" alt="Results grid 🖼️">
  <img src="docs/screenshots/trier.gif" width="19%" alt="Sorting results 🪄">
  <img src="docs/screenshots/swipe.gif" width="19%" alt="The swipe game 👆">
</p>

> 🧪 The pictures show the mobile app, with sample photos (people, pets, places, music). 🙈

## ✨ What Fetchy does

- 🗣️ **Search by meaning.** Describe a photo, or dictate it. No file name needed.
- 🎮 **Teach it.** A quick swipe game, and a sort mode on the grid, shape the next results.
- 🧹 **Clean up.** Mark a photo as *off topic*, *less relevant*, or *more relevant* for a word. A ↶ *Undo* is always there.
- 📁 **Choose where to look.** Filter by folder, date, place or type.
- 🔐 **Private by design.** No account, no cloud, no upload.

## 🧩 Two apps, one design

Fetchy has two sides, built from the same design system: same screens, same words, same gestures.

| | Status | Stack | Role |
| :--- | :--- | :--- | :--- |
| 📱 **Mobile** (`android/`) | 🟢 in use | Kotlin, Jetpack Compose | Search the photos on your phone, offline |
| 💻 **Desktop** (Go, `cmd/`, `domain/`, …) | 🚧 in progress | Go, Python specialists | Scan folders, read their content, index it |

The code is different (Kotlin on one side, Go on the other), but the behavior is the same. A search, a correction or a *Hors sujet*? It works the same way everywhere. 🤝

### 📱 Mobile (Android)

- 🧠 **Local AI.** A SigLIP 2 model turns photos and words into vectors, so photos and text meet in the same space. No network needed.
- 🎙️ **Voice, offline.** Dictation with Vosk. The mic turns red while it listens. 🔴
- 🖼️ **Results grid.** The closest photos first, then *Moins proches* (less close) on demand.
- 🪄 **Sort mode.** ✕ off topic, ↑ more relevant, ↓ less relevant, with a blue outline that traces the time left to undo. ⏳

### 💻 Desktop (Go)

The desktop side does the same job on your computer's folders:

1. 🚶 **Scan** a folder and its subfolders with supervised workers. File types are read from their first bytes, not their extension.
2. ⚡ **Store** the basics straight away, so a file can be found by its name before the analysis ends.
3. 🧑‍🔬 **Analyze** each file with a specialist: PDF text, audio transcription, image description.
4. 🧾 **Enrich** the record, so the file is searchable by what it contains.

A free sentence can become a search plan without any model: `domain/query` reads the request and turns it into filters. 🧭 For now, it understands French.

The Go code mirrors what the Android app does, on top of Go's strengths with files, folders and concurrency. A desktop interface will follow the same design system. 🎨

## 🏗️ Principles

- 🔒 **Private by default.** No account, no server, no upload.
- 👀 **Read-only.** Your library is never modified or deleted.
- 🏃 **Fast first.** A file is findable by its name right away; deeper analysis makes it better later.
- 🧠 **Your corrections count.** What you mark as right or wrong is remembered and used.
- 🎨 **One design, two platforms.**

## 🗂️ Repository layout

```
android/        📱 Android app (Kotlin, Compose)
cmd/ domain/ …  💻 Go program: scanner, analysis, search plans
services/       🐍 Python specialists (PDF, audio, image)
proto/          🔌 gRPC contracts
docs/           📚 Architecture, sequence, performance, query, catalog
```

## 🚀 Getting started

- 📱 **Android:** from `android/`, run `./gradlew testDebugUnitTest`, then `./gradlew assembleDebug`. The APK lands in `android/app/build/outputs/apk/debug/app-debug.apk`.
- 💻 **Desktop:** see [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md). `go run ./cmd/query "…"` tries the plain-language search without an index.

## 🕰️ History

Fetchy started as a chat server, with rooms, moderation and authentication. That version lives on the `archive/chat` branch. 💬➡️🔎
