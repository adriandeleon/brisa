package dev.brisa.app;

import dev.brisa.domain.TemperatureMode;
import dev.brisa.domain.TemperatureUnit;
import dev.brisa.domain.UnitSystem;
import dev.brisa.ui.HourCycle;
import javafx.beans.Observable;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;

import java.io.IOException;
import java.lang.System.Logger.Level;
import java.util.Objects;

/// Live, observable settings. Every change is saved immediately.
public final class AppSettings {

    private static final System.Logger LOG = System.getLogger(AppSettings.class.getName());

    private final SettingsStore store;

    private final ObjectProperty<UnitSystem> units = new SimpleObjectProperty<>();
    private final ObjectProperty<TemperatureMode> temperature = new SimpleObjectProperty<>();
    private final ObjectProperty<TemperatureUnit> primaryTemperature = new SimpleObjectProperty<>();
    private final ObjectProperty<ThemeFamily> theme = new SimpleObjectProperty<>();
    private final ObjectProperty<Appearance> appearance = new SimpleObjectProperty<>();
    private final ObjectProperty<HourCycle> hourCycle = new SimpleObjectProperty<>();
    private final BooleanProperty reduceMotion = new SimpleBooleanProperty();
    private final BooleanProperty integratedTitleBar = new SimpleBooleanProperty();
    private final BooleanProperty trayIcon = new SimpleBooleanProperty();
    private final BooleanProperty closeToTray = new SimpleBooleanProperty();
    private final BooleanProperty dayDetail = new SimpleBooleanProperty();
    private final BooleanProperty detailTiles = new SimpleBooleanProperty();

    public AppSettings(SettingsStore store) {
        this.store = Objects.requireNonNull(store);
        var initial = store.load();
        units.set(initial.units());
        temperature.set(initial.temperature());
        primaryTemperature.set(initial.primaryTemperature());
        theme.set(initial.theme());
        appearance.set(initial.appearance());
        hourCycle.set(initial.hourCycle());
        reduceMotion.set(initial.reduceMotion());
        integratedTitleBar.set(initial.integratedTitleBar());
        trayIcon.set(initial.trayIcon());
        closeToTray.set(initial.closeToTray());
        dayDetail.set(initial.dayDetail());
        detailTiles.set(initial.detailTiles());

        // Choosing one scale also makes it the primary one, so "Both" starts from the last choice.
        temperature.addListener((_, _, mode) -> {
            if (mode != TemperatureMode.BOTH) {
                primaryTemperature.set(mode.primary(primaryTemperature.get()));
            }
        });

        for (Observable o : new Observable[]{units, temperature, primaryTemperature, theme, appearance, hourCycle, reduceMotion, integratedTitleBar, trayIcon,
            closeToTray, dayDetail, detailTiles}) {
            o.addListener(_ -> save());
        }
    }

    public Settings snapshot() {
        return new Settings(units.get(), temperature.get(), primaryTemperature.get(), theme.get(), appearance.get(), hourCycle.get(), reduceMotion.get(),
            integratedTitleBar.get(), trayIcon.get(), closeToTray.get(), dayDetail.get(), detailTiles.get());
    }

    private void save() {
        try {
            store.save(snapshot());
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Could not save settings: " + e.getMessage());
        }
    }

    public ObjectProperty<UnitSystem> unitsProperty() { return units; }
    public ObjectProperty<TemperatureMode> temperatureProperty() { return temperature; }
    /// The unit shown large when [#temperatureProperty()] is [TemperatureMode#BOTH].
    public ObjectProperty<TemperatureUnit> primaryTemperatureProperty() { return primaryTemperature; }
    public ObjectProperty<ThemeFamily> themeProperty() { return theme; }
    public ObjectProperty<Appearance> appearanceProperty() { return appearance; }
    public ObjectProperty<HourCycle> hourCycleProperty() { return hourCycle; }
    public BooleanProperty reduceMotionProperty() { return reduceMotion; }
    public BooleanProperty integratedTitleBarProperty() { return integratedTitleBar; }
    public BooleanProperty trayIconProperty() { return trayIcon; }
    public BooleanProperty closeToTrayProperty() { return closeToTray; }
    public BooleanProperty dayDetailProperty() { return dayDetail; }
    public BooleanProperty detailTilesProperty() { return detailTiles; }
}
