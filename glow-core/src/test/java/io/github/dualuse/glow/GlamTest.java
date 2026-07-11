package io.github.dualuse.glow;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

/**
 * Verifies the provider-swap diagnostics: on this test classpath the contract artifact
 * ({@code glam-api}) is the active {@code GLMethods}, and both {@link Glam} and
 * {@link MissingProviderException} must say so.
 */
public class GlamTest {

    @Test
    public void activeNamesTheWinningGLMethods() {
        String active = Glam.active();
        assertTrue("names the class: " + active, active.contains("GLMethods"));
        assertTrue("points at the glam-api code source: " + active, active.contains("glam-api"));
    }

    @Test
    public void installedListsCandidatesInResolutionOrder() {
        List<String> installed = Glam.installed();
        assertFalse("at least the test classpath's contract must be listed", installed.isEmpty());
        assertTrue("the winner comes first: " + installed, installed.get(0).contains("glam-api"));
    }

    @Test
    public void missingProviderMessageListsTheCandidates() {
        try {
            new GLTexture().bindTexture(GLTexture.Target.TEXTURE_2D);
            fail("the contract must throw");
        } catch (MissingProviderException expected) {
            String message = expected.getMessage();
            assertTrue("explains both causes: " + message, message.contains("shadowing"));
            assertTrue("lists the classpath candidates: " + message, message.contains("resolution order"));
            assertTrue("names the answering artifact: " + message, message.contains("glam-api"));
        }
    }
}
