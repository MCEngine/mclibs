package io.github.mcengine.mclibs.api.account;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AccountNamesTest {

    @Test
    void aTypedNameTakesTheStoredForm() {
        assertEquals("red-dragons-2", AccountNames.of("clan", " Red  Dragons-2 "));
        assertEquals("steve_01", AccountNames.of(AccountTypes.PLAYER, "Steve_01"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "a_b", "-a", "a-", "a--b", "é", "aaaaaaaaaabbbbbbbbbbccccccccccddd"})
    void otherTextIsNoName(String text) {
        assertThrows(IllegalArgumentException.class, () -> AccountNames.of("party", text));
    }
}
