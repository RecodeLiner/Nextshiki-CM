# Nextshiki

Nextshiki - unofficial MD3 client for [Shikimori](https://shikimori.io), written
on [Kotlin](https://kotlinlang.org),
[Jetbrains Compose](https://jetbrains.com/lp/compose-multiplatform/), [Ktor](https://ktor.io/)
and more.
Client based on official API [Shikimori](https://shikimori.io/api/doc/1.0).

![Static Badge](https://img.shields.io/badge/RecodeLiner-Nextshiki_CM-blue)
![Github top language](https://img.shields.io/github/languages/top/RecodeLiner/Nextshiki-CM)

## Before running

- Use JDK 17 as `JAVA_HOME` and as the Gradle JVM in your IDE.
- Install Android SDK Platform 35 and Build-Tools 34.0.0. Add `sdk.dir=/path/to/Android/Sdk` to `local.properties` in the project root. The build configures Android modules for desktop tasks too.
- Run the Gradle Wrapper from the project root. It downloads the pinned Gradle 8.10.2 distribution on first use.

## Setup authorization

To build application, you need to put in your `nextshikiAuth.properties` file auth data.  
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

To build the application bundle:

- run `./gradlew :sharedApp:assembleDebug`
- find `.apk` file in `sharedApp/build/outputs/apk/debug/`

### Desktop

Run the desktop application: `./gradlew :sharedApp:run`

For build release for your current OS run: `./gradlew packageReleaseDistributionForCurrentOS`
or for build a jar you can run: `./gradlew packageReleaseUberJarForCurrentOS`  
Then just find it in `sharedApp\build\libs`

### iOS

To run the application on iPhone device/simulator:

- Open `iosApp/iosApp.xcworkspace` in Xcode and run standard configuration
- Or
  use [Kotlin Multiplatform Mobile plugin](https://plugins.jetbrains.com/plugin/14936-kotlin-multiplatform-mobile)
  for Android Studio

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