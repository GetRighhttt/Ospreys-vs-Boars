# Ospreys vs Boars

![Ospreys vs Boars football artwork with the two teams facing off](docs/readme-header.jpg)

An offline arcade football game for **Android, iOS, and desktop**, built with
Kotlin Multiplatform and Compose Multiplatform. Take the Miami Ospreys past
the Daytona Boars with quick jukes, well-timed spins, and a clear path to the
end zone. Both teams are fictional.

## Screenshots

### iPhone

<p>
  <img src="docs/media/iphone-kickoff-title.png" width="225" alt="Ospreys vs Boars title screen with stadium tunnel artwork">
  <img src="docs/media/iphone-drive-home-dark.png" width="225" alt="Miami vs Daytona difficulty picker with Easy selected">
  <img src="docs/media/iphone-gameplay.png" width="225" alt="Miami runner approaching Daytona defenders with Juke and Spin controls">
</p>

Title screen, difficulty selection, and a drive in progress, captured on an
iPhone 17 Pro. These captures show the game's existing presentation; some
menus and controls have evolved in version 2.0.

### macOS

![Desktop gameplay showing the field, runner, defenders, move controls, and yards to goal](docs/media/macos-app-store/03-gameplay.png)

## Game modes

Choose **Kickoff** or **Redzone** on Home, then pick **Easy, Medium, Hard,
or Extreme**.

| Mode | The challenge |
| --- | --- |
| **Kickoff** | Complete a 100-yard drive. Higher difficulties bring faster, more frequent defensive rushes. Your best yardage and touchdown count are saved on the device for each difficulty. |
| **Redzone** | Score from the 35-yard line in three attempts. The first defenders line up at the 20, with three to six defensive waves depending on difficulty. One touchdown or three tackles ends the challenge. |

Use **Juke** for a quick sideways cut and **Spin** to break through a head-on
defender. A well-timed move pushes defenders away, and a spin's knockback can
carry into another defender.

New players can open **How to play** for a walkthrough of steering, defenders,
and scoring. After a drive, share a scorecard image with your result, yardage,
and time. On desktop, the scorecard is copied to the clipboard.

## Controls

| Input | Steer | Juke | Spin |
| --- | --- | --- | --- |
| **Touch** | Move the steering bubble on the left; push farther for more speed and release to stop. | Tap the left or right Juke button. | Tap Spin. |
| **Mouse** | Drag and hold on the field; drag farther for more speed. Return to the drag's starting point or release to stop. | Click the left or right Juke button. | Click Spin. |
| **Keyboard** | WASD or arrow keys. | Q for left, E for right. | Space. |

Open **…** during a match to pause and access Settings. You can toggle sound
effects, choose thumbstick or field-drag steering on touch devices, or select
**Leave match** to return to Home. Close Settings to resume.

## Run locally

Use **JDK 21** and the included Gradle wrapper. Android builds use **SDK 36**
and support devices running **API 26 or later**. iOS builds require **macOS
and Xcode**.

```sh
git clone https://github.com/GetRighhttt/Ospreys-vs-Boars.git
cd Ospreys-vs-Boars
```

**Desktop**

```sh
./gradlew :desktopApp:run
```

**Android** — Open the repository in Android Studio and run the `androidApp`
module on an emulator or connected device. To build a debug APK:

```sh
./gradlew :androidApp:assembleDebug
```

**iOS** — Open `iosApp/FloridaClassic.xcodeproj` in Xcode and run the
`FloridaClassic` scheme on an Apple Silicon simulator or ARM64 device. Set
your signing team for a physical device. The Xcode build phase builds the
shared Kotlin framework automatically.

## Project structure

| Directory | Purpose |
| --- | --- |
| `gameCore/` | Shared Kotlin game rules, movement, collisions, and defender behavior. |
| `shared/` | Compose screens, rendering, input, and platform integrations. |
| `androidApp/` | Android launcher. |
| `iosApp/` | Xcode project and iOS launcher. |
| `desktopApp/` | Desktop launcher, packaging, and rendering tests. |

Run the game rules, shared input, and desktop rendering tests with:

```sh
./gradlew :gameCore:jvmTest :shared:jvmTest :desktopApp:jvmTest
```

The [development guide](docs/development-guide.md) explains the source and
setup in more detail. Explore [movement and collisions](docs/drive-movement-and-collisions.md)
or follow the [Kotlin Multiplatform lessons](docs/development-guide.md#learning-sequence)
and their checkpoint branches. See the [changelog](CHANGELOG.md) for version 2.0 features.

## Privacy and license

Gameplay runs on your device, with no accounts, ads, analytics, or tracking.
Read the [privacy policy](PRIVACY.md). Source code is available under the
[MIT license](LICENSE).
