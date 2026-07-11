package io.github.dualuse.glow;

import java.io.IOException;
import java.net.URL;
import java.security.CodeSource;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

/**
 * Diagnostics for the GLAM provider swap — answers "who is answering my GL calls?".
 * <p>
 * Every glam artifact ships the same class, {@code io.github.dualuse.glow.GLMethods}, and the JVM
 * resolves all GL calls against the <em>first</em> one it finds on the classpath. That is the
 * whole trick behind Glow's zero-cost backend swap — and it comes with two rules this class helps
 * diagnose when they are broken:
 * <ul>
 *   <li><b>Exactly one provider on the runtime classpath.</b> With two — or with {@code glam-api}
 *       leaked onto the runtime classpath — whichever comes first silently wins.
 *       {@link #installed()} lists every candidate in resolution order; {@link #active()} names
 *       the winner.</li>
 *   <li><b>Classpath only, no JPMS module path.</b> glow-core and the glam artifacts share one
 *       Java package by design; the module path rejects that as a split package.</li>
 * </ul>
 * Nothing here runs on any render path. {@code GLObject} logs {@link #active()} once at
 * {@code CONFIG} level when Glow objects first load — silent unless logging is configured.
 */
public final class Glam {
    private Glam() { }

    /**
     * @return who answers GL calls: the loaded {@code GLMethods} class and its code-source
     *         location — or, if no glam artifact is on the runtime classpath at all, a hint
     *         saying what to add
     */
    public static String active() {
        try {
            CodeSource source = GLMethods.class.getProtectionDomain().getCodeSource();
            return "GL calls resolve to " + GLMethods.class.getName() + " from "
                    + (source != null && source.getLocation() != null ? source.getLocation() : "<unknown code source>");
        } catch (NoClassDefFoundError missing) {
            return "no GLMethods class on the runtime classpath — add exactly one GLAM provider "
                    + "(glam-opengl-lwjgl, glam-opengles-lwjgl, or glam-opengles-android)";
        }
    }

    /**
     * @return the location of every {@code GLMethods} the classpath offers, in resolution order —
     *         the first entry is the one that answers. Empty when the classpath cannot be
     *         enumerated (e.g. classes inside an Android dex are not listable as resources).
     */
    public static List<String> installed() {
        List<String> locations = new ArrayList<>();
        try {
            ClassLoader loader = Glam.class.getClassLoader();
            if (loader != null) {
                Enumeration<URL> candidates = loader.getResources("io/github/dualuse/glow/GLMethods.class");
                while (candidates.hasMoreElements())
                    locations.add(candidates.nextElement().toString());
            }
        } catch (IOException ignored) { } //best effort — an unreadable classpath entry just goes unlisted
        return locations;
    }
}
