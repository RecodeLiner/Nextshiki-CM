{ pkgs ? import <nixpkgs> {}, withAndroidSdk ? false }:

let
  inherit (pkgs) lib;
  versions = (builtins.fromTOML (builtins.readFile ./gradle/libs.versions.toml)).versions;
  jdk = pkgs."jdk${versions.java}";
  androidMinor = versions.android-compile-sdk-minor or null;
  androidApi = versions.android-compile-sdk + lib.optionalString (androidMinor != null) ".${androidMinor}";
  buildTools = versions.android-build-tools;
  androidSdk = (pkgs.androidenv.composeAndroidPackages {
    platformVersions = [ androidApi ];
    buildToolsVersions = [ buildTools ];
  }).androidsdk;
  desktopLibraryPath = lib.makeLibraryPath (with pkgs; [
    fontconfig
    freetype
    libGL
    libx11
    libxext
    libxi
    libxrender
    libxtst
  ]);
in
pkgs.mkShell {
  packages = [ jdk ] ++ lib.optional withAndroidSdk androidSdk;
  JAVA_HOME = jdk.home;

  # The Wrapper supplies the pinned Gradle distribution.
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
      printf '%s\n' "Android builds need SDK Platform ${androidApi} and Build Tools ${buildTools} in $ANDROID_HOME." >&2
    fi
  '' + lib.optionalString pkgs.stdenv.hostPlatform.isLinux ''
    export LD_LIBRARY_PATH="${desktopLibraryPath}''${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}"
  '' + lib.optionalString (withAndroidSdk && pkgs.stdenv.hostPlatform.isLinux) ''
    export GRADLE_OPTS="''${GRADLE_OPTS:+$GRADLE_OPTS }-Dorg.gradle.project.android.aapt2FromMavenOverride=$ANDROID_HOME/build-tools/${buildTools}/aapt2"
  '';
}
