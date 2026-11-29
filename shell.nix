{ pkgs ? import <nixpkgs> {}, withAndroidSdk ? false }:

let
  jdk = pkgs.jdk17;
  androidApi = "35";
  buildTools = "34.0.0";
  androidSdk = (pkgs.androidenv.composeAndroidPackages {
    platformVersions = [ androidApi ];
    buildToolsVersions = [ buildTools ];
  }).androidsdk;
in
pkgs.mkShell {
  packages = [ jdk ] ++ pkgs.lib.optional withAndroidSdk androidSdk;
  JAVA_HOME = jdk.home;

  # Gradle's version is pinned by gradle/wrapper/gradle-wrapper.properties.
  shellHook = (if withAndroidSdk then ''
    export ANDROID_HOME="${androidSdk}/libexec/android-sdk"
  '' else ''
    export ANDROID_HOME="''${ANDROID_HOME:-''${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
  '') + ''
    export ANDROID_SDK_ROOT="$ANDROID_HOME"
    if [ -d "$ANDROID_HOME/platform-tools" ]; then
      export PATH="$ANDROID_HOME/platform-tools:$PATH"
    fi
    if [ ! -f "$ANDROID_HOME/platforms/android-${androidApi}/android.jar" ] ||
       [ ! -d "$ANDROID_HOME/build-tools/${buildTools}" ]; then
      printf '%s\n' "Nextshiki needs Android SDK Platform ${androidApi} and Build-Tools ${buildTools} in $ANDROID_HOME." >&2
    fi
  '';
}
