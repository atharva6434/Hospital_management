package com.hospital.ui.swing;

import com.hospital.model.Department;
import com.hospital.model.Doctor;
import com.hospital.service.DepartmentService;
import com.hospital.service.DoctorService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;

public class DoctorsPanel extends JPanel {
    private final DoctorService doctorService;
    private final DepartmentService departmentService;
    private final DefaultTableModel doctorModel;
    private final DefaultTableModel deptModel;
    private final JTable doctorTable;
    private final JTextField searchField = new JTextField(18);

    public DoctorsPanel(DoctorService doctorService, DepartmentService departmentService) {
        this.doctorService = doctorService;
        this.departmentService = departmentService;
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new BorderLayout(8, 8));
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchPanel.add(new JLabel("Search Doctor:"));
        searchPanel.add(searchField);
        JButton findBtn = UiUtils.secondaryButton("Find");
        findBtn.addActionListener(e -> refreshData());
        searchPanel.add(findBtn);
        top.add(searchPanel, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton addDeptBtn = UiUtils.secondaryButton("Add Department");
        addDeptBtn.addActionListener(e -> showDepartmentDialog());
        JButton toggleBtn = UiUtils.secondaryButton("Toggle Availability");
        toggleBtn.addActionListener(e -> toggleAvailability());
        JButton addDocBtn = UiUtils.primaryButton("Add Doctor");
        addDocBtn.addActionListener(e -> showDoctorDialog());
        actions.add(addDeptBtn);
        actions.add(toggleBtn);
        actions.add(addDocBtn);
        top.add(actions, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        doctorModel = UiUtils.readOnlyTableModel(
                "ID", "Doctor", "Specialization", "Department", "License #", "Phone", "Email", "Fee", "Available");
        doctorTable = new JTable(doctorModel);
        UiUtils.styleTable(doctorTable);

        deptModel = UiUtils.readOnlyTableModel("ID", "Department", "Floor", "Ext", "Description");
        JTable deptTable = new JTable(deptModel);
        UiUtils.styleTable(deptTable);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(doctorTable),
                new JScrollPane(deptTable));
        split.setResizeWeight(0.68);
        add(split, BorderLayout.CENTER);
    }

    public void refreshData() {
        try {
            List<Doctor> doctors = doctorService.searchDoctors(searchField.getText());
            doctorModel.setRowCount(0);
            for (Doctor d : doctors) {
                doctorModel.addRow(new Object[]{
                        d.getDoctorId(),
                        d.getFullName(),
                        d.getSpecialization(),
                        d.getDepartmentName(),
                        d.getLicenseNumber(),
                        d.getPhone(),
                        d.getEmail(),
                        UiUtils.formatCurrency(d.getConsultationFee()),
                        d.isAvailable() ? "Yes" : "No"
                });
            }

            List<Department> departments = departmentService.listDepartments();
            deptModel.setRowCount(0);
            for (Department dept : departments) {
                deptModel.addRow(new Object[]{
                        dept.getDepartmentId(),
                        dept.getName(),
                        dept.getFloorNumber(),
                        dept.getPhoneExt() != null ? dept.getPhoneExt() : "-",
                        dept.getDescription() != null ? dept.getDescription() : "-"
                });
            }
        } catch (Exception ex) {
            UiUtils.showError(this, ex);
        }
    }

    private void toggleAvailability() {
        int row = doctorTable.getSelectedRow();
        if (row < 0) {
            UiUtils.showInfo(this, "Select a doctor row first.");
            return;
        }
        int id = (int) doctorModel.getValueAt(row, 0);
        try {
            Doctor doc = doctorService.getDoctor(id);
            doc.setAvailable(!doc.isAvailable());
            doctorService.updateDoctor(doc);
            refreshData();
        } catch (Exception ex) {
            UiUtils.showError(this, ex);
        }
    }

    private void showDoctorDialog() {
        try {
            List<Department> departments = departmentService.listDepartments();
            if (departments.isEmpty()) {
                UiUtils.showInfo(this, "Please create a department first.");
                return;
            }
            JTextField first = new JTextField();
            JTextField last = new JTextField();
            JTextField spec = new JTextField();
            JComboBox<Department> deptBox = new JComboBox<>(departments.toArray(new Department[0]));
            JTextField license = new JTextField();
            JTextField phone = new JTextField();
            JTextField email = new JTextField();
            JTextField fee = new JTextField("700.00");

            JPanel form = UiUtils.createFormGrid(8);
            form.add(new JLabel("First Name*:")); form.add(first);
            form.add(new JLabel("Last Name*:")); form.add(last);
            form.add(new JLabel("Specialization*:")); form.add(spec);
            form.add(new JLabel("Department*:")); form.add(deptBox);
            form.add(new JLabel("License Number*:")); form.add(license);
            form.add(new JLabel("Phone*:")); form.add(phone);
            form.add(new JLabel("Email*:")); form.add(email);
            form.add(new JLabel("Consultation Fee*:")); form.add(fee);

            int ok = JOptionPane.showConfirmDialog(this, form, "Add Doctor", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (ok != JOptionPane.OK_OPTION) return;

            Doctor d = new Doctor();
            d.setFirstName(first.getText());
            d.setLastName(last.getText());
            d.setSpecialization(spec.getText());
            d.setDepartmentId(((Department) deptBox.getSelectedItem()).getDepartmentId());
            d.setLicenseNumber(license.getText());
            d.setPhone(phone.getText());
            d.setEmail(email.getText());
            d.setConsultationFee(new BigDecimal(fee.getText().trim()));
            d.setAvailable(true);
            doctorService.registerDoctor(d);
            refreshData();
        } catch (Exception ex) {
            UiUtils.showError(this, ex);
        }
    }

    private void showDepartmentDialog() {
        JTextField name = new JTextField();
        JTextField floor = new JTextField("1");
        JTextField ext = new JTextField();
        JTextField desc = new JTextField();

        JPanel form = UiUtils.createFormGrid(4);
        form.add(new JLabel("Department Name*:")); form.add(name);
        form.add(new JLabel("Floor Number*:")); form.add(floor);
        form.add(new JLabel("Phone Ext:")); form.add(ext);
        form.add(new JLabel("Description:")); form.add(desc);

        int ok = JOptionPane.showConfirmDialog(this, form, "Add Department", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) return;

        try {
            Department dept = new Department();
            dept.setName(name.getText());
            dept.setFloorNumber(Integer.parseInt(floor.getText().trim()));
            dept.setPhoneExt(ext.getText().trim());
            dept.setDescription(desc.getText().trim());
            departmentService.createDepartment(dept);
            refreshData();
        } catch (Exception ex) {
            UiUtils.showError(this, ex);
        }
    }
}
