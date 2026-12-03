# Nextshiki

Nextshiki - unofficial MD3 client for [Shikimori](https://shikimori.io), written
on [Kotlin](https://kotlinlang.org),
[Jetbrains Compose](https://jetbrains.com/lp/compose-multiplatform/), [Ktor](https://ktor.io/)
and more.
Client based on official API [Shikimori](https://shikimori.io/api/doc/1.0).

![Static Badge](https://img.shields.io/badge/RecodeLiner-Nextshiki_CM-blue)
![Github top language](https://img.shields.io/github/languages/top/RecodeLiner/Nextshiki-CM)

## Development setup

The Gradle Wrapper pins Gradle 9.6.1. Gradle, Desktop, and Android builds use
JDK 25. Android uses SDK Platform 37.1 and Build Tools 37.0.0.

From the project root, run:

```sh
nix-shell
./gradlew --version
./gradlew :app:desktop:run
```

The shell uses `ANDROID_HOME`, `ANDROID_SDK_ROOT`, or `~/Android/Sdk`,
in that order. If you accept the [Android SDK license](https://developer.android.com/studio/terms)
and want Nix to supply the SDK, run:

```sh
NIXPKGS_ALLOW_UNFREE=1 NIXPKGS_ACCEPT_ANDROID_SDK_LICENSE=1 \
  nix-shell --arg withAndroidSdk true
```

Gradle can also use a local SDK from `sdk.dir` in `local.properties`. If that
file points to a different SDK, align the path before using the SDK from Nix.

Outside Nix, set `JAVA_HOME` and your IDE's Gradle JVM to JDK 25, and
install the same Android SDK packages. To add them to an SDK managed by
Android Studio, use **Tools → SDK Manager** or run its command-line tools:

```sh
sdkmanager --sdk_root="$HOME/Android/Sdk" "platforms;android-37.1" "build-tools;37.0.0"
```

## Git LFS in existing clones

The current source tree stores assets directly in Git. If an older clone still
runs the Git LFS pre-push hook, remove it for this clone with:

```sh
git lfs uninstall --local
```

If you need to push new LFS objects from an older branch, restore the hook with
`git lfs install --local`.

## Setup authorization

For OAuth sign-in, put your credentials in `nextshikiAuth.properties` in the project root.
Register an OAuth application on [Shikimori](https://shikimori.io/oauth/applications) to get its credentials.

After this, you can set up your file like this:

```properties
appName=Nextshiki
# for mobile app:
clientId=
clientSecret=
domain=https://shikimori.io
redirectURI=
# Use the name of the registered mobile OAuth application.
userAgent=
scope=
# for desktop app:
# Use the name of the registered desktop OAuth application.
userAgentDesk=
clientIDDesk=
clientSecretDesk=
redirectURIDesk=urn:ietf:wg:oauth:2.0:oob
scopeDesk=
```

Set the values for the platform you plan to run. Leave unused platform-specific fields empty. `nextshikiAuth.properties` is ignored by Git.

### Android

To run the application on android device/emulator:

- open project in Android Studio and run imported android run configuration

To build a debug APK:

- run `./gradlew :app:android:assembleDebug`
- find `.apk` file in `app/android/build/outputs/apk/debug/`

### Desktop

Run the desktop application with `./gradlew :app:desktop:run`.

For build release for your current OS run: `./gradlew packageReleaseDistributionForCurrentOS`
or for build a jar you can run: `./gradlew packageReleaseUberJarForCurrentOS`  
Then just find it in `app/desktop/build/libs`

#### Flatpak

On Linux with Flatpak installed, run:

```sh
./gradlew :app:desktop:packageFlatpak
```

The Gradle task builds the release image, installs the Freedesktop SDK and
runtime from Flathub if needed, and creates the bundle. In GitHub Actions,
DEB and Flatpak share one release image and are uploaded as separate artifacts.
To install and run Flatpak locally:

```sh
flatpak install --user app/desktop/build/flatpak/Nextshiki.flatpak
flatpak run com.rcl.nextshiki.desktopApp
```

### For auto build using GitHub actions:

To auto build your application using GitHub actions, you need to put these secrets:

```gitexclude
# For mobile:
CLIENT_ID
REDIRECT_URI
CLIENT_SECRET
CLIENT_DOMAIN
USER_AGENT
SCOPE
# For desktop:
CLIENT_ID_DESK
CLIENT_SECRET_DESK
REDIRECT_URI_DESK
SCOPE_DESK
USER_AGENT_DESK
```

### GitHub Releases

Push a version tag starting with `v` and a digit from the commit you want to release:

```sh
git tag v1.0.0-beta.1
git push origin v1.0.0-beta.1
```

After all builds pass, CI uploads the Android release APK, DEB, Flatpak, and
MSI and publishes a GitHub prerelease with generated notes. The prerelease
is excluded from the Latest release badge. The Android APK currently uses
the runner's debug signing key.
