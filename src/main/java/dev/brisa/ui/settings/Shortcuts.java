package dev.brisa.ui.settings;

import dev.brisa.util.Messages;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;

import java.util.List;

/// The app's keyboard shortcuts, defined once for both the scene accelerators and
/// the shortcuts overlay so the two can't drift apart.
public final class Shortcuts {

    private Shortcuts() {}

    public enum Action {
        SEARCH, REFRESH, PREVIOUS_PLACE, NEXT_PLACE, TOGGLE_SIDEBAR, PREFERENCES, SHORTCUTS, QUIT
    }

    /// @param keys all combinations that trigger the action; the first is shown in the overlay
    public record Shortcut(Action action, String description, List<KeyCombination> keys) {}

    private static KeyCombination ctrl(KeyCode code) {
        return new KeyCodeCombination(code, KeyCombination.SHORTCUT_DOWN);
    }

    public static final List<Shortcut> GLOBAL = List.of(
        new Shortcut(Action.SEARCH, Messages.get("shortcut.search"), List.of(ctrl(KeyCode.F), ctrl(KeyCode.L))),
        new Shortcut(Action.REFRESH, Messages.get("shortcut.refresh"), List.of(ctrl(KeyCode.R), new KeyCodeCombination(KeyCode.F5))),
        new Shortcut(Action.PREVIOUS_PLACE, Messages.get("shortcut.previousPlace"), List.of(ctrl(KeyCode.PAGE_UP))),
        new Shortcut(Action.NEXT_PLACE, Messages.get("shortcut.nextPlace"), List.of(ctrl(KeyCode.PAGE_DOWN))),
        new Shortcut(Action.TOGGLE_SIDEBAR, Messages.get("shortcut.toggleSidebar"), List.of(new KeyCodeCombination(KeyCode.F9))),
        new Shortcut(Action.PREFERENCES, Messages.get("shortcut.preferences"), List.of(ctrl(KeyCode.COMMA))),
        new Shortcut(Action.SHORTCUTS, Messages.get("shortcut.shortcuts"), List.of(ctrl(KeyCode.SLASH), new KeyCodeCombination(KeyCode.F1))),
        new Shortcut(Action.QUIT, Messages.get("shortcut.quit"), List.of(ctrl(KeyCode.Q)))
    );

    public static Shortcut of(Action action) {
        return GLOBAL.stream().filter(s -> s.action() == action).findFirst().orElseThrow();
    }

    /// The combination shown next to the action in menus and in the overlay.
    public static KeyCombination primaryKeys(Action action) {
        return of(action).keys().getFirst();
    }

    /// Shortcuts handled inside specific controls (listed in the overlay only).
    public static final List<String[]> CONTEXTUAL = List.of(
        new String[]{ctrl(KeyCode.DIGIT1).getDisplayText().replace("1", "1…9"), Messages.get("shortcut.goToPlace")},
        new String[]{Messages.get("key.searchKeys"), Messages.get("shortcut.searchKeys")},
        new String[]{Messages.get("key.delete"), Messages.get("shortcut.remove")},
        new String[]{"Alt+↑  Alt+↓", Messages.get("shortcut.reorder")},
        new String[]{"←  →", Messages.get("shortcut.scrollHourly")}
    );
}
