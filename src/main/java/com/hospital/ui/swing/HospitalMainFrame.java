package com.hospital.ui.swing;

import com.hospital.service.HospitalContext;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class HospitalMainFrame extends JFrame {
    private final DashboardPanel dashboardPanel;
    private final PatientsPanel patientsPanel;
    private final DoctorsPanel doctorsPanel;
    private final AppointmentsPanel appointmentsPanel;
    private final AdmissionsPanel admissionsPanel;
    private final BillingPrescriptionsPanel billingPrescriptionsPanel;

    public HospitalMainFrame(HospitalContext context) {
        super("Hospital Management System (Java & MySQL)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1160, 740);
        setLocationRelativeTo(null);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UiUtils.PRIMARY);
        header.setBorder(new EmptyBorder(12, 18, 12, 18));
        JLabel title = new JLabel("CityCare Hospital Management System");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        JLabel subtitle = new JLabel("Patients  |  Doctors  |  Appointments  |  In-Patient Wards  |  Billing & Pharmacy");
        subtitle.setForeground(new Color(215, 230, 250));
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        header.add(title, BorderLayout.WEST);
        header.add(subtitle, BorderLayout.EAST);

        dashboardPanel = new DashboardPanel(context);
        patientsPanel = new PatientsPanel(context.getPatientService());
        doctorsPanel = new DoctorsPanel(context.getDoctorService(), context.getDepartmentService());
        appointmentsPanel = new AppointmentsPanel(
                context.getAppointmentService(), context.getPatientService(), context.getDoctorService());
        admissionsPanel = new AdmissionsPanel(
                context.getAdmissionService(), context.getPatientService(),
                context.getDoctorService(), context.getDepartmentService());
        billingPrescriptionsPanel = new BillingPrescriptionsPanel(
                context.getBillingService(), context.getPrescriptionService(),
                context.getPatientService(), context.getDoctorService());

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Dashboard", dashboardPanel);
        tabs.addTab("Patients", patientsPanel);
        tabs.addTab("Doctors & Departments", doctorsPanel);
        tabs.addTab("Appointments", appointmentsPanel);
        tabs.addTab("Admissions & Rooms", admissionsPanel);
        tabs.addTab("Billing & Prescriptions", billingPrescriptionsPanel);

        tabs.addChangeListener(e -> refreshTab(tabs.getSelectedIndex()));

        setLayout(new BorderLayout());
        add(header, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);

        dashboardPanel.refreshData();
    }

    private void refreshTab(int index) {
        switch (index) {
            case 0 -> dashboardPanel.refreshData();
            case 1 -> patientsPanel.refreshData();
            case 2 -> doctorsPanel.refreshData();
            case 3 -> appointmentsPanel.refreshData();
            case 4 -> admissionsPanel.refreshData();
            case 5 -> billingPrescriptionsPanel.refreshData();
            default -> {}
        }
    }
}
