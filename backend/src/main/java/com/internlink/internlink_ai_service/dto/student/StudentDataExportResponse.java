package com.internlink.internlink_ai_service.dto.student;

import com.internlink.internlink_ai_service.dto.StudentMeResponse;
import com.internlink.internlink_ai_service.dto.application.ApplicationResponse;
import com.internlink.internlink_ai_service.dto.bookmark.BookmarkResponse;
import com.internlink.internlink_ai_service.dto.notification.NotificationResponse;

import java.util.List;

public class StudentDataExportResponse {

    private final StudentMeResponse profile;
    private final List<ApplicationResponse> applications;
    private final List<BookmarkResponse> bookmarks;
    private final List<NotificationResponse> notifications;

    public StudentDataExportResponse(StudentMeResponse profile,
                                      List<ApplicationResponse> applications,
                                      List<BookmarkResponse> bookmarks,
                                      List<NotificationResponse> notifications) {
        this.profile = profile;
        this.applications = applications;
        this.bookmarks = bookmarks;
        this.notifications = notifications;
    }

    public StudentMeResponse getProfile() {
        return profile;
    }

    public List<ApplicationResponse> getApplications() {
        return applications;
    }

    public List<BookmarkResponse> getBookmarks() {
        return bookmarks;
    }

    public List<NotificationResponse> getNotifications() {
        return notifications;
    }
}
