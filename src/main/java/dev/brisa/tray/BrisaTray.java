package dev.brisa.tray;

import java.util.List;

/// A platform tray (or menu-bar) icon. May be called from any thread.
public interface BrisaTray {

    /// Replaces the icon and the status line (the tooltip and the menu's first item).
    ///
    /// @param icons the same picture at several sizes; each backend picks what it needs
    void update(List<TrayImage> icons, String line);

    /// Removes the icon; the instance is dead afterwards.
    void dispose();

    /// The backend's name, for the log.
    String backend();
}
