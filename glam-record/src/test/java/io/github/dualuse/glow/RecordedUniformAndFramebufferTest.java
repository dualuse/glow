package io.github.dualuse.glow;

import org.junit.Before;
import org.junit.Test;

import static io.github.dualuse.glow.GLConstants.*;
import static org.junit.Assert.*;

/**
 * UniformWriter's GL landing (writes go to the resolved location, verbatim) and GLFramebuffer's
 * deferred attachment/completeness sequence — both previously covered only by the deferral
 * tripwire, never by call-level assertions.
 */
public class RecordedUniformAndFramebufferTest {

    @Before public void resetRecorder() { GLRecorder.reset(); }

    @Test
    public void uniformWritesLandOnTheResolvedLocation() {
        GLProgram program = new GLProgram(
                new GLShader(GL_VERTEX_SHADER, "void main() {}"),
                new GLShader(GL_FRAGMENT_SHADER, "void main() {}"));
        GLUniform tint = program.getUniform("tint");
        GLUniform transform = program.getUniform("transform");
        program.useProgram(); // resolves: "tint" → 0, "transform" → 1 (first-request order)

        tint.uniform4f(1, 0, 0, 1);
        tint.uniform1i(3);
        transform.uniformMatrix4fv(1, false, new float[16]);

        assertEquals("glUniform4f(0,1.0,0.0,0.0,1.0)", GLRecorder.calls("glUniform4f").get(0));
        assertEquals("glUniform1i(0,3)", GLRecorder.calls("glUniform1i").get(0));
        assertEquals("glUniformMatrix4fv(1,1,false,float[16],0)", GLRecorder.calls("glUniformMatrix4fv").get(0));
    }

    @Test
    public void framebufferAttachmentAndCompletenessRunAtBind() {
        GLTexture colorTexture = new GLTexture();
        GLFramebuffer fbo = new GLFramebuffer()
                .framebufferTexture2D(GLFramebuffer.Attachment.COLOR_ATTACHMENT0,
                        GLTexture.Target.TEXTURE_2D, colorTexture, 0)
                .requireComplete();
        assertTrue("attachment and check are deferred", GLRecorder.CALLS.isEmpty());

        fbo.bindFramebuffer(GLFramebuffer.Target.FRAMEBUFFER);

        assertEquals(1, GLRecorder.calls("glGenFramebuffers").size());
        int attach = GLRecorder.firstIndexOf("glFramebufferTexture2D");
        int check = GLRecorder.firstIndexOf("glCheckFramebufferStatus");
        assertTrue("attach, then completeness check (which passes: recorder reports COMPLETE)",
                0 <= attach && attach < check);
        assertEquals("the attached texture got its name generated on the way",
                1, GLRecorder.calls("glGenTextures").size());
    }
}
