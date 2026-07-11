package io.github.dualuse.glow;

import org.junit.Test;

import static io.github.dualuse.glow.GLConstants.*;
import static org.junit.Assert.*;

/**
 * The deletion contract, enforced against the throwing glam-api backend: {@code delete()} must
 * release only what Glow owns, must discard pending configuration, and must never touch GL for
 * a wrapper whose name was never generated or was adopted from outside.
 */
public class LifecycleTest {

    @Test
    public void deleteBeforeAnyUseIsSafeAndTouchesNoGL() {
        // never bound → no name generated → nothing to glDelete* (which would throw here)
        new GLTexture().texParameter(GL_TEXTURE_MIN_FILTER, GL_LINEAR).delete();
        new GLBuffer().delete();
        new GLFramebuffer().delete();
        new GLVertexArray().delete();
        new GLProgram(new GLShader(GL_VERTEX_SHADER, "void main(){}")).delete();
    }

    @Test
    public void deleteDiscardsPendingUpdates() {
        GLTexture texture = new GLTexture()
                .texParameter(GL_TEXTURE_MIN_FILTER, GL_LINEAR); // recorded, not executed

        texture.delete();

        // an empty queue flushes without touching GL; a surviving update would throw here
        assertTrue("no pending update may survive delete()", texture.flush());
    }

    @Test
    public void adoptedNamesAreNeverDeleted() {
        GLTexture.DEFAULT.delete();                    // must not glDelete* (would throw here)

        assertEquals("DEFAULT still wraps texture 0 — delete() must not blank an adopted name",
                0, GLTexture.DEFAULT.get());           // and get() must not generate a new name
    }

    @Test
    public void copiesAliasTheSameName() {
        GLTexture alias = new GLTexture(GLTexture.DEFAULT);

        assertEquals("an alias shares the underlying GL name", 0, alias.get());
        alias.delete();                                // alias of an adopted name: equally not owned
        assertEquals(0, GLTexture.DEFAULT.get());
    }
}
