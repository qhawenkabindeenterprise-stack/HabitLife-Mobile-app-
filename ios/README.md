# Habit Life — iOS Source Project

> **Build Environment Note:** This cloud workspace runs on **Linux** and only compiles Android binaries (`.apk` / `.aab`). Compiled iOS binaries (`.app`, `.xcarchive`, and `.ipa` App Store bundles) require **macOS** and **Apple Xcode (`xcodebuild`)**.

This folder contains the native **SwiftUI iOS source project** ready to generate and archive on a Mac:

- `project.yml` — XcodeGen project specification (`com.aistudio.ascend.habit`, version `1.0.1`)
- `ExportOptions.plist` — `xcodebuild -exportArchive` configuration for producing `HabitLife.ipa`
- `HabitLife/HabitLifeApp.swift` — SwiftUI app entry point launching asynchronous update check on startup
- `HabitLife/Services/AppUpdateService.swift` — Asynchronous mobile app update checker built with Swift `async`/`await`, `@MainActor`, and `URLSession.shared.data(from:)`
- `HabitLife/Views/ContentView.swift` — SwiftUI interface with asynchronous update banner, Website Blocklist (with 20-second kickout countdown), and Manage Payments status

## Building the `.ipa` Bundle on macOS

```bash
cd ios
brew install xcodegen   # once if not installed
xcodegen generate
xcodebuild -project HabitLife.xcodeproj \
  -scheme HabitLife \
  -configuration Release \
  -sdk iphoneos \
  -archivePath build/HabitLife.xcarchive \
  archive
xcodebuild -exportArchive \
  -archivePath build/HabitLife.xcarchive \
  -exportOptionsPlist ExportOptions.plist \
  -exportPath build/ipa
```
