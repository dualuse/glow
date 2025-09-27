package io.github.dualuse.glow;

import static io.github.dualuse.glam.GLAM.GL_RENDERBUFFER_BINDING;
import static io.github.dualuse.glam.GLAM.glBindRenderbuffer;
import static io.github.dualuse.glam.GLAM.glDeleteRenderbuffers;
import static io.github.dualuse.glam.GLAM.glGenRenderbuffers;
import static io.github.dualuse.glam.GLAM.glRenderbufferStorage;
import static io.github.dualuse.glam.GLAM.glRenderbufferStorageMultisample;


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
