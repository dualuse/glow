package io.github.dualuse.glow;

/**
 * Thrown by glam-dummy bindings when a method without a runtime provider is called.
 * Add a platform provider module (e.g., glam-opengles-android) to your app to supply implementations.
 */
public class DummyOperationException extends UnsupportedOperationException {
    public DummyOperationException() {
        super("glam-dummy bindings: no runtime implementation. Add a platform provider module to your app (e.g., glam-opengles-android).");
    }
}
