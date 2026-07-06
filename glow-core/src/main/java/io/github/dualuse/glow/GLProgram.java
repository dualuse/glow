package io.github.dualuse.glow;

import static io.github.dualuse.glow.GLMethods.glAttachShader;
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

import java.util.ArrayDeque;
import java.util.Queue;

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
        void getLocation(GLProgram p);
    }

    /** The shader stages that make up this program. */
    final public GLShader sources[];
    protected int program = 0, info[] = { 0 };
    /** Uniform/attribute handles awaiting location resolution on the next {@link #useProgram()}. */
    protected Queue<Input> parameters = new ArrayDeque<>();

    public GLProgram(GLShader... components) { this.sources = components.clone(); }

    /** @return a handle for the named uniform, resolved on the next {@link #useProgram()}. */
    public GLUniform getUniform(String name) { return new GLUniform(this, name); }
    /** @return a handle for the named attribute, resolved on the next {@link #useProgram()}. */
    public GLAttrib getAttrib(String name) { return new GLAttrib(this, name); }

    /**
     * Lazy create, compile and link program.
     * also resolve all program-attached Attribs and Uniforms
     * @return program object
     **/
    public int getProgram() {
        if (program == 0) {
            program = glCreateProgram(); // create the program

            for (GLShader source: sources) { // iterate through shaders and create, compile, attach and delete shaders
                int shader = glCreateShader(source.type);

                glShaderSource(shader, source.code); // add the source code to the shader and compile it
                glCompileShader(shader); //todo retain shaders if compiled once instead of deleting

                glGetShaderiv(shader, GL_COMPILE_STATUS, info,0);
                if (info[0]==GL_FALSE) //check COMPILE_STATUS
                    throw new RuntimeException("Shader Info Log: "+glGetShaderInfoLog(shader)+" @ "+source.code);

                glAttachShader(program, shader);
                glDeleteShader(shader);
            }

            // link the program
            glLinkProgram(program);
            glGetProgramiv(program, GL_LINK_STATUS, info,0);
            if (info[0]==GL_FALSE) //check LINK_STATUS
                throw new RuntimeException("Program Info Log: "+glGetProgramInfoLog(program));
        }
        return program;
    }

    /**
     * Makes this program current ({@code glUseProgram}), linking it lazily via {@link #getProgram()}
     * on first use, then resolves the GL location of every uniform/attribute handle registered so
     * far. Resolution happens once per handle; subsequent calls only re-issue {@code glUseProgram}.
     */
    public void useProgram() {
        glUseProgram( getProgram() );

        // resolve known uniforms & attributes
        while (!parameters.isEmpty())
            parameters.remove().getLocation(this);
    }

    public int getUniformLocation(String name) { return glGetUniformLocation(getProgram(),name); }
    public int getAttribLocation(String name) { return glGetAttribLocation(getProgram(),name); }

    /** Deletes the GL program object; the next use lazily re-creates, re-compiles and re-links. */
    public void deleteProgram() {
        glDeleteProgram(this.program);
        this.program = 0;
    }

}
