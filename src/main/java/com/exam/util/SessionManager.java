package com.exam.util;

import com.exam.model.Exam;
import com.exam.model.Role;
import com.exam.model.User;

public class SessionManager {

    private static User currentUser = null;
    private static Exam activeExam  = null;

    private SessionManager() {}

    public static void login(User user) {
        currentUser = user;
        activeExam  = null;
    }

    public static void logout() {
        currentUser = null;
        activeExam  = null;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    public static boolean isAdmin() {
        return currentUser != null && currentUser.getRole() == Role.ADMIN;
    }

    public static boolean isStudent() {
        return currentUser != null && currentUser.getRole() == Role.STUDENT;
    }

    // ── Exam session lock ─────────────────────────────────────────

    /** Called when a student begins an exam attempt. Locks the session to this exam. */
    public static void startExam(Exam exam) {
        activeExam = exam;
    }

    /** Called on successful submission or after navigating away post-submit. */
    public static void endExam() {
        activeExam = null;
    }

    public static Exam getActiveExam() {
        return activeExam;
    }

    /** True while the student has an exam in progress (started but not yet submitted). */
    public static boolean isInExam() {
        return activeExam != null;
    }
}