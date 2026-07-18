package com.internlink.internlink_ai_service.service;

import com.internlink.internlink_ai_service.dto.notification.NotificationResponse;
import com.internlink.internlink_ai_service.entity.Notification;
import com.internlink.internlink_ai_service.entity.Student;
import com.internlink.internlink_ai_service.entity.enums.NotificationType;
import com.internlink.internlink_ai_service.repository.NotificationRepository;
import com.internlink.internlink_ai_service.service.push.PushNotificationSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final PushNotificationSender pushNotificationSender;

    public NotificationService(NotificationRepository notificationRepository,
                                PushNotificationSender pushNotificationSender) {
        this.notificationRepository = notificationRepository;
        this.pushNotificationSender = pushNotificationSender;
    }

    @Transactional
    public void notify(Student student, NotificationType type, String message) {
        Notification notification = new Notification();
        notification.setStudent(student);
        notification.setType(type);
        notification.setMessage(message);
        notificationRepository.save(notification);

        log.info("Push notification for student {}: [{}] {}", student.getId(), type, message);

        try {
            pushNotificationSender.send(student, type, message);
        } catch (RuntimeException ex) {
            log.warn("Push notification delivery failed for student {}", student.getId(), ex);
        }
    }

    public List<NotificationResponse> getForStudent(Long studentId) {
        return notificationRepository.findByStudentIdOrderByCreatedAtDesc(studentId).stream()
                .map(NotificationResponse::new)
                .toList();
    }
}
