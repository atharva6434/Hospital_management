package com.hospital.ui.swing;

import com.hospital.model.DashboardSummary;
import com.hospital.service.HospitalContext;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;

public class DashboardPanel extends JPanel {
    private final HospitalContext context;
    private final JLabel patientsVal = metricValueLabel();
    private final JLabel doctorsVal = metricValueLabel();
    private final JLabel appointmentsVal = metricValueLabel();
    private final JLabel admissionsVal = metricValueLabel();
    private final JLabel roomsVal = metricValueLabel();
    private final JLabel collectedVal = metricValueLabel();
    private final JLabel outstandingVal = metricValueLabel();
    private final JLabel statusBanner = new JLabel(" ");

    public DashboardPanel(HospitalContext context) {
        this.context = context;
        setLayout(new BorderLayout(16, 16));
        setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel topBar = new JPanel(new BorderLayout());
        JLabel heading = new JLabel("Hospital Operations Overview");
        heading.setFont(new Font("SansSerif", Font.BOLD, 20));
        topBar.add(heading, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton refreshBtn = UiUtils.primaryButton("Refresh Dashboard");
        refreshBtn.addActionListener(e -> refreshData());
        JButton initDbBtn = UiUtils.secondaryButton("Initialize / Seed DB");
        initDbBtn.addActionListener(e -> initializeDatabase());
        actions.add(initDbBtn);
        actions.add(refreshBtn);
        topBar.add(actions, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        JPanel cardsGrid = new JPanel(new GridLayout(2, 4, 14, 14));
        cardsGrid.add(buildCard("Total Patients", patientsVal, new Color(25, 118, 210)));
        cardsGrid.add(buildCard("Active Doctors", doctorsVal, new Color(0, 137, 123)));
        cardsGrid.add(buildCard("Scheduled Appointments", appointmentsVal, new Color(106, 27, 154)));
        cardsGrid.add(buildCard("Active Admissions", admissionsVal, new Color(230, 81, 0)));
        cardsGrid.add(buildCard("Available Rooms", roomsVal, new Color(46, 125, 50)));
        cardsGrid.add(buildCard("Collected Revenue", collectedVal, new Color(46, 125, 50)));
        cardsGrid.add(buildCard("Outstanding Balance", outstandingVal, new Color(198, 40, 40)));
        cardsGrid.add(buildInfoCard());

        JPanel centerWrap = new JPanel(new BorderLayout(0, 12));
        centerWrap.add(cardsGrid, BorderLayout.NORTH);
        statusBanner.setForeground(new Color(90, 98, 110));
        centerWrap.add(statusBanner, BorderLayout.SOUTH);
        add(centerWrap, BorderLayout.CENTER);
    }

    private static JLabel metricValueLabel() {
        JLabel lbl = new JLabel("0");
        lbl.setFont(new Font("SansSerif", Font.BOLD, 26));
        return lbl;
    }

    private JPanel buildCard(String title, JLabel valueLabel, Color accent) {
        JPanel card = new JPanel(new BorderLayout(8, 8));
        card.setBackground(UiUtils.CARD_BG);
        card.setBorder(new CompoundBorder(
                new LineBorder(UiUtils.BORDER_GRAY, 1, true),
                new EmptyBorder(16, 16, 16, 16)));
        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(new Font("SansSerif", Font.PLAIN, 13));
        titleLbl.setForeground(new Color(90, 100, 112));
        valueLabel.setForeground(accent);
        card.add(titleLbl, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildInfoCard() {
        JPanel card = new JPanel(new BorderLayout(6, 6));
        card.setBackground(UiUtils.CARD_BG);
        card.setBorder(new CompoundBorder(
                new LineBorder(UiUtils.BORDER_GRAY, 1, true),
                new EmptyBorder(16, 16, 16, 16)));
        JLabel titleLbl = new JLabel("Database Target");
        titleLbl.setFont(new Font("SansSerif", Font.PLAIN, 13));
        titleLbl.setForeground(new Color(90, 100, 112));
        JLabel info = new JLabel("<html>MySQL 8.0 JDBC<br/>Use 'Initialize / Seed DB'<br/>for first-time setup.</html>");
        info.setFont(new Font("SansSerif", Font.PLAIN, 12));
        card.add(titleLbl, BorderLayout.NORTH);
        card.add(info, BorderLayout.CENTER);
        return card;
    }

    public void refreshData() {
        try {
            DashboardSummary s = context.getDashboardSummary();
            patientsVal.setText(String.valueOf(s.getTotalPatients()));
            doctorsVal.setText(String.valueOf(s.getTotalDoctors()));
            appointmentsVal.setText(String.valueOf(s.getScheduledAppointments()));
            admissionsVal.setText(String.valueOf(s.getActiveAdmissions()));
            roomsVal.setText(String.valueOf(s.getAvailableRooms()));
            collectedVal.setText(UiUtils.formatCurrency(s.getCollectedRevenue()));
            outstandingVal.setText(UiUtils.formatCurrency(s.getOutstandingRevenue()));
            statusBanner.setText("Connected to MySQL: " + context.getConnectionManager().getConfig().getUrl());
        } catch (Exception ex) {
            statusBanner.setText("Database not connected or schema missing: " + ex.getMessage());
        }
    }

    private void initializeDatabase() {
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Run sql/schema.sql and sql/seed.sql on the configured MySQL server?\n" +
                        "Note: Only run seed data once on a fresh database.",
                "Initialize Hospital Database",
                JOptionPane.YES_NO_CANCEL_OPTION);
        if (choice == JOptionPane.CANCEL_OPTION || choice == JOptionPane.CLOSED_OPTION) {
            return;
        }
        boolean includeSeed = (choice == JOptionPane.YES_OPTION);
        try {
            context.initializeSchemaAndSeed(includeSeed);
            UiUtils.showInfo(this, "Database initialized successfully" + (includeSeed ? " with sample seed data." : "."));
            refreshData();
        } catch (Exception ex) {
            UiUtils.showError(this, ex);
        }
    }
}
