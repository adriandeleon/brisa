package dev.brisa.tray;

import dev.brisa.util.Messages;
import java.awt.EventQueue;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BaseMultiResolutionImage;
import java.awt.image.BufferedImage;
import java.util.List;

/// The AWT tray backend for Windows and macOS. AWT changes happen on the event
/// thread; the icon is a multi-resolution image so HiDPI trays get a crisp size. The
/// menu mirrors the D-Bus one: a disabled status line, Show Brisa, Refresh, Quit.
///
/// Needs AWT to be headful, which `BrisaApp.main` allows only where this backend is
/// used (see [Trays#needsAwt]).
public final class AwtTray implements BrisaTray {

    private final SystemTray tray;
    private final TrayIcon trayIcon;
    private final MenuItem statusItem;

    AwtTray(TrayActions actions) throws Exception {
        if (!SystemTray.isSupported()) {
            throw new UnsupportedOperationException(Messages.get("tray.problem.unsupported"));
        }
        tray = SystemTray.getSystemTray();

        statusItem = new MenuItem("Brisa");
        statusItem.setEnabled(false);
        var show = new MenuItem(Messages.get("tray.show"));
        show.addActionListener(_ -> actions.show().run());
        var refresh = new MenuItem(Messages.get("tray.refresh"));
        refresh.addActionListener(_ -> actions.refresh().run());
        var quit = new MenuItem(Messages.get("tray.quit"));
        quit.addActionListener(_ -> actions.quit().run());
        var menu = new PopupMenu();
        menu.add(statusItem);
        menu.addSeparator();
        menu.add(show);
        menu.add(refresh);
        menu.addSeparator();
        menu.add(quit);

        trayIcon = new TrayIcon(new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB), "Brisa", menu);
        trayIcon.setImageAutoSize(true);
        trayIcon.addActionListener(_ -> actions.show().run());
        trayIcon.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1 && e.getClickCount() == 1) {
                    actions.show().run();
                }
            }
        });
        // Add on the event thread, but fail construction right away if the desktop refuses.
        Exception[] failure = new Exception[1];
        EventQueue.invokeAndWait(() -> {
            try {
                tray.add(trayIcon);
            } catch (Exception e) {
                failure[0] = e;
            }
        });
        if (failure[0] != null) {
            throw failure[0];
        }
    }

    @Override
    public void update(List<TrayImage> icons, String line) {
        var image = multiResolution(icons);
        EventQueue.invokeLater(() -> {
            if (image != null) {
                trayIcon.setImage(image);
            }
            trayIcon.setToolTip(line);
            statusItem.setLabel(line);
        });
    }

    @Override
    public void dispose() {
        EventQueue.invokeLater(() -> tray.remove(trayIcon));
    }

    @Override
    public String backend() {
        return "awt";
    }

    private static BaseMultiResolutionImage multiResolution(List<TrayImage> icons) {
        if (icons.isEmpty()) {
            return null;
        }
        var variants = icons.stream()
            .sorted((a, b) -> Integer.compare(a.width(), b.width()))
            .map(icon -> {
                var image = new BufferedImage(icon.width(), icon.height(), BufferedImage.TYPE_INT_ARGB);
                image.setRGB(0, 0, icon.width(), icon.height(), icon.argb(), 0, icon.width());
                return image;
            })
            .toArray(BufferedImage[]::new);
        return new BaseMultiResolutionImage(variants);
    }
}
