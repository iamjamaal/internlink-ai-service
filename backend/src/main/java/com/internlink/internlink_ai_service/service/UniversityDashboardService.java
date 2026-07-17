package com.internlink.internlink_ai_service.service;

import com.internlink.internlink_ai_service.dto.university.CompanyEngagementResponse;
import com.internlink.internlink_ai_service.dto.university.PlacementStatisticsResponse;
import com.internlink.internlink_ai_service.dto.university.StudentPlacementResponse;
import com.internlink.internlink_ai_service.dto.university.UniversityMeResponse;
import com.internlink.internlink_ai_service.entity.Application;
import com.internlink.internlink_ai_service.entity.Student;
import com.internlink.internlink_ai_service.entity.University;
import com.internlink.internlink_ai_service.entity.enums.ApplicationStatus;
import com.internlink.internlink_ai_service.entity.enums.PlacementStatus;
import com.internlink.internlink_ai_service.repository.ApplicationRepository;
import com.internlink.internlink_ai_service.repository.StudentRepository;
import com.internlink.internlink_ai_service.repository.UniversityRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class UniversityDashboardService {

    private final UniversityRepository universityRepository;
    private final StudentRepository studentRepository;
    private final ApplicationRepository applicationRepository;

    public UniversityDashboardService(UniversityRepository universityRepository,
                                       StudentRepository studentRepository,
                                       ApplicationRepository applicationRepository) {
        this.universityRepository = universityRepository;
        this.studentRepository = studentRepository;
        this.applicationRepository = applicationRepository;
    }

    public UniversityMeResponse getProfile(Long universityId) {
        University university = universityRepository.findById(universityId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "University not found"));
        return new UniversityMeResponse(university);
    }

    public List<StudentPlacementResponse> getStudents(Long universityId) {
        List<Student> students = studentRepository.findByUniversityId(universityId);
        Map<Long, List<Application>> applicationsByStudent = groupByStudentId(universityId);

        List<StudentPlacementResponse> result = new ArrayList<>();
        for (Student student : students) {
            List<Application> applications = applicationsByStudent.getOrDefault(student.getId(), List.of());
            PlacementStatus status = derivePlacementStatus(applications);
            result.add(new StudentPlacementResponse(student, status, applications.size()));
        }
        return result;
    }

    public PlacementStatisticsResponse getStatistics(Long universityId) {
        List<Student> students = studentRepository.findByUniversityId(universityId);
        Map<Long, List<Application>> applicationsByStudent = groupByStudentId(universityId);

        int notStarted = 0;
        int searching = 0;
        int placed = 0;
        int totalApplications = 0;

        for (Student student : students) {
            List<Application> applications = applicationsByStudent.getOrDefault(student.getId(), List.of());
            totalApplications += applications.size();
            switch (derivePlacementStatus(applications)) {
                case PLACED -> placed++;
                case SEARCHING -> searching++;
                case NOT_STARTED -> notStarted++;
            }
        }

        return new PlacementStatisticsResponse(students.size(), notStarted, searching, placed, totalApplications);
    }

    public List<CompanyEngagementResponse> getCompanyEngagement(Long universityId) {
        List<Application> applications = applicationRepository.findByStudent_UniversityId(universityId);

        Map<Long, String> companyNames = new LinkedHashMap<>();
        Map<Long, Integer> applicationCounts = new LinkedHashMap<>();
        Map<Long, Integer> acceptedCounts = new LinkedHashMap<>();

        for (Application application : applications) {
            Long companyId = application.getListing().getCompany().getId();
            companyNames.putIfAbsent(companyId, application.getListing().getCompany().getCompanyName());
            applicationCounts.merge(companyId, 1, Integer::sum);
            if (application.getStatus() == ApplicationStatus.ACCEPTED) {
                acceptedCounts.merge(companyId, 1, Integer::sum);
            }
        }

        List<CompanyEngagementResponse> result = new ArrayList<>();
        for (Map.Entry<Long, String> entry : companyNames.entrySet()) {
            Long companyId = entry.getKey();
            result.add(new CompanyEngagementResponse(
                    companyId,
                    entry.getValue(),
                    applicationCounts.getOrDefault(companyId, 0),
                    acceptedCounts.getOrDefault(companyId, 0)));
        }
        return result;
    }

    private Map<Long, List<Application>> groupByStudentId(Long universityId) {
        Map<Long, List<Application>> grouped = new LinkedHashMap<>();
        for (Application application : applicationRepository.findByStudent_UniversityId(universityId)) {
            grouped.computeIfAbsent(application.getStudent().getId(), id -> new ArrayList<>()).add(application);
        }
        return grouped;
    }

    private PlacementStatus derivePlacementStatus(List<Application> applications) {
        if (applications.stream().anyMatch(a -> a.getStatus() == ApplicationStatus.ACCEPTED)) {
            return PlacementStatus.PLACED;
        }
        if (!applications.isEmpty()) {
            return PlacementStatus.SEARCHING;
        }
        return PlacementStatus.NOT_STARTED;
    }
}
