package com.hospital.ui;

import com.hospital.service.HospitalContext;
import com.hospital.ui.cli.HospitalConsoleApp;
import com.hospital.ui.swing.HospitalMainFrame;

import javax.swing.*;

/**
 * Main entrypoint for the Hospital Management System.
 * Flags:
 *   --cli      Run in interactive terminal mode
 *   --init-db  Create schema tables/views in MySQL and exit
 *   --seed-db  Create schema and load sample seed data in MySQL and exit
 */
public class Main {
    public static void main(String[] args) {
        HospitalContext context = HospitalContext.createDefault();

        for (String arg : args) {
            if ("--init-db".equalsIgnoreCase(arg)) {
                context.initializeSchemaAndSeed(false);
                System.out.println("Schema initialized successfully.");
                return;
            }
            if ("--seed-db".equalsIgnoreCase(arg)) {
                context.initializeSchemaAndSeed(true);
                System.out.println("Schema and seed data initialized successfully.");
                return;
            }
            if ("--cli".equalsIgnoreCase(arg)) {
                new HospitalConsoleApp(context).run();
                return;
            }
        }

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Fall back to default Swing L&F
            }
            HospitalMainFrame frame = new HospitalMainFrame(context);
            frame.setVisible(true);
        });
    }
}
