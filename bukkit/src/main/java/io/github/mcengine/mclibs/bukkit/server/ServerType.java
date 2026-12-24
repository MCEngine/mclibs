package io.github.mcengine.mclibs.bukkit.server;

import java.util.function.Predicate;

/**
 * The server software a plugin runs on. A fork counts as what it is built on.
 *
 * <p>To run work on the right thread, use a scheduler of
 * {@link io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers} instead
 * of asking for the type.</p>
 */
public enum ServerType {

    /** SpigotMC. */
    SPIGOT("Spigot"),
    /** PaperMC. */
    PAPER("Paper"),
    /** Folia, where each region has its own thread. */
    FOLIA("Folia");

    /** The class only Folia and its forks have. */
    static final String FOLIA_CLASS = "io.papermc.paper.threadedregions.RegionizedServer";
    /** A class Paper has and Spigot does not. */
    static final String PAPER_CLASS = "io.papermc.paper.event.player.AsyncChatEvent";

    private static final ServerType CURRENT = detect(ServerType::exists);

    private final String displayName;

    ServerType(String displayName) {
        this.displayName = displayName;
    }

    /** {@return the software of the running server} */
    public static ServerType current() {
        return CURRENT;
    }

    /** {@return the name to show, such as {@code Paper}} */
    public String displayName() {
        return this.displayName;
    }

    static ServerType detect(Predicate<String> classExists) {
        // Folia is built on Paper and has its classes too.
        if (classExists.test(FOLIA_CLASS)) {
            return FOLIA;
        }
        return classExists.test(PAPER_CLASS) ? PAPER : SPIGOT;
    }

    private static boolean exists(String className) {
        try {
            Class.forName(className, false, ServerType.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
