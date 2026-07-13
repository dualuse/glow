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
    /** @return the GL uniform location writes go to */
    protected abstract int getLocation();

    /////////
    /// scalars & vectors
    /** Sets an int uniform (also samplers: the texture unit index). */
    public void uniform1i(int i) { glUniform1i(getLocation(),i); }
    /** Sets a float uniform. */
    public void uniform1f(float x) { glUniform1f(getLocation(),x); }
    /** Sets a vec2 uniform. */
    public void uniform2f(float x, float y) { glUniform2f(getLocation(),x,y); }
    /** Sets a vec3 uniform. */
    public void uniform3f(float x, float y, float z) { glUniform3f(getLocation(),x,y,z); }
    /** Sets a vec4 uniform. */
    public void uniform4f(float x, float y, float z, float w) { glUniform4f(getLocation(),x,y,z,w); }

    /// matrices
    /** Sets mat3 uniform(s) from raw column-major floats — note ES 2.0 mandates {@code transpose == false}. */
    public void uniformMatrix3fv(int count, boolean transpose, float... values) { glUniformMatrix3fv(getLocation(),count, transpose, values, 0); }
    /** Sets mat4 uniform(s) from raw column-major floats — note ES 2.0 mandates {@code transpose == false}. */
    public void uniformMatrix4fv(int count, boolean transpose, float... values) { glUniformMatrix4fv(getLocation(),count, transpose, values, 0); }

    //...
    /** Any row/column-addressable matrix — the adapter emits column-major floats with {@code transpose=false}, so it is ES2-safe. */
    public interface Matrix {
        /** Reads the element at {@code row}, {@code col} (0-based). */
        double get(int row, int col);
    }
    // the Matrix adapters emit column-major data with transpose=false: OpenGL ES 2.0 mandates
    // transpose == GL_FALSE (anything else raises GL_INVALID_VALUE and silently skips the uniform),
    // so the transposition happens here in Java instead of in the GL call
    /** Sets a mat3 uniform from any {@link Matrix} (transposition happens in Java — ES2-safe). */
    public void uniformMatrix3fv(Matrix m) {
        uniformMatrix3fv(1, false,
                (float)m.get(0,0), (float)m.get(1,0), (float)m.get(2,0),
                (float)m.get(0,1), (float)m.get(1,1), (float)m.get(2,1),
                (float)m.get(0,2), (float)m.get(1,2), (float)m.get(2,2)
        );
    }

    /** Sets a mat4 uniform from any {@link Matrix} (transposition happens in Java — ES2-safe). */
    public void uniformMatrix4fv(Matrix m) {
        uniformMatrix4fv(1, false,
                (float)m.get(0,0), (float)m.get(1,0), (float)m.get(2,0), (float)m.get(3,0),
                (float)m.get(0,1), (float)m.get(1,1), (float)m.get(2,1), (float)m.get(3,1),
                (float)m.get(0,2), (float)m.get(1,2), (float)m.get(2,2), (float)m.get(3,2),
                (float)m.get(0,3), (float)m.get(1,3), (float)m.get(2,3), (float)m.get(3,3)
        );
    }
}
