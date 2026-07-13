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
* **No hidden magic — provably.** No reflection on any render path, no annotations, no state save/restore behind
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
    new GLShader(GL_VERTEX_SHADER, """
        uniform float angle;
        attribute vec2 position;
        attribute vec3 color;
        varying   vec3 v_color;
        void main() {
          v_color = color;
          float c = cos(angle), s = sin(angle);
          gl_Position = vec4(mat2(c, s, -s, c) * position, 0.0, 1.0);
        }"""),
    new GLShader(GL_FRAGMENT_SHADER, """
        varying vec3 v_color;
        void main() { gl_FragColor = vec4(v_color, 1.0); }""")
);

GLUniform angle   = program.getUniform("angle");     // handles; locations resolve on first use
GLAttrib position = program.getAttrib("position");
GLAttrib color    = program.getAttrib("color");

VertexData triangle = new VertexData()               // layout inferred from the writes
    .attrib2f(position, -0.6, -0.5).attrib3f(color, 1, 0, 0)
    .attrib2f(position,  0.6, -0.5).attrib3f(color, 0, 1, 0)
    .attrib2f(position,  0.0,  0.7).attrib3f(color, 0, 0, 1);

GLVertexAttrib mesh =                        // the drawer — recorders hold data, not GL
    new GLVertexAttrib(triangle);

// --- per frame, on the GL thread ---
glClear(GL_COLOR_BUFFER_BIT);
program.useProgram();               // lazily compiles, links, resolves the handles
angle.uniform1f((float) seconds);
mesh.drawArrays(GL_TRIANGLES);      // enables pointers, glDrawArrays, disables — done
```

Every call above is recognizable GL — just without the buffer arithmetic, the location
bookkeeping, and the "did I compile that shader yet?" dance. (Shader sources are shown as text
blocks — the library itself targets Java 11 bytecode, but your code can be any newer Java.)
This exact scene is
[`SpinningTriangle`](glow-scenes/src/main/java/io/github/dualuse/glow/scenes/SpinningTriangle.java),
runnable with `./gradlew :glow-demo:runHelloTriangle`.

## The same ideas, a few steps up

**A texture, described declaratively.** Configuration calls are *recorded*, not executed — they
run when the texture is first bound, in order:

```java
GLTexture checkerboard = new GLTexture()
    .texParameter(GL_TEXTURE_MIN_FILTER, GL_LINEAR)   // recorded...
    .texParameter(GL_TEXTURE_MAG_FILTER, GL_LINEAR)   // recorded...
    .texImage2D(0, StorageType.RGBA,                  // recorded...
        new TextureDataRGBA(size, size, pixels, 0, size));

// later, in the render loop:
checkerboard.bindTexture(GLTexture.Target.TEXTURE_2D); // binds, then applies all of the above
```

**A 16 MB texture that doesn't stall your frame.** Give it a byte budget and each bind uploads
only what the budget allows, automatically rescheduling the rest:

```java
GLTexture huge = new GLTexture()
    .setFlow(new FlowControl.Bandwidth(2 * 1024 * 1024))   // 2 MB/s — opt-in, visible
    .texImage2D(0, StorageType.RGBA, sixteenMegabytesOfPixels);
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

**Immediate mode, like the old days — vocabulary included.** `GLPrimitives` rebuilds everything
`glBegin`/`glEnd` used to be: the mode, the scope whose `end()` *is* the draw, and the classic
`vertex*`/`color*`/`texCoord*` words, mapped onto modern attributes:

```java
GLPrimitives gl = new GLPrimitives(new VertexData())   // explicit store, reused every frame
    .position(position).color(color);                  // the fixed-function roles, mapped

// per frame:
gl.begin(GL_TRIANGLES)
    .vertex2f(x0, y0).color3f(1, 0, 0)
    .vertex2f(x1, y1).color3f(0, 1, 0)
    .vertex2f(x2, y2).color3f(0, 0, 1)
    .end();                                      // glEnd: draws NOW — steady state allocates nothing
```

**Memory-mapped geometry, zero copies.** A `VertexData` can wrap externally supplied memory —
a `FileChannel.map`ped file, say — with the layout *declared* instead of written (the vertex
count falls out of the window size). Since recorders hold no GL, the client-pointer path draws
straight out of the mapping:

```java
ByteBuffer mapped = channel.map(READ_ONLY, 0, channel.size()).order(nativeOrder());

VertexData mesh = new VertexData(mapped)         // wraps [position, limit) as of this call
    .attrib3f(position).attrib3f(normal).pad(4).attrib2f(texCoord);   // declared, not written

new GLVertexAttrib(mesh).drawArrays(GL_TRIANGLES);  // pointers into the file itself
// — or hand it to a GLBuffer like any recording, for the VBO/VAO way
```

**The same recording, core-profile style.** A `VertexData` doubles as the source for real VBOs
and VAOs — no re-specification, the inferred layout carries over:

```java
GLBuffer      vbo = new GLBuffer().bufferData(triangle, GLBuffer.Usage.STATIC_DRAW);
GLVertexArray vao = new GLVertexArray(vbo);      // the vbo kept the recording's layout + count
triangle.reset();                                // safe — bufferData is a handoff, not a reference

program.useProgram();            // locations must resolve before the VAO's first bind —
vao.drawArrays(GL_TRIANGLES);    // exactly the ordering raw GL demands; Glow won't reorder
```

**Mixed static + dynamic, GL 2.x style.** `GLVertexAttrib` (the VAO's `GLDrawable`
sibling) re-applies pointers every draw, so each attribute sources independently — a VBO here,
live client memory there. Core profiles take the VAO way above; on GL 2.x / ES 2.0 this *is* the
native model:

```java
GLBuffer   corners = new GLBuffer().bufferData(positions, GLBuffer.Usage.STATIC_DRAW);
VertexData colors  = new VertexData();
GLVertexAttrib mesh = new GLVertexAttrib(corners, colors);

// per frame:
colors.reset().attrib3f(color, r, g, b). ... ;   // respecify just the dynamic part
mesh.drawArrays(GL_TRIANGLES);                   // static VBO corners + live colors, one draw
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

Glow is two dependencies: **`glow-core`**, the object-wrapper library — and **one GLAM provider**
for your platform. GLAM (the **GL Abstract Model**) is *not* an OpenGL implementation: it is a
thin translation layer that presents one homogeneous static GL API for `glow-core` to plug in and
out of. Underneath, a GLAM provider requires a real GL binding and a real context — LWJGL on the
desktop, Android's `android.opengl` on Android — and translates the uniform calls onto it at zero
dispatch cost.

| You are building | Depend on |
|---|---|
| a desktop app (LWJGL, OpenGL) | `glow-core` + `glam-opengl-lwjgl` |
| a desktop app (LWJGL, OpenGL ES) | `glow-core` + `glam-opengles-lwjgl` |
| an Android app | `glow-core` + `glam-opengles-android` |
| a platform-independent library of rendering code | `glow-core` only — the GL contract rides along at compile time |

Glow is not yet on Maven Central; until then, consume it as a
[Gradle included build](https://docs.gradle.org/current/userguide/composite_builds.html)
(note: the included build configures Glow's Android modules too, so it wants an Android SDK on
the machine — the published artifacts will have no such requirement):

```kotlin
// settings.gradle.kts of YOUR project
includeBuild("path/to/Glow")

// build.gradle.kts
dependencies {
    implementation("io.github.dualuse.glow:glow-core")
    runtimeOnly("io.github.dualuse.glow:glam-opengl-lwjgl")   // or your platform's provider
}
```

That really is all — including for code that calls GL directly (`glClear(...)`,
`glViewport(...)` — the intertwined style shown above). Those static methods live in `GLMethods`,
a class every provider ships under the same fully-qualified name; `glow-core` re-exports its
throwing contract version (from `glam-api`, via `compileOnlyApi`) to your **compile** classpath,
and at runtime the `runtimeOnly` provider — and only it — answers the calls. Keep **exactly one**
provider on the runtime classpath: with two, the JVM silently picks whichever comes first.

### If the wiring goes wrong

The provider swap has exactly three failure modes, and each announces itself:

| Symptom | Cause and fix |
|---|---|
| `NoClassDefFoundError: io/github/dualuse/glow/GLMethods` | No glam artifact is on the **runtime** classpath at all. Add exactly one provider (`runtimeOnly` or `implementation`). |
| `MissingProviderException` | `glam-api` answered the call: either no real provider is present, or `glam-api` sits *before* it on the runtime classpath (it belongs on the compile classpath only). The exception message lists every `GLMethods` it can see, in resolution order. |
| Wrong backend, or odd behavior with two providers | The JVM silently uses the first `GLMethods` on the classpath. Ask Glow: [`Glam.active()`](glow-core/src/main/java/io/github/dualuse/glow/Glam.java) names the winner, `Glam.installed()` lists all candidates in order. (Glow also logs the winner once at JUL `CONFIG` level when its objects first load.) |

One structural rule follows from the same-class-name trick: **classpath only.** glow-core and the
glam artifacts share one Java package by design, which the JPMS module path rejects as a split
package — run Glow from the classpath (the default for Gradle and Maven applications, and for
Android).

Three things Glow deliberately does **not** do for you (they belong to your platform layer):

1. **Windows and contexts.** Bring your own — GLFW, `AWTGLCanvas` (lwjgl3-awt), SWT `GLCanvas`,
   Android `GLSurfaceView`. The [`glow-demo`](glow-demo/) shells show a working pattern for each.
2. **The GL thread.** Construct Glow objects anywhere (they're context-free until first use), but
   bind/use/draw on the thread that owns the current context — the same rule as raw GL. And like
   raw GL, Glow adds no locks: objects are not thread-safe, so hand-offs between threads need the
   usual happens-before, and nothing may mutate an object while the GL thread flushes it.
3. **Exotic GL.** The wrapped surface is the bread-and-butter ~GL 2.x/3.x set. For anything
   beyond it, call your platform binding directly, right next to Glow code — that's a supported
   style, not a workaround.

---

## The design — and why it looks like this

Glow is built around one question: **how much abstraction is exactly right for hand-written
OpenGL?** Its answer is a hard-won conviction: every feature that behaves *implicitly* —
reflective GLSL-to-field binding, automatic recompiles, globally auto-wired state — eventually
makes a graphics library impossible to reason about. So Glow is rules, and one mechanism.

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
| drawable | [`GLDrawable`](glow-core/src/main/java/io/github/dualuse/glow/GLDrawable.java) | the shared `drawArrays`/`drawElements` surface — hold it where the strategy shouldn't matter |
| vertex arrays (GL 2.x model) | [`GLVertexAttrib`](glow-core/src/main/java/io/github/dualuse/glow/GLVertexAttrib.java) | pointers re-applied per draw; composes VBOs and client-memory recordings, freely mixed |
| vertex array object | [`GLVertexArray`](glow-core/src/main/java/io/github/dualuse/glow/GLVertexArray.java) | a true VAO (the sibling `GLDrawable`); VBOs only, captured once at first bind |
| immediate mode | [`GLPrimitives`](glow-core/src/main/java/io/github/dualuse/glow/GLPrimitives.java) | glBegin/glEnd rebuilt: mode + scope + the classic `vertex*`/`color*` vocabulary; `end()` draws |
| — vertex recording | [`VertexData`](glow-core/src/main/java/io/github/dualuse/glow/VertexData.java) | fluent typed writes, **layout inferred** — a pure data holder (zero GL); feeds the composers above |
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
same 118 static methods; `glow-core` compiles against the throwing `glam-api` contract, and the
provider on your runtime classpath supplies the real calls. A build-time parity check
(`./gradlew checkGlamParity`) makes divergence a build failure instead of a runtime surprise.

| Module | Role | Details |
|---|---|---|
| [glam-constants](glam-constants/README.md) | the canonical `GLConstants`/`GLErrors` token values — defined exactly once | base project of every provider |
| [glam-api](glam-api/README.md) | **the contract**: the full `GLMethods` surface, throwing | what `glow-core` compiles against; the tripwire the tests use |
| [glam-opengl-lwjgl](glam-opengl-lwjgl/README.md) | desktop OpenGL provider (LWJGL 3) | 2.1 compat up to core profiles; macOS quirks handled |
| [glam-opengles-lwjgl](glam-opengles-lwjgl/README.md) | OpenGL ES provider (LWJGL 3) | ES 2.0 base, ES 3.0 for VAOs/blit/texStorage |
| [glam-opengles-android](glam-opengles-android/README.md) | Android GLES provider | 1:1 delegation to `android.opengl.GLES20/30` |
| [glam-record](glam-record/README.md) | recording provider (test double): every call logs instead of drawing | hosts the call-sequence behavior tests; not published |
| [glow-core](glow-core/README.md) | **the library** — everything in the table above | zero platform dependencies |
| [glow-scenes](glow-scenes/README.md) | renderable scenes: *what* to draw, zero platform code | ES2-clean by construction (one documented ES3 exception); the Android app cycles them all |
| [glow-demo](glow-demo/README.md) | desktop shells: *where* to draw — GLFW, Swing, SWT | one `run*` Gradle task per demo |
| [glow-app](glow-app/README.md) | Android shell drawing glow-scenes on a `GLSurfaceView` | the glam swap, live — tap cycles every ES2-clean scene |
| [glow-verify](glow-verify/README.md) | end-to-end pixel-probe rendering verification | real contexts, analytical expectations, CI |
| [glow-verify-es](glow-verify-es/README.md) | the same scenes on a real OpenGL ES 2.0 context (EGL/Mesa) | the ES2 machine-check; Linux CI |

---

## Verification

Glow's promises are tested, not asserted:

* **The deferral contract is a test.** The suite runs against `glam-api`, where every GL entry
  point throws — proving configuration performs no hidden GL work and GL is touched exactly at
  bind/use/draw ([`DeferralContractTest`](glow-core/src/test/java/io/github/dualuse/glow/DeferralContractTest.java)).
* **Backend parity is a build failure.** `checkGlamParity` diffs every provider's signatures
  against the contract.
* **Real pixels on real contexts.** [`glow-verify`](glow-verify/README.md) probes analytical
  mirror scenes *and renders the real glow-scenes classes* on hidden GL 2.1 and 3.2-core
  contexts — no golden files, self-diagnosing failures. [`glow-verify-es`](glow-verify-es/README.md)
  repeats the scene pass on a **real OpenGL ES 2.0 context** over `glam-opengles-lwjgl`, so an
  ES2-portability regression (the "works on my desktop" trap) fails CI. Every module — scenes,
  demos, the Android APK, every provider — builds in CI on macOS and Linux, and the rendering
  legs run headless on Linux (xvfb/Mesa — GitHub's macOS VMs cannot create GL contexts; Apple
  driver runs happen on real Macs, routinely): [.github/workflows/ci.yml](.github/workflows/ci.yml).

## Demos & Scenes

The *what to draw* lives in [`glow-scenes`](glow-scenes/README.md); the demos are thin platform
shells. Run from the repo root (each opens a window; `-Pframes=120` auto-closes):

| Command | Scene | Shows |
|---|---|---|
| `./gradlew :glow-demo:runHelloTriangle` | `SpinningTriangle` | the README triangle — `GLProgram` + `VertexData`, GL 2.1 |
| `./gradlew :glow-demo:runImmediate` | `ImmediateTriangle` | glBegin/glEnd via `GLPrimitives` — `vertex2f`/`color3f` respecified every frame, `end()` draws |
| `./gradlew :glow-demo:runDynamicColors` | `DynamicColors` | mixed composition — static VBO positions + live client-memory colors |
| `./gradlew :glow-demo:runVertexArray` | `VertexArrayTriangle` | the same triangle on a **3.2 core profile** via `GLBuffer` + `GLVertexArray` |
| `./gradlew :glow-demo:runIndexedMesh` | `IndexedCube` | a rotating cube from `ElementData.quad()` faces |
| `./gradlew :glow-demo:runTexture` | `CheckerboardTexture` | procedural checkerboard through `TextureDataRGBA` → `GLTexture` |
| `./gradlew :glow-demo:runStreamingTexture` | `StreamingGradient` | a 16 MB texture **streaming in over seconds** under a `FlowControl` budget |
| `./gradlew :glow-demo:runFramebuffer` | `RenderToTexture` | render-to-texture via `GLFramebuffer`, sampled onto a spinning quad |
| `./gradlew :glow-demo:runSwing` | `SpinningTriangle` | Glow inside a Swing `AWTGLCanvas` — the identical class runs in the Android app |
| `./gradlew :glow-demo:runSwt` | `SpinningTriangle` | Glow inside an SWT `GLCanvas` |

---

## License

[MIT](LICENSE) — use it, extend it, ship it; just keep the copyright and permission notice with
copies and substantial portions.