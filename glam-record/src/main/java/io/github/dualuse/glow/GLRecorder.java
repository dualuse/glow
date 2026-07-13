package io.github.dualuse.glow;

import java.nio.Buffer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The call log behind glam-record's {@link GLMethods} — what tests reset, configure and assert
 * against. Entries are formatted {@code name(arg,arg,...)} with {@link Buffer} arguments rendered
 * as {@code bytes:<remaining>} (for an upload, that is the byte count GL would consume) and
 * arrays as {@code type[length]}. Single-threaded, like the GL it stands in for.
 */
public final class GLRecorder {
    private GLRecorder() {}

    /** Every GL call in order, formatted as {@code name(arg,arg,...)}. */
    public static final List<String> CALLS = new ArrayList<>();

    /** What {@code glGetShaderiv(GL_COMPILE_STATUS)} reports — set {@code GL_FALSE} to test the failure path. */
    public static int compileStatus = 1;
    /** What {@code glGetProgramiv(GL_LINK_STATUS)} reports — set {@code GL_FALSE} to test the failure path. */
    public static int linkStatus = 1;
    /** What {@code glGetShaderInfoLog}/{@code glGetProgramInfoLog} return. */
    public static String infoLog = "recorded info log";

    private static int nextName = 1;
    private static final Map<String, Integer> locations = new LinkedHashMap<>();

    /** Wipes the log and restores names, locations and statuses to their defaults — call in {@code @Before}. */
    public static void reset() {
        CALLS.clear();
        locations.clear();
        nextName = 1;
        compileStatus = linkStatus = 1;
        infoLog = "recorded info log";
    }

    /** @return the logged calls whose text starts with {@code prefix}, in order */
    public static List<String> calls(String prefix) {
        List<String> matched = new ArrayList<>();
        for (String call : CALLS)
            if (call.startsWith(prefix)) matched.add(call);
        return matched;
    }

    /** @return the index of the first logged call starting with {@code prefix}, or {@code -1} */
    public static int firstIndexOf(String prefix) {
        for (int i = 0; i < CALLS.size(); i++)
            if (CALLS.get(i).startsWith(prefix)) return i;
        return -1;
    }

    /** GL object names count up from 1, per {@code glGen*}/{@code glCreate*} call. */
    static int nextName() { return nextName++; }

    /** Attribute/uniform locations count up from 0 in first-request order, stable per name. */
    static int location(String name) { return locations.computeIfAbsent(name, n -> locations.size()); }

    static void log(String method, Object... args) {
        StringBuilder sb = new StringBuilder(method).append('(');
        for (int i = 0; i < args.length; i++)
            sb.append(i == 0 ? "" : ",").append(format(args[i]));
        CALLS.add(sb.append(')').toString());
    }

    private static String format(Object arg) {
        if (arg == null) return "null";
        if (arg instanceof Buffer) return "bytes:" + ((Buffer) arg).remaining();
        if (arg instanceof int[]) return "int[" + ((int[]) arg).length + "]";
        if (arg instanceof float[]) return "float[" + ((float[]) arg).length + "]";
        if (arg instanceof byte[]) return "byte[" + ((byte[]) arg).length + "]";
        if (arg instanceof boolean[]) return "boolean[" + ((boolean[]) arg).length + "]";
        if (arg instanceof String) return "\"" + arg + "\"";
        return String.valueOf(arg);
    }
}
