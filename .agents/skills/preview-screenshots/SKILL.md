---
name: preview-screenshots
description: Export Jetpack Compose @Preview screenshots as PNGs organized by device type.
---

# Preview Screenshots

Export `@FluxPreview` composables to PNG and organize them by device folder under `build/compose-preview/`.

## 1. Identify Target Previews

1. Export **only** the `@FluxPreview` / `@Preview` functions declared in these four screen files:
   - `app/src/main/java/com/mskd/flux/screens/catalog/CatalogScreen.kt`
   - `shared/src/commonMain/kotlin/com/mskd/flux/features/movie/ui/MovieScreenContent.kt`
   - `shared/src/commonMain/kotlin/com/mskd/flux/features/show/ui/ShowScreenContent.kt`
   - `shared/src/commonMain/kotlin/com/mskd/flux/features/season/ui/SeasonScreenContent.kt`

   Optionally verify their FQNs with:
   ```bash
   <android_bin> preview list --all --format=text "gradle://.?:app@fossDebug"
   ```
2. Always use `gradle://.?:app@fossDebug` as the reference, including for `:shared` previews (`:shared` uses `com.android.kotlin.multiplatform.library` and cannot be targeted directly, while `:app@fossDebug` resolves both `:app` and `:shared`).

## 2. Render PNGs via the `compose-preview` Sidecar

1. Read the sidecar URL from `~/.android/cli/sidecars/compose-preview.json` and verify it with `curl -s <URL>/api/status` (which also returns `android_bin`). If unavailable, ask the user to open the **Android Compose Preview** pane.
2. Render the selected FQNs with `POST /api/session` (always pass `X-Sidecar-Conversation: <conversation_id>`):
   ```bash
   curl -s -X POST <URL>/api/session \
     -H "X-Sidecar-Conversation: <conversation_id>" \
     -H "Content-Type: application/json" \
     -d '{
       "project_dir": "<absolute_project_dir>",
       "reference": "gradle://.?:app@fossDebug",
       "fqns": ["<fqn1>", "<fqn2>"],
       "wait": true
     }'
   ```
3. Verify the job finishes with `"status": "completed"` and `"error": null`. Outputs are written to `build/compose-preview/<fqn>/` as `<PreviewName>_<n>.png` with companion `<PreviewName>_<n>.json` files.

## 3. Rename and Organize by Device Type

Match each PNG to its `@FluxPreview` device (defined in `shared/src/commonMain/kotlin/com/mskd/flux/ui/Preview.kt`) using `width` and `height` from its companion `.json` file—never rely on the numeric `_<n>` suffix order:

| Dimensions (`width` × `height`) | Device Folder |
| --- | --- |
| `1080` × `2424` | `Phone` |
| `2424` × `1080` | `Phone_Landscape` |
| `982` × `2208` | `Foldable_Closed` |
| `1864` × `2208` | `Z_Fold_8` |
| `2258` × `2468` | `Z_Fold_8_Ultra` |
| `900` × `1440` | `Tablet_7` |
| `2560` × `1600` | `Tablet_10` |

Move each PNG to `build/compose-preview/<DeviceFolder>/<PreviewFunctionName>.png` and remove the temporary `com.mskd.flux.*` subdirectories so every device folder contains one PNG per preview function.
