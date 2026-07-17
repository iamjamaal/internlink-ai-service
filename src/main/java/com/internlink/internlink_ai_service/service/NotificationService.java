package com.internlink.internlink_ai_service.service;

import com.internlink.internlink_ai_service.dto.notification.NotificationResponse;
import com.internlink.internlink_ai_service.entity.Notification;
import com.internlink.internlink_ai_service.entity.Student;
import com.internlink.internlink_ai_service.entity.enums.NotificationType;
import com.internlink.internlink_ai_service.repository.NotificationRepository;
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

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void notify(Student student, NotificationType type, String message) {
        Notification notification = new Notification();
        notification.setStudent(student);
        notification.setType(type);
        notification.setMessage(message);
        notificationRepository.save(notification);

        log.info("Push notification for student {}: [{}] {}", student.getId(), type, message);
    }

    public List<NotificationResponse> getForStudent(Long studentId) {
        return notificationRepository.findByStudentIdOrderByCreatedAtDesc(studentId).stream()
                .map(NotificationResponse::new)
                .toList();
    }
}
