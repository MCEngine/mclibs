package io.github.mcengine.mclibs.api.agent;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AgentsSettingsTest {

    /** Answers {@code model} with the modality's key in capitals and {@code token} with a key. */
    private static final Optional<AgentService> SERVICE = Optional.of((AgentService) Proxy.newProxyInstance(
            AgentService.class.getClassLoader(), new Class<?>[] {AgentService.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "model" -> " Vendor/" + args[0] + " ";
                case "token" -> " server-key ";
                default -> throw new UnsupportedOperationException(method.getName());
            }));

    @Test
    void unsetValuesDeferToTheService() {
        AgentsSettings settings = new AgentsSettings(" ", null);

        assertTrue(settings.globalToken());
        assertTrue(settings.globalModel(Modality.TEXT));
        assertEquals("vendor/text", settings.resolveModel(Modality.TEXT, SERVICE));
        assertEquals("server-key", settings.resolveToken(SERVICE));
        assertEquals("", settings.resolveModel(Modality.TEXT, Optional.empty()));
        assertEquals("", settings.resolveToken(Optional.empty()));
    }

    @Test
    void ownValuesWin() {
        AgentsSettings settings = new AgentsSettings(" own-key ", Map.of(Modality.TEXT, " Own/Model "));

        assertEquals("own/model", settings.resolveModel(Modality.TEXT, SERVICE));
        assertEquals("own-key", settings.resolveToken(SERVICE));
        assertEquals("vendor/image", settings.resolveModel(Modality.IMAGE, SERVICE));
    }

    @Test
    void theKeyIsNeverPrinted() {
        assertFalse(new AgentsSettings("own-key", null).toString().contains("own-key"));
        assertFalse(AgentRequest.of(ToolCaller.SERVER, "m", "p").withToken("own-key").toString().contains("own-key"));
    }
}
