# glow-scenes — renderable scenes: *what* to draw

Everything about **what** to draw, nothing about **where**: each class here builds Glow objects
and renders one animated scene, with zero platform code. The module compiles against the
[GLAM contract](../glam-api/README.md) only — `compileOnly(glam-api)` plus `api(glow-core)`
in [build.gradle.kts](build.gradle.kts) — so the *identical* compiled classes draw in the desktop
shells of [`glow-demo`](../glow-demo/README.md) (over `glam-opengl-lwjgl`) and in the Android
[`glow-app`](../glow-app/README.md) (over `glam-opengles-android`). For the library these scenes
exercise, start at the [root README](../README.md).

## The `Scene` interface

[`Scene`](src/main/java/io/github/dualuse/glow/scenes/Scene.java) is one method:

```java
void render(int width, int height, double seconds);
```

Construction takes **no GL context** — thanks to Glow's deferred model, a scene's programs,
recordings, and textures are fully described in field initializers, and the first `render()` call
on the GL thread makes them real. That is why every shell can do
`new SpinningTriangle()` wherever convenient and only supply a context later.

## The six scenes

| Scene | Shows |
|---|---|
| [`SpinningTriangle`](src/main/java/io/github/dualuse/glow/scenes/SpinningTriangle.java) | the root-README example as living code — `GLProgram` + client-side `VertexData`; shared verbatim with the Android app and the Swing/SWT shells, like every ES2-clean scene here |
| [`ImmediateTriangle`](src/main/java/io/github/dualuse/glow/scenes/ImmediateTriangle.java) | the full glBegin/glEnd experience — `GLPrimitives` with the classic `vertex2f`/`color3f` vocabulary, respecified **every frame**; `end()` draws on the spot (rotation applied CPU-side) |
| [`DynamicColors`](src/main/java/io/github/dualuse/glow/scenes/DynamicColors.java) | mixed composition, GL 2.x model — static positions in a VBO + colors re-recorded per frame in client memory, drawn through one `GLVertexAttrib` |
| [`VertexArrayTriangle`](src/main/java/io/github/dualuse/glow/scenes/VertexArrayTriangle.java) | the same triangle, core-profile style: `GLBuffer` (VBO) + `GLVertexArray` (true VAO), GLSL 150 — needs a 3.2 core context |
| [`IndexedCube`](src/main/java/io/github/dualuse/glow/scenes/IndexedCube.java) | indexed drawing — eight recorded corners, six `ElementData.quad()` faces, a hand-written `uniformMatrix4fv` rotation |
| [`CheckerboardTexture`](src/main/java/io/github/dualuse/glow/scenes/CheckerboardTexture.java) | texturing — a procedural `int[]` through `TextureDataRGBA`, recorded onto a `GLTexture`, applied on the render loop's first bind |
| [`StreamingGradient`](src/main/java/io/github/dualuse/glow/scenes/StreamingGradient.java) | bandwidth-throttled streaming — 16 MB of pixels through a 2 MB/s `FlowControl.Bandwidth` budget, sweeping in over ~8 s without stalling a frame |
| [`RenderToTexture`](src/main/java/io/github/dualuse/glow/scenes/RenderToTexture.java) | render-to-texture — `SpinningTriangle` into a 512×512 `GLFramebuffer` texture, shown on a spinning quad; the return to the window is plain `glBindFramebuffer(GL_FRAMEBUFFER, 0)` |

## The ES2-safe GLSL rule

Scenes run on desktop GL *and* GL ES, so their shaders stick to the GLSL 100 / ES 2.0 common
subset, with one prelude in every fragment shader:

```glsl
#ifdef GL_ES
precision mediump float;
#endif
```

Desktop compilers don't define `GL_ES`, ES compilers require the precision qualifier — the same
source satisfies both. **`VertexArrayTriangle` is the deliberate exception**: GLSL 150 with
`in`/`out`, because its whole point is the desktop core-profile path; its Javadoc says so, and its
demo supplies the 3.2 core context.

## Adding a scene

1. Implement `Scene`; describe everything in field initializers (context-free), render in
   `render(width, height, seconds)`.
2. Import only GLAM and `glow-core` — `io.github.dualuse.glow.*` plus the static
   `GLMethods.*`/`GLConstants.*`. No LWJGL, no Android, no windowing: if a platform class appears
   in a scene, it belongs in a shell instead.
3. Keep the shaders ES2-safe with the prelude above — or document the exception and the context
   it needs, as `VertexArrayTriangle` does.
4. Wire a windowed shell and run task in [`glow-demo`](../glow-demo/README.md), and consider an
   analytical pixel probe in [`glow-verify`](../glow-verify/README.md) so the scene's correctness
   is checked on real contexts, per commit.
