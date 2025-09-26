package io.github.dualuse.glow;

import static android.opengl.GLES20.GL_RENDERBUFFER_BINDING;
import static android.opengl.GLES20.glBindRenderbuffer;
import static android.opengl.GLES20.glDeleteRenderbuffers;
import static android.opengl.GLES20.glGenRenderbuffers;
import static android.opengl.GLES20.glRenderbufferStorage;
import static android.opengl.GLES30.glRenderbufferStorageMultisample;


public class GLRenderbuffer extends GLObject {

    @Override protected void bind(int target, int name) { glBindRenderbuffer(target,name); }

    @Override protected void generate(int[] names) { glGenRenderbuffers(names.length,names,0); }
    @Override protected void delete(int[] names) { glDeleteRenderbuffers(names.length,names,0); }
    @Override protected int binding(int target) { return glGetInteger(GL_RENDERBUFFER_BINDING); }

    public GLRenderbuffer() { }
    public GLRenderbuffer(int internalFormat, int width, int height) {
        postRenderbufferStorage(internalFormat, width, height);
    }

    public GLRenderbuffer postRenderbufferStorage(int internalFormat, int width, int height ) {
        return post( target ->  glRenderbufferStorage(target, internalFormat, width, height) );
    }

    public GLRenderbuffer postRenderbufferStorageMultisample(int samples, int internalFormat, int width, int height ) {
        return post( target -> glRenderbufferStorageMultisample(target, samples, internalFormat, width, height) );
    }


}
