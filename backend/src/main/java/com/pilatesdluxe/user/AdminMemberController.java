package com.pilatesdluxe.user;

import com.pilatesdluxe.user.dto.AdminMemberDetailResponse;
import com.pilatesdluxe.user.dto.AdminMemberResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// CHANGE: staff console for customer info + bookings - RBAC enforced by SecurityConfig (/v1/admin/** -> ADMIN)
@Tag(name = "Admin: Members")
@RestController
@RequestMapping("/v1/admin/members")
@RequiredArgsConstructor
public class AdminMemberController {

    private final AdminMemberService adminMemberService;

    @Operation(summary = "Member roster with plan status, sessions left and expiry alerts (?q= searches name/email/phone)")
    @GetMapping
    public List<AdminMemberResponse> listMembers(
            @RequestParam(required = false) String q) {
        return adminMemberService.listMembers(q);
    }

    @Operation(summary = "One member's profile, credit bundles and booking history")
    @GetMapping("/{id}")
    public AdminMemberDetailResponse getMember(@PathVariable Long id) {
        return adminMemberService.getMemberDetail(id);
    }
}
