package io.github.dualuse.glow;

import static io.github.dualuse.glow.GLMethods.*;
import static io.github.dualuse.glow.GLConstants.*;
import static io.github.dualuse.glow.GLErrors.*;

public class GLFramebuffer extends GLObject {
	public GLFramebuffer() { }
	public GLFramebuffer(GLFramebuffer that) { super(that); }

	// Object's overrides
	@Override protected void bind(int target, int name) { glBindFramebuffer(target,name); }
	@Override protected void generate(int[] names) { glGenFramebuffers(names.length,names,0); }
	@Override protected void delete(int[] names) { glDeleteFramebuffers(names.length,names,0); }
	@Override protected int binding(int target) { return glGetInteger(GL_FRAMEBUFFER_BINDING); }
    @Override protected boolean flush(int target) { return super.flush(target); }

    public static enum Attachment {
        COLOR_ATTACHMENT0(GL_COLOR_ATTACHMENT0),
        COLOR_ATTACHMENT1(GL_COLOR_ATTACHMENT1),
        COLOR_ATTACHMENT2(GL_COLOR_ATTACHMENT2),
        COLOR_ATTACHMENT3(GL_COLOR_ATTACHMENT3),
        COLOR_ATTACHMENT4(GL_COLOR_ATTACHMENT4),
        COLOR_ATTACHMENT5(GL_COLOR_ATTACHMENT5),
        COLOR_ATTACHMENT6(GL_COLOR_ATTACHMENT6),
        COLOR_ATTACHMENT7(GL_COLOR_ATTACHMENT7),

        DEPTH_STENCIL_ATTACHMENT(GL_STENCIL_ATTACHMENT),
        DEPTH_ATTACHMENT(GL_DEPTH_ATTACHMENT);
        final public int attachment;

        public Attachment plus(int offset) { return Attachment.values()[ordinal()+offset]; }
        Attachment(int attachmentConstant) { this.attachment = attachmentConstant; }
    }

	public GLFramebuffer framebufferRenderbuffer(Attachment a, GLRenderbuffer buffer) {
		return enqueue(target -> glFramebufferRenderbuffer(target, a.attachment, (GL_RENDERBUFFER), buffer.get()));
	}

	public GLFramebuffer framebufferTexture2D(Attachment a, GLTexture.Target t, GLTexture texture, int level) {
        return enqueue(fbTarget -> glFramebufferTexture2D(fbTarget, a.attachment, t.target, texture.get(), level) );
//		return enqueue(fbTarget -> texture.bind(t.target, ()->glFramebufferTexture2D(fbTarget, a.attachment, t.target, texture.get(), level) )); // the texture doesn't need to be bound when attached to a framebuffer
	}

    public GLFramebuffer assertComplete() {
        enqueue(target->assertStatus(GL_FRAMEBUFFER_COMPLETE, glCheckFramebufferStatus(target)));
        return this;
    }

    public GLFramebuffer requireComplete() {
        enqueue(target->requireStatus(GL_FRAMEBUFFER_COMPLETE, glCheckFramebufferStatus(target)));
        return this;
    }

    public GLFramebuffer bindFramebuffer(Target t) {
		bind(t.target); return this;
	}

    public static enum Target {
        FRAMEBUFFER(GL_FRAMEBUFFER),
        READ_FRAMEBUFFER(GL_READ_FRAMEBUFFER),
        DRAW_FRAMEBUFFER(GL_DRAW_FRAMEBUFFER);

        public final int target;
        Target(int target) { this.target = target; }
    }



}
