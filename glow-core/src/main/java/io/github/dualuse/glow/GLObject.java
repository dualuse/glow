package io.github.dualuse.glow;

import io.github.dualuse.glow.model.ValueLiterals;

import java.util.function.IntConsumer;

import static io.github.dualuse.glow.GLMethods.*;
import static io.github.dualuse.glow.GLErrors.*;

abstract class GLObject {
    public final int UNINITIALIZED = -1;
    private final IntConsumer NOP = i -> { };
    private IntConsumer updates = NOP;

    @SuppressWarnings("unchecked")
    protected <T> T enqueue(IntConsumer next) {
        updates = updates.andThen(checked(next));
        return (T) this;
    }

    public GLObject() { }
    protected GLObject(int name ) { this.name[0] = name; }

    @SuppressWarnings("CopyConstructorMissesField")
    protected GLObject(GLObject that) { this.name[0] = that.name[0]; }

    private final int[] name = { UNINITIALIZED };
    private int target = UNINITIALIZED;

    public int get() {
        if (name[0]== UNINITIALIZED)
            generate(name);

        return name[0];
    }

    final protected boolean bind(int target, Runnable onceBound) {
        int binding = binding(target);
        boolean valid = flush(target);
        onceBound.run();
        bind(target, binding);
        return valid;
    }

    final public GLObject bind(int target) {
        bind(target,get());
        this.target = target;
        return this;
    }

    final public boolean flush() { return flush(target); }
    protected boolean flush(int target) {
        IntConsumer pending = this.updates;
        if (pending==null)
            return true;

        this.updates = NOP;
        pending.accept(target);

        return updates == NOP;
    }

    final protected boolean blush(int target) {
        return bind(target).flush(target);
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

    protected static boolean checkEquals(int expected, int actual) {
        return expected==actual;
    }

    protected static int assertConstant(int expected, int actual) {
        assert actual==expected:"Expected: "+ ValueLiterals.CONSTANTS.get(expected)+"(was "+ ValueLiterals.CONSTANTS.get(actual)+")";
        return actual;
    }

    protected static int assertStatus(int expected, int actual) {
        assert actual==expected:"Expected: "+ ValueLiterals.ERRORS.get(expected)+"(was "+ ValueLiterals.ERRORS.get(actual)+")";
        return actual;
    }

    protected static int requireStatus(int required, int actual) {
        if (actual!=required)
            throw new IllegalStateException("Required: "+ ValueLiterals.ERRORS.get(required)+"(was "+ ValueLiterals.ERRORS.get(actual)+")");

        return actual;
    }



}



