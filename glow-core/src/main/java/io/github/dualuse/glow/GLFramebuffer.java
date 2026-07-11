package io.github.dualuse.glow;

import static io.github.dualuse.glow.GLMethods.*;
import static io.github.dualuse.glow.GLConstants.*;
import static io.github.dualuse.glow.GLErrors.*;

/**
 * A wrapped OpenGL framebuffer object (FBO). Attachments
 * ({@link #framebufferTexture2D}, {@link #framebufferRenderbuffer}) and completeness checks
 * ({@link #assertComplete}, {@link #requireComplete}) are recorded on {@link GLObject}'s deferred
 * queue and applied when the FBO is bound via {@link #bindFramebuffer(Target)}.
 * <p>
 * To render back to the window, bind the default framebuffer directly with raw GL
 * ({@code glBindFramebuffer(GL_FRAMEBUFFER, 0)}) — Glow does not hide that from you.
 */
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

        DEPTH_ATTACHMENT(GL_DEPTH_ATTACHMENT),
        STENCIL_ATTACHMENT(GL_STENCIL_ATTACHMENT),
        DEPTH_STENCIL_ATTACHMENT(GL_DEPTH_STENCIL_ATTACHMENT);
        final public int attachment;

        /**
         * @return the color attachment {@code offset} slots after this one
         *         ({@code COLOR_ATTACHMENT0.plus(2) == COLOR_ATTACHMENT2}) — stepping is defined
         *         for color attachments only and never silently walks into depth/stencil
         */
        public Attachment plus(int offset) {
            int index = ordinal() + offset;
            if (ordinal() > COLOR_ATTACHMENT7.ordinal() || index < 0 || index > COLOR_ATTACHMENT7.ordinal())
                throw new IllegalArgumentException(this + " plus " + offset + " is not a color attachment");
            return Attachment.values()[index];
        }
        Attachment(int attachmentConstant) { this.attachment = attachmentConstant; }
    }

	/**
	 * Attaches a renderbuffer. At flush the renderbuffer's own pending description (its storage) is
	 * applied first — which binds it to {@code GL_RENDERBUFFER} and leaves it bound, exactly as the
	 * raw-GL sequence you would have written by hand.
	 */
	public GLFramebuffer framebufferRenderbuffer(Attachment a, GLRenderbuffer buffer) {
		return enqueue(target -> {
			buffer.bindRenderbuffer(); // apply pending renderbufferStorage before attaching
			glFramebufferRenderbuffer(target, a.attachment, (GL_RENDERBUFFER), buffer.get());
		});
	}

	/**
	 * Attaches one texture level. At flush the texture's own pending description (storage,
	 * parameters) is applied first — which binds it to {@code t} and leaves it bound, exactly as
	 * the raw-GL sequence you would have written by hand.
	 */
	public GLFramebuffer framebufferTexture2D(Attachment a, GLTexture.Target t, GLTexture texture, int level) {
        return enqueue(fbTarget -> {
            texture.bindTexture(t); // apply pending texImage2D/texStorage2D so the attachment has storage
            glFramebufferTexture2D(fbTarget, a.attachment, t.target, texture.get(), level);
        });
	}

    public GLFramebuffer assertComplete() {
        enqueue(target->assertStatus(GL_FRAMEBUFFER_COMPLETE, glCheckFramebufferStatus(target)));
        return this;
    }

    public GLFramebuffer requireComplete() {
        enqueue(target->requireStatus(GL_FRAMEBUFFER_COMPLETE, glCheckFramebufferStatus(target)));
        return this;
    }

    /** Binds this framebuffer to the given target and applies all pending updates (leaves it bound). */
    public GLFramebuffer bindFramebuffer(Target t) {
		blush(t.target); return this;
	}

    public static enum Target {
        FRAMEBUFFER(GL_FRAMEBUFFER),
        READ_FRAMEBUFFER(GL_READ_FRAMEBUFFER),
        DRAW_FRAMEBUFFER(GL_DRAW_FRAMEBUFFER);

        public final int target;
        Target(int target) { this.target = target; }
    }



}
