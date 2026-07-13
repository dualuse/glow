package io.github.dualuse.glow;

import org.junit.Before;
import org.junit.Test;

import static io.github.dualuse.glow.GLConstants.*;
import static org.junit.Assert.*;

/**
 * GLProgram against the recording provider: the exact call order of the lazy build (attach →
 * pre-link attribute bindings → link), the once-per-link handle resolution, and — untestable
 * before glam-record — the failure-path cleanup: a compile or link failure must delete the
 * half-built program instead of poisoning later use.
 */
public class RecordedProgramTest {

    @Before public void resetRecorder() { GLRecorder.reset(); }

    static GLProgram program() {
        return new GLProgram(
                new GLShader(GL_VERTEX_SHADER, "void main() {}"),
                new GLShader(GL_FRAGMENT_SHADER, "void main() {}"));
    }

    @Test
    public void theLazyBuildRunsInContractOrder() {
        GLProgram program = program().bindAttribLocation(0, "position");
        program.getAttrib("position");
        program.getUniform("tint");
        assertTrue("configuration is deferred — no GL yet", GLRecorder.CALLS.isEmpty());

        program.useProgram();

        int attach = GLRecorder.firstIndexOf("glAttachShader");
        int bindLocation = GLRecorder.firstIndexOf("glBindAttribLocation");
        int link = GLRecorder.firstIndexOf("glLinkProgram");
        int use = GLRecorder.firstIndexOf("glUseProgram");
        assertTrue("attach, then pre-link bindings, then link, then use",
                0 <= attach && attach < bindLocation && bindLocation < link && link < use);
        assertEquals("glBindAttribLocation(1,0,\"position\")", GLRecorder.calls("glBindAttribLocation").get(0));

        assertEquals(2, GLRecorder.calls("glCompileShader").size());
        assertEquals("registered handles resolve at first use", 1, GLRecorder.calls("glGetAttribLocation").size());
        assertEquals(1, GLRecorder.calls("glGetUniformLocation").size());
    }

    @Test
    public void aCompileFailureDeletesShaderAndProgram() {
        GLRecorder.compileStatus = GL_FALSE;

        RuntimeException failure = assertThrows(RuntimeException.class, program()::useProgram);

        assertTrue("the driver's info log is surfaced", failure.getMessage().contains(GLRecorder.infoLog));
        assertEquals("the failing shader is deleted", 1, GLRecorder.calls("glDeleteShader").size());
        assertEquals("the half-built program is discarded", 1, GLRecorder.calls("glDeleteProgram").size());
        assertTrue("nothing links after a failed compile", GLRecorder.calls("glLinkProgram").isEmpty());
    }

    @Test
    public void aLinkFailureDiscardsTheProgram() {
        GLRecorder.linkStatus = GL_FALSE;

        RuntimeException failure = assertThrows(RuntimeException.class, program()::useProgram);

        assertTrue(failure.getMessage().contains(GLRecorder.infoLog));
        assertEquals(1, GLRecorder.calls("glDeleteProgram").size());
    }

    @Test
    public void aFailedBuildIsRetriedOnTheNextUse() {
        GLRecorder.compileStatus = GL_FALSE;
        GLProgram program = program();
        assertThrows(RuntimeException.class, program::useProgram);

        GLRecorder.compileStatus = GL_TRUE; // the "driver" recovers (e.g. fixed shader hot-swap semantics)
        program.useProgram();

        assertEquals("a discarded build must not be retained — the second use rebuilds",
                2, GLRecorder.calls("glCreateProgram").size());
        assertEquals(1, GLRecorder.calls("glLinkProgram").size());
    }

    @Test
    public void resolutionHappensOncePerLink() {
        GLProgram program = program();
        program.getAttrib("position");

        program.useProgram();
        program.useProgram();

        assertEquals("one link, one resolution — not per use", 1, GLRecorder.calls("glGetAttribLocation").size());
        assertEquals(1, GLRecorder.calls("glLinkProgram").size());
        assertEquals(2, GLRecorder.calls("glUseProgram").size());
    }
}
