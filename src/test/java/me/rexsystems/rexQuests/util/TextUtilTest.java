package me.rexsystems.rexQuests.util;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TextUtilTest {

    @Test
    void timeShowsTwoLargestUnits() {
        assertEquals("2d 5h", TimeFormat.format(Duration.ofDays(2).plusHours(5).plusMinutes(30)));
        assertEquals("14m 3s", TimeFormat.format(Duration.ofMinutes(14).plusSeconds(3)));
        assertEquals("1h", TimeFormat.format(Duration.ofHours(1).plusSeconds(20)));
        assertEquals("0s", TimeFormat.format(Duration.ofSeconds(-5)));
        assertEquals("45s", TimeFormat.format(Duration.ofSeconds(45)));
    }

    @Test
    void progressBar() {
        assertEquals("<g>###<x>#######", ProgressBar.render(3, 10, 10, "#", "<g>", "<x>"));
        assertEquals("<g>##########", ProgressBar.render(50, 10, 10, "#", "<g>", "<x>"));
        assertEquals("<x>##########", ProgressBar.render(0, 10, 10, "#", "<g>", "<x>"));
        assertEquals(33, ProgressBar.percent(1, 3));
        assertEquals(100, ProgressBar.percent(5, 3));
        assertEquals(0, ProgressBar.percent(-1, 3));
    }

    @Test
    void rawTokensKeepTags() {
        assertEquals("<green>Miner done", TextParser.applyRaw("{name} done", java.util.Map.of("name", "<green>Miner")));
    }
}
