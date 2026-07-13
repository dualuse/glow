package io.github.dualuse.glow.model;

import io.github.dualuse.glow.GLConstants;
import io.github.dualuse.glow.GLErrors;

import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Map;

/**
 * Reverse lookup from raw GL token values to their {@code GL_*} names, used to render readable
 * assertion and error messages ("Expected GL_FRAMEBUFFER_COMPLETE (was
 * GL_FRAMEBUFFER_INCOMPLETE_ATTACHMENT)" instead of hex soup). Populated once, lazily, by
 * reflecting over the {@link GLConstants}/{@link GLErrors} contract interfaces — debug-path only,
 * never on the render path.
 */
public class ValueLiterals {

    // will only be populated on first use (class initialization)
    /** Error value → {@code GLErrors} field name, resolved reflectively (error paths only). */
    protected final static Map<Integer,String> ERRORS = new ConstantsMap(GLErrors.class);
    /** Token value → {@code GLConstants} field name, resolved reflectively (error paths only). */
    protected final static Map<Integer,String> CONSTANTS = new ConstantsMap(GLConstants.class);

    /** @return the {@code GL_*} name of a constant token value, or its hex literal if unknown. */
    public static String constant(int value) { return CONSTANTS.get(value); }

    /** @return the {@code GL_*} name of an error/status value, or its hex literal if unknown. */
    public static String error(int value) { return ERRORS.get(value); }

    private static class ConstantsMap extends HashMap<Integer,String> {
        public ConstantsMap(Class<?> clazz) {
            for (var f : clazz.getDeclaredFields())
                if (f.getModifiers() == (Modifier.PUBLIC | Modifier.STATIC | Modifier.FINAL)) try {
                    this.put(Integer.class.cast(f.get(clazz)), f.getName());
                } catch (IllegalAccessException e) {
                    throw new RuntimeException(e);
                }
        }

        @Override
        public String get(Object o) {
            if (this.containsKey(o)) return super.get(o);
            else return "0x"+Integer.toHexString(Integer.class.cast(o));
        }
    }
}
