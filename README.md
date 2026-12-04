# George Maluquinho Music

A small native Android offline music library. Choose audio files with Android's document picker; the app copies selections into its private `files/songs` storage and plays those private copies without network access. It never removes the originals. Confirm each saved copy plays before deciding whether to delete an original. Android removes app-private copies when the app is uninstalled; this app has no cloud backup.

Playback speed and pitch are separate controls (50%–200%) using Android `MediaPlayer` playback parameters; format/device support can vary.

## Build

Requires JDK and Android SDK platform 35/build-tools 35.0.0. Run `./build.sh`. The generated APK is a debug/test-signed APK, not a Play Store release. No network, storage permissions, or external libraries are used.
