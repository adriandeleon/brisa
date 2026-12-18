/// Brisa — a desktop weather app.
module dev.brisa {
    requires java.net.http;
    requires javafx.controls;
    requires atlantafx.base;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.feather;
    requires tools.jackson.databind;

    exports dev.brisa.app;
}
