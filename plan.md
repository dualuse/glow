# Glow — Plan & State

This document tracks where Glow stands against its goal — a releasable, pleasant, no-magic OpenGL
object-wrapper library — and what is deliberately left for later. The philosophy is settled in the
[README](README.md), the lineage it distills is recorded in [HERITAGE.md](HERITAGE.md); the design
guardrails at the bottom of this file apply to every change.

---

## 1. Current state: feature-complete for the intended remit

The original gap analysis (client-arrays-only, no VBO/VAO, broken build, no tests, no demos) is
closed. What exists now, all verified:

| Area | State |
|---|---|
| **glam layer** | Full 102-method contract (`glam-dummy`) implemented by three providers: `glam-opengl-lwjgl` (desktop GL), `glam-opengles-lwjgl` (ES via LWJGL), `glam-opengles-android` (Android GLES20/30). Constants live once in the `glam-constants` base project all providers depend on (`api`). `./gradlew checkGlamParity` fails the build on any signature divergence. |
| **Programs & shaders** | `GLShader`, `GLProgram` (lazy compile/link), `GLUniform`/`GLAttrib` handles resolved on first use; unresolved handles are silent no-ops at location −1, as in raw GL. |
| **Textures** | Deferred parameters/uploads, `TextureSource` decoupling, cube-map faces, explicit null-data allocation for FBO attachments, and the `FlowControl` streaming engine with public `setFlow(...)` (`Limit`/`Gate`/`Bandwidth`). |
| **FBO/RBO** | Attachments (color/depth/stencil/depth-stencil), completeness checks (`assertComplete`/`requireComplete`), multisample renderbuffer storage. Attaching flushes the attachee's pending storage first (documented, visible bind — no restore). |
| **Vertex data** | `VertexData`: fluent typed recording with **inferred interleaved layout**; draws client-side (GL 2.x) *and* serves as `VertexSource` for VBOs/VAOs. |
| **VBO/VAO** | `GLBuffer` (deferred `bufferData`/`bufferSubData`, from raw bytes or recorders) and `GLVertexArray` (true VAO capturing attrib pointers + element binding at first bind — core-profile ready). |
| **Indexed faces** | `IndexWriter` trait (`face`/`quad`/`polygon`/`index`) + `ElementData` recorder with automatic `GL_UNSIGNED_SHORT`/`INT` selection; client-side `drawElements` and EBO/VAO paths. |
| **Tests** | 29 unit tests incl. `DeferralContractTest` (glam-dummy proves "no hidden GL work"), layout inference, index promotion, `FlowControl`, pixel addressing. The tests already caught and fixed three real bugs (NIO byte-order views, `grab` position math, VAO count-snapshot ordering). |
| **Rendering verification** | `glow-verify`: hidden GLFW contexts (2.1 compat + 3.2 core), analytical pixel probes over the core scenes plus a flat-to-textured "sampler ladder" that self-diagnoses driver quirks — **all passing on Apple M3 Max**; multi-frame rendering with event pumping for hidden-window robustness; runs under xvfb/Mesa on Linux CI. |
| **Demos** | All scenes live in the backend-agnostic `glow-scenes` module (the *what*); eight desktop shells (GLFW ×6, Swing, SWT — the *where*), each verified with real window runs; `-Pframes=N` auto-close for scripted runs. |
| **Android** | `glow-app` APK builds and draws the `glow-scenes` classes — identical to what the desktop demos draw — over `glam-opengles-android` on a `GLSurfaceView`. |
| **CI** | GitHub Actions: Linux (xvfb) + macOS, running parity, unit tests, Android assembly, and the pixel-probe verifier. |
| **Docs** | Didactic root README (USP → examples → project setup → design/classes → modules), per-module READMEs for all ten modules, and Javadoc across the public API. |

Build: Gradle 8.14.3 (Java 24-compatible), Java 11 bytecode, LWJGL 3.3.6, AGP 8.11.

---

## 2. How the ancestor gap was closed (and what was refused)

From the production ancestor (`glow-old`) and the earlier attempts, Glow **adopted** the
transparent ideas: deferred send/bind queues, lazy names, layout-inferring vertex recording,
GL-named typed enums (`StorageType` etc.), streaming `FlowControl`, and thin GL-vocabulary methods.

Glow **refused** the opaque ones, permanently:
- ❌ change-counter dirty-tracking that recompiles/relinks behind your back;
- ❌ name-based introspection that auto-resolves and auto-wires;
- ❌ reflective/annotation GLSL↔Java binding (the *"too much magic"* lesson);
- ❌ global auto-injected uniform buses;
- ❌ silent `glGet*` state save/restore (the one save/restore helper is protected, explicit, and unused by default paths).

Where the ancestors never got: the enforced multi-backend contract, the deferral contract *as a
test*, and pixel-verified CI.

---

## 3. Deliberately later (not gaps — decisions)

- **Type-checked uniform setters** (ancestor's `GLUniform.check`) — worth having only as an
  explicit opt-in (`strict()` variant), since it requires program introspection. Not started.
- **`GLShaderFile` hot-reload** — opt-in file-watching shader subclass. Not started.
- **UBOs, instancing, transform feedback, samplers objects** — beyond the bread-and-butter remit;
  add only when a real use asks for it (raw GL interop covers the exotic meanwhile).
- **Maven Central publishing** — signing, `maven-publish` wiring; and a license decision
  (ancestor `dualuse/glow` was LGPL v3). The group is `io.github.dualuse` (set in the root build,
  so included-build consumption already uses the final coordinates). Until then the README
  documents consumption as a Gradle included build.
- **Artifact naming rethink (bookmarked)** — before publishing, consider hiding the `-core`
  suffix (artifact `glow` instead of `glow-core`) and folding the glam providers into one `glam`
  artifact with backend **classifiers** (plain `glam` = the dummy contract, `glam:opengl-lwjgl`
  etc. for providers).
- **Windows CI leg** — the demo/verify path is OS-parameterized already; add a `windows-latest`
  job when needed.
- **glow-app on-device test** — the APK builds in CI; an emulator instrumentation run would close
  the last loop (managed device with ES 2.0 emulation).

---

## 4. Design guardrails (unchanged, permanent)

1. **Every new method is either thin sugar or an explicit, named behaviour.** If it hides a
   `glGet*`, a recompile, or a state save/restore, it must say so in its name and its Javadoc.
2. **Bind means bind.** The default never restores prior state; save/restore is the opt-in variant.
3. **Depend on the contract, not a backend.** New wrapper code compiles against `glam-dummy`; new GL
   calls are added to the contract *and* every provider in the same change — `checkGlamParity`
   enforces it.
4. **It must keep working next to raw GL.** No wrapper may assume it owns the GL state machine.
5. **When in doubt, leave it out.** The remit is bread-and-butter GL (≈2.x VBO / 3.x VAO), not the
   whole API. Coverage is earned by need, not completeness.
