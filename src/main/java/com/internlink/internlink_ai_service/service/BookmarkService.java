package com.internlink.internlink_ai_service.service;

import com.internlink.internlink_ai_service.dto.bookmark.BookmarkResponse;
import com.internlink.internlink_ai_service.entity.Bookmark;
import com.internlink.internlink_ai_service.entity.Listing;
import com.internlink.internlink_ai_service.entity.Student;
import com.internlink.internlink_ai_service.exception.ConflictException;
import com.internlink.internlink_ai_service.repository.BookmarkRepository;
import com.internlink.internlink_ai_service.repository.ListingRepository;
import com.internlink.internlink_ai_service.repository.StudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class BookmarkService {

    private final BookmarkRepository bookmarkRepository;
    private final ListingRepository listingRepository;
    private final StudentRepository studentRepository;

    public BookmarkService(BookmarkRepository bookmarkRepository,
                            ListingRepository listingRepository,
                            StudentRepository studentRepository) {
        this.bookmarkRepository = bookmarkRepository;
        this.listingRepository = listingRepository;
        this.studentRepository = studentRepository;
    }

    @Transactional
    public BookmarkResponse addBookmark(Long studentId, Long listingId) {
        if (bookmarkRepository.existsByStudentIdAndListingId(studentId, listingId)) {
            throw new ConflictException("This listing is already bookmarked");
        }

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));

        Bookmark bookmark = new Bookmark();
        bookmark.setStudent(student);
        bookmark.setListing(listing);
        bookmark = bookmarkRepository.save(bookmark);

        return new BookmarkResponse(bookmark);
    }

    public List<BookmarkResponse> getOwnBookmarks(Long studentId) {
        return bookmarkRepository.findByStudentId(studentId).stream()
                .map(BookmarkResponse::new)
                .toList();
    }

    @Transactional
    public void removeBookmark(Long studentId, Long listingId) {
        if (!bookmarkRepository.existsByStudentIdAndListingId(studentId, listingId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Bookmark not found");
        }
        bookmarkRepository.deleteByStudentIdAndListingId(studentId, listingId);
    }
}
