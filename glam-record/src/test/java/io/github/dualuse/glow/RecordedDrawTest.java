package io.github.dualuse.glow;

import org.junit.Before;
import org.junit.Test;

import static io.github.dualuse.glow.GLConstants.*;
import static org.junit.Assert.*;

/**
 * The vertex-drawing GL sequences against the recording provider: buffer handoff flushing at
 * bind, the client-pointer draw discipline (unbind VBO → enable/point → constants → draw →
 * disable), and {@link GLVertexArray}'s capture-once contract — pointers reach GL exactly once,
 * no matter how often the VAO draws.
 */
public class RecordedDrawTest {

    @Before public void resetRecorder() { GLRecorder.reset(); }

    static VertexData triangle(GLAttrib position) {
        return new VertexData()
                .attrib2f(position, -1, -1)
                .attrib2f(position, 1, -1)
                .attrib2f(position, 0, 1);
    }

    @Test
    public void aBufferHandoffReachesGLAtBind() {
        GLBuffer vbo = new GLBuffer().bufferData(triangle(new GLAttrib(0)), GLBuffer.Usage.STATIC_DRAW);
        assertTrue("the handoff is deferred", GLRecorder.CALLS.isEmpty());

        vbo.bindBuffer(GLBuffer.Target.ARRAY_BUFFER);

        assertEquals(1, GLRecorder.calls("glGenBuffers").size());
        String upload = GLRecorder.calls("glBufferData").get(0);
        assertTrue("all 24 recorded bytes are uploaded — " + upload, upload.contains("bytes:24"));
    }

    @Test
    public void aClientDrawUnbindsPointsSetsConstantsDrawsAndDisables() {
        GLAttrib position = new GLAttrib(0), color = new GLAttrib(1);

        new GLVertexAttrib(triangle(position))
                .constant3f(color, 0, 0.5, 1)
                .drawArrays(GL_TRIANGLES);

        assertEquals("bind-means-bind: VBO binding is released before client pointers",
                "glBindBuffer(" + GL_ARRAY_BUFFER + ",0)", GLRecorder.CALLS.get(0));

        String pointer = GLRecorder.calls("glVertexAttribPointer").get(0);
        assertTrue("location 0, two floats, 8-byte stride — " + pointer,
                pointer.startsWith("glVertexAttribPointer(0,2," + GL_FLOAT + ",false,8,"));

        int enable = GLRecorder.firstIndexOf("glEnableVertexAttribArray(0)");
        int disableConstant = GLRecorder.firstIndexOf("glDisableVertexAttribArray(1)");
        int setConstant = GLRecorder.firstIndexOf("glVertexAttrib3f(1,0.0,0.5,1.0)");
        int draw = GLRecorder.firstIndexOf("glDrawArrays(" + GL_TRIANGLES + ",0,3)");
        int disableArray = GLRecorder.firstIndexOf("glDisableVertexAttribArray(0)");
        assertTrue("enable → constant (disable + set) → draw → disable, in order",
                0 <= enable && enable < disableConstant && disableConstant < setConstant
                        && setConstant < draw && draw < disableArray);
    }

    @Test
    public void aVertexArrayCapturesPointersExactlyOnce() {
        GLBuffer vbo = new GLBuffer().bufferData(triangle(new GLAttrib(0)), GLBuffer.Usage.STATIC_DRAW);
        GLVertexArray vao = new GLVertexArray(vbo);
        assertTrue("construction touches no GL", GLRecorder.CALLS.isEmpty());

        vao.drawArrays(GL_TRIANGLES);
        vao.drawArrays(GL_TRIANGLES);

        assertEquals("one VAO name", 1, GLRecorder.calls("glGenVertexArrays").size());
        assertEquals("pointers are captured once, not per draw", 1, GLRecorder.calls("glVertexAttribPointer").size());
        assertEquals(2, GLRecorder.calls("glDrawArrays").size());
        assertTrue("the second draw re-binds the captured VAO instead of re-pointering",
                GLRecorder.firstIndexOf("glVertexAttribPointer")
                        < GLRecorder.CALLS.lastIndexOf("glDrawArrays(" + GL_TRIANGLES + ",0,3)") - 1);
    }
}
