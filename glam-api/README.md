# glam-api — the GLAM contract

This module *is* the contract: one class,
[`GLMethods`](src/main/java/io/github/dualuse/glow/GLMethods.java), declaring the complete static
GL surface — **118 `public static` methods** — that `glow-core` and Glow applications may call.
Every real `glam-*` provider ships a class with this exact fully-qualified name and this exact set
of signatures; here, every single method throws a
[`MissingProviderException`](src/main/java/io/github/dualuse/glow/MissingProviderException.java).
That is not a placeholder — it is the point. For how the providers swap in at runtime, start at
the [root README](../README.md#project-structure).

## Conventions of the contract

The surface is a least-common-denominator across LWJGL desktop GL, LWJGL GL ES, and Android —
a few conventions, stated in the [class Javadoc](src/main/java/io/github/dualuse/glow/GLMethods.java)
and held throughout:

* **Android-style array signatures** wherever GL writes into arrays:
  `(int n, int[] names, int offset)` for `glGen*`/`glDelete*`/`glGet*iv` — the strictest backend
  sets the shape; the LWJGL providers bridge it with stack copies.
* **`long` byte offsets** for the buffer-object variants of `glVertexAttribPointer` and
  `glDrawElements`; separate **`Buffer` overloads** address client memory. Both worlds — GL 2.x
  client arrays and VBO/VAO — are first-class. All `Buffer` arguments must be **direct** NIO
  buffers (heap buffers are rejected with a clear exception by the LWJGL providers, matching
  Android) — and `glVertexAttribPointer(..., Buffer)` retains only the raw *pointer*: keep the
  buffer referenced and unmodified until the draw that consumes it has executed.
* **ES-safe names only**: `glClearDepthf` and `glDepthRangef`, never their desktop `double`
  siblings; no `GL_QUADS`-style desktop exclusives (see
  [glam-constants](../glam-constants/README.md)). Desktop-only GL is called through the platform
  binding directly, next to Glow code.

## Deliberately outside the contract

The remit is bread-and-butter GL (≈2.x VBO / 3.x VAO) — the contract covers **the everyday
OpenGL ES 2.0 surface** (drawing, state incl. separate stencil ops, shaders/uniforms incl.
active-uniform/attrib enumeration, textures, buffers, FBOs) plus the
VAO/`glTexStorage2D`/multisample-renderbuffer/blit essentials from ES 3.0. Consciously **not**
in the contract:

* **UBOs, PBOs, copy buffers, `glMapBufferRange`** — no `glBindBufferBase/Range`,
  `glCopyBufferSubData`, or mapped-buffer access.
* **3D and array texture uploads** — no `glTexImage3D`/`glTexStorage3D`/
  `glFramebufferTextureLayer`.
* **Instancing, transform feedback, sampler objects, queries** — beyond the remit.
* **The long tail of ES 2.0 oddities** — compressed-texture uploads, shader binaries, and the
  `glGet*` readbacks of uniforms, vertex attribs, and texture parameters. Add them via the
  four-file checklist below the moment a real need appears.

For all of these, call the platform binding directly, next to Glow code — that is a supported
style, not a workaround. The *tokens* for some of these targets (e.g. `GL_UNIFORM_BUFFER`,
`GL_TEXTURE_3D`) do exist in [glam-constants](../glam-constants/README.md), annotated with their
ES level: they serve raw-GL interop and binding queries even where the contract has no dedicated
method. Growth is earned by need, not completeness — see design guardrail 5.

## The two jobs of a throwing provider

1. **The compile target.** [`glow-core`](../glow-core/build.gradle.kts) depends on this module as
   `compileOnlyApi` — which not only compiles glow-core against the contract but **re-exports it
   to every consumer's compile classpath**: applications and backend-agnostic scene libraries
   (such as [`glow-scenes`](../glow-scenes/README.md)) call raw `gl*` methods next to Glow objects
   without ever declaring glam-api themselves. It stays off all runtime classpaths, where
   exactly one real provider must sit; the identical calls resolve against that provider at zero
   dispatch cost. (And if glam-api itself is put on a runtime classpath — deliberately, as the
   glow-core test suite does: `MissingProviderException`'s message says exactly what to add.)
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
