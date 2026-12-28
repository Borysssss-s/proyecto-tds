module tds.gastos {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires org.xerial.sqlitejdbc;
    requires com.google.common;

    opens tds.gastos.vista to javafx.fxml;
    
    opens tds.gastos.negocio.modelo to javafx.base;

    exports tds.gastos;
}
