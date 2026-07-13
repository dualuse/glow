package io.github.dualuse.glow;

import static io.github.dualuse.glow.GLMethods.glAttachShader;
import static io.github.dualuse.glow.GLMethods.glBindAttribLocation;
import static io.github.dualuse.glow.GLMethods.glCompileShader;
import static io.github.dualuse.glow.GLMethods.glCreateProgram;
import static io.github.dualuse.glow.GLMethods.glCreateShader;
import static io.github.dualuse.glow.GLMethods.glDeleteProgram;
import static io.github.dualuse.glow.GLMethods.glDeleteShader;
import static io.github.dualuse.glow.GLMethods.glGetAttribLocation;
import static io.github.dualuse.glow.GLMethods.glGetProgramInfoLog;
import static io.github.dualuse.glow.GLMethods.glGetProgramiv;
import static io.github.dualuse.glow.GLMethods.glGetShaderInfoLog;
import static io.github.dualuse.glow.GLMethods.glGetShaderiv;
import static io.github.dualuse.glow.GLMethods.glGetUniformLocation;
import static io.github.dualuse.glow.GLMethods.glLinkProgram;
import static io.github.dualuse.glow.GLMethods.glShaderSource;
import static io.github.dualuse.glow.GLMethods.glUseProgram;
import static io.github.dualuse.glow.GLConstants.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A shader program: a set of {@link GLShader}s that are lazily created, compiled, attached and
 * linked on first use.
 * <p>
 * Uniform and attribute handles ({@link GLUniform}, {@link GLAttrib}) can be requested
 * <em>before</em> the program is linked; each registers itself as an {@link Input} and has its GL
 * location resolved once, the first time {@link #useProgram()} runs. This is the full extent of the
 * program's "cleverness" — there is no reflection, no introspection of active uniforms, and no
 * automatic recompilation. A location resolved to {@code -1} simply stays inactive.
 */
public class GLProgram {
    /**
     * A parameter (uniform or attribute) whose GL location is resolved lazily against a linked
     * program. Registered handles are drained and resolved on {@link GLProgram#useProgram()}.
     */
    public static interface Input {
        /** Resolves this handle's GL location against the (linked) program. */
        void getLocation(GLProgram p);
    }

    /** The shader stages that make up this program. */
    final public GLShader sources[];
    /** The linked GL name ({@code 0} = not yet built) and a one-int scratch for {@code glGet*iv} queries. */
    protected int program = 0, info[] = { 0 };
    /** Every uniform/attribute handle registered so far — (re)resolved against the linked program. */
    protected List<Input> parameters = new ArrayList<>();
    private int resolved = 0; // how many of them are resolved against the *current* program

    /** Creates a program from its shader stages — pure configuration, no GL until first use. */
    public GLProgram(GLShader... components) { this.sources = components.clone(); }

    private final Map<String, GLUniform> uniforms = new HashMap<>();
    private final Map<String, GLAttrib> attribs = new HashMap<>();

    /** @return the handle for the named uniform — the <em>same instance</em> for the same name — resolved on the next {@link #useProgram()}. */
    public GLUniform getUniform(String name) { return uniforms.computeIfAbsent(name, n -> new GLUniform(this, n)); }
    /** @return the handle for the named attribute — the <em>same instance</em> for the same name, so recorders keying on handle identity (like {@link VertexData}) always see one attribute — resolved on the next {@link #useProgram()}. */
    public GLAttrib getAttrib(String name) { return attribs.computeIfAbsent(name, n -> new GLAttrib(this, n)); }

    private static class Binding { final int index; final String name; Binding(int index, String name) { this.index = index; this.name = name; } }
    private final List<Binding> bindings = new ArrayList<>();

    /**
     * Binds {@code name} to attribute location {@code index} at link time
     * ({@code glBindAttribLocation} — recorded now, applied just before the lazy link, and
     * re-applied on a re-link after {@link #delete()}). Deterministic locations matter e.g. on
     * desktop <em>compatibility</em> contexts, where attribute 0 aliases {@code glVertex} and
     * must be an enabled array for anything to draw — pin your positions to 0 there and keep
     * {@linkplain GLVertexAttrib#constant3f constant attributes} on other locations.
     */
    public GLProgram bindAttribLocation(int index, String name) {
        bindings.add(new Binding(index, name));
        return this;
    }

    /**
     * Lazy create, compile and link program.
     * also resolve all program-attached Attribs and Uniforms
     * @return program object
     **/
    public int getProgram() {
        if (program == 0) {
            int handle = glCreateProgram(); // create the program

            try {
                for (GLShader source: sources) { // iterate through shaders and create, compile, attach and delete shaders
                    int shader = glCreateShader(source.type);

                    glShaderSource(shader, source.code); // add the source code to the shader and compile it
                    glCompileShader(shader);

                    glGetShaderiv(shader, GL_COMPILE_STATUS, info,0);
                    if (info[0]==GL_FALSE) { //check COMPILE_STATUS
                        String log = glGetShaderInfoLog(shader);
                        glDeleteShader(shader);
                        throw new RuntimeException("Shader Info Log: "+log+" @ "+source.code);
                    }

                    glAttachShader(handle, shader);
                    glDeleteShader(shader);
                }

                for (Binding binding : bindings) // pre-link attribute locations, for deterministic layouts
                    glBindAttribLocation(handle, binding.index, binding.name);

                // link the program
                glLinkProgram(handle);
                glGetProgramiv(handle, GL_LINK_STATUS, info,0);
                if (info[0]==GL_FALSE) //check LINK_STATUS
                    throw new RuntimeException("Program Info Log: "+glGetProgramInfoLog(handle));
            } catch (RuntimeException failure) { // discard the half-built program: keeping it would
                try { glDeleteProgram(handle); }  // poison every later use with a never-linked handle
                catch (RuntimeException cleanup) { failure.addSuppressed(cleanup); }
                throw failure;
            }

            program = handle; // only a successfully linked program is retained
            resolved = 0;     // a fresh program: every registered handle re-resolves on next use
        }
        return program;
    }

    /**
     * Makes this program current ({@code glUseProgram}), linking it lazily via {@link #getProgram()}
     * on first use, then resolves the GL location of every uniform/attribute handle registered so
     * far. Resolution happens once per handle <em>per linked program</em> — after {@link #delete()}
     * and re-link, every handle re-resolves, so retained handles never go stale.
     */
    public void useProgram() {
        glUseProgram( getProgram() );

        // resolve registered uniforms & attributes — including re-resolution after delete()/re-link
        while (resolved < parameters.size())
            parameters.get(resolved++).getLocation(this);
    }

    /** Resolves a uniform location directly (links lazily first) — prefer {@link #getUniform} handles. */
    public int getUniformLocation(String name) { return glGetUniformLocation(getProgram(),name); }
    /** Resolves an attribute location directly (links lazily first) — prefer {@link #getAttrib} handles. */
    public int getAttribLocation(String name) { return glGetAttribLocation(getProgram(),name); }

    /**
     * Deletes the GL program object (if created) and blanks the wrapper; the next use lazily
     * re-creates, re-compiles, re-links, and re-resolves every registered uniform/attribute
     * handle. Call on the GL thread — and note that retained handles keep their old locations
     * until that next {@link #useProgram()}. (Named {@code delete()} like every Glow wrapper's
     * lifecycle method.)
     */
    public void delete() {
        if (program != 0)
            glDeleteProgram(program);
        program = 0;
    }

}
