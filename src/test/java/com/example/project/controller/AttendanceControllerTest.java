package com.example.project.controller;

import com.example.project.model.AttendanceRecord;
import com.example.project.model.AttendanceSoapData;
import com.example.project.model.AttendanceReportLog;
import com.example.project.service.AttendanceService;
import com.example.project.service.EmailService;
import com.example.project.service.WeeklyAttendanceReportService;
import com.example.project.service.AttendanceReportLogService;
import com.example.project.soap.SoapClient;
import com.example.project.soap.SoapParser;
import jakarta.xml.soap.SOAPMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AttendanceControllerTest {

    @Mock
    private AttendanceService attendanceService;

    @Mock
    private SoapClient soapClient;

    @Mock
    private EmailService emailService;

    @Mock
    private WeeklyAttendanceReportService weeklyReportService;

    @Mock
    private AttendanceReportLogService reportLogService;

    @InjectMocks
    private AttendanceController attendanceController;

    @BeforeEach
    void setup() {
        attendanceController = new AttendanceController(attendanceService, soapClient, emailService, weeklyReportService, reportLogService);
    }

    @Test
    void testFetchAttendance() {
        // Arrange
        String date = "2022-01-01";
        SOAPMessage response = mock(SOAPMessage.class);
        List<AttendanceSoapData> rawData = new ArrayList<>();
        when(soapClient.callSoap(any(), any())).thenReturn(response);
        when(SoapParser.parse(any())).thenReturn(rawData);
        when(attendanceService.processSoapData(any())).thenReturn(new ArrayList<>());

        // Act
        List<AttendanceRecord> result = attendanceController.fetchAttendance(date);

        // Assert
        assertEquals(0, result.size());
        verify(soapClient, times(1)).callSoap(date, date);
        verify(SoapParser.parse(any()), times(1));
        verify(attendanceService, times(1)).processSoapData(rawData);
    }

    @Test
    void testFetchAttendanceNullDate() {
        // Arrange
        String date = null;
        SOAPMessage response = mock(SOAPMessage.class);
        List<AttendanceSoapData> rawData = new ArrayList<>();
        when(soapClient.callSoap(any(), any())).thenReturn(response);
        when(SoapParser.parse(any())).thenReturn(rawData);
        when(attendanceService.processSoapData(any())).thenReturn(new ArrayList<>());

        // Act
        List<AttendanceRecord> result = attendanceController.fetchAttendance(date);

        // Assert
        assertEquals(0, result.size());
        verify(soapClient, times(1)).callSoap(LocalDate.now().toString(), LocalDate.now().toString());
        verify(SoapParser.parse(any()), times(1));
        verify(attendanceService, times(1)).processSoapData(rawData);
    }

    @Test
    void testGetAttendanceDaily() {
        // Arrange
        String date = "2022-01-01";
        SOAPMessage response = mock(SOAPMessage.class);
        List<AttendanceSoapData> rawData = new ArrayList<>();
        when(soapClient.callSoap(any(), any())).thenReturn(response);
        when(SoapParser.parse(any())).thenReturn(rawData);
        when(attendanceService.processSoapData(any())).thenReturn(new ArrayList<>());

        // Act
        ResponseEntity<Map<String, Object>> result = attendanceController.getAttendance(date, "daily");

        // Assert
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals(0, (int) result.getBody().get("summary"));
        verify(soapClient, times(1)).callSoap(date, date);
        verify(SoapParser.parse(any()), times(1));
        verify(attendanceService, times(1)).processSoapData(rawData);
    }

    @Test
    void testGetAttendanceWeekly() {
        // Arrange
        String date = "2022-01-01";
        SOAPMessage response = mock(SOAPMessage.class);
        List<AttendanceSoapData> rawData = new ArrayList<>();
        when(soapClient.callSoap(any(), any())).thenReturn(response);
        when(SoapParser.parse(any())).thenReturn(rawData);
        when(attendanceService.processSoapData(any())).thenReturn(new ArrayList<>());
        when(weeklyReportService.getWeekStartMonday(any())).thenReturn(LocalDate.of(2022, 1, 3));

        // Act
        ResponseEntity<Map<String, Object>> result = attendanceController.getAttendance(date, "weekly");

        // Assert
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals(0, (int) result.getBody().get("summary"));
        verify(soapClient, times(7)).callSoap(any(), any());
        verify(SoapParser.parse(any()), times(7));
        verify(attendanceService, times(7)).processSoapData(rawData);
    }

    @Test
    void testSendEmail() {
        // Arrange
        AttendanceController.EmailRequest req = new AttendanceController.EmailRequest();
        req.to = new ArrayList<>();
        req.to.add("test@example.com");
        req.subject = "Test Email";
        req.htmlBody = "<html><body>Hello World!</body></html>";

        // Act
        ResponseEntity<Map<String, Object>> result = attendanceController.sendEmail(req);

        // Assert
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals(true, result.getBody().get("success"));
        verify(emailService, times(1)).sendHtmlEmail(any(), any(), any(), any(), any());
    }

    @Test
    void testSendEmailInvalidRequest() {
        // Arrange
        AttendanceController.EmailRequest req = new AttendanceController.EmailRequest();
        req.to = new ArrayList<>();

        // Act
        ResponseEntity<Map<String, Object>> result = attendanceController.sendEmail(req);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, result.getStatusCode());
        assertEquals(false, result.getBody().get("success"));
        verify(emailService, never()).sendHtmlEmail(any(), any(), any(), any(), any());
    }

    @Test
    void testGetHistory() {
        // Arrange
        List<AttendanceReportLog> logs = new ArrayList<>();
        when(reportLogService.findAll()).thenReturn(logs);

        // Act
        ResponseEntity<List<AttendanceController.HistoryEntry>> result = attendanceController.getHistory();

        // Assert
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals(0, result.getBody().size());
        verify(reportLogService, times(1)).findAll();
    }

    @Test
    void testBuildSummary() {
        // Arrange
        int count = 1;
        String source = "Manual";

        // Act
        String result = attendanceController.buildSummary(count, source);

        // Assert
        assertEquals("1 Employee (Manual)", result);
    }

    @Test
    void testBuildSummaryMultiple() {
        // Arrange
        int count = 2;
}}