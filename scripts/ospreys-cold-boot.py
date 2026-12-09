#!/usr/bin/env python3
"""Cold launch Ospreys vs Boars on physical Android and iOS devices."""

import argparse
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile

PROJECT = Path(__file__).resolve().parents[1]
ANDROID_PACKAGE = "com.stefan.floridaklassic"
IOS_BUNDLE = "com.stefan.floridaclassic"


def run(*arguments, capture=False):
    return subprocess.run(
        arguments, cwd=PROJECT, check=True, text=True,
        stdout=subprocess.PIPE if capture else None,
    ).stdout


def choose_device(devices, requested, platform):
    if requested in devices:
        return requested
    if requested is None and len(devices) == 1:
        return devices[0]
    if not devices:
        raise RuntimeError(f"No connected physical {platform} device found.")
    available = ", ".join(devices)
    raise RuntimeError(
        f"Choose a connected device with --{platform.lower()}-device. Available: {available}"
    )


def launch_android(args):
    adb = shutil.which("adb")
    if adb is None:
        sdk = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT")
        sdk_dir = Path(sdk).expanduser() if sdk else Path.home() / "Library/Android/sdk"
        adb = sdk_dir / "platform-tools/adb"
        if not adb.is_file():
            raise RuntimeError("adb was not found. Add Android SDK platform-tools to PATH.")

    devices = []
    for line in run(adb, "devices", "-l", capture=True).splitlines():
        fields = line.split()
        if len(fields) >= 2 and fields[1] == "device" and not fields[0].startswith("emulator-"):
            devices.append(fields[0])
    device = choose_device(devices, args.android_device, "Android")
    command = (adb, "-s", device)
    if args.build:
        run(PROJECT / "gradlew", ":androidApp:assembleDebug", "--max-workers=2")
        apk = PROJECT / "androidApp/build/outputs/apk/debug/androidApp-debug.apk"
        run(*command, "install", "-r", apk)

    run(
        *command, "shell", "am", "start", "-S", "-W",
        "-a", "android.intent.action.MAIN", "-c", "android.intent.category.LAUNCHER",
        "-n", f"{ANDROID_PACKAGE}/.MainActivity",
    )
    print("Ospreys cold launched on Android.", flush=True)


def launch_ios(args):
    with tempfile.TemporaryDirectory(prefix="ospreys-devices-") as folder:
        output = Path(folder) / "devices.json"
        run("xcrun", "devicectl", "list", "devices", "--timeout", "15", "--json-output", output,
            capture=True)
        devices = json.loads(output.read_text())["result"]["devices"]

    candidates = []
    for device in devices:
        hardware = device.get("properties", {}).get("hardware", device.get("hardwareProperties", {}))
        connection = device.get("connectionProperties", {})
        if (hardware.get("reality") == "physical" and hardware.get("platform") == "iOS"
                and connection.get("tunnelState") == "connected"):
            candidates.append(hardware.get("udid") or device["identifier"])
    device = choose_device(candidates, args.ios_device, "iOS")
    command = ("xcrun", "devicectl", "device")
    if args.build:
        build_dir = args.ios_build_dir.expanduser().resolve()
        signing = [f"DEVELOPMENT_TEAM={args.ios_team}"] if args.ios_team else []
        run(
            "xcodebuild", "-project", PROJECT / "iosApp/FloridaClassic.xcodeproj",
            "-scheme", "FloridaClassic", "-configuration", "Debug",
            "-destination", f"id={device}", "-derivedDataPath", build_dir,
            "-allowProvisioningUpdates", "-jobs", "2", *signing, "build",
        )
        app = build_dir / "Build/Products/Debug-iphoneos/FloridaClassic.app"
        if not app.is_dir():
            raise RuntimeError(f"Built iOS app was not found at {app}")
        run(*command, "install", "app", "--device", device, app)

    run(*command, "process", "launch", "--device", device, "--terminate-existing", IOS_BUNDLE)
    print("Ospreys cold launched on iOS.", flush=True)


def main():
    parser = argparse.ArgumentParser(
        description="Stop and relaunch Ospreys vs Boars on an unlocked physical device.",
    )
    parser.add_argument("platform", choices=("android", "ios", "both"))
    parser.add_argument("--build", action="store_true", help="build and install a debug update first")
    parser.add_argument("--android-device", metavar="SERIAL", help="adb device serial")
    parser.add_argument("--ios-device", metavar="UDID", help="iOS device UDID")
    parser.add_argument("--ios-team", metavar="TEAM_ID", help="Apple development team for the iOS build")
    parser.add_argument("--ios-build-dir", type=Path, default=PROJECT / "build/ios-cold-boot",
                        help="override the Xcode build cache")
    args = parser.parse_args()

    failed = False
    for platform, launch in (("ios", launch_ios), ("android", launch_android)):
        if args.platform not in (platform, "both"):
            continue
        try:
            launch(args)
        except (RuntimeError, subprocess.CalledProcessError, OSError, KeyError, ValueError) as error:
            print(f"{platform}: {error}", file=sys.stderr)
            failed = True
    return int(failed)


if __name__ == "__main__":
    try:
        sys.exit(main())
    except KeyboardInterrupt:
        sys.exit(130)
