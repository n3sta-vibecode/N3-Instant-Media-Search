# F-Droid distribution readiness (preliminary)

## Summary

The current Android source is **not ready for submission to the official F-Droid repository**. A first-pass static review found several major build and policy questions that need resolution before an F-Droid recipe can be credible. This is not an F-Droid acceptance decision.

## Issues found in the current Android project

- The app directly depends on Firebase Analytics and Firebase Messaging, and the manifest contains Firebase/Google-services components. The app needs an F-Droid-specific build variant that removes or replaces these services and their SDKs, not just a different APK signing key.
- The app includes Google Play Services' OSS Licenses UI/plugin and ML Kit GenAI APIs, plus AICore integrations. These need to be assessed for source availability, licensing, runtime requirements, and whether they can be excluded from an F-Droid build without breaking app initialization or core flows.
- Proprietary Qualcomm/QNN `libQnn*.so` runtime files have been removed from the tracked source tree, and Gradle now explicitly excludes them from APK packaging. The app can only try to use compatible runtime libraries already present on the device; NPU support may therefore be unavailable on some devices. Re-check generated APKs and source archives before distribution.
- Gradle uses Google's Maven repository as well as Maven Central, so all release dependencies and plugins need a license/source audit and a build test in the intended F-Droid build environment.
- The configured Android ABI is `arm64-v8a` only. That may exclude many devices; decide whether this is intentional for the store build.
- The Hugging Face OAuth redirect scheme is still a placeholder and needs a real registered value or a documented disabled/no-OAuth behavior in the store build.
- The dedicated `fdroid` build type is unsigned so F-Droid can sign it with its repository key. The existing local `release` signing setup is unchanged for continuity with direct APK installs.
- A verified Android build was not possible in this workspace because Java is not installed. This readiness check is therefore static, not a successful clean-build/reproducibility test.

## No ID scanning

The current Kotlin source search did not find an active Photo ID Capture / passport-check implementation. It did find bundled passport/ID sample photographs and unused Photo Check/ID-related strings. Those sample assets and the orphaned strings have been removed from this checkout so they cannot accidentally be packaged as examples. Keep ID/passport scanning out of any future store variant as requested.

## Practical distribution paths

1. **Official F-Droid** — still the preferred FOSS-store target if the dependencies and native libraries can be replaced or cleanly excluded, then the app can build from source in F-Droid's recipe and pass review.
2. **IzzyOnDroid** — a possible alternative repository for open-source Android apps, but it is still a curated F-Droid-compatible repository; it does not make proprietary dependencies or bundled binaries acceptable by default.
3. **GitHub Releases + Obtainium** — the most practical fallback for direct distribution if an F-Droid-compliant build is not feasible. Obtainium tracks an app's public release artifacts; it is an installer/updater workflow, not a curated app store.
4. **Commercial stores (for example, Samsung Galaxy Store or Amazon Appstore)** — independent listing routes, but require a publisher account, store-specific review and release assets. They are alternatives for reach, not substitutes for the FOSS/source-build work above.

## Build preparation in this checkout

The Android application ID is `com.n3.instant.media.search`.

A dedicated unsigned Gradle build type named `fdroid` has been added. From `Android/src`, the intended task is:

```sh
./gradlew :app:assembleFdroid
```

The output is intentionally unsigned so the distribution pipeline can apply its own signing key. A GitHub Actions workflow, `.github/workflows/build_fdroid_apk.yaml`, now builds `:app:assembleFdroid` and uploads the APK as a 14-day artifact when manually dispatched or when the Android sources change on the configured branch/PR.

**This build type still does not remove Google/Firebase/ML Kit dependencies, so it is a preparation scaffold and must not be treated as F-Droid-compliant or submitted yet.** Proprietary Qualcomm QNN runtime binaries were removed from tracked source and excluded from APK packaging, but verify every generated artifact. Java is not installed in the current workspace, so the Gradle task has not been run here; the GitHub Actions workflow has also not yet run.

## Next steps

- Make a dedicated store build variant with ID/passport scanning omitted, telemetry/push and Play-services-only integrations removed or replaced, and verify that no non-redistributable native binaries enter the artifact.
- Audit the complete resolved dependency and asset licenses; verify the resulting variant builds from a clean checkout without private credentials or prebuilt release APKs.
- If that variant passes, prepare the F-Droid metadata/recipe and submit it for review. Otherwise publish a clearly labeled, source-linked release through GitHub and provide Obtainium instructions; consider IzzyOnDroid only after its requirements are met.
