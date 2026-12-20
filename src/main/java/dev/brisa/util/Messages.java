package dev.brisa.util;

import java.lang.System.Logger.Level;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/// The app's user-visible text, from `dev/brisa/i18n/messages*.properties`.
///
/// English is the base bundle; a translation is one more file next to it
/// (`messages_es.properties`, …), picked by the display locale. A missing key
/// shows the key itself and is logged once, so a gap in a translation never
/// breaks the UI.
///
/// Values read with [#format] are [MessageFormat] patterns: `{0}` placeholders,
/// and a literal apostrophe written twice (`Couldn''t`). Values read with [#get]
/// are plain text.
///
/// Arguments are passed already formatted, as strings: numbers through
/// [dev.brisa.domain.UnitFormatter] (the FORMAT locale's digits and separators),
/// dates and times through `TimeFormats`. Messages pick the language (the DISPLAY
/// locale); the formatters pick how numbers look, as the user's region settings ask.
/// Avoid `{0,number}` in patterns, which would format in the DISPLAY locale instead.
public final class Messages {

    private static final System.Logger LOG = System.getLogger(Messages.class.getName());
    private static final String BUNDLE = "dev.brisa.i18n.messages";
    private static final Locale LOCALE = Locale.getDefault(Locale.Category.DISPLAY);
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle(BUNDLE, LOCALE);
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    private Messages() {}

    /// Plain text for `key`.
    public static String get(String key) {
        try {
            return MESSAGES.getString(key);
        } catch (MissingResourceException e) {
            if (REPORTED.add(key)) {
                LOG.log(Level.WARNING, "Missing message: " + key);
            }
            return key;
        }
    }

    /// The pattern for `key`, with `args` filled in.
    public static String format(String key, Object... args) {
        return new MessageFormat(get(key), LOCALE).format(args);
    }

    /// Whether the bundle defines `key` (for tests).
    public static boolean has(String key) {
        return MESSAGES.containsKey(key);
    }

    /// All keys of the base bundle (for tests).
    public static Set<String> keys() {
        return MESSAGES.keySet();
    }
}
