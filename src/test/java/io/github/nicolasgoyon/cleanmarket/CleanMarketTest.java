package io.github.nicolasgoyon.cleanmarket;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CleanMarketTest {
    @Test
    void modIdIsCleanMarket() {
        assertEquals("cleanmarket", CleanMarket.MOD_ID);
    }
}
