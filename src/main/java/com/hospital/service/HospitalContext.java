package com.hospital.service;

import com.hospital.config.ConnectionManager;
import com.hospital.config.DatabaseConfig;
import com.hospital.config.SqlScriptRunner;
import com.hospital.dao.*;
import com.hospital.dao.jdbc.*;
import com.hospital.model.DashboardSummary;

import java.nio.file.Path;
import java.sql.Connection;

/**
 * Application composition root wiring JDBC DAOs and domain services.
 */
public class HospitalContext {
    private final ConnectionManager connectionManager;
    private final DepartmentService departmentService;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final AppointmentService appointmentService;
    private final AdmissionService admissionService;
    private final PrescriptionService prescriptionService;
    private final BillingService billingService;
    private final ReportDao reportDao;

    public HospitalContext(DatabaseConfig config) {
        this.connectionManager = new ConnectionManager(config);

        DepartmentDao departmentDao = new JdbcDepartmentDao(connectionManager);
        DoctorDao doctorDao = new JdbcDoctorDao(connectionManager);
        PatientDao patientDao = new JdbcPatientDao(connectionManager);
        RoomDao roomDao = new JdbcRoomDao(connectionManager);
        AppointmentDao appointmentDao = new JdbcAppointmentDao(connectionManager);
        AdmissionDao admissionDao = new JdbcAdmissionDao(connectionManager);
        PrescriptionDao prescriptionDao = new JdbcPrescriptionDao(connectionManager);
        BillDao billDao = new JdbcBillDao(connectionManager);
        this.reportDao = new JdbcReportDao(connectionManager);

        this.departmentService = new DepartmentService(departmentDao, roomDao);
        this.patientService = new PatientService(patientDao);
        this.doctorService = new DoctorService(doctorDao, departmentDao);
        this.appointmentService = new AppointmentService(appointmentDao, patientDao, doctorDao, billDao);
        this.admissionService = new AdmissionService(admissionDao, patientDao, doctorDao, roomDao);
        this.prescriptionService = new PrescriptionService(prescriptionDao, patientDao, doctorDao);
        this.billingService = new BillingService(billDao, patientDao);
    }

    public static HospitalContext createDefault() {
        return new HospitalContext(DatabaseConfig.load());
    }

    public void initializeSchemaAndSeed(boolean includeSeed) {
        try (Connection conn = connectionManager.getServerConnection()) {
            SqlScriptRunner.executeFile(conn, Path.of("sql", "schema.sql"));
            if (includeSeed) {
                SqlScriptRunner.executeFile(conn, Path.of("sql", "seed.sql"));
            }
        } catch (Exception e) {
            if (e instanceof RuntimeException runtimeEx) {
                throw runtimeEx;
            }
            throw new RuntimeException("Failed initializing database: " + e.getMessage(), e);
        }
    }

    public DashboardSummary getDashboardSummary() {
        return reportDao.getDashboardSummary();
    }

    public ConnectionManager getConnectionManager() { return connectionManager; }
    public DepartmentService getDepartmentService() { return departmentService; }
    public PatientService getPatientService() { return patientService; }
    public DoctorService getDoctorService() { return doctorService; }
    public AppointmentService getAppointmentService() { return appointmentService; }
    public AdmissionService getAdmissionService() { return admissionService; }
    public PrescriptionService getPrescriptionService() { return prescriptionService; }
    public BillingService getBillingService() { return billingService; }
}
