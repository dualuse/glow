# glam-opengles-lwjgl — the OpenGL ES provider (LWJGL 3)

The [GLAM contract](../glam-dummy/README.md) over LWJGL 3's OpenGL **ES** binding:
[`GLMethods`](src/main/java/io/github/dualuse/glow/GLMethods.java) mirrors the `glam-dummy`
signatures exactly (enforced by [`checkGlamParity`](../build.gradle.kts)) and forwards to
`org.lwjgl.opengles.GLES20` and `GLES30`. It is the desktop way to run Glow against a *real* ES
context — the same API family the Android provider targets — which makes ES-conformance issues
reproducible at a desk. For picking a provider, start at the
[root README](../README.md#using-glow-in-your-project).

## How the contract maps onto LWJGL's ES binding

The bridging is the same small toolkit as in the
[desktop provider](../glam-opengl-lwjgl/README.md), applied to the ES classes:

* **Client-memory `Buffer` overloads** go through the raw `ngl*` entry points with the
  position-aware `address(Buffer)` helper (`MemoryUtil.memAddress`; `null` → GL's null pointer).
* **Android-style `(n, int[], offset)` signatures** are bridged with `MemoryStack` scratch
  buffers — `glGen*`/`glDelete*`, the uniform-array setters, `glGetIntegerv`/`glGetFloatv`.
* **No name remaps.** This is where the contract's ES-flavoured surface pays off:
  `glClearDepthf` and `glDepthRangef` are the binding's *native* entry points, and every other
  contract name matches its `GLES20`/`GLES30` counterpart one-to-one.

## ES version requirements

**ES 2.0 suffices for most of the surface.** The ES3-level entries delegate to `GLES30` and need
a current **ES 3.0** context:

| Contract entry points | Feature |
|---|---|
| `glGenVertexArrays` / `glBindVertexArray` / `glDeleteVertexArrays` | vertex array objects |
| `glTexStorage2D` | immutable texture storage |
| `glBlitFramebuffer` | framebuffer blits |
| `glRenderbufferStorageMultisample` | multisample renderbuffers |

The same split holds in [`glam-opengles-android`](../glam-opengles-android/README.md) — the
contract draws the ES 2.0/3.0 line once, and both ES providers honor it identically.

## Context expectations

The caller owns windowing and supplies a current **EGL / OpenGL ES context** (2.0, or 3.0 for the
entries above) before the first Glow bind/use/draw — e.g. a GLFW window created with the ES client
API, followed by LWJGL's ES capability initialization. The build
([build.gradle.kts](build.gradle.kts)) depends on `org.lwjgl:lwjgl-opengles`; note that a native
ES driver (or an EGL/ANGLE layer) must be available on the machine — desktop GL contexts will not
do. Everything above the context is identical to the other providers: the same
[`glow-scenes`](../glow-scenes/README.md) classes render unmodified.
