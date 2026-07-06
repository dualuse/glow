package io.github.dualuse.glow.demo;

import io.github.dualuse.glow.scenes.IndexedCube;

/**
 * Indexed drawing in a GLFW window: the rotating {@link IndexedCube} from {@code glow-scenes} —
 * eight recorded corners, six {@code ElementData.quad()} faces, drawn client-side.
 */
public class IndexedMeshDemo {
    public static void main(String[] args) {
        IndexedCube scene = new IndexedCube();
        GlfwHarness.window("Glow — Indexed Cube (GL 2.1)", 640, 480, 2.1, false, scene::render);
    }
}