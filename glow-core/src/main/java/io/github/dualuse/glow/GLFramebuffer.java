package io.github.dualuse.glow;

import static io.github.dualuse.glam.GLES20.GL_FRAMEBUFFER;
import static io.github.dualuse.glam.GLES20.GL_FRAMEBUFFER_BINDING;
import static io.github.dualuse.glam.GLES20.GL_FRAMEBUFFER_COMPLETE;
import static io.github.dualuse.glam.GLES20.GL_FRAMEBUFFER_INCOMPLETE_ATTACHMENT;
import static io.github.dualuse.glam.GLES20.GL_FRAMEBUFFER_INCOMPLETE_MISSING_ATTACHMENT;
import static io.github.dualuse.glam.GLES20.GL_FRAMEBUFFER_UNSUPPORTED;
import static io.github.dualuse.glam.GLES20.GL_RENDERBUFFER;
import static io.github.dualuse.glam.GLES20.glBindFramebuffer;
import static io.github.dualuse.glam.GLES20.glCheckFramebufferStatus;
import static io.github.dualuse.glam.GLES20.glDeleteFramebuffers;
import static io.github.dualuse.glam.GLES20.glFramebufferRenderbuffer;
import static io.github.dualuse.glam.GLES20.glFramebufferTexture2D;
import static io.github.dualuse.glam.GLES20.glGenFramebuffers;
import static io.github.dualuse.glam.GLES30.GL_FRAMEBUFFER_INCOMPLETE_MULTISAMPLE;
import static io.github.dualuse.glam.GLES32.GL_FRAMEBUFFER_INCOMPLETE_LAYER_TARGETS;

public class GLFramebuffer extends GLObject {
	public GLFramebuffer() { }
	public GLFramebuffer(GLFramebuffer that) { super(that); }


	// Object's overrides
	@Override protected void bind(int target, int name) { glBindFramebuffer(target,name); }
	@Override protected void generate(int[] names) { glGenFramebuffers(names.length,names,0); }
	@Override protected void delete(int[] names) { glDeleteFramebuffers(names.length,names,0); }
	@Override protected int binding(int target) { return glGetInteger(GL_FRAMEBUFFER_BINDING); }

	public GLFramebuffer postFramebufferRenderbuffer(int attachment, GLRenderbuffer buffer) {
		return post( target -> glFramebufferRenderbuffer(target, attachment, (GL_RENDERBUFFER), buffer.get()));
	}

	public GLFramebuffer postFramebufferTexture2D(int attachment, int texTarget, GLTexture texture, int level) {
		return post( fbTarget -> texture.bind(texTarget, ()->glFramebufferTexture2D(fbTarget, attachment, texTarget, texture.get(), level) ));
	}

	public boolean bindFramebuffer(int target) {
		return bind(target);
	}

	@Override
	public boolean bind(int target) {
		super.bind(target);
		int status = glCheckFramebufferStatus(GL_FRAMEBUFFER);
//		if (status!=GL_FRAMEBUFFER_COMPLETE)
//			throw new RuntimeException(stringForFramebufferStatus(status));

		return status == GL_FRAMEBUFFER_COMPLETE;
	}

	////////////////////
	private static String stringForFramebufferStatus(int s) {
		switch (s) {
		case GL_FRAMEBUFFER_INCOMPLETE_ATTACHMENT: return ("INCOMPLETE_ATTACHMENT");
		case GL_FRAMEBUFFER_INCOMPLETE_MISSING_ATTACHMENT: return ("INCOMPLETE_MISSING_ATTACHMENT");
		case GL_FRAMEBUFFER_INCOMPLETE_LAYER_TARGETS: return ("INCOMPLETE_LAYER_TARGETS");
		case GL_FRAMEBUFFER_INCOMPLETE_MULTISAMPLE: return "INCOMPLETE_MULTISAMPLE";
		case GL_FRAMEBUFFER_UNSUPPORTED: return ("UNSUPPORTED");
		case GL_FRAMEBUFFER_COMPLETE: return ("COMPLETE");
		case 0: return ("NO FRAMEBUFFER BOUND");
		default: return "UNKNOWN: "+s;
		}
	}
}
