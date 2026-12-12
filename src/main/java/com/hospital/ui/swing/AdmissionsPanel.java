package com.hospital.ui.swing;

import com.hospital.model.*;
import com.hospital.service.AdmissionService;
import com.hospital.service.DepartmentService;
import com.hospital.service.DoctorService;
import com.hospital.service.PatientService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class AdmissionsPanel extends JPanel {
    private final AdmissionService admissionService;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final DepartmentService departmentService;
    private final DefaultTableModel admissionModel;
    private final DefaultTableModel roomModel;
    private final JTable admissionTable;

    public AdmissionsPanel(AdmissionService admissionService,
                           PatientService patientService,
                           DoctorService doctorService,
                           DepartmentService departmentService) {
        this.admissionService = admissionService;
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.departmentService = departmentService;
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton refreshBtn = UiUtils.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refreshData());
        JButton addRoomBtn = UiUtils.secondaryButton("Add Room");
        addRoomBtn.addActionListener(e -> showAddRoomDialog());
        JButton admitBtn = UiUtils.primaryButton("Admit Patient");
        admitBtn.addActionListener(e -> showAdmitDialog());
        JButton dischargeBtn = UiUtils.dangerButton("Discharge & Generate Bill");
        dischargeBtn.addActionListener(e -> dischargeSelected());
        top.add(refreshBtn);
        top.add(addRoomBtn);
        top.add(admitBtn);
        top.add(dischargeBtn);
        add(top, BorderLayout.NORTH);

        admissionModel = UiUtils.readOnlyTableModel(
                "ID", "Patient", "Room", "Daily Rate", "Attending Doctor", "Admitted At", "Discharged At", "Diagnosis", "Status");
        admissionTable = new JTable(admissionModel);
        UiUtils.styleTable(admissionTable);

        roomModel = UiUtils.readOnlyTableModel("Room ID", "Room #", "Department", "Type", "Daily Rate", "Status");
        JTable roomTable = new JTable(roomModel);
        UiUtils.styleTable(roomTable);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(admissionTable),
                new JScrollPane(roomTable));
        split.setResizeWeight(0.6);
        add(split, BorderLayout.CENTER);
    }

    public void refreshData() {
        try {
            List<Admission> admissions = admissionService.listAllAdmissions();
            admissionModel.setRowCount(0);
            for (Admission a : admissions) {
                admissionModel.addRow(new Object[]{
                        a.getAdmissionId(),
                        a.getPatientName(),
                        a.getRoomNumber(),
                        UiUtils.formatCurrency(a.getRoomDailyRate()),
                        a.getAttendingDoctorName(),
                        UiUtils.formatDateTime(a.getAdmittedAt()),
                        UiUtils.formatDateTime(a.getDischargedAt()),
                        a.getDiagnosis(),
                        a.getStatus()
                });
            }

            List<Room> rooms = departmentService.listRooms();
            roomModel.setRowCount(0);
            for (Room r : rooms) {
                roomModel.addRow(new Object[]{
                        r.getRoomId(),
                        r.getRoomNumber(),
                        r.getDepartmentName(),
                        r.getRoomType(),
                        UiUtils.formatCurrency(r.getDailyRate()),
                        r.getStatus()
                });
            }
        } catch (Exception ex) {
            UiUtils.showError(this, ex);
        }
    }

    private void showAdmitDialog() {
        try {
            List<Patient> patients = patientService.listPatients();
            List<Doctor> doctors = doctorService.listDoctors();
            List<Room> rooms = departmentService.listAvailableRooms();
            if (patients.isEmpty() || doctors.isEmpty() || rooms.isEmpty()) {
                UiUtils.showInfo(this, "Need at least one patient, doctor, and AVAILABLE room.");
                return;
            }
            JComboBox<Patient> patientBox = new JComboBox<>(patients.toArray(new Patient[0]));
            JComboBox<Room> roomBox = new JComboBox<>(rooms.toArray(new Room[0]));
            JComboBox<Doctor> doctorBox = new JComboBox<>(doctors.toArray(new Doctor[0]));
            JTextField diagnosis = new JTextField();
            JTextField notes = new JTextField();

            JPanel form = UiUtils.createFormGrid(5);
            form.add(new JLabel("Patient*:")); form.add(patientBox);
            form.add(new JLabel("Available Room*:")); form.add(roomBox);
            form.add(new JLabel("Attending Doctor*:")); form.add(doctorBox);
            form.add(new JLabel("Diagnosis*:")); form.add(diagnosis);
            form.add(new JLabel("Notes:")); form.add(notes);

            int ok = JOptionPane.showConfirmDialog(this, form, "Admit Patient",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (ok != JOptionPane.OK_OPTION) return;

            admissionService.admitPatient(
                    ((Patient) patientBox.getSelectedItem()).getPatientId(),
                    ((Room) roomBox.getSelectedItem()).getRoomId(),
                    ((Doctor) doctorBox.getSelectedItem()).getDoctorId(),
                    diagnosis.getText(),
                    notes.getText());
            refreshData();
        } catch (Exception ex) {
            UiUtils.showError(this, ex);
        }
    }

    private void dischargeSelected() {
        int row = admissionTable.getSelectedRow();
        if (row < 0) {
            UiUtils.showInfo(this, "Select an active admission first.");
            return;
        }
        int admissionId = (int) admissionModel.getValueAt(row, 0);
        JTextField extraCharges = new JTextField("0.00");
        JTextField extraDesc = new JTextField("Lab Tests & Medications");
        JTextField notes = new JTextField("Discharged in stable condition");

        JPanel form = UiUtils.createFormGrid(3);
        form.add(new JLabel("Additional Charges:")); form.add(extraCharges);
        form.add(new JLabel("Charge Description:")); form.add(extraDesc);
        form.add(new JLabel("Discharge Notes:")); form.add(notes);

        int ok = JOptionPane.showConfirmDialog(this, form, "Discharge Admission #" + admissionId,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) return;

        try {
            BigDecimal extra = new BigDecimal(extraCharges.getText().trim());
            Bill bill = admissionService.dischargePatient(
                    admissionId,
                    LocalDateTime.now(),
                    extra,
                    extraDesc.getText(),
                    notes.getText());
            refreshData();
            UiUtils.showInfo(this, "Patient discharged and room released. Final Bill #" + bill.getBillId()
                    + " generated for " + UiUtils.formatCurrency(bill.getTotalAmount()) + ".");
        } catch (Exception ex) {
            UiUtils.showError(this, ex);
        }
    }

    private void showAddRoomDialog() {
        try {
            List<Department> departments = departmentService.listDepartments();
            if (departments.isEmpty()) {
                UiUtils.showInfo(this, "Create a department first.");
                return;
            }
            JTextField roomNumber = new JTextField();
            JComboBox<Department> deptBox = new JComboBox<>(departments.toArray(new Department[0]));
            JComboBox<RoomType> typeBox = new JComboBox<>(RoomType.values());
            JTextField rate = new JTextField("2500.00");

            JPanel form = UiUtils.createFormGrid(4);
            form.add(new JLabel("Room Number*:")); form.add(roomNumber);
            form.add(new JLabel("Department*:")); form.add(deptBox);
            form.add(new JLabel("Room Type*:")); form.add(typeBox);
            form.add(new JLabel("Daily Rate*:")); form.add(rate);

            int ok = JOptionPane.showConfirmDialog(this, form, "Add Room",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (ok != JOptionPane.OK_OPTION) return;

            Room room = new Room();
            room.setRoomNumber(roomNumber.getText());
            room.setDepartmentId(((Department) deptBox.getSelectedItem()).getDepartmentId());
            room.setRoomType((RoomType) typeBox.getSelectedItem());
            room.setDailyRate(new BigDecimal(rate.getText().trim()));
            room.setStatus(RoomStatus.AVAILABLE);
            departmentService.createRoom(room);
            refreshData();
        } catch (Exception ex) {
            UiUtils.showError(this, ex);
        }
    }
}
