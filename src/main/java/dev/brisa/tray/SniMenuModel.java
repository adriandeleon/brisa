package dev.brisa.tray;

import dev.brisa.util.Messages;
import org.freedesktop.dbus.types.Variant;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/// The tray menu as dbusmenu data: fixed ids and each item's properties. A disabled
/// status line (place, temperature, conditions), Show Brisa, Refresh, a separator, Quit.
///
/// The status line matters on GNOME: its AppIndicator extension shows SNI menus but
/// not SNI tooltips, so the menu is the one place the current weather surely appears.
final class SniMenuModel {

    static final int ROOT = 0;
    static final int STATUS = 1;
    static final int SHOW = 2;
    static final int REFRESH = 3;
    static final int SEPARATOR = 4;
    static final int QUIT = 5;

    static final List<Integer> ITEM_IDS = List.of(STATUS, SHOW, REFRESH, SEPARATOR, QUIT);

    private SniMenuModel() {}

    static Map<String, Variant<?>> propsFor(int id, String statusLine) {
        return switch (id) {
            case ROOT -> Map.of("children-display", new Variant<>("submenu"));
            case STATUS -> Map.of(
                "label", new Variant<>(statusLine),
                "enabled", new Variant<>(false));
            case SHOW -> Map.of("label", new Variant<>(Messages.get("tray.show")));
            case REFRESH -> Map.of("label", new Variant<>(Messages.get("tray.refresh")));
            case SEPARATOR -> Map.of("type", new Variant<>("separator"));
            case QUIT -> Map.of("label", new Variant<>(Messages.get("tray.quit")));
            default -> Map.of();
        };
    }

    /// The whole tree (root and its flat items) for GetLayout.
    static MenuLayout layout(String statusLine) {
        List<Variant<?>> children = new ArrayList<>();
        for (int id : ITEM_IDS) {
            children.add(new Variant<>(item(id, statusLine), MenuLayout.SIGNATURE));
        }
        return new MenuLayout(ROOT, propsFor(ROOT, statusLine), List.copyOf(children));
    }

    static MenuLayout item(int id, String statusLine) {
        return new MenuLayout(id, propsFor(id, statusLine), List.of());
    }
}
