# glow-core — the GL Object Wrappers

The library itself: every class an application touches lives here, in one package
(`io.github.dualuse.glow`) plus two support packages (`data/`, `model/`). It has **zero platform
dependencies** — it compiles against the throwing [`glam-dummy`](../glam-dummy/README.md) contract
and runs against whichever real `glam-*` provider is on the classpath.

This document is the tour: the lifecycle every wrapper shares, the class families, threading, and
the rules for extending the library. For the philosophy and quick examples, start at the
[root README](../README.md).

---

## The lifecycle every wrapper shares

Everything with a GL name (`glGen*`-style objects) extends the package-private base
[`GLObject`](src/main/java/io/github/dualuse/glow/GLObject.java), whose whole life is this:

```
new GLTexture()                      nothing happens — no context needed
    .texParameter(...)               RECORDED into the object's update queue
    .texImage2D(...)                 RECORDED
    .setFlow(...)                    plain field set (opt-in streaming budget)

texture.bindTexture(TEXTURE_2D)      1. name generated lazily (glGenTextures)
                                     2. bound (glBindTexture) — and LEFT bound
                                     3. queue replayed in order against the bound target
```

The three moving parts, and their exact semantics:

* **`enqueue(IntConsumer)`** — records one mutation, taking the eventual bind *target* as its
  argument, and returns `this` typed as the concrete class so configuration chains.
* **`bind(target)` / `flush()`** — `bind` is raw-GL-faithful (bind, leave bound, no flush);
  `flush` replays and clears the queue. The public wrappers (`bindTexture`, `bindBuffer`,
  `bindFramebuffer`, `bindVertexArray`, `bindRenderbuffer`) do both — that is the "well-defined
  moment where GL work happens."
* **re-enqueueing during flush** — a queued update may enqueue new work; `flush` then returns
  `false` ("not drained"). This is how a `FlowControl`-budgeted texture upload schedules its own
  remainder for the next bind, using no machinery beyond the queue itself.

One deliberate exception is documented where it happens: `GLObject.bind(target, Runnable)` saves
and restores the previous binding around an action. It is `protected`, explicit, and used by no
default path — the save/restore dance is *available*, never silently applied.

## The class families

### Programs and their handles

[`GLShader`](src/main/java/io/github/dualuse/glow/GLShader.java) is an immutable value (stage +
GLSL source) — it owns no GL name. [`GLProgram`](src/main/java/io/github/dualuse/glow/GLProgram.java)
owns the lifecycle: on first `useProgram()` it creates, compiles, attaches, links (throwing with
the info log on failure), and resolves every registered handle.

[`GLUniform`](src/main/java/io/github/dualuse/glow/GLUniform.java) and
[`GLAttrib`](src/main/java/io/github/dualuse/glow/GLAttrib.java) are *named handles*: request them
from the program at any time (`program.getUniform("mvp")`), keep them, use them after the program
is in use. Until resolved they sit at location `-1`, where every GL call is a defined no-op — the
same semantics raw GL gives an optimized-out uniform. There is deliberately **no** type checking
and **no** introspection: a typo in a uniform name behaves exactly as it would in raw GL.

### Recorders and sources — the CPU side

The recorders solve the genuinely tedious parts of GL by *recording what you write*:

* [`VertexData`](src/main/java/io/github/dualuse/glow/VertexData.java) implements
  [`VertexWriter`](src/main/java/io/github/dualuse/glow/data/VertexWriter.java): typed fluent
  writes (`attrib3f(position, ...)`, `attrib4ub(color, ...)`) go into one growing native buffer,
  and the **interleaved layout — stride, offset, type, normalization — is inferred from the call
  pattern**. It can draw itself from client memory (`drawArrays`, `drawElements`), GL 2.x style.
* [`ElementData`](src/main/java/io/github/dualuse/glow/ElementData.java) implements
  [`IndexWriter`](src/main/java/io/github/dualuse/glow/data/IndexWriter.java): `face(a,b,c)`,
  `quad(a,b,c,d)`, `polygon(rim...)` — all pure expansions to triangle indices, packed on demand
  with the index type chosen from the largest recorded index (`GL_UNSIGNED_SHORT` while it fits,
  `GL_UNSIGNED_INT` beyond; never byte indices — a slow path on modern hardware).

Both recorders are *sources* ([`VertexSource`](src/main/java/io/github/dualuse/glow/data/VertexSource.java),
[`ElementSource`](src/main/java/io/github/dualuse/glow/data/ElementSource.java)) mirroring the
texture-side [`TextureSource`](src/main/java/io/github/dualuse/glow/data/TextureSource.java):
CPU-side data decoupled from any GPU object, so one recording can feed client-side draws *and*
buffer objects.

### GPU-side data objects

* [`GLTexture`](src/main/java/io/github/dualuse/glow/GLTexture.java) — deferred parameters and
  uploads from a `TextureSource`; cube-map faces; explicit null-data allocation for FBO
  attachments (`texImage2D(level, internal, w, h, format, type)` — Glow guesses nothing); and the
  **streaming engine**: `setFlow(FlowControl)` meters upload bytes per flush, partial uploads
  re-enqueue their remainder. See
  [`FlowControl`](src/main/java/io/github/dualuse/glow/data/FlowControl.java) for the budget
  strategies (`Limit`, `Gate`, `Bandwidth`).
* [`GLBuffer`](src/main/java/io/github/dualuse/glow/GLBuffer.java) — VBO/EBO with deferred
  `bufferData`/`bufferSubData` from raw `ByteBuffer`s or from the recorders (snapshotted at flush
  time — keep the source unchanged until the bind that applies it).
* [`GLVertexArray`](src/main/java/io/github/dualuse/glow/GLVertexArray.java) — a true VAO.
  `vertexAttribPointers(vbo, layout)` captures a whole recorded layout in one call;
  `elementArrayBuffer(ebo, indices)` captures the index binding plus count/type for the
  `drawElements(mode)` convenience. **Ordering rule (same as raw GL):** attribute locations must
  be resolved — use the program once — before the VAO's first bind captures pointers.
* [`GLFramebuffer`](src/main/java/io/github/dualuse/glow/GLFramebuffer.java) /
  [`GLRenderbuffer`](src/main/java/io/github/dualuse/glow/GLRenderbuffer.java) — deferred
  attachments and storage, `assertComplete()`/`requireComplete()` checks. Attaching a texture or
  renderbuffer first flushes the attachee's own pending description (visibly binding it — the
  raw-GL sequence you would have written yourself), so the FBO never sees storage-less attachments.

### `model/` — typed tokens

[`StorageType`](src/main/java/io/github/dualuse/glow/model/StorageType.java) (sized internal
formats), [`PixelType`](src/main/java/io/github/dualuse/glow/model/PixelType.java) (client channel
layouts), [`ComponentType`](src/main/java/io/github/dualuse/glow/model/ComponentType.java) (client
component types) — GL-named enums carrying the raw token in a public `value` field, so they cross
into raw GL calls without friction.
[`ValueLiterals`](src/main/java/io/github/dualuse/glow/model/ValueLiterals.java) reverse-maps
tokens to their `GL_*` names for readable error messages (debug path only).

## Threading

The contract is raw OpenGL's, stated once:

* **Construction and configuration are thread-free.** No GL context is touched, so any thread may
  build and configure objects — including background loaders calling `texImage2D(...)` on a
  texture that the render thread binds later (that is the streaming pattern).
* **Bind/use/draw happen on the context thread.** Whatever thread owns the current GL context
  runs the flushes — same rule as every `gl*` call.

## Testing — the philosophy as a suite

The tests run against `glam-dummy`, where **every GL entry point throws**. That turns the runtime
into a tripwire: [`DeferralContractTest`](src/test/java/io/github/dualuse/glow/DeferralContractTest.java)
proves that constructing and configuring every object type touches no GL, and that the explicit
bind/use/draw moments do. The rest of the suite covers the context-free logic: layout inference
([`VertexDataTest`](src/test/java/io/github/dualuse/glow/VertexDataTest.java)), index expansion
and type promotion ([`ElementDataTest`](src/test/java/io/github/dualuse/glow/ElementDataTest.java)),
budget strategies, pixel addressing, token lookup.

```
./gradlew :glow-core:test
```

## Extending glow-core — the guardrails

1. Every new method is thin sugar or an explicit, named behaviour; hidden `glGet*`s, recompiles,
   or save/restores must say so in name and Javadoc.
2. New GL calls go into the `glam-dummy` contract **and every provider in the same change** —
   `./gradlew checkGlamParity` enforces it.
3. Bind means bind. Sources are snapshotted at flush. Locations resolve like raw GL.
4. When in doubt, leave it out — raw GL interop is the escape hatch, not a new wrapper.