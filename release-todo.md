# Release TODO — v0.1.0 on Maven Central

What actually remains between today's tree and the first public release, distilled from
[release-review.md](release-review.md) (all B1–B15 ✅; M1/M2/M7–M12/M14/M15 ✅; S1–S5 ✅) and
re-verified against the repo on 2026-07-13. Work top to bottom; each section unblocks the next.
The review stays the record of *what was found*; this is the working list of *what is left*.

**State at writing:** 111 tests, 26 desktop pixel probes, ES2 verifier built, zero javadoc
warnings, parity 118×4 in every build — but **zero publishing plumbing exists** (no
`maven-publish`, no POMs, no signing, no `options.release`, no `singleVariant`), and the B13
work is uncommitted.

---

## 0 — Land what is in flight — **done 2026-07-13**

- [x] **B13 work committed** (`7a62673`), plus a follow-up (`e23afd1`, see below).
- [x] **Pre-flighted the whole Linux CI sequence on the local Linux box first** (Ubuntu 24.04):
      full build incl. APK in 1m29s, all 26 desktop probes on Mesa/llvmpipe, and the **first-ever
      ES2 execution: all 8 probes green** (ES 3.2 Mesa context). Field find: NVIDIA's EGL vendor
      library segfaults at JVM *teardown* on boxes with NVIDIA drivers — pin Mesa via
      `__EGL_VENDOR_LIBRARY_FILENAMES`; documented in glow-verify-es's README. CI unaffected.
- [x] **Repo live: `github.com/dualuse/glow`** — the 2-commit ancestor preserved on the
      `heritage` branch, `develop` removed, `main` (full project history) is the default.
      (Side effect: control of the `dualuse` org is demonstrated — good for §1's namespace
      verification.)
- [x] **First CI run watched, second run fully green** (`linux ✓ macos ✓`). One reality lesson:
      GitHub's macOS runner VMs cannot create GL contexts at all ("NSGL: Failed to find a
      suitable pixel format") — the macOS leg is now build/tests/javadoc-only, and CI's rendering
      teeth are the Linux desktop-GL + ES2 legs (plus real-Mac local runs).

## 1 — Decisions and owner actions (block publishing)

- [ ] **Central namespace** *(owner, portal)*: verify control of `github.com/dualuse` for
      `io.github.dualuse` at central.sonatype.com — prefix verification covers the
      `io.github.dualuse.glow` subgroup. Fallback: `io.github.holzschneider` (ripples through
      group, READMEs, and consumer recipes — decide before wiring POMs). (M3 / Phase 0)
- [ ] **Decide: publish `glam-record`?** New since the review. It is genuinely useful to
      consumers (test their own GL code by asserting call sequences, no context needed) and is
      contract-parity-checked like any provider. Recommendation: **publish** as an 8th artifact,
      framed "the test double".
- [ ] **`glow-old` heritage repo**: publish it and re-link HERITAGE.md, or leave the current
      de-linked "not published" wording. (S3 leftover; link 404s today.)
- [ ] **Android witness** *(owner, device)*: install the APK and tap through all seven scenes —
      upgrades M14's "cycles them all" from compiled to witnessed, and eyeballs the cross-scene
      depth-state fix on the platform that shares one context by design.

## 2 — Publishing machinery (M3, M6 / Phase 3)

- [ ] **`options.release = 11`** on every module (M6) — source/target alone lets a post-11 API
      slip through when building on JDK 21/24; one `tasks.withType<JavaCompile>` line in the
      root build covers all java modules (AGP modules: `compileOptions` already set).
- [ ] **`maven-publish` + full POM metadata** (name, description, url, MIT `<licenses>`,
      `<developers>`, `<scm>`) for the publishable set:
      `glam-constants`, `glam-api`, `glam-record`(?), `glam-opengl-lwjgl`, `glam-opengles-lwjgl`,
      `glam-opengles-android`, `glow-core`, `glow-scenes`.
      Internal, never published: glow-demo, glow-verify, glow-verify-es, glow-app.
- [ ] **glam-opengles-android**: AGP `publishing { singleVariant("release") { withSourcesJar();
      withJavadocJar() } }` — without it there is no publishable AAR component.
- [ ] **Sources + javadoc jars** for the java modules (`withSourcesJar()`/`withJavadocJar()` —
      javadoc is already warning-clean; archives already reproducible per S5).
- [ ] **POM scope audit**: glow-core's `compileOnlyApi(glam-api)` must surface as `provided`
      scope in the *POM* (Gradle module metadata is right by construction; pure-Maven consumers
      read the POM). Inspect the generated POM before anything ships — this is the load-bearing
      line of the whole two-line consumer recipe. Also confirm glow-core's POM references
      glam-constants (`compile`) and that every referenced module is itself in the publishable set.
- [ ] **GPG signing** (`signing` plugin, in-memory key via env vars so CI can sign).
- [ ] **Central Portal upload path**: Sonatype's Portal has no official Gradle plugin — pick one
      of: `com.gradleup.nmcp` (lightweight, Portal-native; recommended), JReleaser, or manual
      bundle upload. Wire it for all publishable modules.
- [ ] **MILESTONE — `publishToMavenLocal` + clean-machine consumer smoke**: the two-line recipe
      (`implementation("io.github.dualuse.glow:glow-core")` + `runtimeOnly(provider)`) against
      `mavenLocal()` on a machine (or stripped env) **without an Android SDK** — this doubles as
      the M13 consumption test, and once Central is live, `includeBuild` stops being the primary
      recipe anyway (then just document the SDK caveat).

## 3 — Release automation + CI hardening (M4 / Phase 4)

- [ ] **Tag-triggered publish workflow**: `v*` tag → full build + both verifications → sign →
      upload to the Central Portal. Version already derives from the tag (git-describe, M2 ✅).
- [ ] **ci.yml hardening** (all still missing): `timeout-minutes` (a wedged GLFW loop burns 6h),
      `concurrency` with cancel-in-progress, a `permissions: contents: read` block,
      `workflow_dispatch`, pin the xvfb screen (`-screen 0 1280x1024x24`), upload verifier output
      as a failure artifact, status badge in the README.
- [ ] **Dependabot** (`gradle` + `github-actions` ecosystems) — the catalog now lives at the
      standard `gradle/libs.versions.toml`, so it will actually be found.
- [ ] *(deliberate deferral, fine to skip for v0.1.0)*: Windows CI leg.

## 4 — Review leftovers (non-blocking, pre- or post-release)

- [ ] **S6 — assorted code smells**, the one review section never worked. Verify each first —
      several are stale after the vertex-API rewrite (VertexData `toString` was rebuilt, the
      pre-set `mode` no longer exists, `UNSIGNED_INT` decode fixed). Likely still live:
      ValueLiterals aliased-token nondeterminism + `get(Object)` CCE; bare
      `ArrayIndexOutOfBoundsException` at the 33rd attribute; `attrib*ubv` silently truncating
      non-divisible arrays; GLVertexArray draw-before-configuration drawing 0 silently;
      `FlowControl.Gate` int/double truncation and `min`/`max` field-name shadowing; Android
      provider `(int) offset` casts → `Math.toIntExact`; StorageType missing `R8`/`RG8`/
      `RGBA8UI`/`SRGB8_ALPHA8`; TextureDataRGBA javadoc lacking the int-ARGB byte-order warning;
      SwtDemo window-unit viewport (Retina); SwingDemo's unthrottled `invokeLater` self-repost;
      `glGetString(GL_EXTENSIONS)` desktop-core divergence undocumented.
- [ ] **README pre-flight**: replace the "not yet on Maven Central / includeBuild" consumption
      section with the real coordinates once live (keep includeBuild as the contributor path).

## 5 — Release-day runbook

1. Everything green on CI (both OS legs, both verifiers, APK) at the release commit.
2. `git tag -a v0.1.0 -m "glow 0.1.0 — first public release"` && push the tag
   (version becomes `0.1.0` by git-describe; `./gradlew printVersion` to confirm).
3. Publish workflow runs (or `./gradlew publish…` manually the first time — a manual first
   release with the automated path proven by v0.1.1 is a legitimate choice).
4. Verify on central.sonatype.com, wait for sync, then run the consumer smoke against the real
   coordinates on a clean machine.
5. GitHub release notes (the review's "What is genuinely solid" section is a good skeleton);
   update release-review.md and plan.md statuses; README badge + coordinates.
