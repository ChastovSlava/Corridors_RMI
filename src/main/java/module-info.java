module org.example.corridors_rmi {
    requires javafx.controls;
    requires javafx.fxml;

    requires org.controlsfx.controls;
    requires com.dlsc.formsfx;
    requires org.kordamp.bootstrapfx.core;
    requires com.almasb.fxgl.all;
    requires java.rmi;

    opens org.example.corridors_rmi to javafx.fxml;
    exports org.example.corridors_rmi;
}