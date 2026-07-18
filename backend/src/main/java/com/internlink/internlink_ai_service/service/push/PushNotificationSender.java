package com.internlink.internlink_ai_service.service.push;

import com.internlink.internlink_ai_service.entity.Student;
import com.internlink.internlink_ai_service.entity.enums.NotificationType;

public interface PushNotificationSender {

    void send(Student student, NotificationType type, String message);
}
