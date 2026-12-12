package com.hospital.ui.swing;

import com.hospital.model.Appointment;
import com.hospital.model.Bill;
import com.hospital.model.Doctor;
import com.hospital.model.Patient;
import com.hospital.service.AppointmentService;
import com.hospital.service.DoctorService;
import com.hospital.service.PatientService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDateTime;
import java.util.List;

public class AppointmentsPanel extends JPanel {
    private final AppointmentService appointmentService;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final DefaultTableModel model;
    private final JTable table;

    public AppointmentsPanel(AppointmentService appointmentService,
                             PatientService patientService,
                             DoctorService doctorService) {
        this.appointmentService = appointmentService;
        this.patientService = patientService;
        this.doctorService = doctorService;
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton refreshBtn = UiUtils.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refreshData());
        JButton bookBtn = UiUtils.primaryButton("Book Appointment");
        bookBtn.addActionListener(e -> showBookDialog());
        JButton completeBtn = UiUtils.secondaryButton("Complete & Bill");
        completeBtn.addActionListener(e -> completeSelected());
        JButton cancelBtn = UiUtils.dangerButton("Cancel Appointment");
        cancelBtn.addActionListener(e -> cancelSelected());
        top.add(refreshBtn);
        top.add(bookBtn);
        top.add(completeBtn);
        top.add(cancelBtn);
        add(top, BorderLayout.NORTH);

        model = UiUtils.readOnlyTableModel(
                "ID", "Patient", "Doctor", "Date & Time", "Status", "Reason", "Notes");
        table = new JTable(model);
        UiUtils.styleTable(table);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    public void refreshData() {
        try {
            List<Appointment> appointments = appointmentService.listAppointments();
            model.setRowCount(0);
            for (Appointment a : appointments) {
                model.addRow(new Object[]{
                        a.getAppointmentId(),
                        a.getPatientName(),
                        a.getDoctorName(),
                        UiUtils.formatDateTime(a.getAppointmentTime()),
                        a.getStatus(),
                        a.getReason(),
                        a.getNotes() != null ? a.getNotes() : "-"
                });
            }
        } catch (Exception ex) {
            UiUtils.showError(this, ex);
        }
    }

    private void showBookDialog() {
        try {
            List<Patient> patients = patientService.listPatients();
            List<Doctor> doctors = doctorService.listDoctors();
            if (patients.isEmpty() || doctors.isEmpty()) {
                UiUtils.showInfo(this, "Ensure at least one patient and one doctor exist first.");
                return;
            }
            JComboBox<Patient> patientBox = new JComboBox<>(patients.toArray(new Patient[0]));
            JComboBox<Doctor> doctorBox = new JComboBox<>(doctors.toArray(new Doctor[0]));
            JTextField dateTimeField = new JTextField(LocalDateTime.now().plusHours(1).withSecond(0).withNano(0)
                    .format(UiUtils.DT_FORMAT));
            JTextField reasonField = new JTextField();
            JTextField notesField = new JTextField();

            JPanel form = UiUtils.createFormGrid(5);
            form.add(new JLabel("Patient*:")); form.add(patientBox);
            form.add(new JLabel("Doctor*:")); form.add(doctorBox);
            form.add(new JLabel("Date/Time (YYYY-MM-DD HH:MM)*:")); form.add(dateTimeField);
            form.add(new JLabel("Reason*:")); form.add(reasonField);
            form.add(new JLabel("Notes:")); form.add(notesField);

            int ok = JOptionPane.showConfirmDialog(this, form, "Book Appointment",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (ok != JOptionPane.OK_OPTION) return;

            LocalDateTime dt = LocalDateTime.parse(dateTimeField.getText().trim(), UiUtils.DT_FORMAT);
            appointmentService.bookAppointment(
                    ((Patient) patientBox.getSelectedItem()).getPatientId(),
                    ((Doctor) doctorBox.getSelectedItem()).getDoctorId(),
                    dt,
                    reasonField.getText(),
                    notesField.getText());
            refreshData();
        } catch (Exception ex) {
            UiUtils.showError(this, ex);
        }
    }

    private void completeSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiUtils.showInfo(this, "Select a scheduled appointment first.");
            return;
        }
        int id = (int) model.getValueAt(row, 0);
        JTextField notes = new JTextField();
        JCheckBox generateBill = new JCheckBox("Generate consultation bill automatically", true);
        JPanel form = UiUtils.createFormGrid(2);
        form.add(new JLabel("Completion Notes:")); form.add(notes);
        form.add(new JLabel("Billing:")); form.add(generateBill);

        int ok = JOptionPane.showConfirmDialog(this, form, "Complete Appointment #" + id,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) return;

        try {
            Bill bill = appointmentService.completeAppointment(id, notes.getText().trim(), generateBill.isSelected());
            refreshData();
            if (bill != null) {
                UiUtils.showInfo(this, "Appointment completed. Bill #" + bill.getBillId()
                        + " created for " + UiUtils.formatCurrency(bill.getTotalAmount()) + ".");
            }
        } catch (Exception ex) {
            UiUtils.showError(this, ex);
        }
    }

    private void cancelSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiUtils.showInfo(this, "Select an appointment first.");
            return;
        }
        int id = (int) model.getValueAt(row, 0);
        String reason = JOptionPane.showInputDialog(this, "Cancellation reason (optional):");
        if (reason == null) return;
        try {
            appointmentService.cancelAppointment(id, reason.trim());
            refreshData();
        } catch (Exception ex) {
            UiUtils.showError(this, ex);
        }
    }
}
