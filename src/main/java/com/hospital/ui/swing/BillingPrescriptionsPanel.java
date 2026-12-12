package com.hospital.ui.swing;

import com.hospital.model.*;
import com.hospital.service.BillingService;
import com.hospital.service.DoctorService;
import com.hospital.service.PatientService;
import com.hospital.service.PrescriptionService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;

public class BillingPrescriptionsPanel extends JPanel {
    private final BillingService billingService;
    private final PrescriptionService prescriptionService;
    private final PatientService patientService;
    private final DoctorService doctorService;

    private final DefaultTableModel billModel;
    private final JTable billTable;
    private final DefaultTableModel rxModel;
    private final JTable rxTable;

    public BillingPrescriptionsPanel(BillingService billingService,
                                     PrescriptionService prescriptionService,
                                     PatientService patientService,
                                     DoctorService doctorService) {
        this.billingService = billingService;
        this.prescriptionService = prescriptionService;
        this.patientService = patientService;
        this.doctorService = doctorService;
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        JTabbedPane innerTabs = new JTabbedPane();

        // Billing Tab
        JPanel billingTab = new JPanel(new BorderLayout(8, 8));
        JPanel billTop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton refreshBills = UiUtils.secondaryButton("Refresh");
        refreshBills.addActionListener(e -> refreshData());
        JButton createBillBtn = UiUtils.primaryButton("New Bill");
        createBillBtn.addActionListener(e -> showNewBillDialog());
        JButton payBtn = UiUtils.secondaryButton("Record Payment");
        payBtn.addActionListener(e -> recordPayment());
        billTop.add(refreshBills);
        billTop.add(createBillBtn);
        billTop.add(payBtn);
        billingTab.add(billTop, BorderLayout.NORTH);

        billModel = UiUtils.readOnlyTableModel(
                "Bill ID", "Patient", "Total", "Paid", "Balance Due", "Status", "Issued At", "Line Items");
        billTable = new JTable(billModel);
        UiUtils.styleTable(billTable);
        billingTab.add(new JScrollPane(billTable), BorderLayout.CENTER);

        // Prescriptions Tab
        JPanel rxTab = new JPanel(new BorderLayout(8, 8));
        JPanel rxTop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton refreshRx = UiUtils.secondaryButton("Refresh");
        refreshRx.addActionListener(e -> refreshData());
        JButton newRxBtn = UiUtils.primaryButton("Write Prescription");
        newRxBtn.addActionListener(e -> showNewPrescriptionDialog());
        rxTop.add(refreshRx);
        rxTop.add(newRxBtn);
        rxTab.add(rxTop, BorderLayout.NORTH);

        rxModel = UiUtils.readOnlyTableModel(
                "Rx ID", "Patient", "Doctor", "Date", "Diagnosis", "Medications", "Instructions");
        rxTable = new JTable(rxModel);
        UiUtils.styleTable(rxTable);
        rxTab.add(new JScrollPane(rxTable), BorderLayout.CENTER);

        innerTabs.addTab("Billing & Payments", billingTab);
        innerTabs.addTab("Prescriptions", rxTab);
        add(innerTabs, BorderLayout.CENTER);
    }

    public void refreshData() {
        try {
            List<Bill> bills = billingService.listBills();
            billModel.setRowCount(0);
            for (Bill b : bills) {
                String summary = b.getItems().stream()
                        .map(i -> i.getDescription() + " x" + i.getQuantity())
                        .reduce((a, c) -> a + "; " + c)
                        .orElse("-");
                billModel.addRow(new Object[]{
                        b.getBillId(),
                        b.getPatientName(),
                        UiUtils.formatCurrency(b.getTotalAmount()),
                        UiUtils.formatCurrency(b.getPaidAmount()),
                        UiUtils.formatCurrency(b.getBalanceDue()),
                        b.getPaymentStatus(),
                        UiUtils.formatDateTime(b.getIssuedAt()),
                        summary
                });
            }

            List<Prescription> prescriptions = prescriptionService.listPrescriptions();
            rxModel.setRowCount(0);
            for (Prescription pr : prescriptions) {
                String meds = pr.getItems().stream()
                        .map(PrescriptionItem::toString)
                        .reduce((a, c) -> a + "; " + c)
                        .orElse("-");
                rxModel.addRow(new Object[]{
                        pr.getPrescriptionId(),
                        pr.getPatientName(),
                        pr.getDoctorName(),
                        UiUtils.formatDateTime(pr.getPrescribedAt()),
                        pr.getDiagnosis(),
                        meds,
                        pr.getInstructions() != null ? pr.getInstructions() : "-"
                });
            }
        } catch (Exception ex) {
            UiUtils.showError(this, ex);
        }
    }

    private void showNewBillDialog() {
        try {
            List<Patient> patients = patientService.listPatients();
            if (patients.isEmpty()) {
                UiUtils.showInfo(this, "Register a patient first.");
                return;
            }
            JComboBox<Patient> patientBox = new JComboBox<>(patients.toArray(new Patient[0]));
            JTextField desc = new JTextField("Consultation & Diagnostics");
            JTextField qty = new JTextField("1");
            JTextField unitPrice = new JTextField("500.00");

            JPanel form = UiUtils.createFormGrid(4);
            form.add(new JLabel("Patient*:")); form.add(patientBox);
            form.add(new JLabel("Charge Description*:")); form.add(desc);
            form.add(new JLabel("Quantity*:")); form.add(qty);
            form.add(new JLabel("Unit Price*:")); form.add(unitPrice);

            int ok = JOptionPane.showConfirmDialog(this, form, "Create Bill",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (ok != JOptionPane.OK_OPTION) return;

            BillItem item = new BillItem(
                    desc.getText(),
                    Integer.parseInt(qty.getText().trim()),
                    new BigDecimal(unitPrice.getText().trim()));
            billingService.createBill(
                    ((Patient) patientBox.getSelectedItem()).getPatientId(),
                    null,
                    null,
                    List.of(item));
            refreshData();
        } catch (Exception ex) {
            UiUtils.showError(this, ex);
        }
    }

    private void recordPayment() {
        int row = billTable.getSelectedRow();
        if (row < 0) {
            UiUtils.showInfo(this, "Select a bill row first.");
            return;
        }
        int billId = (int) billModel.getValueAt(row, 0);
        try {
            Bill bill = billingService.getBill(billId);
            if (bill.getPaymentStatus() == PaymentStatus.PAID) {
                UiUtils.showInfo(this, "Bill #" + billId + " is already paid in full.");
                return;
            }
            String input = JOptionPane.showInputDialog(
                    this,
                    "Balance due: " + UiUtils.formatCurrency(bill.getBalanceDue()) + "\nEnter payment amount:",
                    bill.getBalanceDue().toPlainString());
            if (input == null) return;
            billingService.recordPayment(billId, new BigDecimal(input.trim()));
            refreshData();
        } catch (Exception ex) {
            UiUtils.showError(this, ex);
        }
    }

    private void showNewPrescriptionDialog() {
        try {
            List<Patient> patients = patientService.listPatients();
            List<Doctor> doctors = doctorService.listDoctors();
            if (patients.isEmpty() || doctors.isEmpty()) {
                UiUtils.showInfo(this, "Ensure at least one patient and one doctor exist first.");
                return;
            }
            JComboBox<Patient> patientBox = new JComboBox<>(patients.toArray(new Patient[0]));
            JComboBox<Doctor> doctorBox = new JComboBox<>(doctors.toArray(new Doctor[0]));
            JTextField diagnosis = new JTextField();
            JTextField medName = new JTextField();
            JTextField dosage = new JTextField("500 mg");
            JTextField frequency = new JTextField("Twice daily after meals");
            JTextField duration = new JTextField("5");
            JTextField instructions = new JTextField();

            JPanel form = UiUtils.createFormGrid(8);
            form.add(new JLabel("Patient*:")); form.add(patientBox);
            form.add(new JLabel("Doctor*:")); form.add(doctorBox);
            form.add(new JLabel("Diagnosis*:")); form.add(diagnosis);
            form.add(new JLabel("Medication Name*:")); form.add(medName);
            form.add(new JLabel("Dosage*:")); form.add(dosage);
            form.add(new JLabel("Frequency*:")); form.add(frequency);
            form.add(new JLabel("Duration (days)*:")); form.add(duration);
            form.add(new JLabel("Instructions:")); form.add(instructions);

            int ok = JOptionPane.showConfirmDialog(this, form, "Write Prescription",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (ok != JOptionPane.OK_OPTION) return;

            Prescription pr = new Prescription();
            pr.setPatientId(((Patient) patientBox.getSelectedItem()).getPatientId());
            pr.setDoctorId(((Doctor) doctorBox.getSelectedItem()).getDoctorId());
            pr.setDiagnosis(diagnosis.getText());
            pr.setInstructions(instructions.getText().trim());
            pr.setItems(List.of(new PrescriptionItem(
                    medName.getText(),
                    dosage.getText(),
                    frequency.getText(),
                    Integer.parseInt(duration.getText().trim()))));
            prescriptionService.createPrescription(pr);
            refreshData();
        } catch (Exception ex) {
            UiUtils.showError(this, ex);
        }
    }
}
