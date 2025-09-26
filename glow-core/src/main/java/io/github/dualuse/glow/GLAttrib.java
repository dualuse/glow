package io.github.dualuse.glow;

public class GLAttrib implements GLProgram.Input {
    public int location;

    final public String name;

    GLAttrib(GLProgram p, String name) {
        this.name = name; // attempt to resolve directly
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
