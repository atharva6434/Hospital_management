package com.hospital.ui.swing;

import com.hospital.model.Gender;
import com.hospital.model.Patient;
import com.hospital.service.PatientService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

public class PatientsPanel extends JPanel {
    private final PatientService patientService;
    private final DefaultTableModel model;
    private final JTable table;
    private final JTextField searchField = new JTextField(20);

    public PatientsPanel(PatientService patientService) {
        this.patientService = patientService;
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new BorderLayout(8, 8));
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchPanel.add(new JLabel("Search:"));
        searchPanel.add(searchField);
        JButton searchBtn = UiUtils.secondaryButton("Find");
        searchBtn.addActionListener(e -> refreshData());
        JButton resetBtn = UiUtils.secondaryButton("Show All");
        resetBtn.addActionListener(e -> {
            searchField.setText("");
            refreshData();
        });
        searchPanel.add(searchBtn);
        searchPanel.add(resetBtn);
        top.add(searchPanel, BorderLayout.WEST);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton addBtn = UiUtils.primaryButton("Register Patient");
        addBtn.addActionListener(e -> showPatientDialog(null));
        JButton editBtn = UiUtils.secondaryButton("Edit Selected");
        editBtn.addActionListener(e -> editSelected());
        JButton deleteBtn = UiUtils.dangerButton("Delete Selected");
        deleteBtn.addActionListener(e -> deleteSelected());
        actionPanel.add(addBtn);
        actionPanel.add(editBtn);
        actionPanel.add(deleteBtn);
        top.add(actionPanel, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        model = UiUtils.readOnlyTableModel(
                "ID", "Name", "DOB", "Age", "Gender", "Blood", "Phone", "Email", "Address", "Emergency Contact");
        table = new JTable(model);
        UiUtils.styleTable(table);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    public void refreshData() {
        try {
            List<Patient> patients = patientService.searchPatients(searchField.getText());
            model.setRowCount(0);
            for (Patient p : patients) {
                String emergency = p.getEmergencyContactName() != null
                        ? p.getEmergencyContactName() + " (" + (p.getEmergencyContactPhone() != null ? p.getEmergencyContactPhone() : "") + ")"
                        : "-";
                model.addRow(new Object[]{
                        p.getPatientId(),
                        p.getFullName(),
                        p.getDateOfBirth(),
                        p.getAge(),
                        p.getGender(),
                        p.getBloodGroup(),
                        p.getPhone(),
                        p.getEmail() != null ? p.getEmail() : "-",
                        p.getAddress() != null ? p.getAddress() : "-",
                        emergency
                });
            }
        } catch (Exception ex) {
            UiUtils.showError(this, ex);
        }
    }

    private void editSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiUtils.showInfo(this, "Select a patient row first.");
            return;
        }
        int id = (int) model.getValueAt(row, 0);
        try {
            showPatientDialog(patientService.getPatient(id));
        } catch (Exception ex) {
            UiUtils.showError(this, ex);
        }
    }

    private void deleteSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiUtils.showInfo(this, "Select a patient row first.");
            return;
        }
        int id = (int) model.getValueAt(row, 0);
        String name = String.valueOf(model.getValueAt(row, 1));
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Delete patient " + name + " (#" + id + ") and all related records?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        try {
            patientService.deletePatient(id);
            refreshData();
        } catch (Exception ex) {
            UiUtils.showError(this, ex);
        }
    }

    private void showPatientDialog(Patient existing) {
        JTextField firstName = new JTextField(existing != null ? existing.getFirstName() : "");
        JTextField lastName = new JTextField(existing != null ? existing.getLastName() : "");
        JTextField dob = new JTextField(existing != null && existing.getDateOfBirth() != null
                ? existing.getDateOfBirth().toString() : "1995-01-01");
        JComboBox<Gender> gender = new JComboBox<>(Gender.values());
        if (existing != null) gender.setSelectedItem(existing.getGender());
        JComboBox<String> blood = new JComboBox<>(new String[]{"O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-"});
        if (existing != null) blood.setSelectedItem(existing.getBloodGroup());
        JTextField phone = new JTextField(existing != null ? existing.getPhone() : "");
        JTextField email = new JTextField(existing != null && existing.getEmail() != null ? existing.getEmail() : "");
        JTextField address = new JTextField(existing != null && existing.getAddress() != null ? existing.getAddress() : "");
        JTextField emergName = new JTextField(existing != null && existing.getEmergencyContactName() != null
                ? existing.getEmergencyContactName() : "");
        JTextField emergPhone = new JTextField(existing != null && existing.getEmergencyContactPhone() != null
                ? existing.getEmergencyContactPhone() : "");

        JPanel form = UiUtils.createFormGrid(10);
        form.add(new JLabel("First Name*:")); form.add(firstName);
        form.add(new JLabel("Last Name*:")); form.add(lastName);
        form.add(new JLabel("Date of Birth (YYYY-MM-DD)*:")); form.add(dob);
        form.add(new JLabel("Gender*:")); form.add(gender);
        form.add(new JLabel("Blood Group*:")); form.add(blood);
        form.add(new JLabel("Phone*:")); form.add(phone);
        form.add(new JLabel("Email:")); form.add(email);
        form.add(new JLabel("Address:")); form.add(address);
        form.add(new JLabel("Emergency Contact Name:")); form.add(emergName);
        form.add(new JLabel("Emergency Contact Phone:")); form.add(emergPhone);

        int result = JOptionPane.showConfirmDialog(
                this,
                form,
                existing == null ? "Register New Patient" : "Edit Patient #" + existing.getPatientId(),
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        try {
            Patient p = existing != null ? existing : new Patient();
            p.setFirstName(firstName.getText());
            p.setLastName(lastName.getText());
            p.setDateOfBirth(LocalDate.parse(dob.getText().trim()));
            p.setGender((Gender) gender.getSelectedItem());
            p.setBloodGroup((String) blood.getSelectedItem());
            p.setPhone(phone.getText());
            p.setEmail(email.getText());
            p.setAddress(address.getText().trim());
            p.setEmergencyContactName(emergName.getText().trim());
            p.setEmergencyContactPhone(emergPhone.getText().trim());

            if (existing == null) {
                patientService.registerPatient(p);
            } else {
                patientService.updatePatient(p);
            }
            refreshData();
        } catch (Exception ex) {
            UiUtils.showError(this, ex);
        }
    }
}
