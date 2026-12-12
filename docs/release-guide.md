# Ospreys vs Boars release guide

## iOS 2.0 (7) — December 12, 2026

Bundle ID: `com.stefan.floridaclassic`. Apple team: `5P5T7XT5P2`.
App Store Connect app: `6843498981`. Release source branch: `develop`.

This candidate includes the ice blue/navy Ospreys, violet/silver Boars,
refreshed tunnel, mascot and icon, and approved thumbstick tuning (46 dp
full-speed travel, 26 ms turn response).

- Game core, shared input, and desktop rendering tests passed December 12.
- Prior local Debug 2.0 (6) was played and approved by Stefan on iPhone 17 Pro.
- Release archive, build 7 device QA and refreshed store media: pending.
- iPad layout verification for the refreshed identity: pending.
- App Store Connect iOS 2.0 is Prepare for Submission, with no build selected.
- Automatic release after approval is selected.
- Existing build 6 screenshots and reviewer attachment predate the identity
  refresh and must be replaced before submission.

Build artifacts, capture tools, logs and QA media belong under ignored
`build/release-2.0-7/`. Keep capture-only targets out of the shipping project.
Record the candidate commit and final verification here before handoff.
