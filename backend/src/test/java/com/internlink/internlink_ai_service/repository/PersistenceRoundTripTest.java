package com.internlink.internlink_ai_service.repository;

import com.internlink.internlink_ai_service.entity.Application;
import com.internlink.internlink_ai_service.entity.Company;
import com.internlink.internlink_ai_service.entity.Listing;
import com.internlink.internlink_ai_service.entity.Student;
import com.internlink.internlink_ai_service.entity.enums.ApplicationStatus;
import com.internlink.internlink_ai_service.entity.enums.SubscriptionPlan;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PersistenceRoundTripTest {

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private ListingRepository listingRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Test
    void savesAndReloadsStudentCompanyListingAndApplication() {
        Company company = new Company();
        company.setCompanyName("Acme Corp");
        company.setEmail("hr@acme.test");
        company.setPasswordHash("hashed");
        company.setConsentGivenAt(LocalDateTime.now());
        company = companyRepository.save(company);

        Listing listing = new Listing();
        listing.setCompany(company);
        listing.setTitle("Software Developer Intern");
        listing.setLocation("Accra");
        listing.setIndustry("Technology");
        listing.setRequiredSkills(List.of("Java", "SQL"));
        listing = listingRepository.save(listing);

        Student student = new Student();
        student.setFullName("Ama Mensah");
        student.setEmail("ama.mensah@university.test");
        student.setPasswordHash("hashed");
        student.setSkills(List.of("Java", "Spring Boot"));
        student.setSubscriptionPlan(SubscriptionPlan.MONTHLY);
        student.setConsentGivenAt(LocalDateTime.now());
        student = studentRepository.save(student);

        Application application = new Application();
        application.setStudent(student);
        application.setListing(listing);
        application.setStatus(ApplicationStatus.APPLIED);
        application = applicationRepository.save(application);

        Student reloadedStudent = studentRepository.findById(student.getId()).orElseThrow();
        assertThat(reloadedStudent.getSkills()).containsExactlyInAnyOrder("Java", "Spring Boot");
        assertThat(reloadedStudent.getSubscriptionPlan()).isEqualTo(SubscriptionPlan.MONTHLY);
        assertThat(reloadedStudent.getCreatedAt()).isNotNull();

        Listing reloadedListing = listingRepository.findById(listing.getId()).orElseThrow();
        assertThat(reloadedListing.getRequiredSkills()).containsExactlyInAnyOrder("Java", "SQL");
        assertThat(reloadedListing.getCompany().getCompanyName()).isEqualTo("Acme Corp");

        Application reloadedApplication = applicationRepository
                .findByStudentIdAndListingId(student.getId(), listing.getId())
                .orElseThrow();
        assertThat(reloadedApplication.getStatus()).isEqualTo(ApplicationStatus.APPLIED);
        assertThat(reloadedApplication.getAppliedAt()).isNotNull();
        assertThat(reloadedApplication.getId()).isEqualTo(application.getId());
    }
}
