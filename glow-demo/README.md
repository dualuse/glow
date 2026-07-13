# glow-demo — desktop shells: *where* to draw

The counterpart to [`glow-scenes`](../glow-scenes/README.md): thin platform shells that put a
window, a GL context, and a render loop around a scene — GLFW, Swing (`AWTGLCanvas`), and SWT
(`GLCanvas`), all over [`glam-opengl-lwjgl`](../glam-opengl-lwjgl/README.md). Nothing here is
part of the Glow library (Glow wraps GL objects, never windowing); each shell is a worked example
of the integration pattern for its toolkit. Overview and scene descriptions: the
[root README](../README.md#demos--scenes).

## Platforms

The build picks the platform pieces automatically: LWJGL natives and the SWT artifact for
**macOS** (x86_64/arm64), **Linux** (x86_64/arm64 — X11; SWT's `GLCanvas` is GLX-based, so pure
Wayland sessions need XWayland), and **Windows** (x86_64/arm64). macOS additionally gets
`-XstartOnFirstThread` on the GLFW/SWT tasks (AWT/Swing must not have it) — already handled per
task. On an unrecognized platform the build still works and only the run tasks are off the table
(a warning says so at configuration time). Developed and routinely exercised on macOS; the other
platforms are standard LWJGL/SWT territory but less traveled here.

## GlfwHarness

[`GlfwHarness`](src/main/java/io/github/dualuse/glow/demo/GlfwHarness.java) is the reusable
window-and-loop for the six GLFW demos: `window(title, w, h, glVersion, coreProfile, frame)`
creates the context — default hints for `glVersion < 3` (a legacy **2.1 compatibility** context
on macOS), otherwise the requested version with **core + forward-compatible** hints as macOS
requires — enables vsync, and loops until ESC or window-close, handing each frame the current
*framebuffer* size and elapsed seconds. If the system property `glow.demo.frames` is an integer,
the window closes itself after that many frames — the hook automated runs use.

## The run tasks

One Gradle task per demo, defined in [build.gradle.kts](build.gradle.kts); run from the repo root:

| Task | Scene | Shell / context |
|---|---|---|
| `:glow-demo:runHelloTriangle` | `SpinningTriangle` | GLFW, GL 2.1 |
| `:glow-demo:runImmediate` | `ImmediateTriangle` | GLFW, GL 2.1 |
| `:glow-demo:runDynamicColors` | `DynamicColors` | GLFW, GL 2.1 |
| `:glow-demo:runVertexArray` | `VertexArrayTriangle` | GLFW, **GL 3.2 core** |
| `:glow-demo:runIndexedMesh` | `IndexedCube` | GLFW, GL 2.1 |
| `:glow-demo:runTexture` | `CheckerboardTexture` | GLFW, GL 2.1 |
| `:glow-demo:runStreamingTexture` | `StreamingGradient` | GLFW, GL 2.1 |
| `:glow-demo:runFramebuffer` | `RenderToTexture` | GLFW, GL 2.1 |
| `:glow-demo:runSwing` | `SpinningTriangle` | Swing `AWTGLCanvas` (lwjgl3-awt) |
| `:glow-demo:runSwt` | `SpinningTriangle` | SWT `GLCanvas` |

Each shell class is deliberately near-empty — the interesting code is the scene it names in
[`glow-scenes`](../glow-scenes/README.md). `runSwing` and `runSwt` draw the very class the
Android [`glow-app`](../glow-app/README.md) draws.

## Platform notes (macOS, mostly)

* **`-XstartOnFirstThread`** — GLFW and SWT must own the process main thread on macOS; AWT/Swing
  must **not** get it. The run tasks handle this automatically: every task except `runSwing` adds
  the flag on macOS, `runSwing` never does. If you launch a main class by hand, the same rules
  apply to you.
* **Swing** renders through [lwjgl3-awt](https://github.com/LWJGLX/lwjgl3-awt)'s `AWTGLCanvas`,
  re-posting `canvas.render()` on the event dispatch thread
  ([`SwingDemo`](src/main/java/io/github/dualuse/glow/demo/SwingDemo.java)).
* **SWT** calls `canvas.setRedraw(false)` right after creating the `GLCanvas`
  ([`SwtDemo`](src/main/java/io/github/dualuse/glow/demo/SwtDemo.java)) — on macOS, Cocoa's
  `drawRect` NPEs on the layer-backed `NSOpenGLView`, so all drawing must stay on the GL side.

## Scripted runs: `-Pframes=N`

Every task forwards `-Pframes=N` to the demo JVM as `-Dglow.demo.frames=N`, and all three shell
kinds honor it by closing after N frames:

```
./gradlew :glow-demo:runHelloTriangle -Pframes=120
```

That turns any demo into a terminating smoke test — open a real window, render 120 real frames,
exit — without touching the code. (Pixel-level correctness has its own module:
[`glow-verify`](../glow-verify/README.md).)
