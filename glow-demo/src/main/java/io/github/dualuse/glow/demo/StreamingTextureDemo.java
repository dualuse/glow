package io.github.dualuse.glow.demo;

import io.github.dualuse.glow.scenes.StreamingGradient;

/**
 * Bandwidth-throttled texture streaming in a GLFW window: {@link StreamingGradient} from
 * {@code glow-scenes} uploads 16 MB of pixels through a 2 MB/s {@code FlowControl} budget — watch
 * the image sweep in over ~8 seconds while the loop never stalls.
 */
public class StreamingTextureDemo {
    public static void main(String[] args) {
        StreamingGradient scene = new StreamingGradient();
        GlfwHarness.window("Glow — Streaming Texture (GL 2.1)", 640, 480, 2.1, false, scene::render);
    }
}