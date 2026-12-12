package com.hospital.model;

import java.math.BigDecimal;

public class DashboardSummary {
    private int totalPatients;
    private int totalDoctors;
    private int scheduledAppointments;
    private int activeAdmissions;
    private int availableRooms;
    private BigDecimal outstandingRevenue = BigDecimal.ZERO;
    private BigDecimal collectedRevenue = BigDecimal.ZERO;

    public int getTotalPatients() { return totalPatients; }
    public void setTotalPatients(int totalPatients) { this.totalPatients = totalPatients; }

    public int getTotalDoctors() { return totalDoctors; }
    public void setTotalDoctors(int totalDoctors) { this.totalDoctors = totalDoctors; }

    public int getScheduledAppointments() { return scheduledAppointments; }
    public void setScheduledAppointments(int scheduledAppointments) { this.scheduledAppointments = scheduledAppointments; }

    public int getActiveAdmissions() { return activeAdmissions; }
    public void setActiveAdmissions(int activeAdmissions) { this.activeAdmissions = activeAdmissions; }

    public int getAvailableRooms() { return availableRooms; }
    public void setAvailableRooms(int availableRooms) { this.availableRooms = availableRooms; }

    public BigDecimal getOutstandingRevenue() { return outstandingRevenue; }
    public void setOutstandingRevenue(BigDecimal outstandingRevenue) { this.outstandingRevenue = outstandingRevenue; }

    public BigDecimal getCollectedRevenue() { return collectedRevenue; }
    public void setCollectedRevenue(BigDecimal collectedRevenue) { this.collectedRevenue = collectedRevenue; }
}
