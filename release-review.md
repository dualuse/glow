# Glow — Pre-release review (2026-07-07)

An honest, thorough pass over everything built so far, ahead of a public GitHub release and Maven
Central publication. Method: five independent full-source reviews (glam layer, glow-core, build &
publishing, CI/demos/scenes/app, documentation-vs-reality), the build gates re-run locally
(`checkGlamParity` ✓, 29 tests ✓, APK ✓, `javadoc` ✓ with warnings), and the highest-impact
findings re-verified by hand — including an end-to-end compile test of the README's consumption
recipe against a real consumer project. Constants were checked against the Khronos headers; the
LWJGL bridging claims against the actual LWJGL 3.3.6 sources.

**Verdict in one paragraph.** The architecture is sound and unusually well-verified for its age —
every one of the ~200 constants is correct, all 102 contract methods delegate to the right GL entry
points in all three providers, the deferral contract is *proven* by tests, and every README code
snippet really compiles. But the release is blocked on three fronts: (1) a cluster of real bugs
concentrated exactly where tests don't reach (bulk vertex writes, texture streaming edge cases,
strict-ES2 behavior, the LWJGL heap-buffer path); (2) the entire publishing layer is absent — no
license, no version, no `maven-publish`, no signing; and (3) the README's advertised dependency
recipe cannot compile the README's own flagship example (reproduced and fixed in a live test).

> **Status update (2026-07-08):** the Big code bugs **B1–B11** are fixed and regression-tested,
> **B12** is fixed at the root (glow-core `compileOnlyApi`), `glam-dummy` is renamed **`glam-api`**
> (with `MissingProviderException` replacing `DummyOperationException`), **B14** is handled
> (diagnostics + docs), and **B15** is resolved by design (single-threaded like OpenGL itself,
> documented as the contract). All Big findings are now handled — **B13** (CI coverage) was the
> last, closed 2026-07-13. Each
> handled finding below carries a ✅ line saying how; the §5 gap list tracks the rest. Of the
> Medium findings, **M1** (license: MIT), **M2** (git-describe versioning), **M7** (deletion
> contract), **M8** (hidden glGetError removed), **M9** (guardrail cluster), **M10** (buffer
> contracts documented), and **M11** (contract gaps: 16 ES2-core methods added → 118, the rest
> ruled out and documented, tokens annotated) are handled too. Verification after the sweeps:
> parity 118×3, 54 tests, 16 pixel probes, javadoc, APK, and real window runs of the changed
> scenes — all green.

---

## 1. BIG — breaking bugs and design flaws *(B1–B15 ✅ all handled)*

### Bugs in glow-core

**B1 ✅ — Bulk float attribute writes corrupt vertex data.**
`glow-core/.../data/VertexWriter.java:30-35` — `bufferfv` advances the buffer position *before*
creating the `asFloatBuffer()` view it writes through, so every `attrib{1..4}fv` call lands its
floats one full block past the reserved slot (the slot keeps zeros; the next write overwrites the
misplaced data), and small recordings throw `BufferOverflowException`. The single-value and `ub`
paths are correct. `VertexDataTest.bulkWritesArePacked` asserts stride/offset only — never bytes —
which is exactly why this ships green, and no scene or demo uses `attrib*fv`, so pixel CI can't see
it either.
**✅ Fixed (2026-07-07):** `bufferfv` now writes through the float view first and advances the
cursor after; three byte-level regression tests added (bulk bytes land in their slots, the
exact-capacity 16-float case, bulk-vs-singles byte equality).

**B2 ✅ — `texImage2D(level, format, width, height, src)` ignores the requested texture size.**
`glow-core/.../GLTexture.java:157-158` (same defect at `:175` and `:183`) — the branch that exists
for "source smaller than requested texture" allocates `uploadWidth × uploadHeight` (the *source*
size), identical to the other branch. Requesting a 512×512 texture from a 100×100 source silently
yields a 100×100 texture: wrong UVs, and any later `texSubImage2D` beyond it raises
`GL_INVALID_VALUE`.
**✅ Fixed (2026-07-07):** all three null-allocation sites allocate the requested
`width × height`; the source-sized pixels upload into it as a subimage.

**B3 ✅ — `FlowControl.Bandwidth` starves any upload ≤ `minBlockSize` forever.**
`glow-core/.../data/FlowControl.java:94` — `toBeSpent = min(permits, howmuch)`, so a request with
`howmuch <= min` returns 0 on every call regardless of accrued permits; GLTexture re-enqueues the
whole upload each flush (`GLTexture.java:222`) — permanently, with no error. A 32 KB thumbnail
under `Bandwidth(bps, 65536, …)` never uploads. Related: the 3-arg constructor leaves
`timestamp = 0` (`:74-78`), so the *first* allocate grants nanoTime-since-origin × bandwidth —
effectively unlimited and platform-dependent — while the 1-arg constructor deliberately starts
empty (`:85`).
**✅ Fixed (2026-07-07):** `allocate` holds back until `min(minBlockSize, request)` is affordable
(small requests go through whole, in one block), clamps to `maxBlockSize` *before* charging so
clamped permits are no longer lost, and the 3-arg constructor starts empty like the 1-arg one;
three timing tests added.

**B4 ✅ — A failed shader compile/link permanently poisons `GLProgram`.**
`glow-core/.../GLProgram.java:61-62` — `program = glCreateProgram()` runs *before* the compile
loop; on a compile/link exception the field stays non-zero and the `if (program == 0)` guard never
re-runs compilation. Every later `useProgram()` silently uses a never-linked program:
`GL_INVALID_OPERATION`, black output, zero diagnostics — contradicting the otherwise fail-fast
compile path.
**✅ Fixed (2026-07-07):** the program is built in a local handle and assigned to the field only
after a successful link; on failure the half-built program and failing shader are deleted (cleanup
exceptions suppressed onto the original), so a later call retries from scratch.

**B5 ✅ — Flow-controlled cube-map face uploads resume against the wrong GL target.**
`glow-core/.../GLTexture.java:180,184` — the re-enqueued remainder is
`enqueue(trgt -> texSubImage2D(trgt, …))` where `trgt` is the *bind* target of the next flush
(`GL_TEXTURE_CUBE_MAP`), not the captured `face.target`. First slice uploads, the resume raises
`GL_INVALID_ENUM`, the face stays partial. Invisible for 2D textures where the two coincide.
**✅ Fixed (2026-07-07):** all four re-enqueue sites capture the image target instead of taking
the next flush's bind target.

**B6 ✅ — The state-preserving `bind(int, Runnable)` never binds the object.**
`glow-core/.../GLObject.java:72-78` — it saves the current binding, calls `flush(target)` (pending
updates apply to **whatever is currently bound** — someone else's object), runs the callback, then
"restores". Its own Javadoc promises the opposite. Zero callers exist today, but this is the
library's one documented opt-in save/restore hook, one subclass call away from corrupting a
stranger's texture.
**✅ Fixed (2026-07-07):** it now `blush`es this object (bind + flush) before running the
callback, and restores the previous binding in a `finally`.

### Bugs in the glam layer

**B7 ✅ — The LWJGL providers segfault the JVM on heap buffers.**
`glam-opengl-lwjgl/.../GLMethods.java:226-233` (mirrored in glam-opengles-lwjgl:217-224) —
`address(Buffer)` calls `memAddress` with no `isDirect()` check, and every Buffer overload routes
through raw `ngl*` entry points that bypass LWJGL's public-API validation. `ByteBuffer.wrap(bytes)`
becomes a near-null native pointer → `EXC_BAD_ACCESS`, no Java exception. The Android provider
accepts the identical call happily (JNI handles array-backed buffers), so code developed on Android
becomes a desktop crasher.
**✅ Fixed (2026-07-07):** `address()` in both LWJGL providers rejects non-direct buffers with a
descriptive `IllegalArgumentException` (matching Android's behavior); two context-free regression
tests per provider — the guard throws before any native entry point is reached.

**B8 ✅ — `glGetIntegerv`/`glGetFloatv` size the native scratch from the caller's array, not the pname.**
`glam-opengl-lwjgl:206-218` / `glam-opengles-lwjgl:197-209` — three defects: an undersized array
(`int[2]` + `GL_VIEWPORT`) lets the driver write past the MemoryStack allocation (memory
corruption; Android throws cleanly); an oversized array copies back *uninitialized stack garbage*
into the slots GL didn't write (Android leaves them untouched); a very large array overflows the
64 KB default MemoryStack.
**✅ Fixed (2026-07-07, pragmatically):** the scratch buffers are `calloc`ed in both providers, so
slots GL doesn't write read back as 0 instead of stack garbage, and the sizing rule is documented
in the glam-api contract javadoc; the full pname→count table remains deferred.

**B9 ✅ — The `glTexStorage2D` fallback produces mipmap-incomplete (black) textures.**
`glam-opengl-lwjgl:109-115` — the pre-GL4.2 level-loop fallback never sets
`GL_TEXTURE_MAX_LEVEL = levels - 1` (which real `glTexStorage2D` does implicitly), so a
`levels = 1` texture with a mipmap filter is incomplete and samples black — exactly and only on the
older-context machines the fallback exists for.
**✅ Fixed (2026-07-07):** the fallback sets `GL_TEXTURE_MAX_LEVEL = levels − 1` after the level
loop, matching what real `glTexStorage2D` does implicitly.
(Related, M11: `formatFor`/`typeFor` return invalid combinations for the integer/stencil internal
formats that GLConstants itself ships.)

### ES 2.0 correctness — the portability claim vs. the spec

**B10 ✅ — Matrix uniforms hardcode `transpose = true`, which is illegal in OpenGL ES 2.0.**
`glow-core/.../data/UniformWriter.java:36,44` (the `Matrix` convenience overloads) and
`glow-scenes/.../IndexedCube.java:69` (explicitly). ES 2.0 mandates `transpose == GL_FALSE`;
anything else raises `GL_INVALID_VALUE` and the uniform is *silently not set* →
`gl_Position = vec4(0)` → blank screen on strict ES2 contexts (ANGLE, SwiftShader, older devices).
A public convenience API that no-ops on two of the library's three shipping backends.
**✅ Fixed (2026-07-07):** the `Matrix` adapters emit column-major data with `transpose=false`
(the transposition happens in Java), and `IndexedCube` was rewritten column-by-column the same way.

**B11 ✅ — The texture path uses sized internal formats, invalid in ES 2.0 `glTexImage2D`.**
`glow-scenes/CheckerboardTexture.java:49`, `StreamingGradient.java:52`, `RenderToTexture.java:26` —
and the root README's own texture example — pass `StorageType.RGBA8` (0x8058). ES 2.0 requires an
*unsized* internalformat equal to `format` (`GL_RGBA`); conforming drivers raise `GL_INVALID_VALUE`
→ incomplete texture → samples opaque black. It happens to work on lenient/ES3-backed drivers — the
classic "works on my phone" trap. Net effect of B10+B11: **three of the six scenes claimed
ES-portable violate the ES 2.0 spec**, and nothing in the repo can notice (B13).
**✅ Fixed (2026-07-07):** `StorageType` gained unsized `RGBA`/`RGB` constants with an ES2
portability note in its javadoc; the three scenes and both root-README examples switched to
`RGBA` (glow-verify keeps `RGBA8` — it is a desktop-GL-only harness where sized formats are
correct).

### Consumption, CI, and architecture

**B12 ✅ — The README's dependency recipe cannot compile the README's own flagship example.**
Reproduced with a real consumer project: with `implementation("io.github.dualuse:glow-core")` +
`runtimeOnly("io.github.dualuse:glam-opengl-lwjgl")` (README:171-172), the Sixty-seconds example's
`import static io.github.dualuse.glow.GLMethods.*` (README:35) fails — `glClearColor`/`glClear`
unresolvable. Cause: glow-core's contract dependency is `compileOnly` (never propagates to
consumers; absent from the future POM too), and `runtimeOnly` keeps the provider off the compile
classpath. Adding `compileOnly("io.github.dualuse:glam-api")` fixes it (also verified live).
Consumers who only use the wrapper-object API compile fine — but that's not what the README
teaches.
**✅ Fixed (2026-07-07, at the root):** glow-core now declares `compileOnlyApi(glam-api)`,
re-exporting the contract to every consumer's *compile* classpath while keeping it off all
*runtime* classpaths — the two-line recipe works as written and the user never declares the
contract module at all (which was then renamed glam-dummy → glam-api). Verified end-to-end
against a real consumer project. glam-api still must be *published* — glow-core's metadata
references it; tracked in Phase 3.

**B13 ✅ — CI verifies much less than the documentation claims.**
`.github/workflows/ci.yml` never compiles glow-scenes, glow-demo, or glow-app (plan.md's "the APK
builds in CI" is false — only the backend library `:glam-opengles-android:assembleRelease` builds),
never compiles glam-opengles-lwjgl at all, and has no ES rendering leg. glow-verify has no
glow-scenes dependency — it pixel-verifies its own *mirrored re-implementations*, so the showcase
classes users will copy are never rendered by CI. A PR that breaks any scene, any demo, the app, or
the ES-LWJGL backend merges green — which is precisely how B10/B11 survived until now.
**✅ Handled (2026-07-13):** four moves. (1) CI builds **everything**: the Linux leg runs
`./gradlew build javadoc` — all modules (scenes, demos, glow-app APK, glam-opengles-lwjgl,
glam-record), all 111 tests, parity (in `check` since S5), warning-free javadoc; macOS builds the
desktop modules (Android excluded: no SDK on arm64 runners). (2) The verifier now renders the
**real glow-scenes classes** (8 showcase passes with differential probes — "these two pixels must
differ" — robust against animation, fatal to black/uniform regressions); 18 → 26 probes.
(3) New **glow-verify-es** module: the ES2-clean scenes on a real OpenGL ES 2.0 context (GLFW/EGL,
Mesa) over `glam-opengles-lwjgl` — the Android classpath swap, headless; a B10/B11-class ES2
violation now fails CI. (4) Proof the probes bite: they immediately caught a real cross-scene
state leak — `IndexedCube` left `GL_DEPTH_TEST` enabled, blanking every later texture scene on a
shared context (exactly what the tap-cycling Android app does) — fixed by making every scene
establish its depth/clear state per frame, with the sharing contract documented in `Scene`.
The ES leg is built and compiles everywhere but executes only where EGL/ES exists — first executed
run happens on Linux CI itself.

**B14 ✅ — The same-FQCN provider swap has unhandled consequences that must be addressed at release.**
All glam artifacts *and glow-core* put classes in the single package `io.github.dualuse.glow`:
(a) the JPMS module path is categorically impossible (split package — `Automatic-Module-Name`
cannot fix it, only name the failure); (b) two providers on the classpath → the JVM silently picks
whichever comes first, no warning from Gradle/Maven (distinct GAVs); (c) glam-api shadowing a
real provider → `MissingProviderException` claiming "no provider" *while one is present*; (d) no
provider at all → bare `NoClassDefFoundError: GLMethods` with zero guidance — the "loudly obvious"
behavior the docs advertise only exists when glam-api is explicitly on the runtime classpath. The
design itself is defensible (GL is a classpath world), but it must be documented as **"classpath
only; exactly one provider"**, with better diagnostics (log the winning provider's code source once
at first use; extend the contract's missing-provider message — *done 2026-07-07 with the glam-api
rename: `MissingProviderException` now names both the missing-provider and the shadowing case*;
add a troubleshooting section keyed to the `NoClassDefFoundError`). **It also invalidates the plan.md "classifier" bookmark**: classifier
variants share one POM, so providers with different dependencies (LWJGL vs. none vs. Android)
cannot be classifiers of one `glam` artifact. Separate artifacts are the right call; only the
*names* are still open — and they freeze at first publish.
**✅ Handled (2026-07-08):** (1) new `Glam` diagnostics utility in glow-core — `active()` names
the winning `GLMethods` and its code source (or says "no provider at all"), `installed()` lists
every candidate in resolution order; `GLObject` logs the winner once at JUL `CONFIG` level when
Glow objects first load (silent by default). (2) `MissingProviderException` (renamed from
`DummyOperationException`) explains both the missing-provider and the shadowing case *and*
appends the classpath's `GLMethods` candidates in resolution order. (3) The root README gained an
"If the wiring goes wrong" troubleshooting table covering all three failure modes plus the
**classpath-only / no-JPMS** rule; glow-core's README documents the diagnostics. Covered by three
new tests in `GlamTest`. The naming half lives on in Phase 0 (`glow-core` → `glow`?).

**B15 ✅ — No thread-safety and no documented threading contract in the deferral core.**
`glow-core/.../GLObject.java:42-45` vs `:100-107` — `updates = updates.andThen(…)` racing flush's
`updates = NOP; pending.accept(…)` silently loses updates; `GLProgram.parameters` is a plain
`ArrayDeque`. The library's pitch — "describe objects before any GL context exists" — actively
invites configuring from a loader thread.
**✅ Resolved by design (2026-07-08):** ruled single-threaded on purpose — OpenGL contexts are
thread-confined and Glow inherits that rule rather than adding locks (hidden synchronization on
every `enqueue` would be against the no-magic grain). The contract is now documented in three
places: `GLObject`'s class javadoc ("single-threaded by design", including the loader-thread
hand-off rule and the enqueue-vs-flush race), glow-core's README Threading section (corrected —
it previously overstated the loader pattern's safety), and the root README's "GL thread" note.

---

## 2. MEDIUM — missing features and must-decide items

**M1 ✅ — License.** No `LICENSE` file; README says "To be decided". Blocks everything: a public repo
without a license is all-rights-reserved, and Central requires `<licenses>` in every POM. Heritage
nuance: Glove and glow-old are solo works (freely relicensable), but **dualuse/glow was LGPL v3
co-authored with Stefan Mader** — if any literal code carried over (the `FlowControl` streaming
engine is the closest candidate), the choice either inherits LGPL constraints or needs the
co-author's consent / a clean-room check.
**✅ Handled (2026-07-08):** lineage verified first — the current `FlowControl` *is* a
near-verbatim derivative of the ancestor's, but the public `dualuse/glow` repo consists of
exactly two commits, both authored by Philipp Holzschneider (every carried file:
sole-committer Holzschneider, `@author holzschneider` on the key class), so relicensing one's
own contribution is unconstrained by that repo's LGPL label. License chosen: **MIT**
(permissive, attribution mandatory, per the author's criteria) — `LICENSE` at the repo root,
README License section updated, plan.md updated. The POM `<licenses>` block follows with
Phase 3's `maven-publish` wiring.

**M2 ✅ — No version anywhere.** Every artifact currently builds as version `unspecified`
(`glow-core.jar`, no suffix). Decide a scheme (recommendation: `0.1.0` — signal API-not-frozen
while B14 naming and M7 API questions settle) and set it once in the root build.
**✅ Handled (2026-07-08):** git-history-derived versioning in the root build — a hand-rolled,
config-cache-safe `git describe --tags --match "v*" --always --dirty --first-parent` (~15
transparent lines, no plugin). A `v0.1.0` tag builds `0.1.0`; commits after it build
`0.1.0-N-g<sha>`; a dirty tree appends `-dirty`; before the first tag builds `0.0.0-g<sha>`;
no git at all falls back to `0.0.0-nogit`. All three tag cases verified in a scratch clone;
`./gradlew printVersion` prints the result; CI checkouts switched to `fetch-depth: 0` (full
history, per the author's explicit OK). **The first release is now literally
`git tag -a v0.1.0`.**

**M3 ✅ — The entire Maven publication layer is missing.** *(Handled 2026-07-14 — see release-todo.md §2: maven-publish + POMs for 8 modules, provided-scope rewrite, sources/javadoc jars, singleVariant AAR, signing wired, nmcp Portal upload, mavenLocal + consumer smoke green. Namespace verification remains the owner's portal action.)* No `maven-publish`, no publications, no POM
metadata (name/description/url/licenses/developers/scm — all required by the Central Portal), no
`withSourcesJar()`/`withJavadocJar()`, no GPG signing, and glam-opengles-android lacks AGP's
`publishing { singleVariant("release") { … } }` (without it there is no publishable AAR component).
Also: the `io.github.dualuse` namespace requires proving control of **github.com/dualuse** to the
Central Portal — verify that *before* wiring anything, or switch to `io.github.holzschneider`.
First milestone should be `publishToMavenLocal` + a clean-machine consumer smoke test.

**M4 — No release automation, and CI hardening gaps.** No tag-triggered publish workflow; ci.yml
has no `timeout-minutes` (a wedged GLFW loop burns 6 hours), no `concurrency` cancellation, no
`permissions:` block, no `workflow_dispatch`, no failure-artifact upload, no status badge, no
Dependabot/Renovate, and xvfb runs with the distro-default screen instead of pinning
`-screen 0 1280x1024x24`. No Windows leg (the `gradlew.bat`/WGL path is never exercised).

**M5 ✅ — CI must cover what the docs claim (closes B13).** *(Handled 2026-07-13 with B13 — see its ✅ note.)* Add: compile *all* modules (`./gradlew
assemble` or `build`), build `:glow-app:assembleDebug`, an ES leg (run the verifier over
glam-opengles-lwjgl, and/or an emulator smoke test), and point glow-verify at the actual
glow-scenes classes (add the dependency; keep the analytical probes).

**M6 ✅ — Bytecode targeting is source/target only.** *(Handled 2026-07-14: `options.release = 11` on every java module via the root build.)* Every module sets
`sourceCompatibility/targetCompatibility = 11` but nothing sets `options.release = 11`, so building
on JDK 21/24 compiles Java 11 bytecode *against the newer JDK's class library* — a post-11 API
reference would compile fine and throw `NoSuchMethodError` on a real Java 11 runtime. (Spot-checks
found no violation today; nothing enforces tomorrow's.) glow-demo pins nothing at all. One line per
module fixes it and makes bytecode builder-independent.

**M7 ✅ — The deletion/lifecycle story is half-built, and it freezes at 1.0.**
`delete()` doesn't clear the pending queue or target (a deleted-then-rebound object regenerates a
name and replays stale updates); copy-constructed aliases dangle after one is deleted;
`GLTexture.DEFAULT.delete()` booby-traps the shared singleton; naming is inconsistent (`delete()`
vs `deleteProgram()`); nothing is `AutoCloseable`; and `GLProgram.deleteProgram()` + lazy re-create
orphans every existing `GLUniform`/`GLAttrib` (stale locations, silent wrong writes). Decide the
contract now — even if the decision is "delete is best-effort; handles don't survive re-link" — and
document it.
**✅ Handled (2026-07-09):** the contract is decided and implemented — (1) one lifecycle verb:
`deleteProgram()` renamed `delete()` (six verifier call sites updated); (2) `delete()` releases
the GL name *only if Glow generated it*, discards pending updates, and forgets the bind target —
a deleted wrapper is blank and rebinding creates a fresh, unconfigured object; (3) adopted
external names are never deleted (`GLTexture.DEFAULT` booby-trap defused via an `owned` flag);
(4) copies are true aliases (shared name cell — generation/deletion mutually visible; queues
stay per-wrapper); (5) `GLProgram.delete()` + re-link re-resolves every registered handle (the
`parameters` list is kept, with a `resolved` cursor reset on each fresh link) — retained handles
never go stale; (6) deliberately **not `AutoCloseable`** (GL-thread deletion; scope-bound
lifetimes are the wrong model — documented rationale). Contract documented in GLObject/GLProgram
javadoc and a new "Lifecycle & deletion" section in glow-core's README; four `LifecycleTest`
regression tests enforce the GL-free-by-contract parts against glam-api.

**M8 ✅ — Hidden `glGetError()` on every texture bind contradicts "no magic".**
`GLTexture.java:44` + `GLObject.java:138-146` — only GLTexture does it; it consumes the *caller's*
raw-GL error state (breaking their own `glGetError` polling), mislabels `GL_INVALID_ENUM` as
"INVALID OPERATION", and ignores `GL_OUT_OF_MEMORY`/`GL_INVALID_FRAMEBUFFER_OPERATION`. Remove it,
or make it an explicit opt-in debug mode (which is what the dead `checked()` scaffolding wanted to
be).
**✅ Handled (2026-07-09, by removal):** the `checkError()` call is gone from `GLTexture.bind`,
and the buggy `checkError()`/`fail()` methods are deleted from `GLObject` outright — with them
gone, `GLObject` performs no direct GL call at all (its GLMethods/GLErrors imports were removed
too). Glow now does zero hidden `glGetError` anywhere. A *convenience* error-checking concept is
deliberately deferred (parked in plan.md §3): strictly opt-in, with the `checked()` hook in
`GLObject.enqueue` — kept, documented as the injection point — as its future home.

**M9 ✅ — A cluster of silent-failure modes that contradict the no-magic promise.** Each is a small
fix; together they're the difference between "no magic" and "no guardrails":
`flush()` before any bind replays the queue with `target = -1` (invalid GL calls, no exception);
`VertexData` layout inference silently produces garbage for irregular recordings (different
attribute order per vertex, mixed bulk/single writes) with the constraint documented nowhere — and
attributes are keyed by `GLAttrib` *identity*, so calling `getAttrib("pos")` twice corrupts
inference the same silent way; `ElementData` accepts negative indices and packs them as huge
unsigned values; `Attachment.plus(8)` walks off the color attachments into `DEPTH_ATTACHMENT`;
`VertexData.data()`/`ElementData.data()` promise "read-only view" but return writable duplicates
sharing internal storage; an exception mid-flush discards all not-yet-applied updates; draws have
no try/finally around the recording-buffer position save/restore.
**✅ Handled (2026-07-09):** every guard fires *before* any GL call — (1) `flush()` with pending
updates but no bind target throws `IllegalStateException` (empty-queue flush stays harmless);
(2) irregular recordings throw at the write that breaks the established stride, the regularity
constraint is documented in `VertexData`'s javadoc, and `getUniform`/`getAttrib` now cache
handles by name (same instance for the same name — the identity-keying trap is gone at the
source); (3) negative indices throw `IllegalArgumentException` and leave the recording untouched;
(4) `Attachment.plus` is bounds-checked to color attachments; (5) both `data()` views are
`asReadOnlyBuffer()` (byte order restored — the classic trap); (6) the mid-flush exception
semantics are documented as the contract in `flush(int)`'s javadoc (the batch is consumed;
remainders are deterministically discarded, never blindly replayed); (7) both client-side draws
restore the recording cursor in `finally`. Seven `GuardrailsTest` regression tests; all pixel
probes still pass — the guards cost nothing on regular recordings.

**M10 ✅ — Undocumented buffer contracts (ties to B7).** Nowhere states that all Buffer-accepting APIs
require *direct* buffers on the LWJGL backends; `TextureSource.grab`'s position/limit convention is
unstated (GLTexture flips the result — a source returning a read-ready buffer uploads zero bytes);
the client-memory `glVertexAttribPointer(Buffer)` lifetime rule (must stay referenced until draw)
is unstated. **✅ Handled (2026-07-07/09):** the direct-buffer requirement is stated in the
glam-api contract javadoc and enforced with a clear exception (B7); `TextureSource.grab` now
carries the full position/limit contract in its javadoc (return *unflipped*, payload in
`[0..position)` — the caller flips; plus the direct-buffer requirement), pinned by a
`TextureDataRGBATest` regression test; the client-memory pointer-lifetime rule (buffer stays
referenced and unmodified until the consuming draw executes) is documented in the glam-api class
javadoc and README conventions; and `GLBuffer`'s javadoc states the direct-only rule for raw
`ByteBuffer` uploads alongside its existing snapshot-semantics note.

**M11 ✅ — glam contract gaps to decide consciously before the contract freezes.** Missing ES2-core
methods a GL library plausibly needs: `glStencil{Func,Op,Mask}Separate`, `glUniform{2,3,4}iv`,
`glVertexAttrib{1..4}f`, `glValidateProgram`, `glGetBooleanv`. Constants with no reachable method:
PBO/UBO/copy-buffer targets, `GL_TEXTURE_3D`/`GL_TEXTURE_2D_ARRAY`, `GL_BUFFER_SIZE/USAGE`,
`GL_SAMPLE_COVERAGE`, `GL_ACTIVE_UNIFORMS/ATTRIBUTES` (countable, not enumerable). Token issues:
`GL_HALF_FLOAT` is the ES3 value (ES2 needs `_OES`), and the "// ES 3.0+" annotation convention
covers only a fraction of the actually-ES3-only tokens. "Leave it out" is a legitimate answer
(guardrail 5) — but decide it, don't inherit it.
**✅ Handled (2026-07-10):** decided both ways, explicitly — (1) **added, 102 → 118 methods** in
all four GLMethods files (parity-verified): `glStencil{Func,Op,Mask}Separate`, `glSampleCoverage`,
`glVertexAttrib{1..4}f`, `glGetBufferParameteriv` (unlocks `GL_BUFFER_SIZE/USAGE`),
`glValidateProgram`, `glGetActiveUniform`/`glGetActiveAttrib` (Android-style String-returning —
unlocks `GL_ACTIVE_UNIFORMS/ATTRIBUTES`), `glUniform{2,3,4}iv`, `glGetBooleanv` (calloc'd like
B8). (2) **Ruled out, documented** in glam-api README's new "Deliberately outside the contract"
section: UBO/PBO/copy-buffer/map-buffer, 3D/array-texture uploads, instancing/transform
feedback/samplers/queries, and the ES2 long tail (compressed uploads, shader binaries, glGet
readbacks) — raw-binding interop is the named path, growth via the four-file checklist.
(3) **Tokens fixed**: `GL_HALF_FLOAT_OES` added with both half-float tokens annotated; the
"// ES 3.0+" convention swept across GLConstants (blend min/max, 24_8, 3D/array targets+bindings,
LOD/compare/wrap-R/level params, RED/RG/integer formats, sized-internal-format section note with
the ES2 renderbuffer exceptions, READ/DRAW_FRAMEBUFFER, COLOR_ATTACHMENT1..7, MAX_SAMPLES,
MAX_COLOR_ATTACHMENTS). (4) The B9-related `formatFor`/`typeFor` fallback now handles the
integer (`R8I/R16I/R32I` → `GL_RED_INTEGER` + matching type) and `STENCIL_INDEX8` formats.

**M12 ✅ — Test coverage is thin exactly where the bugs are.** GLTexture upload/streaming — the most
complex code in the library — has zero direct tests (B2/B3/B5 all lived there); GLProgram failure
paths untested (B4); VertexWriter bulk paths never byte-checked (B1); UniformWriter zero tests
(B10); GLBuffer/GLVertexArray/GLFramebuffer logic untested beyond the deferral tripwire;
FlowControl's 3-arg ctor and starvation untested (B3). Well-covered: ElementData, TextureDataRGBA,
ValueLiterals, VertexData's regular inference. A fake-GLMethods recording harness (the glam-api
pattern proves it works) would catch most of the above cheaply. **◐ Update (2026-07-07):** 29 →
39 tests — the VertexWriter bulk paths are now byte-checked, `FlowControl.Bandwidth` is covered
(starvation, min-block hold-back, max-block clamp), and the providers' heap-buffer guards are
tested; the GLTexture-streaming, GLProgram, and recording-harness gaps remain.
**✅ Handled (2026-07-13):** the recording harness exists — **`glam-record`**, a fourth
contract-parity-checked provider whose `GLMethods` logs every call to `GLRecorder.CALLS`
(deterministic names/locations, configurable compile/link status) instead of throwing or drawing.
glam-api stays the tripwire (proves what must NOT touch GL); glam-record is the witness (proves
what reaches GL, in order, with which arguments). Its `src/test` hosts 14 call-sequence tests
covering exactly the listed gaps: GLTexture upload/streaming (one-blow, line-exact throttled
resumption across binds, starvation re-queue + recovery, smaller-source alloc+sub), GLProgram
(attach→bindAttribLocation→link order, compile/link failure cleanup incl. half-built-program
discard and retry-on-next-use, once-per-link resolution), UniformWriter landings, GLBuffer handoff
flush, GLVertexAttrib draw discipline, GLVertexArray capture-once, GLFramebuffer
attach+completeness. 97 + 14 = 111 tests.

**M13 ✅ — Demo/consumption portability is macOS-arm64-shaped.**
SWT is hard-pinned to `org.eclipse.swt.cocoa.macosx.aarch64` (glow-demo/build.gradle.kts:35) — the
demo crashes on every other platform while the docs present it platform-neutrally; the LWJGL
natives selector has a broken 32-bit-Windows branch (string-concat produces the nonexistent
`natives-windowsnatives-windows-x86`) and throws at *configuration time* on unknown OSes; and the
README's only consumption path (`includeBuild`) configures the AGP modules too — a desktop consumer
without an Android SDK likely fails at configuration (untested on a clean machine; the scratch test
ran where an SDK exists).
**◐ Update (2026-07-13):** the demo/verify half is handled — platform selection is computed once
in the root build and shared: SWT now resolves the matching artifact per windowing system × arch
(cocoa/gtk/win32, both arches; unknown platforms keep compiling via a compile-only fallback), the
LWJGL natives selector covers macOS/Linux/Windows on x86_64+arm64 with the broken
`natives-windowsnatives-windows-x86` concat fixed (`-x86`), and unrecognized platforms get a
warning + skipped natives instead of a configuration-time `throw` that broke every Gradle task.
`-XstartOnFirstThread` stays macOS-only, per task. Demos remain routinely exercised on macOS only
(by design — "ok-ish"); Linux/Windows now resolve the right artifacts but are less traveled. The
**includeBuild-without-Android-SDK consumption question remains open**.
**✅ Closed (2026-07-14):** the published artifacts are the SDK-free consumption path (proven by a
clean two-line-recipe consumer against mavenLocal touching no Android tooling), and the README now
documents that the `includeBuild` contributor path wants an Android SDK. Bonus datapoint from CI:
AGP 8.11.2 *configures* fine without an SDK (the macOS runners have none) as long as no Android
task runs.

**M14 ✅ — Android/ES claims overstate.** The shipped app draws only `SpinningTriangle`
("drawn unchanged on desktop and Android" in the README's module table overstates), and per
B10/B11 three of six scenes are not actually strict-ES2-clean. Either make the claims true (fix +
ES CI leg + more scenes in the app) or scope the claims down.
**✅ Handled (2026-07-13):** the spec-violation half died with B10/B11 (fixed 07-07); today every
scene shader carries ES2 precision qualifiers except `VertexArrayTriangle` — deliberately the
core/ES3 showcase. Done now: (1) claims scoped to exactly what is true — root table, glow-app and
glow-scenes READMEs name the ES2 set and its one documented exception; (2) `GlowActivity` cycles
through all seven ES2-clean scenes on tap (scene index advanced via `queueEvent` on the GL
thread). Machine-checking the ES2 claim (RenderVerifier over `glam-opengles-lwjgl` on a Mesa ES2
context) is folded into **B13**'s Linux CI leg, where it belongs. Device tap-through: owner's
court.

**M15 ✅ — The shared upload scratch buffer is a heavyweight hidden global.** `GLTexture.java:130-131`
allocates 10 MB of direct memory the moment the class loads (even if the app never uploads), shared
globally, growing forever; one branch (`texSubImage2D` partial-permit path, `:207-220`) touches it
*without* the lock its siblings hold; `ensureCapacity` reallocates on exact fit (`>` vs `>=`) and
pointlessly copies stale bytes. Consider lazy allocation and a documented cap.
**✅ Handled (2026-07-13):** replaced with a **per-thread scratch** (`ThreadLocal<ByteBuffer>`,
package-visible `transferBuffer(int)`): lazily allocated at a thread's first upload (nothing at
class load), grow-only, reallocated at the requested size when too small with the outgrown buffer
dropped to the GC (no stale-byte copy — scratch content never survives an upload), and exact fits
reuse. The `synchronized(LOCK)` blocks are **removed entirely** — a lock contradicted the B15
single-context-per-thread contract and was inconsistently applied anyway; per-thread ownership
makes every branch uniform and lock-free. A GL thread is heavyweight and long-lived, so the
scratch lives and dies with it. Covered by `TransferScratchTest` (4 tests: exact-fit reuse,
grow-and-drop without copying, cleared handout, per-thread isolation).

---

## 3. SMALL — code smell, documentation, hygiene

**S1 ✅ — Javadoc doclint noise at publish quality.** Every publishable module maxes the 100-warning
display cap (~500 total: missing `@param`/`@return`, undocumented enum constants —
`ComponentType`, `IndexWriter`, `GLBuffer`, `FlowControl`, …). Fix the glow-core public API ones;
consider relaxed doclint for the mechanical glam GLMethods mirrors.
**✅ Handled (2026-07-13):** ~222 genuinely undocumented public members got real docs (every enum
constant in StorageType/PixelType/ComponentType/the Target/Usage/Attachment/Face enums, all
writer-family methods, fields, constructors); doclint now runs on every module as
`all,-missing` with the policy documented in the root build (what `missing` would still add is
`@param x the x coordinate` boilerplate on ~500 documented one-line fluent methods). Result:
**zero javadoc warnings across all nine modules**, and reference/HTML/link errors still fail.

**S2 ✅ — Dev cruft in public-facing code.** `TextureSource.java:29` `//XXX enum!!!`;
`GLProgram.java:68` and `VertexWriter.java:37` TODOs; `GLTexture` commented-out `reset()` block and
no-op `pad(x, 1)` calls; `GLObject.checked()` identity stub + dead `checkEquals`; pointless `flush`
overrides in GLFramebuffer/GLRenderbuffer; ~40 commented-out lines + the never-configured
`com.github.gmazzo.buildconfig` plugin in glow-core's build; leftover `HelloGlow.java` (a no-op
main); glow-demo's dead test wiring (JUnit deps, no `src/test`); GLFramebuffer uses tabs where the
codebase uses spaces.
**✅ Handled (2026-07-13):** all of it — XXX/TODOs gone, GLTexture's commented reset() block and
no-op `pad(x,1)` calls removed, `checked()`+`checkEquals` deleted (enqueue composes directly —
which also made the README snippet true, see S3), both no-op flush overrides dropped,
GLFramebuffer retabbed, glow-core's build lost the never-configured buildconfig plugin and the
commented block, HelloGlow.java and glow-demo's dead JUnit-5 wiring (plus its empty src/test)
deleted.

**S3 ✅ — Documentation nits (register + accuracy).** The README's `enqueue` snippet doesn't match the
actual code (`checked(next)`); "No reflection" is pedantically false (ValueLiterals reflects, error
path only — add "on any render path"); ci.yml's "4.1 core" comment vs the documented 3.2; root
README's "renders the core scenes" vs glow-verify's mirrored re-implementations; "every push" vs
push-to-main; `bufferSubData` "from recorders" (ByteBuffer only); plan.md says "AGP 8.11" (8.11.2)
and claims the APK builds in CI (it doesn't); plan.md's register is an internal worksheet
("all passing on Apple M3 Max", "bookmarked", war stories) — relocate to issues/ROADMAP or rewrite
before the public cut. Verify the `Holzschneider/glow-old` link resolves publicly before shipping
HERITAGE.md.
**✅ Handled (2026-07-13):** enqueue snippet now matches the code (via the S2 `checked()` removal);
"No reflection **on any render path**"; ci.yml comment says 3.2 core; the verify bullet says
"draws its own mirrors of the scene repertoire" and "pushes to `main` and PRs"; `bufferSubData`
scoped to raw ByteBuffers; plan.md: AGP 8.11.2, APK-builds-locally (CI has no Android leg),
"M3 Max" register removed, and its preamble now declares it the internal engineering log.
**The `Holzschneider/glow-old` link is a 404** — de-linked in HERITAGE.md ("not published");
re-link if/when the repo goes public.

**S4 ✅ — Repo hygiene.** Ten tracked `.idea/` files (incl. `misc.xml` pinning a machine-local JDK
name) — decide tracked-vs-ignored wholesale; untracked `.idea/editor.xml` and a stray
`glam-opengles-lwjgl/.idea/` to delete; `.gitignore` lists `local.properties` twice; the version
catalog lives at the non-standard `versions.toml` (Dependabot/Renovate expect
`gradle/libs.versions.toml`), carries dead entries (`ext-junit`, `espresso-core`) and is bypassed
inline in several places (SWT, `junit-bom:5.10.0`, string-coordinate LWJGL deps, no
`lwjgl-opengles` entry at all).
**✅ Handled (2026-07-13):** `.idea/` untracked wholesale and ignored (incl. `**/.idea/`; the stray
`glam-opengles-lwjgl/.idea/` deleted), `.gitignore` rewritten without duplicates; the catalog
moved to the standard `gradle/libs.versions.toml` (settings' custom-path block dropped), dead
`ext-junit`/`espresso-core` entries pruned, `lwjgl-opengles` added, and both LWJGL providers now
use catalog entries. The SWT dependency stays a computed string by necessity (platform-dependent
artifact name) with its version in the catalog.

**S5 ✅ — Build niceties.** `checkGlamParity` isn't wired into `check`/`build` (CI calls it
explicitly; a local `./gradlew build` skips it) and its `doLast` captures the script instance
(config-cache incompatible — latent); no reproducible-archive flags (`preserveFileTimestamps` /
`reproducibleFileOrder`) for signed artifacts; manifests carry no `Implementation-Version`;
glam-opengles-android's comment says "API 18, keep reach wide" while code says `minSdk = 24`, and
its AGP namespace (`io.github.dualuse.glam`) disagrees with the code package (`…glow`).
**✅ Handled (2026-07-13):** `checkGlamParity` is a `check` dependency of every java module (a
local `./gradlew build` now runs it) and its `doLast` no longer captures the script instance (the
extraction regex is local to the action); all archives are reproducible
(`preserveFileTimestamps=false`, `reproducibleFileOrder=true`) and jars carry
`Implementation-Title`/`Implementation-Version` (the git-derived version); the Android provider's
minSdk comment tells the truth and its namespace is `io.github.dualuse.glow.glam`.

**S6 — Assorted code smells.** ValueLiterals: aliased tokens resolve nondeterministically,
`get(Object)` can throw ClassCastException; VertexData: bare `ArrayIndexOutOfBoundsException` at
the 33rd attribute, `toString()` prints `type`+`dim` concatenated and `null` for `GL_UNSIGNED_INT`,
`drawArrays(int)` mutates `this.mode`; GLVertexArray: `drawArrays(int)` blushes twice,
`drawElements` before configuration silently draws 0; FlowControl: `Gate.permits` int/double
truncation, `min`/`max` field names shadow `Math.min/max` for readers; `attrib*ubv` silently
truncates non-divisible arrays; Android provider: `(int) offset` casts → `Math.toIntExact`;
StorageType misses `R8`, `RG8`, `RGBA8UI`, `SRGB8_ALPHA8`; TextureDataRGBA's Javadoc suggests
`BufferedImage` without the int-ARGB/byte-order channel-swap warning; SwtDemo sizes the viewport in
window units (the project's own hard-learned Retina lesson, `SwtDemo.java:56`); SwingDemo's
`invokeLater` self-repost loop spins a core unthrottled; `glGetString(GL_EXTENSIONS)` divergence
(works on ES, null + error on desktop core) undocumented.

---

## 4. What is genuinely solid

Verified, not vibes: all ~200 GLConstants/GLErrors values match the Khronos headers exactly
(including the traps); all 102 contract methods delegate to the correct GL entry points in all
three providers; the MemoryStack bridging math (gen/delete, uniform/matrix dimensions, offsets,
transpose pass-through, position-aware addressing) is right everywhere it was checked; the deferral
machinery is correct for single-threaded use including the re-enqueue-during-flush streaming case;
`DeferralContractTest` against the throwing contract genuinely *proves* the no-hidden-GL-work promise;
ElementData and TextureDataRGBA are clean, correct, and properly tested; **every code snippet in
the root README compiles against the real API** (checked name-by-name); every relative link and
anchor in all 13 markdown files resolves; every documented Gradle task exists under its exact name;
the verifier's exit-code chain has no silent-pass path; and the `-XstartOnFirstThread` handling is
exactly right in all six places it matters. The bugs concentrate where tests don't reach; the
architecture they sit in is worth releasing.

---

## 5. The gap list — what stands between here and a release

> **2026-07-13:** the remaining open items have moved to **[release-todo.md](release-todo.md)** —
> the working list for the v0.1.0 Maven Central release. This section stays as the historical
> phase record.

Ordered; each phase unblocks the next. **Phase 0 items are decisions — everything else is work.**

### Phase 0 — decisions (block everything downstream)
- [x] **License** — decided 2026-07-08: **MIT**. Lineage checked first: the public dualuse/glow
      ancestor is sole-committed by the author, so its LGPL label doesn't constrain relicensing.
      `LICENSE` + README section done; POM `<licenses>` block rides with Phase 3. (M1)
- [x] **Artifact naming — decided 2026-07-08.** Group **`io.github.dualuse.glow`** carries the
      project (AndroidX pattern); artifact names stay as the modules are: `glow-core` kept (room
      for future sibling add-ons), `glam-*` marks the separable backend layer (glam-dummy →
      `glam-api` renamed 2026-07-07). Classifiers ruled out. Consumer recipe re-verified live
      with the new coordinates. (B14, plan.md §3)
- [x] **Version scheme** — decided 2026-07-08: git-describe-derived (`v*` tags name releases;
      between tags `X.Y.Z-N-g<sha>[-dirty]`; pre-first-tag `0.0.0-g<sha>`). Non-shallow clones
      required and accepted; CI uses `fetch-depth: 0`. First release = `git tag -a v0.1.0`. (M2)
- [ ] **Central namespace** — verify control of github.com/dualuse for `io.github.dualuse`, or
      fall back to `io.github.holzschneider`. (Verifying `io.github.dualuse` covers the
      `io.github.dualuse.glow` subgroup — Central verifies the namespace *prefix*.) (M3)
- [x] **Threading contract** — decided 2026-07-08: single-threaded **by design** (as OpenGL is);
      no locks added; documented in GLObject javadoc, glow-core README, root README. (B15)
- [x] **Deletion contract** — decided 2026-07-09: uniform `delete()` (owned-names-only, clears
      queue+target, blank-after-delete); copies are aliases; adopted names never deleted;
      program re-link re-resolves handles; deliberately not `AutoCloseable`. Implemented,
      documented, tested. (M7)

### Phase 1 — correctness (the Big bugs, each with a regression test) — **done 2026-07-07**
- [x] B1 VertexWriter bulk-write corruption (+ 3 byte-level tests)
- [x] B2 GLTexture requested-size allocation (all three branches)
- [x] B3 Bandwidth starvation + 3-arg ctor timestamp + max-clamp permit loss (+ 3 tests)
- [x] B4 GLProgram compile-failure poisoning (handle assigned only after successful link)
- [x] B5 cube-map resume target capture (all four re-enqueue sites)
- [x] B6 `bind(int, Runnable)` fixed: blushes this object first, restores in `finally`
- [x] B7 direct-buffer guard in both LWJGL providers (+ 2 context-free tests each)
- [x] B8 glGet* scratch zeroed (`calloc`); exact-count sizing documented in the contract
- [x] B9 TexStorage2D fallback `MAX_LEVEL` clamp
- [x] B10 transpose in Java: Matrix adapters emit column-major + `false`; IndexedCube likewise
- [x] B11 unsized `StorageType.RGBA`/`RGB` added; three scenes + README examples switched
      (glow-verify keeps `RGBA8` — it is a desktop-GL-only harness)
- [x] M8 handled **(2026-07-09)**: hidden `glGetError` removed from `GLTexture.bind`; the buggy
      `checkError()`/`fail()` deleted from `GLObject`; opt-in convenience checking parked in
      plan.md §3 with the `checked()` hook as its future home.
- [x] M9 handled **(2026-07-09)**: all seven guardrails in — flush-before-bind throws, irregular
      recordings throw + documented constraint + name-cached handles, negative indices rejected,
      `Attachment.plus` bounded, truly read-only `data()` views, flush-exception semantics
      documented, draws restore the cursor in `finally`; seven `GuardrailsTest` cases.

*Verified after the sweep: `checkGlamParity` 102×3 ✓, full build with 39 tests (29 + 10 new) ✓,
all 16 pixel probes on 2.1 + 4.1 contexts ✓, javadoc ✓, and real window runs of the four changed
scenes (IndexedMesh, Texture, Framebuffer, StreamingTexture ×120 frames — the per-bind
`glGetError` tripwire would have surfaced any GL error from the new upload paths).*

### Phase 2 — consumption truth
- [x] B12 fixed at the root **(2026-07-07)**: glow-core now declares
      `compileOnlyApi(glam-api)`, re-exporting the GL contract to every consumer's *compile*
      classpath while keeping it off all *runtime* classpaths — so the README recipe is the
      honest two-line form (`implementation(glow-core)` + `runtimeOnly(provider)`) and **the
      user never declares glam-api at all**. glow-scenes' explicit `compileOnly(glam-api)`
      removed (propagation proven in-repo). Verified: two-line consumer with raw `gl*` calls
      compiles; consumer runtime classpath contains provider + constants, no glam-api; full build,
      parity, APK duplicate-class checks, 39 tests, 16 pixel probes all green. glam-api and
      root READMEs aligned. *Still tracked for Phase 3: glam-api must be a published artifact
      (glow-core's published metadata references it), and the generated POM must be checked to
      map `compileOnlyApi` to Maven's `provided` scope — Gradle module metadata is correct by
      construction, but pure-Maven consumers read the POM.*
- [x] B14 handled **(2026-07-08)**: `Glam.active()`/`Glam.installed()` diagnostics + one-shot
      CONFIG log in glow-core; `MissingProviderException` covers no-provider and shadowing and
      lists all classpath candidates; README troubleshooting table (`NoClassDefFoundError`,
      `MissingProviderException`, wrong-backend) + classpath-only/no-JPMS rule; three `GlamTest`
      regression tests.
- [ ] M13 test `includeBuild` consumption on a machine without an Android SDK (or document)

### Phase 3 — publishing machinery
- [ ] M2 set version; M6 `options.release = 11` everywhere published
- [ ] M3 `maven-publish` + full POM metadata for the seven publishable modules
      (glam-constants, glam-api, glam-opengl-lwjgl, glam-opengles-lwjgl,
      glam-opengles-android [AAR + `singleVariant`], glow-core, glow-scenes;
      glow-demo/glow-verify/glow-app stay internal)
- [ ] sources + javadoc jars (S1 doclint pass first), GPG signing, reproducible archives (S5)
- [ ] **milestone: `publishToMavenLocal` + clean consumer builds & runs against local repo**

### Phase 4 — CI that matches the claims
- [x] M5 compile everything, build the APK, ES verification leg, verifier renders real glow-scenes **(done 2026-07-13, with B13)**
- [ ] M4 tag-triggered publish workflow (Central Portal), timeouts/concurrency/permissions/badge
- [ ] optional but recommended: Windows leg

### Phase 5 — public-repo grooming
- [x] S2 cruft sweep; S3 doc corrections; S4 .idea/.gitignore/catalog hygiene **(done 2026-07-13)**
- [x] plan.md reframed as the internal engineering log, register neutralized; HERITAGE links re-verified (glow-old 404 → de-linked) **(2026-07-13)**
- [x] M13 SWT platform matrix (demo half) and M14 claims both handled **(2026-07-13)**

### Explicitly *not* gaps (deliberate, per the design guardrails)
Type-checked uniform setters, shader hot-reload, UBOs/instancing/transform feedback, emulator
instrumentation tests, and Windows CI remain conscious deferrals — none block release.
