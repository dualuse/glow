# glam-record

The **recording** GLAM provider — glam's test double. Its `GLMethods` implements the full
contract surface, but every call appends a formatted entry to
[`GLRecorder.CALLS`](src/main/java/io/github/dualuse/glow/GLRecorder.java) instead of touching a
GL driver, so tests can assert exact **GL call sequences** with no window, no context, and no
native binding:

```java
GLRecorder.reset();

new GLTexture()
        .setFlow(requested -> Math.min(requested, 32))     // half the image per flush
        .texImage2D(0, StorageType.RGBA, source)
        .bindTexture(GLTexture.Target.TEXTURE_2D);

GLRecorder.calls("glTexSubImage2D");   // => [glTexSubImage2D(3553,0,0,0,4,2,6408,5121,bytes:32)]
```

Where [glam-api](../glam-api/README.md) is the *tripwire* (every call throws — proving what does
**not** touch GL), glam-record is the *witness* (every call logs — proving what reaches GL, in
which order, with which arguments). Together they cover both halves of the deferral contract.

Value-returning methods hand out deterministic results: `glGen*`/`glCreate*` names count up from
1, attribute/uniform locations from 0 in first-request order, `glCheckFramebufferStatus` reports
complete, and compile/link statuses come from `GLRecorder.compileStatus`/`linkStatus` — set them
to `GL_FALSE` to walk failure paths. `./gradlew checkGlamParity` holds this class to the exact
glam-api contract like any real provider.

A test double, not a simulator: no GL state machine is modeled, and no error is ever raised.

This module's own `src/test` is glow-core's **behavior suite** — call-level tests for texture
upload streaming (line math, resumption offsets, starvation re-queueing), GLProgram's build order
and failure cleanup, the client-pointer draw discipline, capture-once VAOs, uniform landings, and
framebuffer attachment. Not published; test tooling only.
