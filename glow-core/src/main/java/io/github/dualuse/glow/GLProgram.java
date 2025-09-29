package io.github.dualuse.glow;

import static io.github.dualuse.glow.GLAM.GL_COMPILE_STATUS;
import static io.github.dualuse.glow.GLAM.GL_FALSE;
import static io.github.dualuse.glow.GLAM.GL_LINK_STATUS;
import static io.github.dualuse.glow.GLAM.glAttachShader;
import static io.github.dualuse.glow.GLAM.glCompileShader;
import static io.github.dualuse.glow.GLAM.glCreateProgram;
import static io.github.dualuse.glow.GLAM.glCreateShader;
import static io.github.dualuse.glow.GLAM.glDeleteProgram;
import static io.github.dualuse.glow.GLAM.glDeleteShader;
import static io.github.dualuse.glow.GLAM.glGetAttribLocation;
import static io.github.dualuse.glow.GLAM.glGetProgramInfoLog;
import static io.github.dualuse.glow.GLAM.glGetProgramiv;
import static io.github.dualuse.glow.GLAM.glGetShaderInfoLog;
import static io.github.dualuse.glow.GLAM.glGetShaderiv;
import static io.github.dualuse.glow.GLAM.glGetUniformLocation;
import static io.github.dualuse.glow.GLAM.glLinkProgram;
import static io.github.dualuse.glow.GLAM.glShaderSource;
import static io.github.dualuse.glow.GLAM.glUseProgram;

import java.util.ArrayDeque;
import java.util.Queue;

public class GLProgram {
    public static interface Input {
        void getLocation(GLProgram p);
    }

    final public GLShader sources[];
    protected int program = 0, info[] = { 0 };
    protected Queue<Input> parameters = new ArrayDeque<>();

    public GLProgram(GLShader... components) { this.sources = components.clone(); }

    public GLUniform getUniform(String name) { return new GLUniform(this, name); }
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

    public void useProgram() {
        glUseProgram( getProgram() );

        // resolve known uniforms & attributes
        while (!parameters.isEmpty())
            parameters.remove().getLocation(this);
    }

    public int getUniformLocation(String name) { return glGetUniformLocation(getProgram(),name); }
    public int getAttribLocation(String name) { return glGetAttribLocation(getProgram(),name); }

    public void deleteProgram() {
        glDeleteProgram(this.program);
        this.program = 0;
    }

}
