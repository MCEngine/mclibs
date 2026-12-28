package io.github.mcengine.mclibs.common.log;

import java.util.UUID;

/**
 * Where entries come from.
 *
 * @param plugin        The name of the plugin.
 * @param pluginVersion Its version.
 * @param serverId      The game server.
 * @param instanceId    This run of the game server.
 */
public record LogOrigin(String plugin, String pluginVersion, UUID serverId, UUID instanceId) {
}
