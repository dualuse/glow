package io.github.dualuse.glow;

import io.github.dualuse.glow.data.UniformWriter;

/**
 * A named uniform handle bound to a {@link GLProgram}. Obtain one via
 * {@link GLProgram#getUniform(String)} and keep it; its {@link #location} is resolved lazily the
 * first time the program is used. The {@code uniform*} setters inherited from {@link UniformWriter}
 * are direct {@code glUniform*} passthroughs — no type checking, no caching.
 * <p>
 * A {@link GLUniform#GLUniform(int)} can also be built directly from a known location, bypassing
 * program registration.
 */
public class GLUniform extends UniformWriter implements GLProgram.Input {
    int location;
    /** The uniform's name in the shader source, or {@code null} for a fixed-location handle. */
    final public String name;

    @Override
    protected int getLocation() { return location; }

    GLUniform(GLProgram p, String name) {
        this.name = name;
        this.location = -1; // unresolved: glUniform* on -1 is a silent no-op, exactly as in raw GL
        p.parameters.add(this); // register this uniform in p. When p is initialized, this' location is resolved
    }

    /** A fixed-location handle — no program resolution, the location is used as-is. */
    public GLUniform(int location) {
        this.name = ""+location;
        this.location = location;
    }

    @Override
    public void getLocation(GLProgram p) {
        this.location = p.getUniformLocation(this.name);
    }
}
