package io.github.dualuse.glow;

import static io.github.dualuse.glam.GLES20.GL_INVALID_ENUM;
import static io.github.dualuse.glam.GLES20.GL_INVALID_OPERATION;
import static io.github.dualuse.glam.GLES20.GL_INVALID_VALUE;
import static io.github.dualuse.glam.GLES20.GL_NO_ERROR;
import static io.github.dualuse.glam.GLES20.glGetError;

import io.github.dualuse.glam.GLES32;

import java.util.function.IntConsumer;

abstract class GLObject {
    public final int UNINITIALIZED = -1;
    private final IntConsumer NOP = i -> { };
    private IntConsumer updates = NOP;

    @SuppressWarnings("unchecked")
    public <T> T post(IntConsumer next) {
        updates = updates.andThen(checked(next));
        return (T) this;
    }

    public GLObject() { }
    protected GLObject(int name ) { this.name[0] = name; }
    protected GLObject(GLObject that ) { this.name[0] = that.name[0]; }

    private int name[] = { UNINITIALIZED };

    public int get() {
        if (name[0]== UNINITIALIZED)
            generate(name);

        return name[0];
    }

    public boolean bind(int target, Runnable onceBound) {
        int binding = binding(target);
        boolean valid = bind(target);
        onceBound.run();
        bind(target, binding);
        return valid;
    }

    public boolean bind(int target) {
        bind(target,get());

        IntConsumer pending = this.updates;
        if (pending==null)
            return true;

        this.updates = NOP;
        pending.accept(target);

        return updates == NOP;
    }

    public void delete() {
        if (name[0] != UNINITIALIZED)
            delete(name);

        name[0] = UNINITIALIZED;
    }

    abstract protected int binding(int target);
    abstract protected void bind(int target, int name);
    abstract protected void generate(int[] names);
    abstract protected void delete(int[] names);

    protected int glGetInteger(int pname) {
        int[] params = {0}; //count on escape analysis to not let that count as heap allocation
        GLES32.glGetIntegerv(pname,params,0);
        return params[0];
    }

    private IntConsumer checked( IntConsumer c ) {
        return c; //do not inject checks if not debugging
//        if (!BuildConfig.DEBUG) return c; //do not inject checks if not debugging
//        else return target -> { c.accept(target); checkError(); };
    }

    protected void checkError() {
        switch (glGetError()) {
            case GL_INVALID_VALUE: fail("INVALID VALUE");
            case GL_INVALID_ENUM: fail("INVALID OPERATION");
            case GL_INVALID_OPERATION: fail("INVALID OPERATION");
            case GL_NO_ERROR:
            default:
        }
    }

    private void fail(String message) {
        throw new RuntimeException(message);
    }
}
