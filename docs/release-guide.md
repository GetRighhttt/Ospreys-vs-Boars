# Ospreys vs Boars release guide

## iOS 2.0 (7) — December 12, 2026

Bundle ID: `com.stefan.floridaclassic`. Apple team: `5P5T7XT5P2`.
App Store Connect app: `6843498981`. Release source branch: `develop`.

This candidate includes the ice blue/navy Ospreys, violet/silver Boars,
refreshed tunnel, mascot and icon, and approved thumbstick tuning (46 dp
full-speed travel, 26 ms turn response).

- All 120 tests passed December 12: 81 game core, 25 shared input, and 14 desktop rendering tests.
- Prior local Debug 2.0 (6) was played and approved by Stefan on iPhone 17 Pro.
- Release archive and local App Store distribution export succeeded.
- Candidate source commit: `70aa5aa` on `develop`.
- Physical iPhone 17 Pro, iOS 27.3 (`24C65`), Release 2.0 (7): the first
  walkthrough passed launch, Kickoff setup, tackle/result, Share scorecard
  visibility, retry, leaving through Settings and starting Redzone on Hard.
- A supplemental capture saved an earlier gameplay still but failed when the
  Redzone Home button disappeared after leaving the match. The confirmation
  run reached a 32-yard Kickoff result, then could not find Try again because
  the screen had already returned to active gameplay. Preserve these result
  bundles; the automated capture was not stable across repeats. The initial
  complete passing walkthrough remains the review video candidate.
- Reviewer recording was exported and opened/played in QuickTime; selected
  stills were inspected at full size. No personal content is visible.
- iPad Pro 13-inch (M5) simulator: Release build passed portrait and landscape
  Home, difficulty, gameplay/result and Settings checks. No physical iPad was
  connected. Narrow resizable-window coverage remains unverified.
- Store PNGs are opaque sRGB: iPhone 1206 × 2622, iPad 2064 × 2752 and
  landscape 2752 × 2064. Fresh media is under `media/store/`.
- App Store Connect iOS 2.0 is Prepare for Submission, with processed build 7 selected and saved.
- Automatic release after approval is selected.
- Uploaded and verified four refreshed iPhone screenshots and three iPad
  screenshots. Removed the six outdated iPad images with Stefan’s approval.
- Replaced the build 6 reviewer attachment with the build 7 physical-device
  walkthrough and saved matching device, OS and build details in Notes.
- Generated and uploaded the requested 3D football header at 3840 × 1646;
  verified it in Apple’s iPhone product-page preview. Source, prompt and export
  are under `build/release-2.0-7/media/header/`.
- Added a dedicated 1920 × 1280 3D Search Results picture; verified the saved
  asset and its iPhone Search Results preview. Source, prompt and export are
  under `build/release-2.0-7/media/search-results/`. This listing change did not
  require a new binary or build number.
- Stefan cancelled the proposed icon change. Keep the existing icon and build 7.

Build artifacts, capture tools, logs and QA media belong under ignored
`build/release-2.0-7/`. Keep capture-only targets out of the shipping project.
Record the candidate commit and final verification here before handoff.

## Remaining external steps

Stefan explicitly authorized the build upload. Xcode reported upload success
on December 12, 2026 at 4:59 PM CST, and App Store Connect showed iOS 2.0 (7)
as Processing. No review submission was performed. The local IPA is saved at
`build/release-2.0-7/Export/FloridaClassic.ipa` (SHA-256
`d08c0d585d5d233d2054765efa19015bc1ad7fe0696b76742c5636c222d321f4`).

The source push to `origin/develop` was also rejected by automatic approval
review pending specific authorization. Release commits remain local.

Build 7 finished processing and is Ready to Submit. It is selected in the
iOS 2.0 draft. Header, screenshots, reviewer video and matching Notes were
saved and verified. Automatic release remains selected. No App Review
submission was made. The narrow iPad-window check and repeat-capture
limitations above remain documented for the submission decision.

The source push to `origin/develop` still requires explicit approval.
The separate native macOS 2.0.0 draft was not changed by this iOS workflow.

## Native macOS 2.0.0 (3) — December 12, 2026

Release prep uses the same blue/navy Osprey identity and shared gameplay
source as iOS 2.0 (7), with the Mac ICNS updated from the existing blue icon.
The last uploaded native Mac build was 2.0.0 (2). Build 3 is the new candidate.
Use the existing App Store packaging variant and Amazon Corretto 21 to keep
the bundled runtime self-contained. Release source commit: `14d8d13` on `develop`. The iOS draft now shows
Waiting for Review.

- Mac App Store package and Xcode local archive export succeeded without
  provisioning updates. App signature verified with `codesign --verify --deep
  --strict`; App Sandbox and required JVM runtime entitlements are present.
- Installer signature verified with `pkgutil --check-signature`, using the
  existing Mac application and installer distribution identities.
- Verified on the physical MacBook Air (Apple M4), macOS 27.2.1 (`26B131`).
  The packaged app launched; observed a 13-yard Kickoff result, retry,
  Scorecard copied, Settings/Leave match, and Redzone first/second attempts
  with 2-yard results. The existing 120 rule/input/rendering tests passed
  earlier for this shared gameplay source; only Mac packaging/icon changed.
- Captured only the game window with Stefan’s explicit command-line capture
  approval. Six opaque 1280 × 800 screenshots show the blue identity. A
  silent 54-second MP4 walkthrough and raw recording are saved under
  `build/release-macos-2.0.0-3/media/`; playback was checked in QuickTime.
- Xcode-exported candidate package:
  `build/release-macos-2.0.0-3/Export/Ospreys vs Boars.pkg`.
- Mac App Store draft is 2.0.0 Prepare for Submission, with processed build 3
  selected and saved. Six refreshed screenshots, build 3 reviewer video and
  updated Notes were verified after reloading the page. Automatic release is
  selected. The encryption questionnaire is complete (no algorithms
  implemented by this offline game).
- Stefan explicitly approved the Mac build 3 upload and replacement of old
  Mac media. Xcode reported Upload succeeded and EXPORT SUCCEEDED. Apple
  emitted missing-dSYM warnings for bundled third-party JVM native libraries;
  these did not block upload. App Store Connect upload status is Complete;
  build 3 is processed and selectable in the Mac App Store draft.
- Replaced all six old Mac screenshots with current blue-identity images,
  attached the build 3 reviewer video, and saved matching reviewer Notes.
  Automatic release remains selected. No Mac App Review submission occurred.
- No matching Mac provisioning profile is embedded. Apple accepted build 3
  for App Store selection but explicitly marked it unavailable for TestFlight.
  TestFlight distribution would require a matching profile and a new build.

## Mac TestFlight signing fix — December 14, 2026

Build 3 uploaded successfully but Apple warning 90889 made it ineligible for
TestFlight because the main app had no provisioning profile. Build 4 adds
the app profile and a separate profile for the bundled Java runtime, using
the existing Mac distribution certificate and team `5P5T7XT5P2`.

The registered bundle IDs are `com.stefan.floridaclassic` and
`com.oracle.java.com.stefan.floridaclassic`. The app entitlements now include
the matching application and team identifiers. Profiles expire December 5,
2027; keep the downloaded signing files out of Git.

Place the profiles in `desktopApp/packaging/macos/profiles/` as
`embedded.provisionprofile` and `runtime.provisionprofile`, or pass their
paths through `-PmacProvisioningProfile` and `-PmacRuntimeProvisioningProfile`.
Both are required inputs for the Mac App Store packaging variant.

Build with Amazon Corretto 21 and the existing signing identity:

```sh
./gradlew :desktopApp:packagePkg -PmacAppStore=true -PmacBuildNumber=4 \
  '-Pcompose.desktop.mac.signing.identity=STEFAN LAMARIO BAYNE (5P5T7XT5P2)'
```

Build 4 artifacts and verification logs belong under
`build/release-macos-2.0.0-4/`. Verify both embedded profiles, the app's
signed identifiers, and Apple's processed TestFlight status before handoff.

Xcode export must use the exact Mac application certificate fingerprint
(`78F03507EF32C4344E8D2598E70BBB260F39FBFA`) for `signingCertificate`.
Its `provisioningProfiles` mapping includes only the main app and profile
`90d3a044-affc-4236-827f-820c75cc0413`. Leave the runtime profile embedded
by Compose; Xcode rejects an explicit runtime entry in that export mapping.

Local package and Xcode export succeeded. Both embedded profiles survived
inside the exported installer; strict deep signature verification passed.
Direct local launch was blocked by macOS production-profile enforcement, so
the new package has not yet received a gameplay check through TestFlight.
Gameplay code is unchanged from build 3.

Build 4 uploaded successfully December 14 at 12:26 AM CST. The upload
no longer reports warning 90889 or a provisioning-profile failure. Apple
reported only missing-dSYM warnings for the packaged launcher/runtime
and native dependencies. App Store Connect initially showed Processing.

Build 4 finished processing and, after saving the same no-encryption
declaration as build 3, shows **Ready to Submit** in macOS TestFlight.
No tester group has been assigned. The existing Mac App Store submission
is **Waiting for Review** with build 3; replacing that submitted build
requires withdrawing and resubmitting the Mac version. The iOS 2.0
submission is also Waiting for Review and was not changed.

## Replacement iOS build 8 — December 14, 2026

Stefan requested new Mac and iOS builds with all existing screenshots and
reviewer videos preserved. iOS remains version 2.0 with build number 8.
Gameplay, app artwork, and store media are unchanged from build 7. The
Mac replacement is 2.0.0 (4), verified Ready to Submit in TestFlight.

Release settings and Mac signing fix are committed as `f5d7ce7` on
`develop`. iOS build 8 was archived from that commit and uploaded
successfully at 12:38 AM CST. The exported IPA uses the App Store profile
for `5P5T7XT5P2.com.stefan.floridaclassic`, expires December 9, 2027,
has `beta-reports-active = true` and `get-task-allow = false`. Local export
and Apple upload validation passed. No new gameplay walkthrough was made
for this build-number-only iOS replacement. Existing media remains saved
in App Store Connect.

iOS build 8 finished processing and shows **Ready to Submit** in TestFlight.
Both requested replacement uploads are processed. The existing iOS and Mac
App Store submissions still reference builds 7 and 3 respectively while
Waiting for Review; no withdrawal, build replacement, or resubmission was
performed. Store screenshots and reviewer videos were not changed.

## Replacement submissions — December 14, 2026

With Stefan’s explicit authorization, withdrew the pending Mac and iOS
versions, selected Mac 2.0.0 (4) and iOS 2.0 (8), and submitted both
replacements to App Review. Apple confirmed each submission; both versions
now show **Waiting for Review**. Automatic release after approval remains
selected for both platforms.

All existing screenshots and reviewer videos were preserved. Reviewer
Notes now identify the retained Mac build 3 and iOS build 7 recordings and
explain that gameplay and artwork are unchanged in the replacement builds.
The Mac note also describes the app and Java runtime provisioning fix.
