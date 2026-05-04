/**
 * 
 */
/**
 * 
 */
module tp7new{
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;
    opens ucs to javafx.fxml, javafx.graphics;   // ← merged
    exports ucs;
}