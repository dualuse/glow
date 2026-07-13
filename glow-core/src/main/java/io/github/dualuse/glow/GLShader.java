package io.github.dualuse.glow;

/**
 * An immutable shader source: a GL shader {@code type} (e.g. {@code GL_VERTEX_SHADER},
 * {@code GL_FRAGMENT_SHADER}) plus its GLSL {@code code}.
 * <p>
 * A {@code GLShader} holds no GL name of its own — it is a plain value object. Compilation happens
 * inside {@link GLProgram#getProgram()}, which creates, compiles, attaches and deletes the GL
 * shader object while linking the program.
 */
public class GLShader {
    /** The GL shader stage, e.g. {@code GL_VERTEX_SHADER} or {@code GL_FRAGMENT_SHADER}. */
    final public int type;
    /** The GLSL source code. */
    final public String code;

    /** Creates a shader stage from source — pure data; compiled by the owning {@link GLProgram} at link. */
    public GLShader(int type, String code) {
        this.type = type;
        this.code = code;
    }
}
