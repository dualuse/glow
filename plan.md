# Glow — Plan & State

The project's **internal engineering log**: where Glow stands against its goal — a releasable,
pleasant, no-magic OpenGL object-wrapper library — and what is deliberately left for later,
kept as a working document rather than polished prose. The philosophy is settled in the
[README](README.md), the lineage it distills is recorded in [HERITAGE.md](HERITAGE.md); the design
guardrails at the bottom of this file apply to every change.

---

## 1. Current state: feature-complete for the intended remit

The original gap analysis (client-arrays-only, no VBO/VAO, broken build, no tests, no demos) is
closed. What exists now, all verified:

| Area | State |
|---|---|
| **glam layer** | Full 118-method contract (`glam-api`) implemented by three providers: `glam-opengl-lwjgl` (desktop GL), `glam-opengles-lwjgl` (ES via LWJGL), `glam-opengles-android` (Android GLES20/30). Constants live once in the `glam-constants` base project all providers depend on (`api`). `./gradlew checkGlamParity` fails the build on any signature divergence. |
| **Programs & shaders** | `GLShader`, `GLProgram` (lazy compile/link), `GLUniform`/`GLAttrib` handles resolved on first use; unresolved handles are silent no-ops at location −1, as in raw GL. |
| **Textures** | Deferred parameters/uploads, `TextureSource` decoupling, cube-map faces, explicit null-data allocation for FBO attachments, and the `FlowControl` streaming engine with public `setFlow(...)` (`Limit`/`Gate`/`Bandwidth`). |
| **FBO/RBO** | Attachments (color/depth/stencil/depth-stencil), completeness checks (`assertComplete`/`requireComplete`), multisample renderbuffer storage. Attaching flushes the attachee's pending storage first (documented, visible bind — no restore). |
| **Vertex data** | `VertexData`/`ElementData`: fluent typed recording with **inferred interleaved layout**, plus **declared layouts over wrapped external memory** (`new VertexData(mappedBuffer).attrib3f(position).pad(...)` — window snapshotted at wrap, count = window/stride, zero-copy client draws from e.g. memory-mapped files) — pure data holders, **zero GL calls** (all vertex-drawing GL lives in the composition classes). All three traditional specification styles are first-class: immediate mode (`GLPrimitives` — glBegin/glEnd incl. the classic `vertex*`/`color*` vocabulary, `end()` draws), per-draw vertex arrays (`GLVertexAttrib` — VBO/client mixed over plain `VertexSource`s; `GLBuffer` implements `VertexSource`), and true VAOs (`GLVertexArray`). |
| **VBO/VAO** | `GLBuffer` (deferred `bufferData`/`bufferSubData`; recorder overloads are a **handoff** — bytes, layout, and counts are copied into pre-allocated staging at the call, so recorders can be reset/refilled immediately) and the sibling `GLDrawable`s `GLVertexAttrib` (per-draw pointer composition over any VBO/client mix, plus `constant{1..4}{f,fv,ub,ubv}` constant attributes — one value for every vertex via the disabled-array mechanism) and `GLVertexArray` (VBO-only, capturing a true VAO at first bind — core-profile ready; client-index draws are ruled out by the type). Profile legality is the user's contract with GL — no guardrails, by design. |
| **Indexed faces** | `IndexWriter` trait (`face`/`quad`/`polygon`/`index`) + `ElementData` recorder with automatic `GL_UNSIGNED_SHORT`/`INT` selection; client-side `drawElements` and EBO/VAO paths. |
| **Tests** | 29 unit tests incl. `DeferralContractTest` (glam-api proves "no hidden GL work"), layout inference, index promotion, `FlowControl`, pixel addressing. The tests already caught and fixed three real bugs (NIO byte-order views, `grab` position math, VAO count-snapshot ordering). |
| **Rendering verification** | `glow-verify`: hidden GLFW contexts (2.1 compat + 3.2 core desktop, plus a real ES 2.0 context in glow-verify-es), analytical pixel probes over mirror scenes and differential probes over the real glow-scenes classes plus a flat-to-textured "sampler ladder" that self-diagnoses driver quirks; multi-frame rendering with event pumping for hidden-window robustness; runs under xvfb/Mesa on Linux CI. |
| **Demos** | All scenes live in the backend-agnostic `glow-scenes` module (the *what*); eight desktop shells (GLFW ×6, Swing, SWT — the *where*), each verified with real window runs; `-Pframes=N` auto-close for scripted runs. |
| **Android** | `glow-app` APK builds and draws the `glow-scenes` classes — identical to what the desktop demos draw — over `glam-opengles-android` on a `GLSurfaceView`. |
| **CI** | GitHub Actions: Linux (xvfb) + macOS, running parity, unit tests, Android assembly, and the pixel-probe verifier. |
| **Docs** | Didactic root README (USP → examples → project setup → design/classes → modules), per-module READMEs for all ten modules, and Javadoc across the public API. |

Build: Gradle 8.14.3 (Java 24-compatible), Java 11 bytecode, LWJGL 3.3.6, AGP 8.11.2.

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
- **Opt-in GL error checking** — the old hidden per-bind `glGetError` is removed (it consumed the
  caller's raw-GL error state and mislabeled errors). A *convenience* checking concept is still
  wanted eventually, but strictly opt-in: the `checked()` hook in `GLObject.enqueue` is where a
  debug mode would inject per-update checks. Not started, deliberately.
- **UBOs, instancing, transform feedback, samplers objects** — beyond the bread-and-butter remit;
  add only when a real use asks for it (raw GL interop covers the exotic meanwhile).
- **Maven Central publishing** — signing, `maven-publish` wiring. The version is decided: derived
  from git history (`git describe` over `v*` tags — tag `v0.1.0` builds `0.1.0`, between tags
  `X.Y.Z-N-g<sha>[-dirty]`; `./gradlew printVersion` shows it; CI clones non-shallow). The
  license is decided: **MIT**
  (LICENSE at the root; the lineage concern resolved — the public `dualuse/glow` ancestor's code,
  including the carried `FlowControl`, has Philipp Holzschneider as the sole commit author, so the
  LGPL v3 label of that repo does not constrain relicensing one's own work). The group is
  `io.github.dualuse` (set in the root build, so included-build consumption already uses the
  final coordinates). Until then the README documents consumption as a Gradle included build.
- **Artifact naming (resolved)** — `glam-dummy` is renamed **`glam-api`** (the SLF4J-style name
  for "compile against the API, one provider answers at runtime"), and the coordinates use the
  AndroidX pattern: the **group `io.github.dualuse.glow` carries the project**, artifacts keep
  their module names (`glow-core` stays — future optional wrapper add-ons sit alongside it;
  `glam-*` marks the deliberately separable backend layer). The classifier idea is off the
  table: classifier variants share one POM, so providers with different dependencies (LWJGL vs.
  none vs. Android) cannot be classifiers of one artifact.
- **Windows CI leg** — the demo/verify path is OS-parameterized already; add a `windows-latest`
  job when needed.
- **glow-app on-device test** — the APK builds in CI (Linux leg); an emulator instrumentation run would close
  the last loop (managed device with ES 2.0 emulation).

---

## 4. Design guardrails (unchanged, permanent)

1. **Every new method is either thin sugar or an explicit, named behaviour.** If it hides a
   `glGet*`, a recompile, or a state save/restore, it must say so in its name and its Javadoc.
2. **Bind means bind.** The default never restores prior state; save/restore is the opt-in variant.
3. **Depend on the contract, not a backend.** New wrapper code compiles against `glam-api`; new GL
   calls are added to the contract *and* every provider in the same change — `checkGlamParity`
   enforces it.
4. **It must keep working next to raw GL.** No wrapper may assume it owns the GL state machine.
5. **When in doubt, leave it out.** The remit is bread-and-butter GL (≈2.x VBO / 3.x VAO), not the
   whole API. Coverage is earned by need, not completeness.
