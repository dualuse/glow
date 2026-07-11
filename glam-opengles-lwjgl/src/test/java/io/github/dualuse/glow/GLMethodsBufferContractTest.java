package io.github.dualuse.glow;

import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

import static io.github.dualuse.glow.GLConstants.*;

/**
 * The {@code address()} bridge must reject heap (array-backed) buffers with a clear exception
 * instead of handing OpenGL a garbage native pointer. No GL context is needed: the argument
 * check throws before the first native entry point is touched.
 */
public class GLMethodsBufferContractTest {

    @Test(expected = IllegalArgumentException.class)
    public void heapByteBuffersAreRejectedNotDereferenced() {
        GLMethods.glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, 1, 1, 0, GL_RGBA, GL_UNSIGNED_BYTE,
                ByteBuffer.wrap(new byte[4]));
    }

    @Test(expected = IllegalArgumentException.class)
    public void heapFloatBuffersAreRejectedNotDereferenced() {
        GLMethods.glVertexAttribPointer(0, 3, GL_FLOAT, false, 0,
                FloatBuffer.wrap(new float[9]));
    }
}
