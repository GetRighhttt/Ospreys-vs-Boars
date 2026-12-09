# Ospreys vs Boars

![Ospreys vs Boars artwork showing a football play on a green field](docs/readme-header.jpg)

Ospreys vs Boars is a football game for Android, iOS, and desktop. Use jukes
and spins to get the Miami Ospreys past the Daytona Boars. Both teams are
fictional. Choose a mode on Home, then pick Easy, Medium, Hard, or Extreme.

- **Kickoff** is the 100-yard drive. Higher difficulties bring faster, more
  frequent rushes from upfield. Your best yardage and touchdown count
  are saved on the device for each difficulty.
- **Redzone** gives you three attempts from the 35-yard line. The first
  defenders line up at the 20. Easy, Medium, Hard, and Extreme send three
  through six waves as you advance.

## Gameplay preview

<p>
  <img src="docs/media/iphone-kickoff-title.png" width="225" alt="Ospreys vs Boars stadium tunnel and wordmark">
  <img src="docs/media/iphone-drive-home-dark.png" width="225" alt="Miami vs Daytona difficulty picker with Easy selected">
  <img src="docs/media/iphone-gameplay.png" width="225" alt="Miami runner facing two Daytona defenders with Juke and Spin controls">
</p>

Captured on an iPhone 17 Pro.

## Controls

- On iPhone, iPad, and Android, steer with the bubble on the left and tap Juke or Spin on
  the right. Push the bubble farther for more speed and lift your thumb to stop.
- On desktop, drag and hold with a mouse to steer. Drag farther for more speed.
  Move back to where you started the drag or release to stop.
- Steer with WASD or the arrow keys. Press Q or E to juke and Space to spin.

Open **…** during Kickoff or Redzone to pause the match. In Settings, you can
toggle sound effects or choose between the thumbstick and field drag on touch
devices. Close Settings to resume, or choose **Leave match** to return to Home.

## Run locally

- On Android, run the `androidApp` configuration in Android Studio.
- On iOS, open `iosApp/FloridaClassic.xcodeproj` and run the `FloridaClassic`
  scheme in Xcode.
- On desktop, run `./gradlew :desktopApp:run` from the repository root.

The [development guide](docs/development-guide.md) covers setup, source files,
and tests. The [learning sequence](docs/development-guide.md#learning-sequence)
links to the Kotlin Multiplatform lessons and their checkpoint branches.

[MIT license](LICENSE)
