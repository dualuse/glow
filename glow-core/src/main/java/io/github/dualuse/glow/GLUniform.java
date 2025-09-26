package io.github.dualuse.glow;

import io.github.dualuse.glow.data.UniformWriter;

public class GLUniform extends UniformWriter implements GLProgram.Input {
    int location;
    final public String name;

    @Override
    protected int getLocation() { return location; }

    GLUniform(GLProgram p, String name) {
        this.name = name; // attempt to resolve directly
        p.parameters.add(this); // register this uniform in p. When p is initialized, this' location is resolved
    }

    public GLUniform(int location) {
        this.name = ""+location;
        this.location = location;
    }

    @Override
    public void getLocation(GLProgram p) {
        this.location = p.getUniformLocation(this.name);
    }
}
