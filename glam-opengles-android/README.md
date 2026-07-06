# glam-opengles-android — the Android provider

The [GLAM contract](../glam-dummy/README.md) on Android:
[`GLMethods`](src/main/java/io/github/dualuse/glow/GLMethods.java) mirrors the `glam-dummy`
signatures exactly (enforced by [`checkGlamParity`](../build.gradle.kts)) and delegates to the
platform's own `android.opengl.GLES20`/`GLES30`. This is the provider
[`glow-app`](../glow-app/README.md) puts on the classpath to draw the very same
[`glow-scenes`](../glow-scenes/README.md) classes the desktop demos render — the "glam swap" of
the [root README](../README.md#project-structure), live.

## The thinnest provider — by design

Almost every method here is a **1:1 one-line delegation**, and that is no accident: the contract
deliberately adopted Android's conventions — the `(int n, int[] names, int offset)` array
signatures, the ES-safe names like `glClearDepthf` — precisely so that on Android nothing needs
bridging. Where the LWJGL providers carry `MemoryStack` helpers and an `address(Buffer)` shim
(see [`glam-opengl-lwjgl`](../glam-opengl-lwjgl/README.md)), this file passes arguments straight
through. The exceptions are three, and small:

* **`long` byte offsets are narrowed with `(int)` casts** for the buffer-object variants of
  `glVertexAttribPointer` and `glDrawElements` — Android's binding takes `int` offsets.
* **`glGetInteger(pname)`** — the contract's single-value convenience — has no Android
  counterpart, so it queries through a fresh `int[1]`.
* **ES3-level entries delegate to `GLES30`**: `glGenVertexArrays` / `glBindVertexArray` /
  `glDeleteVertexArrays`, `glTexStorage2D`, `glBlitFramebuffer`,
  `glRenderbufferStorageMultisample`. They require a current **OpenGL ES 3.0** context, available
  from Android **API 18+**; everything else runs on ES 2.0.

## Dependencies & build

The module depends on **nothing beyond the platform and
[`glam-constants`](../glam-constants/README.md)** — one `api(project(":glam-constants"))` line in
[build.gradle.kts](build.gradle.kts), so the canonical token values reach consumers transitively.
It is an Android library (AGP, `compileSdk 36`) with **`minSdk 24`** to keep reach wide; the
Java 11 sources have no Android-version-specific code paths, so the floor is a policy choice, not
a technical one. (The demo app [`glow-app`](../glow-app/README.md) sets its own `minSdk 26` — for
adaptive launcher icons, not for this library.)

## Using it

Exactly the two-dependency recipe of the
[root README](../README.md#using-glow-in-your-project): `glow-core` plus this module. Construct
Glow objects anywhere — they are context-free until first use — and bind/use/draw on the
`GLSurfaceView` render thread, where the EGL context is current.
[`GlowActivity`](../glow-app/src/main/java/io/github/dualuse/glow/app/GlowActivity.java) is the
worked example, including the one Android-specific setting that matters to Glow:
`setPreserveEGLContextOnPause(true)`, because Glow's GL names live in that context.
