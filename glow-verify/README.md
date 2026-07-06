# glow-verify — end-to-end rendering verification

Where the rest of the test story proves Glow's *promises* (the deferral contract, backend
parity — see the [root README](../README.md#verification)), this module proves the *pixels*:
[`RenderVerifier`](src/main/java/io/github/dualuse/glow/verify/RenderVerifier.java) creates real
GL contexts, renders Glow scenes through the real pipeline over
[`glam-opengl-lwjgl`](../glam-opengl-lwjgl/README.md), reads pixels back, and checks them against
analytically known values. Exit code = number of failed probes.

## The philosophy: analytical probes, no golden images

Every expectation is **computable from the scene definition** — a `gl_FragColor` of
`vec4(1.0, 0.5, 0.0, 1.0)` must read back as (255, 128, 0) at the triangle's center, and as the
clear color outside it. Probes allow a small tolerance (±8 per channel), so the suite is robust
across drivers — Apple GL and Mesa/llvmpipe disagree on rounding, never on *orange*. There are no
golden image files to bless, regenerate, or misdiagnose: a failure names a probe, its expected
and actual color, and therefore its cause.

## How it runs

`./gradlew :glow-verify:verifyRendering` — a `JavaExec` task
([build.gradle.kts](build.gradle.kts)) running a plain `main()`, **deliberately not JUnit**:
macOS demands GLFW on the process main thread, so the task adds `-XstartOnFirstThread` on Macs —
a JVM flag no test runner's worker threads can satisfy. The verifier creates **hidden GLFW
windows** (`GLFW_VISIBLE` off): a GL 2.1 compatibility context for the ES2-level scenes and a 3.2
core context for the VBO/VAO path. The texture-sampling scenes render **like a live app** — an
idempotent frame presented several times with real buffer swaps and event pumping — because
surface setup on Cocoa/X11 can hinge on exactly that; the simpler scenes render once and
`glFinish()`. Two details are load-bearing:

* **Probe coordinates and viewports are framebuffer pixels, not window units** — on Retina
  displays the two differ by 2×, and the verifier scales accordingly.
* **One in-process retry**: if the first pass fails, the whole suite runs once more. A
  deterministic bug fails both passes; a genuine environmental transient (CI churn, display
  reconfiguration mid-run) passes the second.

## The scenes — and the sampler ladder

On 2.1: a clear-color baseline, a flat triangle (`GLProgram` + client-side `VertexData`), an
indexed quad (`ElementData.quad`), render-to-texture (`GLFramebuffer`, cleared red, sampled to the
screen), a flat texture upload (`GLTexture` + `TextureDataRGBA`), and the **sampler ladder**. On
3.2 core: the same flat triangle through `GLBuffer` + `GLVertexArray`.

The ladder is a bisection from a flat-colored quad to a fully textured one, adding **one
ingredient per rung** — varying, sampler declared, `uniform1i` set, texture bound, texture
sampled. When everything works it is redundant with the other scenes; when textured draws break,
the first failing rung names the exact ingredient in the log, turning the report into its own
diagnosis. It earned its keep immediately: rung A failing *alongside* the texture scenes
exonerated texturing and unmasked the real culprit — a viewport set in window units instead of
Retina framebuffer pixels.

## CI

[ci.yml](../.github/workflows/ci.yml) runs the verifier on every push and pull request: on Linux
under `xvfb-run` with Mesa/llvmpipe (a headless X server, software GL — still the real GLFW/GL
pipeline), and on macOS directly against the Apple GL driver. Because the exit code is the failed
probe count, CI fails loudly and the log carries the per-probe report. Windowed, human-watchable
versions of these scenes live in [`glow-demo`](../glow-demo/README.md); the scene definitions the
probes mirror are described in [`glow-scenes`](../glow-scenes/README.md).
