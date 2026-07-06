# Glow — GL Object Wrappers

> A thin, honest, object-oriented skin over OpenGL for developers who **think in OpenGL**
> and have no intention of stopping.

If [`java.awt.Graphics2D`](https://docs.oracle.com/javase/8/docs/api/java/awt/Graphics2D.html) is
the vector-graphics API a Java developer reaches for *by reflex*, Glow wants to be that for
OpenGL: comfortable, inline, unsurprising. It is **not** a rendering engine, a scene graph, or a
"modern graphics abstraction" — it is a small set of object wrappers around the GL objects you
already know, plus exactly the boilerplate-killers that make hand-written GL pleasant.

**What makes Glow different:**

* **Your GL knowledge transfers 1:1.** Methods keep their OpenGL names (`texImage2D`,
  `useProgram`, `bindFramebuffer`), binds *leave things bound* like `glBind*` does, and raw GL
  calls mix in freely — Glow never assumes it owns the state machine.
* **No hidden magic — provably.** No reflection, no annotations, no state save/restore behind
  your back, no automatic recompiles. GL is touched at exactly one kind of moment: an explicit
  bind/use/draw. This isn't a slogan; it's [a test](glow-core/src/test/java/io/github/dualuse/glow/DeferralContractTest.java).
* **Describe now, render later.** Objects are fully describable *before any GL context exists* —
  configuration is recorded and replayed on first bind. No init-ordering ceremony.
* **The boilerplate is gone, not abstracted.** Interleaved vertex layouts are *inferred from your
  writes*. Index types are chosen automatically. Big textures stream in under a byte budget
  without stalling a frame.
* **One codebase — desktop GL, GLES, Android.** The same static-call surface compiles against a
  contract and runs against whichever backend is on the classpath. Zero dispatch cost, zero
  `#ifdef`s.

---

## Sixty seconds of Glow

```java
import io.github.dualuse.glow.*;
import static io.github.dualuse.glow.GLMethods.*;    // glClear, glViewport, ...
import static io.github.dualuse.glow.GLConstants.*;  // GL_TRIANGLES, GL_VERTEX_SHADER, ...

// --- describe once — no GL context needed yet ---
GLProgram program = new GLProgram(
    new GLShader(GL_VERTEX_SHADER,
        "uniform float angle;" +
        "attribute vec2 position;" +
        "attribute vec3 color;" +
        "varying   vec3 v_color;" +
        "void main() {" +
        "  v_color = color;" +
        "  float c = cos(angle), s = sin(angle);" +
        "  gl_Position = vec4(mat2(c, s, -s, c) * position, 0.0, 1.0);" +
        "}"),
    new GLShader(GL_FRAGMENT_SHADER,
        "varying vec3 v_color;" +
        "void main() { gl_FragColor = vec4(v_color, 1.0); }")
);

GLUniform angle   = program.getUniform("angle");     // handles; locations resolve on first use
GLAttrib position = program.getAttrib("position");
GLAttrib color    = program.getAttrib("color");

VertexData triangle = new VertexData(GL_TRIANGLES)   // layout inferred from the writes
    .attrib2f(position, -0.6, -0.5).attrib3f(color, 1, 0, 0)
    .attrib2f(position,  0.6, -0.5).attrib3f(color, 0, 1, 0)
    .attrib2f(position,  0.0,  0.7).attrib3f(color, 0, 0, 1);

// --- per frame, on the GL thread ---
glClear(GL_COLOR_BUFFER_BIT);
program.useProgram();               // lazily compiles, links, resolves the handles
angle.uniform1f((float) seconds);
triangle.drawArrays();              // enables pointers, glDrawArrays, disables — done
```

Every call above is recognizable GL — just without the buffer arithmetic, the location
bookkeeping, and the "did I compile that shader yet?" dance. This exact scene is
[`SpinningTriangle`](glow-scenes/src/main/java/io/github/dualuse/glow/scenes/SpinningTriangle.java),
runnable with `./gradlew :glow-demo:runHelloTriangle`.

## The same ideas, a few steps up

**A texture, described declaratively.** Configuration calls are *recorded*, not executed — they
run when the texture is first bound, in order:

```java
GLTexture checkerboard = new GLTexture()
    .texParameter(GL_TEXTURE_MIN_FILTER, GL_LINEAR)   // recorded...
    .texParameter(GL_TEXTURE_MAG_FILTER, GL_LINEAR)   // recorded...
    .texImage2D(0, StorageType.RGBA8,                 // recorded...
        new TextureDataRGBA(size, size, pixels, 0, size));

// later, in the render loop:
checkerboard.bindTexture(GLTexture.Target.TEXTURE_2D); // binds, then applies all of the above
```

**A 16 MB texture that doesn't stall your frame.** Give it a byte budget and each bind uploads
only what the budget allows, automatically rescheduling the rest:

```java
GLTexture huge = new GLTexture()
    .setFlow(new FlowControl.Bandwidth(2 * 1024 * 1024))   // 2 MB/s — opt-in, visible
    .texImage2D(0, StorageType.RGBA8, sixteenMegabytesOfPixels);
// every bindTexture() moves one slice; the image sweeps in while you keep rendering
```

**Indexed faces without index bookkeeping.** `quad()` expands to triangles; the index type
(`GL_UNSIGNED_SHORT` vs `GL_UNSIGNED_INT`) picks itself from the largest index:

```java
ElementData faces = new ElementData()
    .quad(0, 2, 3, 1).quad(4, 5, 7, 6)     // six cube faces...
    .quad(0, 4, 6, 2).quad(1, 3, 7, 5)
    .quad(0, 1, 5, 4).quad(2, 6, 7, 3);

corners.drawElements(GL_TRIANGLES, faces);  // client-side, GL 2.x style
```

**The same recording, core-profile style.** A `VertexData` doubles as the source for real VBOs
and VAOs — no re-specification, the inferred layout carries over:

```java
GLBuffer      vbo = new GLBuffer().bufferData(triangle, GLBuffer.Usage.STATIC_DRAW);
GLVertexArray vao = new GLVertexArray(vbo, triangle);  // pointers captured from the layout

program.useProgram();            // locations must resolve before the VAO's first bind —
vao.drawArrays(GL_TRIANGLES);    // exactly the ordering raw GL demands; Glow won't reorder
```

**Render-to-texture, no surprises.** Attachments and the completeness check are recorded and run
on the FBO's first bind; returning to the window is plain GL because Glow doesn't hide it:

```java
GLFramebuffer fbo = new GLFramebuffer()
    .framebufferTexture2D(GLFramebuffer.Attachment.COLOR_ATTACHMENT0,
                          GLTexture.Target.TEXTURE_2D, color, 0)
    .requireComplete();                        // throws unless framebuffer-complete

fbo.bindFramebuffer(GLFramebuffer.Target.FRAMEBUFFER);
// ... draw into the texture ...
glBindFramebuffer(GL_FRAMEBUFFER, 0);          // back to the window — nothing hidden
```

Each of these is a runnable scene in [`glow-scenes`](glow-scenes/) with a windowed demo in
[`glow-demo`](glow-demo/) — see [Demos](#demos--scenes) below.

---

## Using Glow in your project

Glow is two dependencies: the wrapper library, and **one** GL provider for your platform.

| You are building | Depend on |
|---|---|
| a desktop app (LWJGL, OpenGL) | `glow-core` + `glam-opengl-lwjgl` |
| a desktop app (LWJGL, OpenGL ES) | `glow-core` + `glam-opengles-lwjgl` |
| an Android app | `glow-core` + `glam-opengles-android` |
| a platform-independent library of rendering code | `glow-core` only (compile against `glam-dummy`) |

Glow is not yet on Maven Central (see [plan.md](plan.md)); until then, consume it as a
[Gradle included build](https://docs.gradle.org/current/userguide/composite_builds.html):

```kotlin
// settings.gradle.kts of YOUR project
includeBuild("path/to/Glow")

// build.gradle.kts
dependencies {
    implementation("glow:glow-core")
    runtimeOnly("glow:glam-opengl-lwjgl")   // or your platform's provider
}
```

Three things Glow deliberately does **not** do for you (they belong to your platform layer):

1. **Windows and contexts.** Bring your own — GLFW, `AWTGLCanvas` (lwjgl3-awt), SWT `GLCanvas`,
   Android `GLSurfaceView`. The [`glow-demo`](glow-demo/) shells show a working pattern for each.
2. **The GL thread.** Construct Glow objects anywhere (they're context-free until first use), but
   bind/use/draw on the thread that owns the current context — the same rule as raw GL.
3. **Exotic GL.** The wrapped surface is the bread-and-butter ~GL 2.x/3.x set. For anything
   beyond it, call your platform binding directly, right next to Glow code — that's a supported
   style, not a workaround.

---

## The design — and why it looks like this

Glow is the latest of several attempts (see [Heritage](#heritage)) at the question: **how much
abstraction is exactly right for hand-written OpenGL?** Its ancestors reached for cleverness —
reflective GLSL binding, change-counter auto-recompiles, global uniform buses — and every one of
those features eventually made the library hard to trust. One commit in the production ancestor
says it best:

> `removed GLVertexAttribLabel, too much magic.`

Glow distills what survived into rules, and one mechanism.

### The rules

1. **Wrap the bread and butter, not all of OpenGL.** Idiomatic access to what you use in every
   program; raw GL for the exotic. Coverage is earned by need.
2. **Syntactic sugar, no hidden behaviour.** Nothing surprising happens implicitly; anything
   surprising (a `glGet`, a save/restore) is explicit, named, and opt-in.
3. **Bind means bind.** `bindTexture(...)` binds and *leaves bound*, exactly like `glBindTexture`.
   No polite restore. The state machine in your head remains correct.
4. **Intertwine gracefully with bare OpenGL.** Glow objects wrap GL names (`int`s); mixing raw
   calls between Glow calls is the intended style.
5. **Familiar vocabulary, minimum overhead.** GL method names, static calls that compile down to
   what you'd have written by hand — not a virtual pipeline.

### The mechanism: describe now, apply on bind

Every managed object extends [`GLObject`](glow-core/src/main/java/io/github/dualuse/glow/GLObject.java),
which owns two things: a lazily generated GL name, and a queue of recorded mutations.

```java
protected <T> T enqueue(IntConsumer next) {   // configuration methods record intent...
    updates = updates.andThen(next);
    return (T) this;                          // ...and chain
}
```

Configuration (`texParameter`, `bufferData`, `framebufferTexture2D`, ...) **records**; the public
`bind*()` methods bind and **replay** the queue against the bound target. That single idea buys
context-free construction, lazy allocation, and one well-defined moment where GL work happens —
and it is the entire trick. There are no change counters, no dirty flags, no introspection.
The streaming engine rides the same queue: an upload that exhausts its
[`FlowControl`](glow-core/src/main/java/io/github/dualuse/glow/data/FlowControl.java) budget
re-enqueues its own remainder.

### The classes at a glance

| GL concept | Glow class | The one thing to know |
|---|---|---|
| shader | [`GLShader`](glow-core/src/main/java/io/github/dualuse/glow/GLShader.java) | an immutable value: stage + source; compiled by the program |
| program | [`GLProgram`](glow-core/src/main/java/io/github/dualuse/glow/GLProgram.java) | `useProgram()` lazily compiles, links, and resolves handles |
| uniform | [`GLUniform`](glow-core/src/main/java/io/github/dualuse/glow/GLUniform.java) | a named handle; setters are raw `glUniform*`, unresolved = silent no-op |
| vertex attribute | [`GLAttrib`](glow-core/src/main/java/io/github/dualuse/glow/GLAttrib.java) | a named handle; feeds the recorders' layout |
| texture | [`GLTexture`](glow-core/src/main/java/io/github/dualuse/glow/GLTexture.java) | deferred params/uploads + opt-in `setFlow` streaming |
| framebuffer | [`GLFramebuffer`](glow-core/src/main/java/io/github/dualuse/glow/GLFramebuffer.java) | deferred attachments; attaching flushes the attachee's storage |
| renderbuffer | [`GLRenderbuffer`](glow-core/src/main/java/io/github/dualuse/glow/GLRenderbuffer.java) | deferred storage, incl. multisample |
| buffer object (VBO) | [`GLBuffer`](glow-core/src/main/java/io/github/dualuse/glow/GLBuffer.java) | deferred `bufferData` from raw bytes or recorders |
| vertex array object | [`GLVertexArray`](glow-core/src/main/java/io/github/dualuse/glow/GLVertexArray.java) | a true VAO; captures pointers from a recorded layout |
| — vertex recording | [`VertexData`](glow-core/src/main/java/io/github/dualuse/glow/VertexData.java) | fluent typed writes, **layout inferred**; draws client-side *or* feeds VBO/VAO |
| — index recording | [`ElementData`](glow-core/src/main/java/io/github/dualuse/glow/ElementData.java) | `face/quad/polygon` sugar, automatic index type |
| — data traits | [`data/`](glow-core/src/main/java/io/github/dualuse/glow/data/) | `TextureSource`, `VertexSource`, `ElementSource`, `FlowControl`, writer traits |
| — typed enums | [`model/`](glow-core/src/main/java/io/github/dualuse/glow/model/) | `StorageType`, `PixelType`, `ComponentType` — GL-named, raw value carried |

The full tour — lifecycle, threading, and how the pieces compose — is in
**[glow-core/README.md](glow-core/README.md)**.

---

## Project structure

Two prefixes, two layers — the wordplay *is* the architecture:

```
glam-*   →  "GL Abstract Model"  — the low-level GL binding, one module per backend
glow-*   →  "GL Object Wrappers" — the high-level, backend-agnostic layer
```

Every `glam-*` provider publishes the *same* class (`io.github.dualuse.glow.GLMethods`) with the
same 102 static methods; `glow-core` compiles against the throwing `glam-dummy` contract, and the
provider on your runtime classpath supplies the real calls. A build-time parity check
(`./gradlew checkGlamParity`) makes divergence a build failure instead of a runtime surprise.

| Module | Role | Details |
|---|---|---|
| [`glam-constants`](glam-constants/README.md) | the canonical `GLConstants`/`GLErrors` token values — defined exactly once | base project of every provider |
| [`glam-dummy`](glam-dummy/README.md) | **the contract**: the full `GLMethods` surface, throwing | what `glow-core` compiles against; the tripwire the tests use |
| [`glam-opengl-lwjgl`](glam-opengl-lwjgl/README.md) | desktop OpenGL provider (LWJGL 3) | 2.1 compat … core profiles; macOS quirks handled |
| [`glam-opengles-lwjgl`](glam-opengles-lwjgl/README.md) | OpenGL ES provider (LWJGL 3) | ES 2.0 base, ES 3.0 for VAOs/blit/texStorage |
| [`glam-opengles-android`](glam-opengles-android/README.md) | Android GLES provider | 1:1 delegation to `android.opengl.GLES20/30` |
| [`glow-core`](glow-core/README.md) | **the library** — everything in the table above | zero platform dependencies |
| [`glow-scenes`](glow-scenes/README.md) | renderable scenes: *what* to draw, zero platform code | drawn unchanged on desktop and Android |
| [`glow-demo`](glow-demo/README.md) | desktop shells: *where* to draw — GLFW, Swing, SWT | one `run*` Gradle task per demo |
| [`glow-app`](glow-app/README.md) | Android shell drawing `glow-scenes` on a `GLSurfaceView` | the glam swap, live |
| [`glow-verify`](glow-verify/README.md) | end-to-end pixel-probe rendering verification | real contexts, analytical expectations, CI |

---

## Verification

Glow's promises are tested, not asserted:

* **The deferral contract is a test.** The suite runs against `glam-dummy`, where every GL entry
  point throws — proving configuration performs no hidden GL work and GL is touched exactly at
  bind/use/draw ([`DeferralContractTest`](glow-core/src/test/java/io/github/dualuse/glow/DeferralContractTest.java)).
* **Backend parity is a build failure.** `checkGlamParity` diffs every provider's signatures
  against the contract.
* **Real pixels on real contexts.** [`glow-verify`](glow-verify/README.md) renders the core
  scenes on hidden GL 2.1 and 3.2-core contexts and probes pixels against analytically known
  colors — no golden files, self-diagnosing failures. CI runs it on macOS and Linux
  (xvfb/Mesa): [.github/workflows/ci.yml](.github/workflows/ci.yml).

## Demos & Scenes

The *what to draw* lives in [`glow-scenes`](glow-scenes/README.md); the demos are thin platform
shells. Run from the repo root (each opens a window; `-Pframes=120` auto-closes):

| Command | Scene | Shows |
|---|---|---|
| `./gradlew :glow-demo:runHelloTriangle` | `SpinningTriangle` | the README triangle — `GLProgram` + `VertexData`, GL 2.1 |
| `./gradlew :glow-demo:runVertexArray` | `VertexArrayTriangle` | the same triangle on a **3.2 core profile** via `GLBuffer` + `GLVertexArray` |
| `./gradlew :glow-demo:runIndexedMesh` | `IndexedCube` | a rotating cube from `ElementData.quad()` faces |
| `./gradlew :glow-demo:runTexture` | `CheckerboardTexture` | procedural checkerboard through `TextureDataRGBA` → `GLTexture` |
| `./gradlew :glow-demo:runStreamingTexture` | `StreamingGradient` | a 16 MB texture **streaming in over seconds** under a `FlowControl` budget |
| `./gradlew :glow-demo:runFramebuffer` | `RenderToTexture` | render-to-texture via `GLFramebuffer`, sampled onto a spinning quad |
| `./gradlew :glow-demo:runSwing` | `SpinningTriangle` | Glow inside a Swing `AWTGLCanvas` — the identical class runs in the Android app |
| `./gradlew :glow-demo:runSwt` | `SpinningTriangle` | Glow inside an SWT `GLCanvas` |

---

## Heritage

Glow stands on three earlier attempts, all by the same author, each of which reached real maturity
and then hit a design wall. Understanding them is understanding *why this one is shaped the way it
is*.

| Project | When | What it was | What it taught Glow |
|---|---|---|---|
| **[Glove](https://github.com/Holzschneider/Glove)** (`de.dualuse.glove`) | 2016 | *"openGL Object-oriented Visualization Environment"* — a solo experiment whose real core was incremental, bandwidth-throttled **texture streaming** (lock-free dirty rectangles, per-frame slab uploads); shaders/programs/VBOs present but skeletal; no FBO/VAO. | The deferred config-queue + lazy-allocation idiom (unbound object → `bind()` → bound object); the streaming engine; decoupling CPU-side pixel sources from GPU objects; thread-local scratch-buffer stacks. |
| **[dualuse/glow](https://github.com/dualuse/glow)** (`de.dualuse.glow`) | 2018–2019 | A public snapshot of the second-generation wrapper (with Stefan Mader, LGPL v3): the `send()`-queue refined, plus change-counter dirty-tracking, hot-reload shaders, a global uniform bus, introspection-driven uniform validation. Client-arrays only; a prototype, not shipped. | The `send`/`bind` naming; enum-as-`IntConsumer` texture parameters; the streaming `FlowControl`. And the first warning signs: the auto-wiring and change-counters that later proved too clever. |
| **[glow-old](https://github.com/Holzschneider/glow-old)** (`de.dualuse.glow`) | 2018–2019 | The **production library** behind TomTom's *MapCam* — the most mature ancestor: full VBO/VAO/FBO coverage, type-checked uniforms, GL-named enums, SWT/AWT/GLFW windowing, real CI/CD and a JUnit suite (~7,300 LOC). | Proof of what "done" looks like — **and the cautionary tale.** Reflective GLSL-variable binding was built, shipped, then torn out (`"removed GLVertexAttribLabel, too much magic"`). The web of change-counters that made it opaque is exactly what Glow refuses. |

The current project keeps the ideas from that history that are **transparent** — the deferred
queue, lazy allocation, fluent chaining, GL vocabulary, streaming uploads, and a thin static
backend — and drops the ones that were **opaque** — change-counters, name-based introspection,
reflective/annotation binding, global auto-wired state. On top, it adds the one genuinely new
structural idea none of the ancestors had: the **`glam`/`glow` split** that lets the same clean OO
layer sit on desktop GL, GLES, or Android at zero runtime cost.

## Status & roadmap

Glow covers its intended remit end to end and is verified from unit tests down to pixels on two
context profiles and two operating systems. See **[plan.md](plan.md)** for the current state, the
deliberately deferred features (opt-in type-checked uniforms, shader hot-reload, publishing), and
the permanent design guardrails.

## License

To be decided. (The `dualuse/glow` ancestor was LGPL v3.)