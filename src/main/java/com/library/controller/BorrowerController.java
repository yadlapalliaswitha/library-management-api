package com.library.controller;

import com.library.dto.BorrowerDTO;
import com.library.model.Borrower;
import com.library.service.BorrowerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/borrowers")
@RequiredArgsConstructor
public class BorrowerController {

    private final BorrowerService borrowerService;

    /**
     * POST /api/borrowers/borrow
     * Body: { bookId, name, email, dueDays? }
     */
    @PostMapping("/borrow")
    public ResponseEntity<BorrowerDTO.BorrowResponse> borrowBook(
            @Valid @RequestBody BorrowerDTO.BorrowRequest request
    ) {
        return ResponseEntity.ok(borrowerService.borrowBook(request));
    }

    /**
     * PUT /api/borrowers/{id}/return
     */
    @PutMapping("/{id}/return")
    public ResponseEntity<BorrowerDTO.BorrowResponse> returnBook(@PathVariable Long id) {
        return ResponseEntity.ok(borrowerService.returnBook(id));
    }

    /**
     * GET /api/borrowers/active?page=0&size=10
     */
    @GetMapping("/active")
    public ResponseEntity<Page<Borrower>> getActiveBorrows(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(borrowerService.getActiveBorrows(pageable));
    }

    /**
     * GET /api/borrowers/overdue
     */
    @GetMapping("/overdue")
    public ResponseEntity<List<Borrower>> getOverdueBorrows() {
        return ResponseEntity.ok(borrowerService.getOverdueBorrows());
    }
}
