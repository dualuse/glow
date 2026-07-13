# glow-core — the GL Object Wrappers

The library itself: every class an application touches lives here, in one package
(`io.github.dualuse.glow`) plus two support packages (`data/`, `model/`). It has **zero platform
dependencies** — it compiles against the throwing [`glam-api`](../glam-api/README.md) contract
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
  writes (`attrib3f(position, ...)`, `attrib4ub(color, ...)`) go into one growing native buffer —
  in `f`, `d`, `ub`, `us` and `ui` families, each with scalar and bulk `v`-forms (f/d record
  as-is; the unsigned families are normalized, mapping their integer range to `[0,1]`) —
  and the **interleaved layout — stride, offset, type, normalization — is inferred from the call
  pattern**. It is a **pure data holder — zero GL calls**: drawing its recording is the business
  of the composition classes (`GLVertexAttrib` and friends) it plugs into. It can also
  **wrap externally supplied memory** (e.g. a `FileChannel.map`ped file): the constructor
  snapshots the buffer's `[position, limit)` window, the layout is *declared* with the
  value-less `attrib3f(position)`/`pad(bytes)` calls, and the vertex count is how many times the
  declared pattern fits the window — drawable zero-copy via the client-pointer path, or handed
  to a `GLBuffer` like any recording.
* [`ElementData`](src/main/java/io/github/dualuse/glow/ElementData.java) implements
  [`IndexWriter`](src/main/java/io/github/dualuse/glow/data/IndexWriter.java): `face(a,b,c)`,
  `quad(a,b,c,d)`, `polygon(rim...)` — all pure expansions to triangle indices, packed on demand
  with the index type chosen from the largest recorded index (`GL_UNSIGNED_SHORT` while it fits,
  `GL_UNSIGNED_INT` beyond; never byte indices — a slow path on modern hardware).
* [`PrimitiveWriter`](src/main/java/io/github/dualuse/glow/data/PrimitiveWriter.java) — the
  fixed-function vocabulary (`vertex3f`, `color3f`, `texCoord2f`, `normal3f`) on top of
  `VertexWriter`: pure sugar delegating through classic-role attribute mappings. The GL-side
  begin/end machinery that uses it is [`GLPrimitives`](src/main/java/io/github/dualuse/glow/GLPrimitives.java)
  (see the GPU-side section below).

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
  `bufferData`/`bufferSubData` (the latter raw `ByteBuffer`s only). A `bufferData` recorder
  overload is a **handoff**: bytes, layout, and counts
  are copied into the buffer's pre-allocated staging space at the call, so the recorder can be
  reset and refilled immediately (steady-state handoffs allocate nothing). Raw `ByteBuffer`s are
  instead kept as references, read at flush time.
* [`GLVertexAttrib`](src/main/java/io/github/dualuse/glow/GLVertexAttrib.java) —
  the GL 2.x / ES 2.0 drawing model, and **the home of all vertex-drawing GL**: pointers
  **re-applied at every draw**, composing plain `VertexSource`s — `GLBuffer` (which *implements*
  `VertexSource` via its retained handoff; pointers as offsets) and `VertexData` (pointers into
  live client memory), freely mixed. The drawable count is the live minimum over the sources —
  respecify a client source per frame and the composition just draws it. Client-memory indices
  draw via `drawElements(mode, ElementSource)`, and `constant{1..4}{f,fv,ub,ubv}(attrib, ...)` registers a
  **constant attribute** — one value read by every vertex (GL's disabled-array + current-value
  mechanism; *not* stride 0, which the spec defines as "tightly packed"); array forms copy at
  registration, `ub` forms normalize to `[0,1]` (ES 2.0 only has float current-value setters). Beware the desktop
  compatibility rule that attribute 0 must be an enabled array — `GLProgram.bindAttribLocation`
  pins locations deterministically. No GL object behind it; nothing to bind or delete.
* [`GLPrimitives`](src/main/java/io/github/dualuse/glow/GLPrimitives.java) — glBegin/glEnd
  rebuilt as a single-source subclass of the above: `begin(mode)` resets the explicit backing
  store and hands out the one pre-allocated `PrimitivePainter` (classic vocabulary + generic
  `attrib*`); its `end()` validates the painting and **draws on the spot**. Unmapped classic
  roles and scope misuse throw loudly.
* [`GLVertexArray`](src/main/java/io/github/dualuse/glow/GLVertexArray.java) — a true VAO, the
  sibling of `GLVertexAttrib`: both implement
  [`GLDrawable`](src/main/java/io/github/dualuse/glow/GLDrawable.java) (the shared
  `drawArrays`/`drawElements` surface — hold that type where the strategy shouldn't matter). The
  constructor accepts **only `GLBuffer`s** (constructing it is the commitment to VBOs — which is
  also why it has no client-index draw: the type rules it out); the first bind captures every
  buffer's retained layout plus the `elementArrayBuffer` binding, once — later draws just bind.
  Which class is legal on which context (core needs the VAO way) is your contract with GL, not
  enforced by Glow. **Ordering rule (same as raw GL):**
  attribute locations must be resolved — use the program once — before the VAO's first bind
  captures pointers.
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

## Lifecycle & deletion

Every wrapper dies the same way: **`delete()`** — on textures, buffers, framebuffers,
renderbuffers, vertex arrays, and programs alike. The contract, stated once:

* **`delete()` releases the GL name only if Glow generated it**, discards all pending updates,
  and forgets the bind target. The wrapper is blank afterwards: binding it again lazily creates
  a fresh, *unconfigured* GL object — recorded configuration does not survive deletion.
* **Adopted names are never deleted.** A wrapper built around an external name — like
  `GLTexture.DEFAULT`, which wraps texture 0 — does not own it; `delete()` only clears the
  wrapper's pending queue.
* **Copies are aliases.** A copy-constructed wrapper shares the underlying GL name: lazy
  generation and deletion are mutually visible between aliases. Pending updates stay
  per-wrapper.
* **`GLProgram.delete()` + next use = full re-link**, and every registered `GLUniform`/`GLAttrib`
  handle re-resolves against the new program — retained handles never go stale. (They keep the
  old locations only until that next `useProgram()`.)
* **Deliberately not `AutoCloseable`.** Deletion must happen on the GL thread, and
  try-with-resources implies scope-bound lifetimes — the wrong model for GPU-resident objects.
  Deleting is an explicit act, like everything else in Glow.

## Diagnostics — who is answering my GL calls?

Because every glam artifact ships the same `GLMethods` class, the JVM resolves GL calls against
the first one on the classpath. [`Glam`](src/main/java/io/github/dualuse/glow/Glam.java) makes
that visible: `Glam.active()` names the winning class and its code-source location (or tells you
no provider is present at all), and `Glam.installed()` lists every candidate in resolution order.
`GLObject` logs `Glam.active()` once at JUL `CONFIG` level when Glow objects first load — silent
unless logging is configured. Nothing here touches any render path. The failure modes and their
messages are tabled in the [root README's troubleshooting section](../README.md#if-the-wiring-goes-wrong).

## Threading

The contract is raw OpenGL's, stated once: **single-threaded by design.** OpenGL contexts are
thread-confined, and so are Glow objects — no call is synchronized, deliberately (locks on every
`enqueue` would be hidden cost on a hot path, against the library's grain). The one piece of
shared machinery, the texture upload scratch, is a per-thread `ThreadLocal` for the same reason:
a GL thread is heavyweight and long-lived, so each keeps its own lazily allocated, grow-only
staging buffer — contexts on separate threads never contend, and nothing is allocated until a
thread's first upload.

* **Construction and configuration touch no GL**, so a background thread may build and configure
  objects — a loader thread describing a texture the render thread binds later is the intended
  pattern. But the hand-off needs the usual happens-before: post the object to the render thread,
  publish it through a synchronized queue, or finish configuring before the render loop starts.
* **Never mutate an object while another thread binds/flushes it.** A racing `enqueue` against a
  running `flush` can silently lose the update — the same rule as sharing any non-thread-safe
  Java object.
* **Bind/use/draw happen on the context thread.** Whatever thread owns the current GL context
  runs the flushes — same rule as every `gl*` call.

## Testing — the philosophy as a suite

The tests run against `glam-api`, where **every GL entry point throws**. That turns the runtime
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
2. New GL calls go into the `glam-api` contract **and every provider in the same change** —
   `./gradlew checkGlamParity` enforces it.
3. Bind means bind. Sources are snapshotted at flush. Locations resolve like raw GL.
4. When in doubt, leave it out — raw GL interop is the escape hatch, not a new wrapper.