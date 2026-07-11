package io.github.dualuse.glow;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

/**
 * Thrown by the {@code glam-api} contract bindings when a GL method is called and no real
 * provider answered — i.e. the contract artifact itself is on the runtime classpath. Applications
 * need exactly one platform provider (e.g. {@code glam-opengl-lwjgl}, {@code glam-opengles-lwjgl},
 * {@code glam-opengles-android}) as a runtime dependency.
 * <p>
 * The message names both possible causes and, where the classpath can be enumerated, lists every
 * {@code GLMethods} it offers in resolution order — the first one is the one that answered.
 */
public class MissingProviderException extends UnsupportedOperationException {
    public MissingProviderException() {
        super(diagnosis());
    }

    private static String diagnosis() {
        StringBuilder message = new StringBuilder(
                "glam-api answered a GL call: no real GLAM provider is active. Add exactly one provider " +
                "(glam-opengl-lwjgl, glam-opengles-lwjgl, or glam-opengles-android) as a runtime dependency — " +
                "or, if one is already present, glam-api is shadowing it on the classpath: remove glam-api " +
                "from the runtime classpath (it belongs on the compile classpath only).");

        //best effort (mirrors glow-core's Glam.installed()): list every GLMethods the classpath
        //offers, in resolution order — the first one is the one that answered this call
        List<String> candidates = new ArrayList<>();
        try {
            ClassLoader loader = MissingProviderException.class.getClassLoader();
            if (loader != null) {
                Enumeration<URL> sources = loader.getResources("io/github/dualuse/glow/GLMethods.class");
                while (sources.hasMoreElements())
                    candidates.add(sources.nextElement().toString());
            }
        } catch (IOException ignored) { }

        if (!candidates.isEmpty()) {
            message.append(" GLMethods on this classpath, in resolution order (the first one answers):");
            for (String candidate : candidates)
                message.append(' ').append(candidate);
        }

        return message.toString();
    }
}
