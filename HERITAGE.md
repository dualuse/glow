# Heritage

Glow is the latest of several attempts, all by the same author, at the question its
[README](README.md) answers: *how much abstraction is exactly right for hand-written OpenGL?*
Each predecessor reached real maturity — one ran in production — and each eventually hit a design
wall built from its own cleverness. Understanding them is understanding why Glow is shaped the way
it is. One commit message in the production ancestor summarizes the entire lesson:

> `removed GLVertexAttribLabel, too much magic.`

| Project | When | What it was | What it taught Glow |
|---|---|---|---|
| **[Glove](https://github.com/Holzschneider/Glove)** (`de.dualuse.glove`) | 2016 | *"openGL Object-oriented Visualization Environment"* — a solo experiment whose real core was incremental, bandwidth-throttled **texture streaming** (lock-free dirty rectangles, per-frame slab uploads); shaders/programs/VBOs present but skeletal; no FBO/VAO. | The deferred config-queue + lazy-allocation idiom (unbound object → `bind()` → bound object); the streaming engine; decoupling CPU-side pixel sources from GPU objects; thread-local scratch-buffer stacks. |
| **[dualuse/glow](https://github.com/dualuse/glow)** (`de.dualuse.glow`) | 2018–2019 | A public snapshot of the second-generation wrapper (with Stefan Mader, LGPL v3): the `send()`-queue refined, plus change-counter dirty-tracking, hot-reload shaders, a global uniform bus, introspection-driven uniform validation. Client-arrays only; a prototype, not shipped. | The `send`/`bind` naming; enum-as-`IntConsumer` texture parameters; the streaming `FlowControl`. And the first warning signs: the auto-wiring and change-counters that later proved too clever. |
| **[glow-old](https://github.com/Holzschneider/glow-old)** (`de.dualuse.glow`) | 2018–2019 | The **production library** behind TomTom's *MapCam* — the most mature ancestor: full VBO/VAO/FBO coverage, type-checked uniforms, GL-named enums, SWT/AWT/GLFW windowing, real CI/CD and a JUnit suite (~7,300 LOC). | Proof of what "done" looks like — **and the cautionary tale.** Reflective GLSL-variable binding was built, shipped, then torn out (the commit quoted above). The web of change-counters that made it opaque is exactly what Glow refuses. |

The current project keeps the ideas from that history that are **transparent** — the deferred
queue, lazy allocation, fluent chaining, GL vocabulary, streaming uploads, and a thin static
backend — and drops the ones that were **opaque** — change-counters, name-based introspection,
reflective/annotation binding, global auto-wired state. On top, it adds the one genuinely new
structural idea none of the ancestors had: the **glam/glow split** that lets the same clean OO
layer sit on desktop GL, GLES, or Android at zero runtime cost.