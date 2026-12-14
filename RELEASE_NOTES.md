# HIRADIA v1.0.11 — Release Notes

**Application Name:** HIRADIA (هیرادیا)  
**Package ID:** `com.hiradia.academic.iafaly`  
**Version:** `1.0.11` (`versionCode = 12`)  
**Target Compatibility:** Android 7.0+ (`minSdk = 24`, up to Android 16 / API 36)

## What's New in v1.0.11

- **Camera Cutout & Edge-to-Edge Polish**: Fixed top app bar overlap with display camera punch-holes (`windowLayoutInDisplayCutoutMode = shortEdges` and clean `WindowInsets.safeDrawing` padding across portrait & landscape).
- **Zero-Lag UI & Fast Multi-Project Workspace**: Replaced synchronous full-project JSON decoding and main-thread diagram drawing with SQLite lightweight `ProjectSummary` queries, debounced persistence, incremental disk size tracking, and off-thread Compose preview bitmaps.
- **Updated Brand Identity**: New deep emerald botanical-molecular adaptive launcher icon and transparent in-app brand marks across top bar, dashboard, settings, and exported PDF covers.
- **Agentic Image Search, Cropping & Rate-Limit Resilience**: Multi-source HTTPS scientific research (Wikimedia Commons, Wikipedia `media-list` & `summary`, OpenAlex scholarly abstracts), interactive `ImageCropDialog`, automatic margin trimming, zero-permission Photo Picker (`PickVisualMedia`), AI `CROP_SOURCE_PAGE` tool, and per-stage checkpoints for Web Research, PDF batches, and visuals.
- **Dynamic GitHub Actions Versioning**: CI workflow now automatically reads `versionName` from `app/build.gradle.kts` when building and publishing releases (`HIRADIA-v1.0.11.apk`).
