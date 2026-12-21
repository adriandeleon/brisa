package dev.brisa.app;

import dev.brisa.domain.UnitSystem;
import dev.brisa.ui.HourCycle;
import dev.brisa.ui.forecast.DetailTile;
import javafx.beans.Observable;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;

import java.io.IOException;
import java.lang.System.Logger.Level;
import java.util.Objects;
import java.util.Set;

/// Live, observable settings. Every change is saved immediately.
public final class AppSettings {

    private static final System.Logger LOG = System.getLogger(AppSettings.class.getName());

    private final SettingsStore store;

    private final ObjectProperty<UnitSystem> units = new SimpleObjectProperty<>();
    private final ObjectProperty<ThemeFamily> theme = new SimpleObjectProperty<>();
    private final ObjectProperty<Appearance> appearance = new SimpleObjectProperty<>();
    private final ObjectProperty<HourCycle> hourCycle = new SimpleObjectProperty<>();
    private final BooleanProperty reduceMotion = new SimpleBooleanProperty();
    private final BooleanProperty integratedTitleBar = new SimpleBooleanProperty();
    private final BooleanProperty trayIcon = new SimpleBooleanProperty();
    private final BooleanProperty closeToTray = new SimpleBooleanProperty();
    /// Always an unmodifiable set: replace it to change it.
    private final ObjectProperty<Set<DetailTile>> hiddenTiles = new SimpleObjectProperty<>(Set.of());
    private final BooleanProperty showDayDetail = new SimpleBooleanProperty();

    public AppSettings(SettingsStore store) {
        this.store = Objects.requireNonNull(store);
        var initial = store.load();
        units.set(initial.units());
        theme.set(initial.theme());
        appearance.set(initial.appearance());
        hourCycle.set(initial.hourCycle());
        reduceMotion.set(initial.reduceMotion());
        integratedTitleBar.set(initial.integratedTitleBar());
        trayIcon.set(initial.trayIcon());
        closeToTray.set(initial.closeToTray());
        hiddenTiles.set(initial.hiddenTiles());
        showDayDetail.set(initial.showDayDetail());

        for (Observable o : new Observable[]{units, theme, appearance, hourCycle, reduceMotion, integratedTitleBar, trayIcon,
            closeToTray, hiddenTiles, showDayDetail}) {
            o.addListener(_ -> save());
        }
    }

    public Settings snapshot() {
        return new Settings(units.get(), theme.get(), appearance.get(), hourCycle.get(), reduceMotion.get(),
            integratedTitleBar.get(), trayIcon.get(), closeToTray.get(), hiddenTiles.get(), showDayDetail.get());
    }

    private void save() {
        try {
            store.save(snapshot());
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Could not save settings: " + e.getMessage());
        }
    }

    public ObjectProperty<UnitSystem> unitsProperty() { return units; }
    public ObjectProperty<ThemeFamily> themeProperty() { return theme; }
    public ObjectProperty<Appearance> appearanceProperty() { return appearance; }
    public ObjectProperty<HourCycle> hourCycleProperty() { return hourCycle; }
    public BooleanProperty reduceMotionProperty() { return reduceMotion; }
    public BooleanProperty integratedTitleBarProperty() { return integratedTitleBar; }
    public BooleanProperty trayIconProperty() { return trayIcon; }
    public BooleanProperty closeToTrayProperty() { return closeToTray; }
    public ObjectProperty<Set<DetailTile>> hiddenTilesProperty() { return hiddenTiles; }
    public BooleanProperty showDayDetailProperty() { return showDayDetail; }
}
