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

- [ ] **Central namespace** *(owner, portal — THE remaining publish blocker)*: sign in at
      central.sonatype.com, add namespace `io.github.dualuse`, complete the GitHub verification
      (a temporary public repo named after the given key under the `dualuse` org — say the word
      and the repo creation/deletion can be done for you via the box's `gh`). Then generate a
      **user token** (Account → Generate User Token) → `CENTRAL_PORTAL_USERNAME`/`_PASSWORD` env
      vars for `./gradlew publishAggregationToCentralPortal`. Also needed at release time: an
      ASCII-armored **GPG key** in `GLOW_SIGNING_KEY`/`GLOW_SIGNING_PASSWORD` (signing is wired,
      dormant until the env vars exist).
- [x] **`glam-record`: published** as the 8th artifact ("the test double") — 2026-07-14.
- [x] **`glow-old`: public and re-linked** (2026-07-14). Plot twist: `Holzschneider/glow-old`
      already existed as a *private* repo (hence the 404) and is verifiably the 2018–2019
      `de.dualuse.glow` production library (~7,300 LOC). Flipped to public; HERITAGE.md links it
      again.
- [ ] **Android witness** *(owner, device)*: install the APK and tap through all seven scenes —
      upgrades M14's "cycles them all" from compiled to witnessed, and eyeballs the cross-scene
      depth-state fix on the platform that shares one context by design.

## 2 — Publishing machinery (M3, M6 / Phase 3) — **done 2026-07-14**

- [x] **`options.release = 11`** on every module (M6) — source/target alone lets a post-11 API
      slip through when building on JDK 21/24; one `tasks.withType<JavaCompile>` line in the
      root build covers all java modules (AGP modules: `compileOptions` already set).
- [x] **`maven-publish` + full POM metadata** (name, description, url, MIT `<licenses>`,
      `<developers>`, `<scm>`) for the publishable set:
      `glam-constants`, `glam-api`, `glam-record`, `glam-opengl-lwjgl`, `glam-opengles-lwjgl`,
      `glam-opengles-android`, `glow-core`, `glow-scenes`.
      Internal, never published: glow-demo, glow-verify, glow-verify-es, glow-app.
- [x] **glam-opengles-android**: AGP `publishing { singleVariant("release") { withSourcesJar();
      withJavadocJar() } }` — without it there is no publishable AAR component.
- [x] **Sources + javadoc jars** for the java modules (`withSourcesJar()`/`withJavadocJar()` —
      javadoc is already warning-clean; archives already reproducible per S5).
- [x] **POM scope audit — and it caught the hazard it existed for**: Gradle publishes
      `compileOnlyApi(glam-api)` into the POM with **`compile` scope**, which for Maven readers
      means the throwing contract lands on consumer *runtime* classpaths — the provider-shadowing
      hazard. `pom.withXml` now rewrites that entry to `provided` (with a hard `require` that
      exactly one exists); verified in the generated POM, plus glam-constants `compile` ✓,
      scenes → glow-core `compile` ✓, AAR POM ✓.
- [x] **GPG signing wired** (in-memory key from `GLOW_SIGNING_KEY`/`GLOW_SIGNING_PASSWORD`; dormant without them, so local publishes stay unsigned — the key itself is a §1 owner item).
- [x] **Central Portal upload path: `com.gradleup.nmcp` v1.6.1** (aggregation plugin at the
      root; `./gradlew publishAggregationToCentralPortal`, credentials from
      `CENTRAL_PORTAL_USERNAME`/`_PASSWORD`, `USER_MANAGED` publishing — review in the portal UI
      before release).
- [x] **MILESTONE reached (2026-07-14)**: all 8 modules publish to mavenLocal (jar + sources +
      javadoc + POM + module metadata; AAR for Android), and a fresh consumer project using the
      exact two-line recipe **compiles raw `gl*` calls and runs**, with `Glam.active()` resolving
      to the provider jar from the local repo and glam-api verified absent from the runtime
      classpath. The consumer build touches no Android tooling — SDK-free by construction; the
      `includeBuild` SDK caveat is now documented in the README (closes M13's consumption half).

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
