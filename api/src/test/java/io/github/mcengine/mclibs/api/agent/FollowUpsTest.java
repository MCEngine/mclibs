package io.github.mcengine.mclibs.api.agent;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FollowUpsTest {

    private final FollowUps followUps = new FollowUps();

    @Test
    void takesNothingBeforeTheProviderOpens() {
        assertFalse(this.followUps.offer("hello"));
        assertTrue(this.followUps.take().isEmpty());
    }

    @Test
    void handsEachMessageOverOnce() {
        AtomicInteger told = new AtomicInteger();
        this.followUps.open(told::incrementAndGet);

        assertTrue(this.followUps.offer("first"));
        assertTrue(this.followUps.offer("second"));

        assertEquals(2, told.get());
        assertEquals(List.of("first", "second"), this.followUps.take());
        assertTrue(this.followUps.take().isEmpty());
    }

    @Test
    void neverClosesOverAMessageNobodyTook() {
        this.followUps.open(() -> { });
        this.followUps.offer("wait");

        assertFalse(this.followUps.closeIfEmpty());
        this.followUps.take();

        assertTrue(this.followUps.closeIfEmpty());
        assertFalse(this.followUps.offer("late"));
    }
}
