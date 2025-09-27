package io.github.dualuse.glow.data;

import static io.github.dualuse.glam.GLES20.glUniform1f;
import static io.github.dualuse.glam.GLES20.glUniform1i;
import static io.github.dualuse.glam.GLES20.glUniform2f;
import static io.github.dualuse.glam.GLES20.glUniform3f;
import static io.github.dualuse.glam.GLES20.glUniform4f;
import static io.github.dualuse.glam.GLES20.glUniformMatrix3fv;
import static io.github.dualuse.glam.GLES20.glUniformMatrix4fv;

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
    public void uniformMatrix3fv(Matrix m) {
        uniformMatrix3fv(1, true,
                (float)m.get(0,0), (float)m.get(0,1), (float)m.get(0,2),
                (float)m.get(1,0), (float)m.get(1,1), (float)m.get(1,2),
                (float)m.get(2,0), (float)m.get(2,1), (float)m.get(2,2)
        );
    }

    public void uniformMatrix4fv(Matrix m) {
        uniformMatrix4fv(1, true,
                (float)m.get(0,0), (float)m.get(0,1), (float)m.get(0,2), (float)m.get(0,3),
                (float)m.get(1,0), (float)m.get(1,1), (float)m.get(1,2), (float)m.get(1,3),
                (float)m.get(2,0), (float)m.get(2,1), (float)m.get(2,2), (float)m.get(2,3),
                (float)m.get(3,0), (float)m.get(3,1), (float)m.get(3,2), (float)m.get(3,3)
        );
    }
}
