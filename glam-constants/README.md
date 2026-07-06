# glam-constants — the canonical GL token values

The common base of every `glam-*` provider:
[`GLConstants`](src/main/java/io/github/dualuse/glow/GLConstants.java) and
[`GLErrors`](src/main/java/io/github/dualuse/glow/GLErrors.java) hold the raw Khronos token values
of the GLAM contract — **defined exactly once, here, and nowhere else**. Every provider and the
[`glam-dummy`](../glam-dummy/README.md) contract depend on this module and implement both
interfaces; [`glow-core`](../glow-core/README.md) re-exposes it to applications. For the
architecture this slots into, start at the [root README](../README.md#project-structure).

## Why a real module, not copied source

Token values are the one part of the GL surface that desktop OpenGL and OpenGL ES genuinely
share — `GL_TRIANGLES` is `0x0004` everywhere. That makes them the natural base project rather
than per-provider copies:

* **One definition → no drift.** With a single source of truth there is nothing to diverge. The
  [`checkGlamParity`](../build.gradle.kts) build check only has to diff *method* signatures — the
  constants need no parity check because they exist once, by construction.
* **An IDE-friendly project dependency.** Constants resolve like any other class: one place to
  navigate to, one Javadoc, no "which copy am I looking at?" ambiguity.
* **`api`-exposed wherever they're needed.** Every provider declares
  `api(project(":glam-constants"))` (e.g. [glam-dummy](../glam-dummy/build.gradle.kts),
  [glam-opengl-lwjgl](../glam-opengl-lwjgl/build.gradle.kts)), and so does
  [`glow-core`](../glow-core/build.gradle.kts) — so application code can
  `import static io.github.dualuse.glow.GLConstants.*` without ever naming this module, and even
  without a real provider on the compile classpath.

## What's inside

The deliberately ES2/ES3-safe, bread-and-butter subset of tokens that everyday GL programming
(and `glow-core`) actually uses, grouped the way you'd look them up: booleans & component types,
primitives, clear bits, capabilities, blending, depth & stencil, face culling, texture targets /
parameters / units, pixel storage, client pixel formats, sized internal formats, shader & program
queries, buffer objects, VAOs, framebuffers & renderbuffers, limits and string queries — plus, in
`GLErrors`, the `glGetError()` and `glCheckFramebufferStatus()` result codes.

Equally deliberate is what's **absent**: anything platform-exclusive. There is no `GL_QUADS`, no
legacy matrix-stack or fixed-function token — desktop-only GL is reached through the platform
binding directly, sitting right next to Glow code. That is the intended style, not a gap.

## Adding a constant

One rule decides where a token belongs: **a name goes into `GLConstants` only if desktop GL and
GL ES share its value and meaning.** If it does, add it to the fitting group (ES 3.0-only tokens
carry an `// ES 3.0+` comment, as the existing ones do). If it doesn't — it is desktop-only,
extension-specific, or differently valued across the APIs — it belongs to the platform binding at
the call site, not to the contract. When a new constant accompanies a new GL *method*, see the
[glam-dummy checklist](../glam-dummy/README.md) for the rest of the change.
