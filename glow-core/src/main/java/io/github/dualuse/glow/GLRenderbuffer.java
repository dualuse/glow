package io.github.dualuse.glow;

import io.github.dualuse.glow.model.StorageType;

import static io.github.dualuse.glow.GLConstants.GL_RENDERBUFFER_BINDING;
import static io.github.dualuse.glow.GLMethods.*;


public class GLRenderbuffer extends GLObject {

    @Override protected void bind(int target, int name) { glBindRenderbuffer(target,name); }
    @Override protected void generate(int[] names) { glGenRenderbuffers(names.length,names,0); }
    @Override protected void delete(int[] names) { glDeleteRenderbuffers(names.length,names,0); }
    @Override protected int binding(int target) { return glGetInteger(GL_RENDERBUFFER_BINDING); }
    @Override protected boolean flush(int target) { return super.flush(target); }

    public GLRenderbuffer() { }
    public GLRenderbuffer(StorageType internalFormat, int width, int height) { renderbufferStorage(internalFormat, width, height); }

    public GLRenderbuffer renderbufferStorage(StorageType internalFormat, int width, int height ) { return enqueue(target ->  glRenderbufferStorage(target, internalFormat.value, width, height) ); }
    public GLRenderbuffer renderbufferStorageMultisample(int samples, StorageType internalFormat, int width, int height ) { return this.renderbufferStorageMultisample(samples, internalFormat.value, width, height); }
    public GLRenderbuffer renderbufferStorageMultisample(int samples, int internalFormat, int width, int height ) { return enqueue(target -> glRenderbufferStorageMultisample(target, samples, internalFormat, width, height) ); }

}
