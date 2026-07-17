package com.internlink.internlink_ai_service.service;

import com.internlink.internlink_ai_service.dto.CompanyMeResponse;
import com.internlink.internlink_ai_service.dto.StudentMeResponse;
import com.internlink.internlink_ai_service.dto.admin.AdminMetricsResponse;
import com.internlink.internlink_ai_service.dto.listing.ListingResponse;
import com.internlink.internlink_ai_service.dto.university.UniversityMeResponse;
import com.internlink.internlink_ai_service.entity.Company;
import com.internlink.internlink_ai_service.entity.Listing;
import com.internlink.internlink_ai_service.entity.Student;
import com.internlink.internlink_ai_service.entity.University;
import com.internlink.internlink_ai_service.entity.enums.ApplicationStatus;
import com.internlink.internlink_ai_service.entity.enums.ListingStatus;
import com.internlink.internlink_ai_service.repository.ApplicationRepository;
import com.internlink.internlink_ai_service.repository.CompanyRepository;
import com.internlink.internlink_ai_service.repository.ListingRepository;
import com.internlink.internlink_ai_service.repository.StudentRepository;
import com.internlink.internlink_ai_service.repository.UniversityRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class AdminService {

    private final StudentRepository studentRepository;
    private final CompanyRepository companyRepository;
    private final UniversityRepository universityRepository;
    private final ListingRepository listingRepository;
    private final ApplicationRepository applicationRepository;

    public AdminService(StudentRepository studentRepository,
                         CompanyRepository companyRepository,
                         UniversityRepository universityRepository,
                         ListingRepository listingRepository,
                         ApplicationRepository applicationRepository) {
        this.studentRepository = studentRepository;
        this.companyRepository = companyRepository;
        this.universityRepository = universityRepository;
        this.listingRepository = listingRepository;
        this.applicationRepository = applicationRepository;
    }

    public AdminMetricsResponse getMetrics() {
        return new AdminMetricsResponse(
                studentRepository.count(),
                companyRepository.count(),
                universityRepository.count(),
                listingRepository.count(),
                listingRepository.countByStatus(ListingStatus.OPEN),
                listingRepository.countByStatus(ListingStatus.CLOSED),
                applicationRepository.count(),
                applicationRepository.countByStatus(ApplicationStatus.ACCEPTED),
                applicationRepository.countByStatus(ApplicationStatus.REJECTED));
    }

    public List<StudentMeResponse> listStudents() {
        return studentRepository.findAll().stream().map(StudentMeResponse::new).toList();
    }

    public List<CompanyMeResponse> listCompanies() {
        return companyRepository.findAll().stream().map(CompanyMeResponse::new).toList();
    }

    public List<UniversityMeResponse> listUniversities() {
        return universityRepository.findAll().stream().map(UniversityMeResponse::new).toList();
    }

    public List<ListingResponse> listListings() {
        return listingRepository.findAll().stream().map(ListingResponse::new).toList();
    }

    @Transactional
    public StudentMeResponse setStudentSuspended(Long studentId, boolean suspended) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
        student.setSuspended(suspended);
        return new StudentMeResponse(student);
    }

    @Transactional
    public CompanyMeResponse setCompanySuspended(Long companyId, boolean suspended) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found"));
        company.setSuspended(suspended);
        return new CompanyMeResponse(company);
    }

    @Transactional
    public UniversityMeResponse setUniversitySuspended(Long universityId, boolean suspended) {
        University university = universityRepository.findById(universityId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "University not found"));
        university.setSuspended(suspended);
        return new UniversityMeResponse(university);
    }

    @Transactional
    public ListingResponse takeDownListing(Long listingId) {
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
        listing.setStatus(ListingStatus.CLOSED);
        return new ListingResponse(listing);
    }
}
