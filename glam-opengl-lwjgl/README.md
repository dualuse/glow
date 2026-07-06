# glam-opengl-lwjgl — the desktop OpenGL provider

The [GLAM contract](../glam-dummy/README.md), implemented over LWJGL 3's desktop OpenGL binding:
[`GLMethods`](src/main/java/io/github/dualuse/glow/GLMethods.java) mirrors the `glam-dummy`
signatures exactly (enforced by [`checkGlamParity`](../build.gradle.kts)) and forwards each one to
the fitting `org.lwjgl.opengl.GL11`…`GL42` static class. This is the provider the desktop demos
([`glow-demo`](../glow-demo/README.md)) and the pixel-probe suite
([`glow-verify`](../glow-verify/README.md)) run on. For picking a provider, start at the
[root README](../README.md#using-glow-in-your-project).

## How the contract maps onto LWJGL

Most methods are one-line delegations. Where the contract's conventions and LWJGL's differ, the
bridging is small, explicit, and lives in this one file:

* **Client-memory `Buffer` overloads** go through LWJGL's raw `ngl*` entry points
  (`nglTexImage2D`, `nglDrawElements`, `nglBufferData`, ...) with a **position-aware
  `address(Buffer)` helper**: `MemoryUtil.memAddress` honors the buffer's current position, and
  `null` maps to GL's null pointer — which is what makes null-data texture allocations work.
* **Android-style `(n, int[], offset)` signatures** are bridged with `MemoryStack` scratch
  buffers: `glGen*`/`glDelete*` copy through a stack-allocated `IntBuffer`, and the uniform-array
  setters (`glUniform*fv`, `glUniformMatrix*fv`, `glUniform1iv`) copy `count × dimension` floats
  the same way — no heap allocation on the render path.
* **ES-flavoured names remap to their identical desktop siblings**: `glClearDepthf` →
  `GL11.glClearDepth`, `glDepthRangef` → `GL11.glDepthRange`. Same semantics, wider parameter
  type on the desktop side.
* **`glGetProgramiv`/`glGetShaderiv`** write LWJGL's single-value `glGetProgrami`/`glGetShaderi`
  result into the caller's array slot.

## The `glTexStorage2D` fallback

`glTexStorage2D` is GL 4.2 / `ARB_texture_storage` — newer than the rest of the wrapped surface,
and notably absent on macOS core profiles, which cap at GL 4.1. The provider checks the actual
function pointer (`GL.getCapabilities().glTexStorage2D`): present, it calls `GL42.glTexStorage2D`;
absent, it **allocates the mip chain level by level** with null-data `glTexImage2D` calls, halving
dimensions per level, using the `formatFor`/`typeFor` helpers to pick a pixel-transfer
format/type compatible with the sized internal format. Same observable result: allocated,
renderable storage for every requested level.

## Context expectations

Glow deliberately owns no windowing (see the
[root README](../README.md#using-glow-in-your-project)) — the caller creates the window and GL
context and makes it current, e.g. via GLFW plus `GL.createCapabilities()`, as
[`GlfwHarness`](../glow-demo/src/main/java/io/github/dualuse/glow/demo/GlfwHarness.java) does.
The provider spans the range the project verifies on real drivers: the GL 2.x-level surface on a
**2.1 compatibility context**, and the VAO path (`glGenVertexArrays`, `glBindVertexArray`) on a
**3.2 core profile** — both exercised per commit by
[`glow-verify`](../glow-verify/README.md). Its sibling for the same windowing stack but an
OpenGL ES context is [`glam-opengles-lwjgl`](../glam-opengles-lwjgl/README.md).
