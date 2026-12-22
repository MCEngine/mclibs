package io.github.mcengine.mclibs.api.account;

import io.github.mcengine.mclibs.api.agent.ToolCaller;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccountTest {

    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Test
    void acceptsOnlyTypesTheTableCanStore() {
        assertTrue(AccountTypes.isValid("clan_2"));
        assertTrue(AccountTypes.isValid("a".repeat(50)));
        assertFalse(AccountTypes.isValid("a".repeat(51)));
        assertFalse(AccountTypes.isValid("Player"));
        assertFalse(AccountTypes.isValid("2clan"));
        assertFalse(AccountTypes.isValid(null));
        assertThrows(IllegalArgumentException.class, () -> new Account("bad type", ID));
    }

    @Test
    void aCallerIsAPlayerOnlyWithAWellFormedUuid() {
        assertEquals(Optional.of(ID), ToolCaller.player(ID).playerUuid());
        assertEquals(Optional.empty(), new ToolCaller("player", "not-a-uuid").playerUuid());
        assertEquals(Optional.empty(), new ToolCaller("player", null).playerUuid());
        assertEquals(Optional.empty(), ToolCaller.SERVER.playerUuid());
        assertTrue(ToolCaller.SERVER.isServer());
        assertFalse(new ToolCaller(null, null).isServer());
    }
}
