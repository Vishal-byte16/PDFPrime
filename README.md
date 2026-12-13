# PDFPrime

PDFPrime is a native Android PDF utility app written in Kotlin. This repository contains the Android Studio project source.

## Features

- **Merge PDF:** choose multiple PDFs, reorder them by dragging, and merge them into one file.
- **Split PDF:** split a PDF into two files after a user-selected page.
- **Edit PDF text:** add text overlays, move and resize them, change colour/font, delete selected text, and export the edited PDF.
- **Image to PDF:** select one or more images, reorder them, and create a multi-page A4 PDF.
- **Optimize PDF:** render pages and re-encode them as JPEG images to reduce file size.

## Important limitations

- PDF optimization rasterizes every page. Text in the optimized file is no longer selectable/searchable, vector graphics become raster images, and quality may decrease. Keep the original PDF. The output is not guaranteed to be smaller; the app reports the actual size change.
- The PDF text editor currently supports text overlays only. Drawing, highlighting, inserting images, and undo are not implemented; those toolbar controls are hidden rather than shown as inactive features.
- The editor uses standard PDF Type-1 fonts. Characters outside the supported WinAnsi range are replaced with `?`.
- Output files are written to the app-specific Documents directory (`Android/data/<package>/files/Documents`) except edited PDFs, where the Android save-document picker lets the user choose a destination.
- Password-protected PDFs may not open unless the library can load them without a password.
- Very large or unusually complex PDFs may use substantial memory. Test with copies of important documents.

## Tech stack

- Kotlin
- Android SDK (compile/target SDK 34, minimum SDK 24)
- AndroidX AppCompat, Core KTX, Activity KTX, RecyclerView
- Material Components
- PDFBox-Android 2.0.27.0
- View Binding and XML layouts
- Gradle Kotlin DSL, Gradle Wrapper 8.13
- Java 17 compatibility

## Build requirements

- Android Studio with Android Gradle Plugin 8.7.3 support
- JDK 17
- Android SDK Platform 34
- Internet access on the first Gradle sync so Gradle and dependencies can be downloaded

## Build

1. Clone the repository:
   ```bash
   git clone <repository-url>
   ```
2. Open the cloned `PDFPrime` folder in Android Studio.
3. Let Gradle sync and install the required Android SDK components.
4. Run the `app` configuration on an Android device or emulator.

Command line:

**Windows**
```powershell
.\gradlew.bat assembleDebug
```

**macOS/Linux**
```bash
chmod +x gradlew
./gradlew assembleDebug
```

The debug APK is generated at:
`app/build/outputs/apk/debug/app-debug.apk`

## Project layout

```text
PDFPrime/
├── app/
│   ├── src/main/
│   │   ├── java/com/pdfprime/app/  # Activities, PDF helpers and adapters
│   │   ├── res/                    # Layouts, drawables, themes and icons
│   │   └── AndroidManifest.xml
│   ├── build.gradle.kts
│   └── proguard-rules.pro
├── gradle/wrapper/
├── gradle/libs.versions.toml
├── build.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
└── settings.gradle.kts
```

## Storage and privacy

The app uses Android's Storage Access Framework to let the user select source documents and images. It does not need broad shared-storage permissions for these picker workflows. Generated files are stored locally on the device. No account, analytics, or cloud upload feature is configured in this source.

## Tests

The supplied project contains only starter/example tests. Feature-specific automated tests and device testing should be added before a production release.

## License

No license was supplied with the original project. Until a license is added, all rights remain with the copyright holder; do not assume the source is licensed for reuse or redistribution.
