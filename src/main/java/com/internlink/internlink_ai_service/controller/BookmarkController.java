package com.internlink.internlink_ai_service.controller;

import com.internlink.internlink_ai_service.dto.bookmark.BookmarkRequest;
import com.internlink.internlink_ai_service.dto.bookmark.BookmarkResponse;
import com.internlink.internlink_ai_service.security.AuthenticatedAccount;
import com.internlink.internlink_ai_service.service.BookmarkService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/students/bookmarks")
public class BookmarkController {

    private final BookmarkService bookmarkService;

    public BookmarkController(BookmarkService bookmarkService) {
        this.bookmarkService = bookmarkService;
    }

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<BookmarkResponse> add(@AuthenticationPrincipal AuthenticatedAccount account,
                                                 @Valid @RequestBody BookmarkRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookmarkService.addBookmark(account.id(), request.getListingId()));
    }

    @GetMapping
    @PreAuthorize("hasRole('STUDENT')")
    public List<BookmarkResponse> list(@AuthenticationPrincipal AuthenticatedAccount account) {
        return bookmarkService.getOwnBookmarks(account.id());
    }

    @DeleteMapping("/{listingId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Void> remove(@AuthenticationPrincipal AuthenticatedAccount account,
                                        @PathVariable Long listingId) {
        bookmarkService.removeBookmark(account.id(), listingId);
        return ResponseEntity.noContent().build();
    }
}
