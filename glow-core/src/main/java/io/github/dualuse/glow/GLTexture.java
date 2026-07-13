package io.github.dualuse.glow;

import io.github.dualuse.glow.data.FlowControl;
import io.github.dualuse.glow.data.TextureSource;
import io.github.dualuse.glow.model.ComponentType;
import io.github.dualuse.glow.model.PixelType;
import io.github.dualuse.glow.model.StorageType;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static io.github.dualuse.glow.GLMethods.*;
import static io.github.dualuse.glow.GLConstants.*;
import static java.lang.Math.min;
import static java.nio.ByteBuffer.allocateDirect;

/**
 * A wrapped OpenGL texture. Parameter and image-upload calls ({@link #texParameter},
 * {@link #texImage2D}, {@link #texStorage2D}, {@link #generateMipmap}, ...) are recorded on the
 * deferred queue of {@link GLObject} and applied when the texture is next bound via
 * {@link #bindTexture(Target)}.
 * <p>
 * Beyond thin wrapping, {@code GLTexture} carries the one substantial behaviour Glow keeps from its
 * production heritage: <b>bandwidth-throttled, resumable uploads</b>. A {@link FlowControl} meters
 * how many bytes may be transferred per flush; when a large image cannot be uploaded in one frame,
 * the remainder is re-{@code enqueue}d and finishes on subsequent binds — so a big asset never
 * stalls the render loop. With the default (unlimited) {@link FlowControl} this path is a plain,
 * single-shot {@code glTexImage2D}.
 * <p>
 * {@link #DEFAULT} wraps texture name {@code 0} (the unbound/default texture) — an
 * <em>adopted</em> name, which {@link #delete()} never releases.
 */
public class GLTexture extends GLObject {
    private static final FlowControl DEFAULT_TEXTURE_UPLOAD_FLOW_CONTROL = requested -> requested;
    private FlowControl constraint = DEFAULT_TEXTURE_UPLOAD_FLOW_CONTROL;

    /** Texture name {@code 0} — the unbound/default texture, an adopted name never deleted by Glow. */
    public final static GLTexture DEFAULT = new GLTexture(0);

    /** Creates a texture wrapper; the GL name is generated lazily at first bind. */
    public GLTexture() { };
    /** An alias sharing {@code other}'s name cell — both wrappers drive the same GL texture. */
    public GLTexture(GLTexture other) { super(other); }
    private GLTexture(int name) { super(name); }

    /// Object's abstract overloads
    @Override protected void bind(int target, int name) { glBindTexture(target,name); }
    @Override protected void generate(int[] names) { glGenTextures(names.length,names,0); }
    @Override protected void delete(int[] names) { glDeleteTextures(names.length,names,0); }
    @Override protected int binding(int target) { return glGetInteger(bindingParameterNameForTarget(target)); }

    /**
     * Sets the {@link FlowControl} that meters this texture's upload bandwidth per flush.
     * The default is unlimited (single-shot uploads). Explicit and opt-in — nothing throttles
     * unless you ask for it.
     */
    public GLTexture setFlow(FlowControl flow) { this.constraint = flow; return this; }

    /** Binds this texture to the given target and applies all pending updates (leaves it bound). */
    public GLTexture bindTexture(Target t) { blush(t.target); return this; }
    /** The texture targets a {@code GLTexture} can bind to. */
    public enum Target {
        /** the everyday 2D texture */
        TEXTURE_2D(GL_TEXTURE_2D),
        /** six 2D faces forming a cube (upload via {@link Face}) */
        TEXTURE_CUBE_MAP(GL_TEXTURE_CUBE_MAP),
        /** an array of 2D layers (ES 3.0+/desktop) */
        TEXTURE_2D_ARRAY(GL_TEXTURE_2D_ARRAY),
        /** a volume texture (ES 3.0+/desktop) */
        TEXTURE_3D(GL_TEXTURE_3D);

        /** The raw GL target enum. */
        public final int target;
        Target(int target) { this.target = target; }
    }

    /** The six cube map faces — image upload targets for a texture bound to {@code TEXTURE_CUBE_MAP}. */
    public enum Face {
        /** the +X face */ POSITIVE_X(GL_TEXTURE_CUBE_MAP_POSITIVE_X),
        /** the -X face */ NEGATIVE_X(GL_TEXTURE_CUBE_MAP_NEGATIVE_X),
        /** the +Y face */ POSITIVE_Y(GL_TEXTURE_CUBE_MAP_POSITIVE_Y),
        /** the -Y face */ NEGATIVE_Y(GL_TEXTURE_CUBE_MAP_NEGATIVE_Y),
        /** the +Z face */ POSITIVE_Z(GL_TEXTURE_CUBE_MAP_POSITIVE_Z),
        /** the -Z face */ NEGATIVE_Z(GL_TEXTURE_CUBE_MAP_NEGATIVE_Z);

        /** The raw GL image target enum. */
        public final int target;
        Face(int target) { this.target = target; }
    }


    /** set a texture parameter */
    public GLTexture texParameter(int pname, int param) { return enqueue(target->glTexParameteri(target,pname,param)); }

    /** Generates the mipmap chain from level 0 (deferred until the next bind). */
    public GLTexture generateMipmap() { return enqueue(GLMethods::glGenerateMipmap); }

    /** Uploads a source's full size at the given level (deferred until the next bind). */
    public GLTexture texImage2D(int level, StorageType internalFormat, TextureSource src) { return texImage2D(level, internalFormat, src.getTextureWidth(), src.getTextureHeight(), src); }
    /** Uploads a source at an explicit size — a smaller source initializes {@code width}×{@code height} and lands as a subimage. */
    public GLTexture texImage2D(int level, StorageType internalFormat, int width, int height, TextureSource src) { return enqueue(target -> texImage2D(target, level, internalFormat.value, width, height, src)); }
    /** Allocates immutable storage for all {@code levels} at once ({@code glTexStorage2D} — ES 3.0+/desktop; providers fall back where missing). */
    public GLTexture texStorage2D(int levels, StorageType internalFormat, int width, int height) { return enqueue(target -> glTexStorage2D(target, levels, internalFormat.value, width, height)); }

    /**
     * Allocates a level's storage without uploading pixels ({@code glTexImage2D} with {@code null}
     * data) — the ES2/GL2-compatible way to size a texture for FBO attachment or later
     * {@code texSubImage2D} writes. Format/type are explicit; Glow guesses nothing.
     */
    public GLTexture texImage2D(int level, StorageType internalFormat, int width, int height, PixelType format, ComponentType type) {
        return enqueue(target -> glTexImage2D(target, level, internalFormat.value, width, height, 0, format.value, type.value, null));
    }

    /** Uploads a source into one specific cube map face (bind the texture to {@code TEXTURE_CUBE_MAP}). */
    public GLTexture texImage2D(Face face, int level, StorageType internalFormat, TextureSource src) {
        return enqueue(target -> texImage2D(face.target, level, internalFormat.value, src.getTextureWidth(), src.getTextureHeight(), src));
    }
    /** Uploads a source into an existing level's rectangle at the origin. */
    public GLTexture texSubImage2D(int level, int width, int height, TextureSource src) { return texSubImage2D(level, 0,0, width, height, src); }

    /** Uploads a source's full size into an existing level, at the origin. */
    public GLTexture texSubImage2D(int level, TextureSource src) {
        return texSubImage2D(level, 0,0, src.getTextureWidth(), src.getTextureHeight(), src);
    }

    /** Uploads a source into an existing level's sub-rectangle (deferred until the next bind). */
    public GLTexture texSubImage2D(int level, int xOffset, int yOffset, int width, int height, TextureSource src) {
        return enqueue(target -> texSubImage2D(target, level, xOffset, yOffset, width, height, src));
    }

    ///////////////////////// TEXTURE UPLOADING ////////////////////////////////////////////////////

    /**
     * The upload scratch, one per thread: a GL thread is a heavyweight, long-lived thing, so each
     * keeps its own lazily allocated, grow-only staging buffer that lives and dies with it. No
     * bytes are allocated until a thread's first upload, and no lock is involved — matching the
     * single-context-per-thread threading contract (contexts on separate threads never share).
     */
    private static final ThreadLocal<ByteBuffer> TRANSFER = new ThreadLocal<>();

    /**
     * @return the calling thread's transfer scratch, cleared, with at least {@code capacity}
     *         bytes — reallocated at {@code capacity} when too small, dropping the outgrown
     *         buffer for the GC to claim (scratch content never survives an upload, so nothing
     *         is copied over)
     */
    static ByteBuffer transferBuffer(int capacity) {
        ByteBuffer scratch = TRANSFER.get();
        if (scratch == null || scratch.capacity() < capacity)
            TRANSFER.set(scratch = allocateDirect(capacity).order(ByteOrder.nativeOrder()));
        scratch.clear();
        return scratch;
    }

    /**
     * Transfers contents from TextureSource to a transferBuffer which is then used as source for glTexImage.
     * Deals with pixel alignment, texture size discrepancies, and texture streaming according to bandwidth constraints.
     **/
    protected void texImage2D(int target, int level, int internalFormat, int width, int height, TextureSource src) {
        int uploadWidth = min(width, src.getTextureWidth()), uploadHeight = min(height, src.getTextureHeight());
        int format = src.getFormat().value, type = src.getType().value;

        glPixelStorei(GL_UNPACK_ALIGNMENT, 1); // with alignment 1, lines are tightly packed
        int paddedBytesPerLine = src.getPixelStride()*uploadWidth;

        //compute the actual bufferSize needed to upload the portion of the source image with padded linesize in mind
        int requestedBufferSize = paddedBytesPerLine * uploadHeight;
        int allowedBufferSize = (int) constraint.allocate( requestedBufferSize );

        if (allowedBufferSize>=requestedBufferSize) {
            ByteBuffer transfer = transferBuffer(requestedBufferSize);

            //grab the upload region from the TextureSource (may or may not be the transfer scratch)
            ByteBuffer grabbed = src.grab(0, 0, uploadWidth, uploadHeight, transfer, paddedBytesPerLine);
            grabbed.flip();

            //if the uploaded texture image is smaller than the requested texture size
            if (uploadWidth<width || uploadHeight<height) { //initialize the texture at the requested size, then upload a subimage
                glTexImage2D(target, level, internalFormat, width, height, 0, format, type, null);
                glTexSubImage2D(target, level, 0, 0, uploadWidth, uploadHeight, format, type, grabbed );
            } else //initialize and upload the texture in one blow
                glTexImage2D(target, level, internalFormat, uploadWidth, uploadHeight, 0, format, type, grabbed );

        } else if (allowedBufferSize>0) { //if there are some upload permits
            //pad the allowedBufferSize to the next line (assuming there's no point in finer granularity than individual lines)
            int usedBufferSize = pad(allowedBufferSize, paddedBytesPerLine); //pad the allowedBufferSize to the line
            ByteBuffer transfer = transferBuffer(usedBufferSize);

            //compute and grab the lines to upload into the transfer scratch
            int linesToUpload = usedBufferSize/(uploadWidth*src.getPixelStride());
            ByteBuffer grabbedBuffer = src.grab(0, 0, uploadWidth, linesToUpload, transfer, paddedBytesPerLine);
            grabbedBuffer.flip();

            //initialize the texture at the requested size, then upload the section that flow control allows to be uploaded
            glTexImage2D(target, level, internalFormat, width, height, 0, format, type, null);
            glTexSubImage2D(target, level, 0, 0, uploadWidth, linesToUpload, format, type, grabbedBuffer);

            //issue a new texture update to upload the rest if possible
            //(resume against the captured image target — a cube face differs from the next flush's bind target)
            TextureSource cropped = src.crop(0, linesToUpload, src.getTextureWidth(),src.getTextureHeight()-linesToUpload);
            enqueue(bound -> texSubImage2D(target, level, 0, linesToUpload, uploadWidth, uploadHeight-linesToUpload, cropped) );
        } else {
            //no permits at all? then initialize texture at the requested size at least and schedule a texSubImage upload for next frame
            glTexImage2D(target, level, internalFormat, width, height, 0, format, type, null);
            enqueue(bound -> texSubImage2D(target, level, 0, 0, uploadWidth, uploadHeight, src) );
        }
    }

    /** (just like texImage2D but for texSubImage2D) */
    protected void texSubImage2D(int target, int level, int xOffset, int yOffset, int width, int height, TextureSource src ) {
        int uploadWidth = min(width, src.getTextureWidth()), uploadHeight = min(height, src.getTextureHeight());
        int format = src.getFormat().value, type = src.getType().value;

        glPixelStorei(GL_UNPACK_ALIGNMENT, 1); // with alignment 1, lines are tightly packed
        int paddedBytesPerLine = src.getPixelStride()*uploadWidth;

        int requestedBufferSize = paddedBytesPerLine * uploadHeight;
        int allowedBufferSize = (int) constraint.allocate( requestedBufferSize );

        if (allowedBufferSize>=requestedBufferSize) {
            ByteBuffer transfer = transferBuffer(requestedBufferSize);

            ByteBuffer grabbed = src.grab(0, 0, uploadWidth, uploadHeight, transfer, paddedBytesPerLine);
            grabbed.flip();

            glTexSubImage2D(target, level, xOffset, yOffset, uploadWidth, uploadHeight, format, type, grabbed); //then upload just that
        } else if (allowedBufferSize>0) { //if there are some upload permits
            int usedBufferSize = pad(allowedBufferSize, paddedBytesPerLine);
            ByteBuffer transfer = transferBuffer(usedBufferSize);

            int linesToUpload = usedBufferSize/(uploadWidth*src.getPixelStride());
            ByteBuffer grabbed = src.grab(0, 0, uploadWidth, linesToUpload, transfer, paddedBytesPerLine);

            grabbed.flip();
            glTexSubImage2D(target, level, xOffset, yOffset, uploadWidth, linesToUpload, format, type, grabbed);

            //(resume against the captured image target — a cube face differs from the next flush's bind target)
            TextureSource cropped = src.crop(0, linesToUpload, src.getTextureWidth(),src.getTextureHeight()-linesToUpload);
            enqueue(bound -> texSubImage2D(target, level, xOffset, yOffset+linesToUpload, uploadWidth, uploadHeight-linesToUpload, cropped) );
        } else
            enqueue(bound -> texSubImage2D(target, level, xOffset, yOffset, uploadWidth, uploadHeight, src) );
    }


    /////////////////////////////////////////// HELPER FUNCTIONS ///////////////////////////////////

    private static int pad(int value, int granularity) {
        return (value+granularity-1)/granularity*granularity;
    }

    private static int bindingParameterNameForTarget(int target) {
        switch (target) {
            case GL_TEXTURE_2D: return GL_TEXTURE_BINDING_2D;
            case GL_TEXTURE_CUBE_MAP: return GL_TEXTURE_BINDING_CUBE_MAP;
            case GL_TEXTURE_2D_ARRAY: return GL_TEXTURE_BINDING_2D_ARRAY;
            case GL_TEXTURE_3D: return GL_TEXTURE_BINDING_3D;
            default:
                throw new IllegalArgumentException();
        }
    }

}
