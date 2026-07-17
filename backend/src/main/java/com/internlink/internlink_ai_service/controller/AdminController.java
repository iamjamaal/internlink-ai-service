package com.internlink.internlink_ai_service.controller;

import com.internlink.internlink_ai_service.dto.CompanyMeResponse;
import com.internlink.internlink_ai_service.dto.StudentMeResponse;
import com.internlink.internlink_ai_service.dto.admin.AdminMetricsResponse;
import com.internlink.internlink_ai_service.dto.listing.ListingResponse;
import com.internlink.internlink_ai_service.dto.university.UniversityMeResponse;
import com.internlink.internlink_ai_service.service.AdminService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/metrics")
    public AdminMetricsResponse metrics() {
        return adminService.getMetrics();
    }

    @GetMapping("/students")
    public List<StudentMeResponse> students() {
        return adminService.listStudents();
    }

    @GetMapping("/companies")
    public List<CompanyMeResponse> companies() {
        return adminService.listCompanies();
    }

    @GetMapping("/universities")
    public List<UniversityMeResponse> universities() {
        return adminService.listUniversities();
    }

    @GetMapping("/listings")
    public List<ListingResponse> listings() {
        return adminService.listListings();
    }

    @PostMapping("/students/{studentId}/suspend")
    public StudentMeResponse suspendStudent(@PathVariable Long studentId) {
        return adminService.setStudentSuspended(studentId, true);
    }

    @PostMapping("/students/{studentId}/unsuspend")
    public StudentMeResponse unsuspendStudent(@PathVariable Long studentId) {
        return adminService.setStudentSuspended(studentId, false);
    }

    @PostMapping("/companies/{companyId}/suspend")
    public CompanyMeResponse suspendCompany(@PathVariable Long companyId) {
        return adminService.setCompanySuspended(companyId, true);
    }

    @PostMapping("/companies/{companyId}/unsuspend")
    public CompanyMeResponse unsuspendCompany(@PathVariable Long companyId) {
        return adminService.setCompanySuspended(companyId, false);
    }

    @PostMapping("/universities/{universityId}/suspend")
    public UniversityMeResponse suspendUniversity(@PathVariable Long universityId) {
        return adminService.setUniversitySuspended(universityId, true);
    }

    @PostMapping("/universities/{universityId}/unsuspend")
    public UniversityMeResponse unsuspendUniversity(@PathVariable Long universityId) {
        return adminService.setUniversitySuspended(universityId, false);
    }

    @PostMapping("/listings/{listingId}/takedown")
    public ListingResponse takeDownListing(@PathVariable Long listingId) {
        return adminService.takeDownListing(listingId);
    }
}
