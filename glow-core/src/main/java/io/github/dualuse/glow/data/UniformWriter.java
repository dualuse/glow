package io.github.dualuse.glow.data;

import static io.github.dualuse.glow.GLMethods.glUniform1f;
import static io.github.dualuse.glow.GLMethods.glUniform1i;
import static io.github.dualuse.glow.GLMethods.glUniform2f;
import static io.github.dualuse.glow.GLMethods.glUniform3f;
import static io.github.dualuse.glow.GLMethods.glUniform4f;
import static io.github.dualuse.glow.GLMethods.glUniformMatrix3fv;
import static io.github.dualuse.glow.GLMethods.glUniformMatrix4fv;

/**
 * The set-a-uniform half of a uniform handle, factored out so the {@code uniform*} surface can be
 * shared. Every method is a direct {@code glUniform*} passthrough on the {@link #getLocation()
 * location} supplied by the subclass ({@code GLUniform}); there is no type checking or value
 * caching — writing to an unresolved/inactive location ({@code -1}) is a silent no-op, exactly as
 * in raw GL. A small {@link Matrix} adapter is provided for convenience.
 */
public abstract class UniformWriter {
    protected abstract int getLocation();

    /////////
    /// scalars & vectors
    public void uniform1i(int i) { glUniform1i(getLocation(),i); }
    public void uniform1f(float x) { glUniform1f(getLocation(),x); }
    public void uniform2f(float x, float y) { glUniform2f(getLocation(),x,y); }
    public void uniform3f(float x, float y, float z) { glUniform3f(getLocation(),x,y,z); }
    public void uniform4f(float x, float y, float z, float w) { glUniform4f(getLocation(),x,y,z,w); }

    /// matrices
    public void uniformMatrix3fv(int count, boolean transpose, float... values) { glUniformMatrix3fv(getLocation(),count, transpose, values, 0); }
    public void uniformMatrix4fv(int count, boolean transpose, float... values) { glUniformMatrix4fv(getLocation(),count, transpose, values, 0); }

    //...
    public interface Matrix { double get(int row, int col); }
    // the Matrix adapters emit column-major data with transpose=false: OpenGL ES 2.0 mandates
    // transpose == GL_FALSE (anything else raises GL_INVALID_VALUE and silently skips the uniform),
    // so the transposition happens here in Java instead of in the GL call
    public void uniformMatrix3fv(Matrix m) {
        uniformMatrix3fv(1, false,
                (float)m.get(0,0), (float)m.get(1,0), (float)m.get(2,0),
                (float)m.get(0,1), (float)m.get(1,1), (float)m.get(2,1),
                (float)m.get(0,2), (float)m.get(1,2), (float)m.get(2,2)
        );
    }

    public void uniformMatrix4fv(Matrix m) {
        uniformMatrix4fv(1, false,
                (float)m.get(0,0), (float)m.get(1,0), (float)m.get(2,0), (float)m.get(3,0),
                (float)m.get(0,1), (float)m.get(1,1), (float)m.get(2,1), (float)m.get(3,1),
                (float)m.get(0,2), (float)m.get(1,2), (float)m.get(2,2), (float)m.get(3,2),
                (float)m.get(0,3), (float)m.get(1,3), (float)m.get(2,3), (float)m.get(3,3)
        );
    }
}
