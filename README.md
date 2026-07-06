# Glow — GL Object Wrappers

> A thin, honest, object-oriented skin over OpenGL for developers who **think in OpenGL**
> and have no intention of stopping.

Glow is not a rendering engine, a scene graph, or a "modern graphics abstraction." It is a
small set of **object wrappers** around the OpenGL objects you already know — shaders,
programs, uniforms, attributes, textures, framebuffers, renderbuffers, vertex data — designed
so that a seasoned OpenGL programmer can read the code, recognise every call, and start typing
without learning a new mental model.

If [`java.awt.Graphics2D`](https://docs.oracle.com/javase/8/docs/api/java/awt/Graphics2D.html)
is the vector-graphics API a Java developer reaches for *by reflex*, Glow wants to be that for
OpenGL: comfortable, inline, unsurprising.

---

## Philosophy

Glow is the latest in a long line of attempts (see [Heritage](#heritage)) to answer one
question: **how much abstraction is exactly the right amount for a hand-written OpenGL codebase?**

Every previous attempt eventually reached for cleverness — reflection that bound GLSL variables
to Java fields, change-counters that recompiled shaders "automatically," global uniform buses
that wired themselves into any program by name, introspection that resolved everything for you.
All of it *worked*. All of it also became the ceiling: the point past which the library was hard
to reason about, hard to extend, and hard to trust. One commit in the production ancestor says
it best:

> `removed GLVertexAttribLabel, too much magic.`

That line is the seed of this project. Glow is the deliberate distillation of a decade of
hard-won lessons into a set of rules:

### 1. Wrap the bread and butter, not all of OpenGL
The goal is **not** to capture, wrap, and expose the entire OpenGL surface. It is to give
idiomatic, object-shaped access to the handful of concepts you use in every single program —
roughly the GL 2.x VBO / GL 3.x VAO era of "just draw something." Anything exotic, you reach for
raw GL. That's a feature, not a gap.

### 2. Syntactic sugar, no hidden magic
Glow adds **fluency**, not **behaviour**. There is no reflection, no annotation processing, no
code generation, no automatic global state you didn't ask for. When something surprising *would*
have to happen — such as saving and restoring a binding to sneak an update in behind your back —
Glow makes it **explicit and opt-in**, never the silent default. You should never be surprised by
a `glGet*`, a state save/restore, or a recompile you didn't request.

### 3. Bind semantics are OpenGL's semantics
`object.bind(target)` binds the object to the target and **leaves it bound** — exactly like
`glBind*`. It does not politely restore what was there before. If you want the save-and-restore
dance, there is an explicit variant for it, and you can see it in the code. The default matches
the machine you already have in your head.

### 4. Intertwine gracefully with bare OpenGL
Glow objects are just wrappers around GL names (`int`s). You can drop down to raw
`glClear`, `glViewport`, `glDrawArrays`, or even `glBegin`/`glEnd` at any point, mix them freely
with Glow objects, and nothing breaks — because Glow never assumed it owned the state machine.
Every example below mixes Glow with raw GL on purpose.

### 5. Familiar vocabulary, minimum overhead
Methods keep their OpenGL names (`texParameter`, `texImage2D`, `useProgram`, `bindFramebuffer`).
The wrappers compile down to the same GL calls you would have written by hand — the abstraction is
static and near-zero-cost, not a virtual pipeline. Glow is a **home for inline graphics coding**,
not a performance-first re-imagining of the GPU.

The one thing Glow *does* add on top of thin wrapping is the piece that its production ancestor
proved genuinely worth having: **bandwidth-throttled, resumable texture streaming** (see
[`GLTexture`](glow-core/src/main/java/io/github/dualuse/glow/GLTexture.java) and
[`FlowControl`](glow-core/src/main/java/io/github/dualuse/glow/data/FlowControl.java)). Even that
is transparent: it schedules its remaining work back onto the same deferred queue every other
update uses.

---

## The Design Idea

Two ideas carry the whole library.

### A. The `glam` / `glow` split — model vs. wrappers

The project is split into two conceptual layers, made visible by the module prefix:

```
glam-*   →  "GL Abstract Model" — the low-level, backend-specific GL binding
glow-*   →  "GL Object Wrappers" — the high-level, backend-agnostic OO layer
```

* **`glam-*`** modules each publish the *same* class surface —
  `io.github.dualuse.glow.GLMethods`, `GLConstants`, `GLErrors` — but backed by a different GL
  provider: desktop OpenGL via LWJGL, OpenGL ES via LWJGL, OpenGL ES via Android, and a `dummy`
  reference that just throws. It is a **compile-time-swappable static facade**: plain
  `static` methods, resolved on the classpath, with no interface dispatch and no per-call cost.
* **`glow-core`** compiles against `glam-dummy` as a `compileOnly` dependency — it depends on the
  *contract*, never on a concrete backend. At runtime you put exactly one real `glam-*` provider
  on the classpath and the identical calls light up.

The result: one clean OO layer that runs on desktop GL, GLES, or Android **without a single
`#ifdef`, wrapper interface, or runtime branch.** The `glam-` prefix exists purely to visually
fence the low-level bindings off from the high-level `glow` code — the wordplay *is* the
architecture.

### B. The deferred update queue — describe now, apply on bind

Every managed GL object extends
[`GLObject`](glow-core/src/main/java/io/github/dualuse/glow/GLObject.java), whose core is a queue
of pending mutations:

```java
private IntConsumer updates = NOP;

protected <T> T enqueue(IntConsumer next) {   // record intent, return this for chaining
    updates = updates.andThen(next);
    return (T) this;
}
```

Configuration calls (`texParameter`, `texImage2D`, `framebufferTexture2D`, …) do **not** touch
OpenGL. They *record* a lambda that takes the bind **target** and is replayed later, when the
object is bound and `flush()`ed. This buys three things — none of them magic:

1. **Context-free construction.** You can describe a whole texture or framebuffer before any GL
   context exists; the GL calls happen the first time you bind it.
2. **Lazy allocation.** The GL name (`glGen*`) is created on first use (`get()`), not at
   construction.
3. **A single, well-defined moment where GL work happens** — the bind/flush — so there is no
   spooky action at a distance.

This is the honest core of every Glow object. It is the same idea, stripped of the change-counters
and introspection that made earlier generations opaque.

---

## Show me the code

> These snippets are written against the current API, entirely through the GLAM surface
> (`import static io.github.dualuse.glow.GLMethods.*` / `GLConstants.*`) — the same code runs on
> desktop GL, GLES, and Android unchanged. Everything stays plain static GL calls underneath, so
> raw platform bindings (`org.lwjgl.opengl.*`, `android.opengl.*`) mix in freely whenever you need
> something beyond the bread-and-butter contract.

### A hello-triangle

```java
import io.github.dualuse.glow.*;
import static io.github.dualuse.glow.GLMethods.*;    // the GLAM contract: glClear, GL_TRIANGLES, ...
import static io.github.dualuse.glow.GLConstants.*;

// --- build once (no GL context required until first use) ---
GLProgram program = new GLProgram(
    new GLShader(GL_VERTEX_SHADER,
        "attribute vec2 position;" +
        "attribute vec3 color;" +
        "varying   vec3 v_color;" +
        "void main() {" +
        "  v_color     = color;" +
        "  gl_Position = vec4(position, 0.0, 1.0);" +
        "}"),
    new GLShader(GL_FRAGMENT_SHADER,
        "varying vec3 v_color;" +
        "void main() { gl_FragColor = vec4(v_color, 1.0); }")
);

GLAttrib position = program.getAttrib("position");   // handle; location resolves on first use
GLAttrib color    = program.getAttrib("color");

VertexData triangle = new VertexData(GL_TRIANGLES)
    .attrib2f(position, -0.6, -0.6).attrib3f(color, 1, 0, 0)
    .attrib2f(position,  0.6, -0.6).attrib3f(color, 0, 1, 0)
    .attrib2f(position,  0.0,  0.6).attrib3f(color, 0, 0, 1);

// --- per frame (on the GL thread) ---
glClear(GL_COLOR_BUFFER_BIT);
program.useProgram();                    // lazily compiles, links, resolves attrib locations
triangle.drawArrays();                   // enables pointers, glDrawArrays, disables — then done
```

Note the shape: **build declaratively, draw imperatively.** `VertexData` records interleaved
attribute data into one growing native buffer and **infers stride/offset/type from the calls
themselves** — the immediate-mode feel an old-school GL programmer expects, minus the boilerplate.

### The same triangle, core-profile style (VBO + VAO)

When you need GL 3.x core, the *same recording* uploads into a `GLBuffer` and wires a real vertex
array object — no re-specification, the inferred layout carries over:

```java
GLBuffer      vbo = new GLBuffer().bufferData(triangle, GLBuffer.Usage.STATIC_DRAW);
GLVertexArray vao = new GLVertexArray(vbo, triangle);   // captures pointers from the layout

// per frame:
program.useProgram();                    // (locations must be resolved before the VAO's first bind
vao.drawArrays(GL_TRIANGLES);            //  — exactly the ordering raw GL demands; Glow won't reorder)
```

### Indexed faces

```java
ElementData faces = new ElementData()
    .quad(0, 1, 2, 3)                    // -> 0,1,2  0,2,3
    .polygon(4, 5, 6, 7, 8);             // convex rim -> triangle fan, flattened

vertices.drawElements(GL_TRIANGLES, faces);              // client memory, GL 2.x style
// — or, core-profile: upload and capture into the VAO
GLBuffer ebo = new GLBuffer().bufferData(faces, GLBuffer.Usage.STATIC_DRAW);
vao.elementArrayBuffer(ebo, faces).drawElements(GL_TRIANGLES);
```

The index type (`GL_UNSIGNED_SHORT` vs `GL_UNSIGNED_INT`) is chosen automatically from the largest
recorded index — the one bookkeeping detail nobody enjoys.

### A uniform

```java
GLUniform mvp = program.getUniform("modelViewProjection");
// ...
program.useProgram();
mvp.uniformMatrix4fv(1, false, matrix16);   // plain glUniformMatrix4fv, nothing hidden
```

### A texture (with deferred configuration)

```java
import io.github.dualuse.glow.GLTexture;
import io.github.dualuse.glow.GLTexture.Target;
import io.github.dualuse.glow.model.StorageType;
import static io.github.dualuse.glow.GLConstants.*;   // GL_TEXTURE_MIN_FILTER, GL_LINEAR, ...

TextureSource pixels = /* e.g. a TextureDataRGBA, a decoded image, a stream */;

GLTexture texture = new GLTexture()
    .texParameter(GL_TEXTURE_MIN_FILTER, GL_LINEAR)   // recorded, not executed
    .texParameter(GL_TEXTURE_MAG_FILTER, GL_LINEAR)
    .texImage2D(0, StorageType.RGBA8, pixels);        // recorded, not executed

// later, on the GL thread — this is where all of the above actually happens:
texture.bindTexture(Target.TEXTURE_2D);               // binds, then flushes the queue
```

### Render-to-texture with a framebuffer

```java
import io.github.dualuse.glow.GLFramebuffer;
import io.github.dualuse.glow.GLTexture;
import io.github.dualuse.glow.model.StorageType;
import static io.github.dualuse.glow.GLMethods.*;     // glViewport, glBindFramebuffer, ...
import static io.github.dualuse.glow.GLConstants.*;

GLTexture color = new GLTexture()
    .texStorage2D(1, StorageType.RGBA8, 512, 512);

GLFramebuffer fbo = new GLFramebuffer()
    .framebufferTexture2D(GLFramebuffer.Attachment.COLOR_ATTACHMENT0,
                          GLTexture.Target.TEXTURE_2D, color, 0)
    .requireComplete();                        // throws if the FBO is not framebuffer-complete

fbo.bindFramebuffer(GLFramebuffer.Target.FRAMEBUFFER);
glViewport(0, 0, 512, 512);
// ... draw into the texture ...

glBindFramebuffer(GL_FRAMEBUFFER, 0);          // back to the window — plain GL, nothing hidden
color.bindTexture(GLTexture.Target.TEXTURE_2D);
// ... draw using the rendered texture ...
```

### Bandwidth-throttled texture streaming

The one non-trivial behaviour Glow keeps from its production heritage: `GLTexture` uploads a large
image a slice at a time, so a big asset (a map tile, a video frame) never stalls the render loop.
When the per-frame byte budget runs out, the remainder is simply re-`enqueue`d and finishes on the
next bind — see
[`GLTexture.texImage2D`](glow-core/src/main/java/io/github/dualuse/glow/GLTexture.java) and the
[`FlowControl`](glow-core/src/main/java/io/github/dualuse/glow/data/FlowControl.java) strategies
(`Limit`, `Gate`, `Bandwidth`).

```java
GLTexture texture = new GLTexture()
    .setFlow(new FlowControl.Bandwidth(16 * 1024 * 1024))   // ~16 MB/s upload budget, opt-in
    .texImage2D(0, StorageType.RGBA8, hugeSource);
// each bindTexture() then uploads only what the budget allows and reschedules the rest —
// see StreamingTextureDemo for it happening on screen.
```

---

## Architecture at a glance

```
Glow (root Gradle build)
│
├── glam-constants             # THE constants: GLConstants/GLErrors — the common base project
│                           #   every glam provider depends on (api). One definition, no drift.
├── glam-dummy              # the CONTRACT: the full GLMethods surface, throwing.
│                           #   glow-core compiles against this (compileOnly).
├── glam-opengl-lwjgl       # provider: desktop OpenGL   via LWJGL  (GL 2.1 … core profiles)
├── glam-opengles-lwjgl     # provider: OpenGL ES        via LWJGL
├── glam-opengles-android   # provider: OpenGL ES        via Android (GLES20/GLES30)
│                           #   parity with the contract is enforced by `checkGlamParity`.
│
├── glow-core               # the library: the GL Object Wrappers
│   └── io.github.dualuse.glow
│       ├── GLObject         # deferred-update base (enqueue / bind / flush / lazy get)
│       ├── GLShader         # a shader: type + source
│       ├── GLProgram        # a set of shaders; lazy compile+link; resolves Inputs on use
│       ├── GLUniform        # a named uniform handle (a GLProgram.Input)
│       ├── GLAttrib         # a named attribute handle (a GLProgram.Input)
│       ├── GLTexture        # texture + FlowControl streaming upload engine (setFlow)
│       ├── GLFramebuffer    # FBO with enqueued attachments + completeness checks
│       ├── GLRenderbuffer   # renderbuffer storage
│       ├── GLBuffer         # VBO: deferred bufferData/bufferSubData from raw bytes or recorders
│       ├── GLVertexArray    # true VAO: captures attrib pointers + element binding on first bind
│       ├── VertexData       # fluent vertex recorder with layout inference (client draw OR VBO source)
│       ├── ElementData      # fluent index recorder: face/quad/polygon, auto short/int selection
│       ├── data/            # TextureSource, FlowControl, VertexWriter, IndexWriter,
│       │                    #   VertexSource, ElementSource, UniformWriter, ...
│       └── model/           # StorageType, PixelType, ComponentType — typed GL enums
│
├── glow-scenes             # the scenes: WHAT to draw, zero platform code — desktop and Android
│                           #   draw these same classes (SpinningTriangle, IndexedCube, ...)
├── glow-demo               # desktop shells: WHERE to draw (GLFW, Swing/AWT, SWT) — see below
├── glow-app                # Android shell drawing glow-scenes on a GLSurfaceView
└── glow-verify             # end-to-end pixel-probe rendering verification (local + CI)
```

* **Package:** everything is `io.github.dualuse.glow` (both layers share the package; the module
  boundary — not a package rename — is what separates them).
* **Java 11** bytecode, Gradle with a root version catalog (`versions.toml`). LWJGL 3.3.x on desktop.

---

## Demos & Scenes

The *what to draw* lives in **`glow-scenes`** — scene classes written purely against the GLAM
contract, each reading like the examples above (`SpinningTriangle` *is* the README triangle as
living code). The demos in `glow-demo` are thin platform shells — the *where to draw*. That's the
glam swap, live: the same `SpinningTriangle` the Swing and SWT demos draw ships unchanged in the
Android `glow-app`, over `glam-opengles-android` instead of `glam-opengl-lwjgl`.

Run from the repo root (each opens a window; add `-Pframes=120` to auto-close after 120 frames):

| Command | Scene | Shows |
|---|---|---|
| `./gradlew :glow-demo:runHelloTriangle` | `SpinningTriangle` | the README triangle — `GLProgram` + `VertexData`, GL 2.1 |
| `./gradlew :glow-demo:runVertexArray` | `VertexArrayTriangle` | the same triangle on a **3.2 core profile** via `GLBuffer` + `GLVertexArray` |
| `./gradlew :glow-demo:runIndexedMesh` | `IndexedCube` | a rotating cube from `ElementData.quad()` faces |
| `./gradlew :glow-demo:runTexture` | `CheckerboardTexture` | procedural checkerboard through `TextureDataRGBA` → `GLTexture` |
| `./gradlew :glow-demo:runStreamingTexture` | `StreamingGradient` | a 16 MB texture **streaming in over seconds** under a `FlowControl` budget |
| `./gradlew :glow-demo:runFramebuffer` | `RenderToTexture` | render-to-texture via `GLFramebuffer`, sampled onto a spinning quad |
| `./gradlew :glow-demo:runSwing` | `SpinningTriangle` | Glow inside a Swing `AWTGLCanvas` (lwjgl3-awt) — the identical class runs in the Android app |
| `./gradlew :glow-demo:runSwt` | `SpinningTriangle` | Glow inside an SWT `GLCanvas` |

---

## Verification

Glow's promises are tested, not asserted:

* **The deferral contract is a test.** `glow-core`'s suite runs against `glam-dummy`, where every
  GL call throws — so a test can *prove* that configuring objects performs no hidden GL work and
  that GL is touched exactly at bind/use/draw
  ([`DeferralContractTest`](glow-core/src/test/java/io/github/dualuse/glow/DeferralContractTest.java)).
* **Backend parity is a build failure, not a runtime surprise.** `./gradlew checkGlamParity`
  diffs every provider's `GLMethods` signatures against the `glam-dummy` contract.
* **Real pixels are checked on real contexts.** `./gradlew :glow-verify:verifyRendering` opens
  hidden GL 2.1 and 3.2-core contexts, renders the core scenes (clear, client-array triangle,
  indexed quad, FBO round-trip, texture upload, a flat-to-textured "sampler ladder", VBO/VAO),
  reads pixels back and probes them against analytically known colors — no golden-file fragility,
  and a failing rung of the ladder names its exact ingredient in the log. CI runs it on macOS and
  on Linux under `xvfb` (Mesa), see [.github/workflows/ci.yml](.github/workflows/ci.yml).

---

## What's in a name

* **GLOW** — **GL** **O**bject **W**rappers. That is the whole remit: wrap GL objects, nothing more.
* **glam** — **GL** **A**bstract **M**odel: the low-level binding layer that the `glam-*` modules
  provide. The prefix is a wordplay whose only job is to *visually* separate the low-level OpenGL
  bindings from the high-level `glow` implementation.

---

## Status

Glow covers its intended remit end to end: shaders/programs/uniforms/attributes, textures with
streaming uploads, framebuffers/renderbuffers, client-array recording (GL 2.x), VBOs and true VAOs
(GL 3.x core), and indexed-face recording — across three real backends (desktop LWJGL, LWJGL ES,
Android GLES) that are held to one mechanical contract. The suite is unit-tested, its rendering is
pixel-verified on real contexts, the demos run on GLFW, Swing and SWT, and one shared renderer runs
unmodified on desktop and Android.

See **[plan.md](plan.md)** for what was built, how the gap to the production ancestors was closed,
and what's deliberately left for later.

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

This is intended to be the *final* attempt — the version where the design decisions are settled, so
they can guide the work of closing the gap without re-litigating the philosophy.

---

## License

To be decided. (The `dualuse/glow` ancestor was LGPL v3.)
