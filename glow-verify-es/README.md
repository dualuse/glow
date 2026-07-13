# glow-verify-es — the OpenGL ES 2.0 machine-check

[`EsRenderVerifier`](src/main/java/io/github/dualuse/glow/verify/es/EsRenderVerifier.java) renders
the **real, ES2-clean [glow-scenes](../glow-scenes/README.md) classes** — the exact set the
Android app cycles through — on a **real OpenGL ES 2.0 context** (GLFW over EGL) with
[`glam-opengles-lwjgl`](../glam-opengles-lwjgl/README.md) as the provider. It is the same
classpath swap the Android app performs, executable headless on Linux CI (Mesa/llvmpipe speaks
ES2; `xvfb-run ./gradlew :glow-verify-es:verifyRenderingEs`).

Why it exists (release review B13/M14): a strict ES2 driver rejects what lenient desktop GL
forgives — sized `glTexImage2D` internalformats, matrix `transpose=true`, missing fragment
precision qualifiers — and the result is silently black or uniform output. The differential
probes ("these two pixels must differ") fail on exactly that signature, so an ES2-portability
regression can no longer merge green. Every GL call goes through the glam contract, which also
exercises the ES-LWJGL provider end to end — previously never even compiled by CI.

macOS has no native ES contexts, so this module only *builds* there; the run task is
Linux-territory (or any machine with EGL + libGLESv2). One field note from the first execution
(Ubuntu 24.04, Mesa 25.2, hidden Xvfb display): on a box with NVIDIA drivers installed, glvnd
loads NVIDIA's EGL vendor library alongside Mesa even when llvmpipe serves the context, and
`libEGL_nvidia.so.0` segfaults at JVM shutdown — *after* all probes pass. Pin the vendor and the
run exits cleanly:

```sh
__EGL_VENDOR_LIBRARY_FILENAMES=/usr/share/glvnd/egl_vendor.d/50_mesa.json \
  xvfb-run -a ./gradlew :glow-verify-es:verifyRenderingEs
```

CI is unaffected (GitHub runners carry no NVIDIA libraries — Mesa is the only vendor). `VertexArrayTriangle` sits the pass out:
true VAOs are ES 3.0, and its home is glow-verify's core-profile pass.

Not published; verification tooling only.
