# SimpleIPTV 📺

SimpleIPTV is a modern, lightweight, and feature-rich IPTV player for Android, built entirely with Kotlin and Jetpack Compose. It is designed to provide a premium, ad-free viewing experience with advanced playback controls and playlist management.

> **⚠️ LEGAL DISCLAIMER:** 
> SimpleIPTV is strictly a media player application. It does not provide, include, or sell any playlists, streams, or content subscriptions. The user must provide their own content.

## ✨ Features

* **Lightweight & Smooth:** Highly optimized for fast performance, quick loading times, and a fluid, responsive user experience.
* **Adaptive Layout:** Fully supports both portrait and landscape orientations for seamless navigation and viewing.
* **Multi-Format Support:** Easily load playlists via M3U URLs or Xtream Codes API.
* **Smart Parsing & Caching:** Channels and categories are parsed locally and cached using binary serialization for lightning-fast loading on subsequent app launches.
* **Live, Movies & Series Tabs:** Browse Live TV, VOD Movies, and Series catalogs with search, sorting (Default, A-Z, Z-A, Recent, Rating), **Favorites**, **Downloaded**, and **Continue Watching** categories.
* **Movie & Series Detail Screens:** Dedicated full-screen detail views with backdrops, posters, metadata (year, duration, rating, season count), overview, genre, director, YouTube trailers, and season/episode lists with watch progress bars.
* **Clickable Cast & Actor Pages:** View actor profile photos and bios (via Wikipedia) and tap any cast member to browse the movies and series they appear in within your playlist.
* **Live TV Recording:** Record live channels (MPEG-TS & HLS) directly to your device, with an active recording timer, navigation confirmation prompts, and a **Recordings** category.
* **Offline Downloads & Queue Manager:** Download movies, individual episodes, or full seasons sequentially (one at a time) with HTTP Range pause/resume, cancel controls, and a global or per-playlist **Library**.
* **Advanced Video Player:** Powered by Google's Media3 (ExoPlayer) for Live TV, VOD, and offline playback, featuring:
  * Native Picture-in-Picture (PiP) mode with play/pause remote actions.
  * On-screen vertical sliders for Brightness and Volume control.
  * Seek bar, -10s/+10s skip, episode queue navigation, and automatic watch-position resume.
  * Real-time video statistics (Resolution, FPS).
  * Audio track and Subtitle selection.
  * Aspect ratio toggling (Fit, Fill, Stretch) and pinch-to-zoom.
* **Live EPG & Playlist Info:** View current and upcoming EPG programs, Xtream account status/expiration/connections, universal clock, and battery percentage in the header.
* **Deep Customization & Backup:**
  * Reorder categories and favorite channels, or hide unwanted categories per playlist.
  * Export and import playlists along with per-playlist settings, custom orders, and favorites as JSON.
  * Global **Hide Adult Content** filter (enabled by default).
  * Toggle between **Dark** and **Pure Black** themes across all screens.

## 📸 Screenshots

<p align="center">
  <img src="images/screenshot1.jpg" width="300">
  <img src="images/screenshot2.jpg" height="300">
  <img src="images/screenshot3.jpg" width="300">
</p>

## 🛠️ Tech Stack

This project uses modern Android development standards:
* **Language:** Kotlin
* **UI Framework:** Jetpack Compose (Material 3)
* **Media Player:** AndroidX Media3 (ExoPlayer)
* **Image Loading:** Coil (Compose)
* **Asynchronous Operations:** Kotlin Coroutines & Dispatchers

## 🚀 How to Build and Run

1. Clone the repository:
   `git clone https://github.com/mikailakar/SimpleIPTV.git`
2. Open the project in **Android Studio**.
3. Let Gradle sync the dependencies.
4. Build and run the app on an Android emulator or physical device running Android 8.0 (API 26) or higher.

## 🤝 Contributing

This project is open-source! If you find a bug, want to add a feature, or improve the UI:
1. Fork the repository.
2. Create a new branch for your feature (`git checkout -b feature/AmazingFeature`).
3. Commit your changes (`git commit -m 'Add some AmazingFeature'`).
4. Push to the branch (`git push origin feature/AmazingFeature`).
5. Open a Pull Request.

## 📄 License

This project is open-source. It is built by the community, for the community.