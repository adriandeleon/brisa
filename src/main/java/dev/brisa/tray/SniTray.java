package dev.brisa.tray;

import org.freedesktop.dbus.DBusPath;
import org.freedesktop.dbus.connections.impl.DBusConnection;
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder;
import org.freedesktop.dbus.exceptions.DBusException;
import org.freedesktop.dbus.interfaces.DBus;
import org.freedesktop.dbus.interfaces.Properties;
import org.freedesktop.dbus.types.UInt32;
import org.freedesktop.dbus.types.Variant;

import java.util.List;
import java.util.Map;

/// The Linux tray backend: a StatusNotifierItem on the session bus. Works wherever an
/// `org.kde.StatusNotifierWatcher` runs: KDE natively, GNOME with the AppIndicator
/// extension, on X11 and Wayland alike. Construction fails fast (no bus, no watcher)
/// so [Trays] can say why.
///
/// Lessons from Torrenta and Nux, found against a live bus: `Properties.Get` must
/// return the stored `Variant` itself, never its value (a raw list of structs can't be
/// re-wrapped once generics are erased); dbus-java `Tuple` subclasses must be generic
/// ([MenuPair]); and every exported method's return type must be exportable, or the
/// whole object silently isn't.
public final class SniTray implements BrisaTray {

    private static final System.Logger LOG = System.getLogger(SniTray.class.getName());
    private static final String PATH = "/StatusNotifierItem";

    private final DBusConnection conn;
    private final Item item;
    private final SniMenu.Impl menu;
    private final String busName;

    SniTray(TrayActions actions) throws DBusException {
        conn = DBusConnectionBuilder.forSessionBus().build();
        try {
            var dbus = conn.getRemoteObject("org.freedesktop.DBus", "/org/freedesktop/DBus", DBus.class);
            if (!dbus.NameHasOwner(StatusNotifierWatcher.BUS_NAME)) {
                throw new DBusException("No tray host is running"
                    + " (KDE has one; GNOME needs the AppIndicator extension).");
            }
            item = new Item(actions);
            conn.exportObject(PATH, item);
            menu = new SniMenu.Impl(actions);
            conn.exportObject(SniMenu.PATH, menu);
            busName = "org.kde.StatusNotifierItem-" + ProcessHandle.current().pid() + "-1";
            conn.requestBusName(busName);
            register();
            // Restarting gnome-shell drops every item; register again when the watcher returns.
            conn.addSigHandler(DBus.NameOwnerChanged.class, signal -> {
                if (StatusNotifierWatcher.BUS_NAME.equals(signal.name) && !signal.newOwner.isEmpty()) {
                    register();
                }
            });
        } catch (DBusException | RuntimeException e) {
            conn.disconnect();
            throw e;
        }
    }

    private void register() {
        try {
            var watcher = conn.getRemoteObject(StatusNotifierWatcher.BUS_NAME, StatusNotifierWatcher.OBJECT_PATH,
                StatusNotifierWatcher.class);
            watcher.RegisterStatusNotifierItem(busName);
        } catch (DBusException | RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "Tray registration failed: " + e.getMessage());
        }
    }

    @Override
    public void update(List<TrayImage> icons, String line) {
        if (!icons.isEmpty()) {
            item.pixmaps = icons.stream().map(SniPixmap::of).toList();
        }
        item.tooltip = new SniTooltip("", List.of(), "Brisa", line);
        int menuRevision = menu.setStatusLine(line);
        try {
            conn.sendMessage(new StatusNotifierItem.NewIcon(PATH));
            conn.sendMessage(new StatusNotifierItem.NewToolTip(PATH));
            if (menuRevision >= 0) {
                conn.sendMessage(new SniMenu.LayoutUpdated(SniMenu.PATH, new UInt32(menuRevision),
                    SniMenuModel.ROOT));
            }
        } catch (DBusException e) {
            LOG.log(System.Logger.Level.WARNING, "Tray update failed: " + e.getMessage());
        }
    }

    @Override
    public void dispose() {
        conn.disconnect();
    }

    @Override
    public String backend() {
        return "sni";
    }

    /// The exported D-Bus object: the SNI methods plus the properties the panel reads.
    public static final class Item implements StatusNotifierItem, Properties {

        private final TrayActions actions;
        private volatile List<SniPixmap> pixmaps = List.of();
        private volatile SniTooltip tooltip = new SniTooltip("", List.of(), "Brisa", "");

        Item(TrayActions actions) {
            this.actions = actions;
        }

        @Override
        public String getObjectPath() {
            return PATH;
        }

        @Override
        public void Activate(int x, int y) {
            actions.show().run();
        }

        @Override
        public void SecondaryActivate(int x, int y) {
            actions.show().run();
        }

        @Override
        public void ContextMenu(int x, int y) {
            // The panel fetches the menu through the Menu property instead.
        }

        @Override
        public void Scroll(int delta, String orientation) {}

        @SuppressWarnings("unchecked")
        @Override
        public <A> A Get(String interfaceName, String propertyName) {
            // The Variant itself: it carries an explicit signature, which struct lists need.
            return (A) GetAll(interfaceName).get(propertyName);
        }

        @Override
        public <A> void Set(String interfaceName, String propertyName, A value) {
            // read-only
        }

        @Override
        public Map<String, Variant<?>> GetAll(String interfaceName) {
            return Map.ofEntries(
                Map.entry("Category", new Variant<>("ApplicationStatus")),
                Map.entry("Id", new Variant<>("brisa")),
                Map.entry("Title", new Variant<>("Brisa")),
                Map.entry("Status", new Variant<>("Active")),
                Map.entry("WindowId", new Variant<>(new UInt32(0))),
                Map.entry("IconName", new Variant<>("")),
                Map.entry("IconPixmap", new Variant<>(pixmaps, "a(iiay)")),
                Map.entry("AttentionIconName", new Variant<>("")),
                Map.entry("AttentionIconPixmap", new Variant<>(List.<SniPixmap>of(), "a(iiay)")),
                Map.entry("OverlayIconName", new Variant<>("")),
                Map.entry("OverlayIconPixmap", new Variant<>(List.<SniPixmap>of(), "a(iiay)")),
                Map.entry("ToolTip", new Variant<>(tooltip, "(sa(iiay)ss)")),
                Map.entry("ItemIsMenu", new Variant<>(false)),
                Map.entry("IconThemePath", new Variant<>("")),
                Map.entry("Menu", new Variant<>(new DBusPath(SniMenu.PATH))));
        }
    }
}
