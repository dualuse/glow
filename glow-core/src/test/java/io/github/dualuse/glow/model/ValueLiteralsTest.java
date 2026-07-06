package io.github.dualuse.glow.model;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Verifies {@link ValueLiterals}' reverse token lookup used in error messages. */
public class ValueLiteralsTest {

    @Test
    public void knownConstantsResolveToTheirNames() {
        assertEquals("GL_FLOAT", ValueLiterals.constant(0x1406));
        assertEquals("GL_TEXTURE_2D", ValueLiterals.constant(0x0DE1));
    }

    @Test
    public void knownErrorsResolveToTheirNames() {
        assertEquals("GL_INVALID_OPERATION", ValueLiterals.error(0x0502));
        assertEquals("GL_FRAMEBUFFER_COMPLETE", ValueLiterals.error(0x8CD5));
    }

    @Test
    public void unknownValuesFallBackToHex() {
        assertEquals("0xfffff", ValueLiterals.constant(0xFFFFF));
        assertEquals("0xfffff", ValueLiterals.error(0xFFFFF));
    }
}