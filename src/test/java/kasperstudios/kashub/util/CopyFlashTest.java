package kasperstudios.kashub.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("COPY button confirmation")
class CopyFlashTest {

    private static final long DURATION = 1500L;

    @Test
    @DisplayName("Only the copied snippet confirms, every other button keeps its idle label")
    void onlyCopiedSnippetConfirms() {
        CopyFlash flash = new CopyFlash();
        flash.record("player.jump()", "COPIED 1 LINE", 1000L, DURATION);

        // The regression: clicking one button used to flip every button to "COPIED".
        assertEquals("COPIED 1 LINE", flash.labelFor("player.jump()", "COPY", 1200L));
        assertEquals("COPY", flash.labelFor("player.stopMove()", "COPY", 1200L));
        assertEquals("COPY", flash.labelFor("inventory.drop(0)", "COPY", 1200L));
    }

    @Test
    @DisplayName("Confirmation expires after its duration")
    void expires() {
        CopyFlash flash = new CopyFlash();
        flash.record("player.jump()", "COPIED 1 LINE", 1000L, DURATION);

        assertTrue(flash.isActive("player.jump()", 1000L + DURATION - 1));
        assertFalse(flash.isActive("player.jump()", 1000L + DURATION));
        assertEquals("COPY", flash.labelFor("player.jump()", "COPY", 1000L + DURATION));
    }

    @Test
    @DisplayName("Copying a second snippet moves the confirmation")
    void secondCopyMovesConfirmation() {
        CopyFlash flash = new CopyFlash();
        flash.record("first()", "COPIED 1 LINE", 1000L, DURATION);
        flash.record("second()", "COPIED 2 LINES", 1100L, DURATION);

        assertEquals("COPY", flash.labelFor("first()", "COPY", 1200L));
        assertEquals("COPIED 2 LINES", flash.labelFor("second()", "COPY", 1200L));
    }

    @Test
    @DisplayName("Section-wide button confirms independently of per-method buttons")
    void sectionButtonIndependent() {
        CopyFlash flash = new CopyFlash();
        flash.record("System.print(1)\nSystem.print(2)", "COPIED 2 LINES", 1000L, DURATION);

        assertEquals("COPIED 2 LINES",
                flash.labelFor("System.print(1)\nSystem.print(2)", "COPY EXAMPLE", 1100L));
        assertEquals("COPY", flash.labelFor("System.print(1)", "COPY", 1100L));
    }

    @Test
    @DisplayName("Empty and null states never confirm anything")
    void nothingBeforeFirstCopy() {
        CopyFlash flash = new CopyFlash();
        assertFalse(flash.isActive("player.jump()", 1000L));
        assertEquals("COPY", flash.labelFor("player.jump()", "COPY", 1000L));
        assertEquals("COPY", flash.labelFor(null, "COPY", 1000L));
    }

    @Test
    @DisplayName("Clear removes the confirmation immediately")
    void clearResets() {
        CopyFlash flash = new CopyFlash();
        flash.record("player.jump()", "COPIED 1 LINE", 1000L, DURATION);
        flash.clear();

        assertFalse(flash.isActive("player.jump()", 1000L));
        assertEquals("COPY", flash.labelFor("player.jump()", "COPY", 1000L));
    }

    @Test
    @DisplayName("Zero duration never confirms")
    void zeroDuration() {
        CopyFlash flash = new CopyFlash();
        flash.record("player.jump()", "COPIED 1 LINE", 1000L, 0L);
        assertFalse(flash.isActive("player.jump()", 1000L));
    }
}
