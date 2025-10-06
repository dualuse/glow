package io.github.dualuse.glow.model;

import io.github.dualuse.glow.GLConstants;
import io.github.dualuse.glow.GLErrors;

import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Map;

public class ValueLiterals {

    // will only be populated on first use
    protected final static Map<Integer,String> ERRORS = new ConstantsMap(GLErrors.class);
    protected final static Map<Integer,String> CONSTANTS = new ConstantsMap(GLConstants.class);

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
            if (this.containsKey(o)) return this.get(o);
            else return "0x"+Integer.toHexString(Integer.class.cast(o));
        }
    }
}
