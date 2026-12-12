package com.hospital.model;

public class PrescriptionItem {
    private int itemId;
    private int prescriptionId;
    private String medicationName;
    private String dosage;
    private String frequency;
    private int durationDays;

    public PrescriptionItem() {}

    public PrescriptionItem(String medicationName, String dosage, String frequency, int durationDays) {
        this.medicationName = medicationName;
        this.dosage = dosage;
        this.frequency = frequency;
        this.durationDays = durationDays;
    }

    public int getItemId() { return itemId; }
    public void setItemId(int itemId) { this.itemId = itemId; }

    public int getPrescriptionId() { return prescriptionId; }
    public void setPrescriptionId(int prescriptionId) { this.prescriptionId = prescriptionId; }

    public String getMedicationName() { return medicationName; }
    public void setMedicationName(String medicationName) { this.medicationName = medicationName; }

    public String getDosage() { return dosage; }
    public void setDosage(String dosage) { this.dosage = dosage; }

    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }

    public int getDurationDays() { return durationDays; }
    public void setDurationDays(int durationDays) { this.durationDays = durationDays; }

    @Override
    public String toString() {
        return medicationName + " " + dosage + " (" + frequency + ", " + durationDays + " days)";
    }
}
