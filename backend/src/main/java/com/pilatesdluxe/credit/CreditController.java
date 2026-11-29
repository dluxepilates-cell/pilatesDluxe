package com.pilatesdluxe.credit;

import com.pilatesdluxe.credit.dto.CreditResponse;
import com.pilatesdluxe.credit.dto.PurchaseRequest;
import com.pilatesdluxe.security.SecurityUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Credits")
@RestController
@RequestMapping("/v1/credits")
@RequiredArgsConstructor
public class CreditController {

    private final CreditService creditService;

    @Operation(summary = "Purchase a plan -> creates a session-credit bundle (authenticated)")
    @PostMapping("/purchase")
    public ResponseEntity<CreditResponse> purchase(@AuthenticationPrincipal SecurityUser principal,
                                                   @Valid @RequestBody PurchaseRequest request) {
        // CHANGE: userId always taken from the JWT principal - clients can never purchase for another account
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(creditService.purchase(principal.getId(), request));
    }

    @Operation(summary = "My credit bundles with remaining sessions (dashboard)")
    @GetMapping("/me")
    public List<CreditResponse> myCredits(@AuthenticationPrincipal SecurityUser principal) {
        return creditService.getMyCredits(principal.getId());
    }
}
