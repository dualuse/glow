package io.github.dualuse.glow;

import static io.github.dualuse.glow.GLAM.GL_TEXTURE_2D;
import static io.github.dualuse.glow.GLAM.GL_TEXTURE_BINDING_2D;
import static io.github.dualuse.glow.GLAM.GL_TEXTURE_CUBE_MAP;
import static io.github.dualuse.glow.GLAM.GL_UNPACK_ALIGNMENT;
import static io.github.dualuse.glow.GLAM.glBindTexture;
import static io.github.dualuse.glow.GLAM.glDeleteTextures;
import static io.github.dualuse.glow.GLAM.glGenTextures;
import static io.github.dualuse.glow.GLAM.glGenerateMipmap;
import static io.github.dualuse.glow.GLAM.glPixelStorei;
import static io.github.dualuse.glow.GLAM.glTexImage2D;
import static io.github.dualuse.glow.GLAM.glTexParameteri;
import static io.github.dualuse.glow.GLAM.glTexSubImage2D;
import static io.github.dualuse.glow.GLAM.GL_TEXTURE_2D_ARRAY;
import static io.github.dualuse.glow.GLAM.GL_TEXTURE_3D;
import static io.github.dualuse.glow.GLAM.GL_TEXTURE_BINDING_3D;
import static io.github.dualuse.glow.GLAM.glTexStorage2D;
import static java.lang.Math.min;
import static java.nio.ByteBuffer.allocateDirect;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import io.github.dualuse.glow.data.FlowControl;
import io.github.dualuse.glow.data.TextureSource;
import io.github.dualuse.glow.GLAM;

public class GLTexture extends GLObject {
    private static final Monitor LOCK = new Monitor();
    private static final FlowControl DEFAULT_TEXTURE_UPLOAD_FLOW_CONTROL = requested -> requested;
    private FlowControl constraint = DEFAULT_TEXTURE_UPLOAD_FLOW_CONTROL;

    public final static GLTexture DEFAULT = new GLTexture(0);

    public GLTexture() { };
    public GLTexture(GLTexture other) { super(other); }
    private GLTexture(int name) { super(name); }

    /// Object's abstract overloads
    @Override protected void bind(int target, int name) {
        glBindTexture(target,name);
        checkError();
    }

    @Override protected void generate(int[] names) { glGenTextures(names.length,names,0); }
    @Override protected void delete(int[] names) { glDeleteTextures(names.length,names,0); }
    @Override protected int binding(int target) { return glGetInteger(bindingParameterNameForTarget(target)); }

    /** bind texture and apply pending updates. returns true if no updates pending */
    public boolean bindTexture(int target) { return super.bind(target); }

    /** set a texture parameter */
    public GLTexture postTexParameter(int pname, int param) { return post(target->glTexParameteri(target,pname,param)); }

    public GLTexture postGenerateMipmap() { return post(target->glGenerateMipmap(target)); }

    /** set a texture using a provided texture source */
    public GLTexture postTexImage2D(int level, TextureSource src) {
        return postTexImage2D(level, src.getFormat(), src.getTextureWidth(), src.getTextureHeight(), src);
    }

    /** set a texture using a provided texture source */
    public GLTexture postTexImage2D(int level, int internalFormat, TextureSource src) {
        return postTexImage2D(level, internalFormat, src.getTextureWidth(), src.getTextureHeight(), src);
    }

    public GLTexture postTexImage2D(int level, int internalFormat, int width, int height, TextureSource src) {
        return post(target -> texImage2D(target, level, internalFormat, width, height, src));
    }

    public GLTexture postTexStorage2D(int levels, int internalFormat, int width, int height) {
        return post(target -> glTexStorage2D(target, levels, internalFormat, width, height));
    }

    public GLTexture postTexSubImage2D(int level, int width, int height, TextureSource src) {
        return postTexSubImage2D(level, 0,0, width, height, src);
    }

    public GLTexture postTexSubImage2D(int level, TextureSource src) {
        return postTexSubImage2D(level, 0,0, src.getTextureWidth(), src.getTextureHeight(), src);
    }

    public GLTexture postTexSubImage2D(int level, int xOffset, int yOffset, int width, int height, TextureSource src) {
        return post(target -> texSubImage2D(target, level, xOffset, yOffset, width, height, src));
    }

    public GLTexture postReset() {
        return post(target->reset(target));
    }

    public GLTexture reset(int target) {
        delete(); //delete old texture name
        bind(target,get()); //bind new one
        return this;
    }

    ///////////////////////// TEXTURE UPLOADING ////////////////////////////////////////////////////

    static final private int INITIAL_BUFFER_CAPACITY = 10*1024*1024; // 10MB
    static private ByteBuffer transferBuffer = allocateDirect(INITIAL_BUFFER_CAPACITY).order(ByteOrder.nativeOrder());
    static private int UNPACK_ALIGNMENT = 4; //default is 4, but 8 is also cool.

    /**
     * Transfers contents from TextureSource to a transferBuffer which is then used as source for glTexImage.
     * Deals with pixel alignment, texture size discrepancies, and texture streaming according to bandwidth constraints.
     **/
    public void texImage2D(int target, int level, int internalFormat, int width, int height, TextureSource src) {
        int uploadWidth = min(width, src.getTextureWidth()), uploadHeight = min(height, src.getTextureHeight());

        glPixelStorei(GL_UNPACK_ALIGNMENT, UNPACK_ALIGNMENT); //set unpack alignment and handle it
        int paddedBytesPerLine = pad(src.getBitsPerPixel()/8*uploadWidth, UNPACK_ALIGNMENT);

        //compute the actual bufferSize needed to upload the portion of the source image with padded linesize in mind
        int requestedBufferSize = paddedBytesPerLine * uploadHeight;
        int allowedBufferSize = (int) constraint.allocate( requestedBufferSize );

        if (allowedBufferSize>=requestedBufferSize) synchronized (LOCK) {
            transferBuffer = ensureCapacity(transferBuffer, requestedBufferSize, DEFAULT_REALLOCATION_GROWTH);
            transferBuffer.clear();

            //grab the upload region from the TextureSource (may or may not be transferBuffer)
            ByteBuffer grabbed = src.grab(0, 0, uploadWidth, uploadHeight, transferBuffer, paddedBytesPerLine);
            grabbed.flip();

            //if the uploaded texture image is smaller than the requested texture size
            if (uploadWidth<width || uploadHeight<height) { //initialize the texture in memory, then upload a subimage
                glTexImage2D(target, level, internalFormat, uploadWidth, uploadHeight, 0, src.getFormat(), src.getType(), null);
                glTexSubImage2D(target, level, 0, 0, uploadWidth, uploadHeight, src.getFormat(), src.getType(), grabbed );
            } else //initialize and upload the texture in one blow
                glTexImage2D(target, level, internalFormat, uploadWidth, uploadHeight, 0, src.getFormat(), src.getType(), grabbed );

        } else if (allowedBufferSize>0) synchronized (LOCK) { //if there are some upload permits
            //pad the allowedBufferSize to the next line (assuming there's no point in finer granularity than individual lines)
            int usedBufferSize = pad(allowedBufferSize, paddedBytesPerLine); //pad the allowedBufferSize to the line
            transferBuffer = ensureCapacity(transferBuffer, usedBufferSize, DEFAULT_REALLOCATION_GROWTH);
            transferBuffer.clear();

            //compute and grab the lines to upload into the transferbuffer
            int linesToUpload = usedBufferSize/(uploadWidth*src.getBitsPerPixel()/8);
            ByteBuffer grabbedBuffer = src.grab(0, 0, uploadWidth, linesToUpload, transferBuffer, paddedBytesPerLine);
            grabbedBuffer.flip();

            //initialize the texture, then upload the section that flow control allows to be uploaded
            glTexImage2D(target, level, internalFormat, uploadWidth, uploadHeight, 0, src.getFormat(), src.getType(), null);
            glTexSubImage2D(target, level, 0, 0, uploadWidth, linesToUpload, src.getFormat(), src.getType(), grabbedBuffer);

            //issue a new texture update to upload the rest if possible
            TextureSource cropped = src.crop(0, linesToUpload, src.getTextureWidth(),src.getTextureHeight()-linesToUpload);
            post(trgt -> texSubImage2D(trgt, level, 0, linesToUpload, uploadWidth, uploadHeight-linesToUpload, cropped) );
        } else {
            //no permits at all? then initialize texture at least and schedule a texSubImage upload for next frame
            glTexImage2D(target, level, internalFormat, uploadWidth, uploadHeight, 0, src.getFormat(), src.getType(), null);
            post(trgt -> texSubImage2D(trgt, level, 0, 0, uploadWidth, uploadHeight, src) );
        }
    }

    /** (just like texImage2D but for texSubImage2D) */
    private void texSubImage2D(int target, int level, int xOffset, int yOffset, int width, int height, TextureSource src ) {
        int uploadWidth = min(width, src.getTextureWidth()), uploadHeight = min(height, src.getTextureHeight());

        glPixelStorei(GL_UNPACK_ALIGNMENT, UNPACK_ALIGNMENT); //set unpack alignment and handle it
        int paddedBytesPerLine = pad(src.getBitsPerPixel()/8*uploadWidth, UNPACK_ALIGNMENT);

        int requestedBufferSize = paddedBytesPerLine * uploadHeight;
        int allowedBufferSize = (int) constraint.allocate( requestedBufferSize );

        if (allowedBufferSize>=requestedBufferSize) synchronized (LOCK) {
            transferBuffer = ensureCapacity(transferBuffer, requestedBufferSize, DEFAULT_REALLOCATION_GROWTH);
            transferBuffer.clear();

            ByteBuffer grabbed = src.grab(0, 0, uploadWidth, uploadHeight, transferBuffer, paddedBytesPerLine);
            grabbed.flip();

            glTexSubImage2D(target, level, xOffset, yOffset, uploadWidth, uploadHeight, src.getFormat(), src.getType(), grabbed); //then upload just that
        } else if (allowedBufferSize>0) { //if there are some upload permits
            int usedBufferSize = pad(allowedBufferSize, paddedBytesPerLine);

            transferBuffer = ensureCapacity(transferBuffer, usedBufferSize, DEFAULT_REALLOCATION_GROWTH);
            transferBuffer.clear();

            int linesToUpload = usedBufferSize/(uploadWidth*src.getBitsPerPixel()/8);
            ByteBuffer grabbed = src.grab(0, 0, uploadWidth, linesToUpload, transferBuffer, paddedBytesPerLine);

            grabbed.flip();
            glTexSubImage2D(target, level, xOffset, yOffset, uploadWidth, linesToUpload, src.getFormat(), src.getType(), grabbed);

            TextureSource cropped = src.crop(0, linesToUpload, src.getTextureWidth(),src.getTextureHeight()-linesToUpload);
            post(trgt -> texSubImage2D(trgt, level, xOffset, yOffset+linesToUpload, uploadWidth, uploadHeight-linesToUpload, cropped) );
        } else
            post(trgt -> texSubImage2D(trgt, level, xOffset, yOffset, uploadWidth, uploadHeight, src) );
    }


    /////////////////////////////////////////// HELPER FUNCTIONS ///////////////////////////////////

    final private double DEFAULT_REALLOCATION_GROWTH = 1.337;
    private ByteBuffer ensureCapacity( ByteBuffer buf, int sizeAtLeast, double growth ) {
        if (buf!=null && buf.capacity()>sizeAtLeast)
            return buf;

        int actualSize = (int) ( sizeAtLeast * growth );
        ByteBuffer newBuf = allocateDirect(actualSize).order(ByteOrder.nativeOrder());

        if (buf!=null) {
            buf.flip();
            newBuf.put( buf );
        }

        return newBuf;
    }

    private static int pad(int value, int granularity) {
        return (value+granularity-1)/granularity*granularity;
    }

    private static int bindingParameterNameForTarget(int target) {
        switch (target) {
            case GL_TEXTURE_2D: return GL_TEXTURE_BINDING_2D;
            case GL_TEXTURE_CUBE_MAP: return GL_TEXTURE_CUBE_MAP;
            case GL_TEXTURE_2D_ARRAY: return GL_TEXTURE_2D_ARRAY;
            case GL_TEXTURE_3D: return GL_TEXTURE_BINDING_3D;
            default:
                throw new IllegalArgumentException();
        }
    }

}
