package sk.demo.forms;

import sk.demo.shared.Db;

import javax.swing.*;

/** Starts the Forms stand-in: java -cp ... sk.demo.forms.FormsMain  (the database of the local OFBiz must be running). */
public class FormsMain {
    public static FormsApp create(Db db) {
        return new FormsApp(db, Db.setting("desktop.user", "admin") /* must be an OFBiz party: NOTE_DATA.NOTE_PARTY has a FK */);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FormsApp app = create(Db.fromSettings());
            app.frame().setLocationByPlatform(true);
            app.frame().setVisible(true);
        });
    }
}
