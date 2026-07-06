package io.github.dualuse.glow;

/**
 * A named vertex-attribute handle bound to a {@link GLProgram}. Obtain one via
 * {@link GLProgram#getAttrib(String)}; its {@link #location} is resolved lazily on first
 * {@link GLProgram#useProgram()}. The resolved location is what {@link VertexData} (client-array
 * draws) and {@link GLVertexArray} (VAO pointer capture) use to lay out and enable vertex data.
 * An attribute may also be constructed from a fixed location.
 */
public class GLAttrib implements GLProgram.Input {
    /** The resolved vertex-attribute location (set on program use), or a fixed location. */
    public int location;

    final public String name;

    GLAttrib(GLProgram p, String name) {
        this.name = name;
        this.location = -1; // unresolved until the program is used
        p.parameters.add(this); // register this attrib in p. When p is initialized, this' location is resolved
    }

    public GLAttrib(int location, String name) {
        this.name = name;
        this.location = location;
    }

    public GLAttrib(int location) {
        this(location, ""+location);
    }

    @Override
    public void getLocation(GLProgram p) {
        this.location = p.getAttribLocation(this.name);
    }
}
