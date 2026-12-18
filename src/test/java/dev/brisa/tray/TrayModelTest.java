package dev.brisa.tray;

import org.freedesktop.dbus.types.Variant;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrayModelTest {

    @Test
    void pixelsGoOutInNetworkByteOrder() {
        var image = new TrayImage(2, 1, new int[]{0x80112233, 0xFF000000});
        assertArrayEquals(new byte[]{(byte) 0x80, 0x11, 0x22, 0x33, (byte) 0xFF, 0, 0, 0},
            image.toNetworkOrderBytes());
        assertThrows(IllegalArgumentException.class, () -> new TrayImage(2, 2, new int[3]));
    }

    @Test
    void awtIsNeededOnlyForAWantedTrayOffLinux() {
        assertFalse(Trays.needsAwt(true, "Linux"));
        assertTrue(Trays.needsAwt(true, "Windows 11"));
        assertTrue(Trays.needsAwt(true, "Mac OS X"));
        assertFalse(Trays.needsAwt(false, "Windows 11"));
    }

    @Test
    void menuShowsTheStatusLineDisabled() {
        var layout = SniMenuModel.layout("Madrid · 21° · Clear");
        assertEquals(SniMenuModel.ITEM_IDS.size(), layout.children.size());
        var status = SniMenuModel.propsFor(SniMenuModel.STATUS, "Madrid · 21° · Clear");
        assertEquals("Madrid · 21° · Clear", status.get("label").getValue());
        assertEquals(false, status.get("enabled").getValue());
    }

    @Test
    void menuClicksRunTheirActions() {
        var shown = new AtomicInteger();
        var refreshed = new AtomicInteger();
        var quit = new AtomicInteger();
        var menu = new SniMenu.Impl(new TrayActions(shown::incrementAndGet, refreshed::incrementAndGet,
            quit::incrementAndGet));

        menu.Event(SniMenuModel.SHOW, "clicked", new Variant<>(""), null);
        menu.Event(SniMenuModel.REFRESH, "clicked", new Variant<>(""), null);
        menu.Event(SniMenuModel.REFRESH, "hovered", new Variant<>(""), null);
        menu.Event(SniMenuModel.QUIT, "clicked", new Variant<>(""), null);

        assertEquals(1, shown.get());
        assertEquals(1, refreshed.get());
        assertEquals(1, quit.get());
    }

    @Test
    void statusLineChangesBumpTheRevision() {
        var menu = new SniMenu.Impl(new TrayActions(() -> {}, () -> {}, () -> {}));
        int first = menu.setStatusLine("Oslo · 2°");
        assertTrue(first > 1);
        assertEquals(-1, menu.setStatusLine("Oslo · 2°"), "unchanged line keeps the revision");
    }
}
