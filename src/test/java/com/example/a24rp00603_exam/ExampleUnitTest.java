package com.example.a24rp00603_exam;

import com.example.a24rp00603_exam.model.PrintJob;
import com.example.a24rp00603_exam.model.User;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ExampleUnitTest {

    @Test
    public void userRoleHelpers_matchExpectedRoles() {
        User requester = new User(1, "Alice Uwimana", "staff1", User.ROLE_STAFF_REQUESTER);
        assertTrue(requester.isStaffRequester());
        assertFalse(requester.isPrintOperator());
        assertEquals("Staff Requester", requester.getRoleDisplayName());

        User operator = new User(2, "Eric Ndayisaba", "operator1", User.ROLE_PRINT_OPERATOR);
        assertTrue(operator.isPrintOperator());
        assertFalse(operator.isStaffRequester());
        assertEquals("Print Operator", operator.getRoleDisplayName());
    }

    @Test
    public void printJobStatusAndModeHelpers_areAccurate() {
        PrintJob pendingJob = new PrintJob(
                10, 1, "Alice Uwimana", "staff1",
                "Exam Timetable", 5, 20, PrintJob.MODE_COLOUR,
                "uploads/req_1.pdf", PrintJob.STATUS_PENDING, "Pending",
                false, "2026-12-07 10:00:00", null
        );
        assertTrue(pendingJob.isPending());
        assertFalse(pendingJob.isInProgress());
        assertFalse(pendingJob.isReady());
        assertFalse(pendingJob.isCancelled());
        assertEquals("Colour", pendingJob.getPrintModeLabel());

        PrintJob cancelledJob = new PrintJob(
                11, 1, "Alice Uwimana", "staff1",
                "Draft Notes", 2, 1, PrintJob.MODE_BW,
                "uploads/req_2.pdf", PrintJob.STATUS_PENDING, "Cancelled",
                true, "2026-12-07 10:05:00", "2026-12-07 10:10:00"
        );
        assertTrue(cancelledJob.isCancelled());
        assertFalse(cancelledJob.isPending());
        assertEquals("Black & White", cancelledJob.getPrintModeLabel());
    }
}
