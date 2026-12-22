# Inkwell — Native Android Drawing & Animation Studio

A premium, offline-first drawing and frame-by-frame animation app built natively for Android with **Jetpack Compose**, **Material 3**, and **Kotlin 2.0+**.

## Features

### Drawing Tools
- **6 Brush Types**: Pencil, Pen, Crayon, Watercolor, Marker, Airbrush — each with unique texture shaders
- **Eraser** with pressure-sensitive clearing
- **Adjustable Size, Opacity, Hardness, Flow, Spacing, Smoothing**
- **Pressure & Tilt Sensitivity** support
- **Real-time stroke preview** with viewport-transform awareness

### Layers
- Unlimited layers with **visibility toggle, opacity, blend modes** (Normal, Multiply, Screen, Overlay, etc.)
- **Drag-to-reorder**, duplicate, delete
- **Offscreen ARGB_8888 Bitmap layers** composited via hardware-accelerated viewport
- No unbounded `List<Path>` — all strokes rendered to persistent layer bitmaps

### Animation
- **Frame-by-frame animation** with per-frame duration
- **Onion skinning** (previous/next frames, configurable opacity & color)
- **Playback controls**: play, pause, FPS (1-60), loop, ping-pong
- **Frame thumbnails** with drag-to-reorder

### Canvas & Paper
- **Configurable canvas size** (up to 4K+)
- **Paper textures**: White, Cream, Linen, Kraft, Newsprint, Graph, Dark
- **Grid overlay** with customizable spacing
- **Viewport**: pan, zoom (0.1x-10x), rotate

### Selection & Transform
- **Lasso selection** with feathering
- **Move, Transform, Fill, Eyedropper** tools
- **Selection modes**: New, Add, Subtract, Intersect, Invert

### Colors
- **15 curated preset colors** (warm paper-and-pencil palette)
- **Full HSV color picker** with live preview
- **Eyedropper** from canvas

### Data & Export
- **Room database** for local project storage
- **Project export/import** as `.inkwell` JSON
- **PNG export** (current frame)
- **GIF/MP4 export** (animation) — TODO
- **Auto-save** on changes

## Architecture

```
app/
├── data/           # Room entities, DAO, Repository
├── engine/         # BitmapLayerManager, StrokeRenderer (core rendering)
├── model/          # Data classes (Project, Layer, Frame, Brush, etc.)
├── ui/             # Compose UI (MainScreen, DrawingCanvas, Panels, Toolbars)
└── InkwellApplication, MainActivity
```

### Rendering Pipeline
1. **StrokeRenderer** captures input points → builds smoothed `Path`
2. **BitmapLayerManager** renders strokes to per-layer `ARGB_8888` `Bitmap` (offscreen)
3. **Composite pass** blends visible layers with blend modes → single output `Bitmap`
4. **Compose `Canvas`** draws composite bitmap + live stroke preview + selection overlay

All heavy lifting runs on `Dispatchers.Default`; UI stays 60fps.

## Build Requirements

- **Android Studio Koala+** or **CLI with Gradle 8.7+**
- **JDK 17**
- **Android SDK 35** (compileSdk), **minSdk 26**

```bash
./gradlew assembleDebug --no-daemon
```

## Project Structure

```
Inkwell-By-Mexedine/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/inkwell/
│       │   ├── data/           # Room persistence
│       │   ├── engine/         # BitmapLayerManager, StrokeRenderer
│       │   ├── model/          # @Serializable data models
│       │   ├── ui/             # Compose screens & components
│       │   ├── InkwellApplication.kt
│       │   └── MainActivity.kt
│       └── res/
│           ├── values/strings.xml, colors.xml, themes.xml
│           └── xml/file_paths.xml, backup_rules.xml, data_extraction_rules.xml
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradle/libs.versions.toml
└── gradle/wrapper/gradle-wrapper.properties
```

## Tech Stack

| Component | Version |
|-----------|---------|
| Kotlin | 2.0.20 |
| AGP | 8.7.0 |
| Compose BOM | 2024.12.00 |
| Material 3 | 1.3.0 |
| Room | 2.6.1 |
| Coroutines | 1.8.0 |
| Serialization | 1.6.3 |
| Coil | 2.7.0 |

## License

MIT — see [LICENSE](LICENSE)

---

**Built with ❤️ for Android. No NDK, no WebViews, pure Kotlin + Compose.**