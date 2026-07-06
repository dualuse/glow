# glam-dummy — the GLAM contract

This module *is* the contract: one class,
[`GLMethods`](src/main/java/io/github/dualuse/glow/GLMethods.java), declaring the complete static
GL surface — **102 `public static` methods** — that `glow-core` and Glow applications may call.
Every real `glam-*` provider ships a class with this exact fully-qualified name and this exact set
of signatures; here, every single method throws a
[`DummyOperationException`](src/main/java/io/github/dualuse/glow/DummyOperationException.java).
That is not a placeholder — it is the point. For how the providers swap in at runtime, start at
the [root README](../README.md#project-structure).

## Conventions of the contract

The surface is a least-common-denominator across LWJGL desktop GL, LWJGL GL ES, and Android —
three conventions, stated in the [class Javadoc](src/main/java/io/github/dualuse/glow/GLMethods.java)
and held throughout:

* **Android-style array signatures** wherever GL writes into arrays:
  `(int n, int[] names, int offset)` for `glGen*`/`glDelete*`/`glGet*iv` — the strictest backend
  sets the shape; the LWJGL providers bridge it with stack copies.
* **`long` byte offsets** for the buffer-object variants of `glVertexAttribPointer` and
  `glDrawElements`; separate **`Buffer` overloads** address client memory. Both worlds — GL 2.x
  client arrays and VBO/VAO — are first-class.
* **ES-safe names only**: `glClearDepthf` and `glDepthRangef`, never their desktop `double`
  siblings; no `GL_QUADS`-style desktop exclusives (see
  [glam-constants](../glam-constants/README.md)). Desktop-only GL is called through the platform
  binding directly, next to Glow code.

## The two jobs of a throwing provider

1. **The compile target.** [`glow-core`](../glow-core/build.gradle.kts) depends on this module as
   `compileOnly` — as does every backend-agnostic library of rendering code, such as
   [`glow-scenes`](../glow-scenes/README.md). Code compiles against the contract; at runtime the
   identical calls resolve against whichever real provider is on the classpath, at zero dispatch
   cost. (And if none is: `DummyOperationException`'s message says exactly what to add.)
2. **The tripwire.** The `glow-core` test suite runs against this module *on purpose*
   (`testImplementation` in [glow-core's build](../glow-core/build.gradle.kts)). With every GL
   entry point throwing,
   [`DeferralContractTest`](../glow-core/src/test/java/io/github/dualuse/glow/DeferralContractTest.java)
   can **prove** — not assert — that constructing and configuring Glow objects performs no hidden
   GL work, and that GL is touched exactly at the explicit bind/use/draw moments.

## Extending the contract — the checklist

A new GL call is a change to four files, landed **in the same change**:

1. Add the signature here, in the fitting section of `GLMethods`, body `{ unsupported(); }` —
   following the three conventions above.
2. Implement it in all three providers:
   [`glam-opengl-lwjgl`](../glam-opengl-lwjgl/README.md),
   [`glam-opengles-lwjgl`](../glam-opengles-lwjgl/README.md),
   [`glam-opengles-android`](../glam-opengles-android/README.md).
3. If it needs new tokens shared by desktop and ES, add them to
   [`glam-constants`](../glam-constants/README.md).
4. Run `./gradlew checkGlamParity` — the [root build](../build.gradle.kts) diffs every provider's
   signatures against this file and **fails the build** on any missing or extra method, naming it.
   A partial change cannot ship quietly.
