# glow-app — the Android shell

The Android half of the shared-scenes story, and the proof of the **glam swap**:
[`GlowActivity`](src/main/java/io/github/dualuse/glow/app/GlowActivity.java) draws the very same
scene classes the desktop GLFW/Swing/SWT demos render — **tap to cycle through every ES2-clean
scene** (all of [glow-scenes](../glow-scenes/README.md) except `VertexArrayTriangle`, whose true
VAOs are ES 3.0) — on a `GLSurfaceView`, over
[`glam-opengles-android`](../glam-opengles-android/README.md) instead of `glam-opengl-lwjgl`.
No renderer changes, no runtime abstraction: the scene's static GL calls simply resolve against
Android's GLES binding, because that provider is what
[build.gradle.kts](build.gradle.kts) puts on the classpath. Background: the
[root README](../README.md#project-structure).

## The integration pattern worth copying

The whole activity is one `onCreate`, and each line is a decision:

* **`view.setEGLContextClientVersion(2)`** — the scene's shaders are ES2-safe (see the
  [glow-scenes GLSL rule](../glow-scenes/README.md#the-es2-safe-glsl-rule)), so ES 2.0 is all it
  asks for. Request 3 here if your scenes use the contract's ES3-level entries.
* **`view.setPreserveEGLContextOnPause(true)`** — *the* Android-specific line. Glow's GL names
  live in the EGL context; preserving it across pause/resume means the deferred descriptions
  don't need re-recording and nothing re-uploads on resume.
* **`new SpinningTriangle()` on the UI thread** — context-free construction, the same property
  every desktop shell relies on. No `onSurfaceCreated` initialization ceremony: the renderer's
  `onSurfaceCreated` is deliberately empty.
* **`scene.render(width, height, seconds)` from `onDrawFrame`** — the renderer keeps the size
  from `onSurfaceChanged` and passes elapsed seconds; first render lazily compiles, links, and
  uploads, exactly as on the desktop.

The [manifest](src/main/AndroidManifest.xml) declares the matching floor:
`<uses-feature android:glEsVersion="0x00020000" android:required="true" />`.

## Building & running

A standard Android application module — from the repo root:

```
./gradlew :glow-app:assembleDebug     # build the APK
./gradlew :glow-app:installDebug      # install on a connected device/emulator
```

or open the project in Android Studio and run the `glow-app` configuration. The app's `minSdk` is
**26** — adaptive launcher icons need it — while the glam library underneath runs from **24**
(see [glam-opengles-android](../glam-opengles-android/README.md)); the app's floor is cosmetic,
not a GL constraint.
