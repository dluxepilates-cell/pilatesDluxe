package com.pilatesdluxe.credit;

import com.pilatesdluxe.common.BadRequestException;
import com.pilatesdluxe.common.ResourceNotFoundException;
import com.pilatesdluxe.credit.dto.CreditResponse;
import com.pilatesdluxe.credit.dto.PurchaseRequest;
import com.pilatesdluxe.plan.Plan;
import com.pilatesdluxe.plan.PlanRepository;
import com.pilatesdluxe.user.User;
import com.pilatesdluxe.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

// CHANGE: purchase grants a credit bundle snapshotting plan price/sessions at buy time (mock payment - see README Razorpay note)
@Service
@RequiredArgsConstructor
public class CreditService {

    private final UserPlanCreditRepository creditRepository;
    private final PlanRepository planRepository;
    private final UserRepository userRepository;

    @Transactional
    public CreditResponse purchase(Long userId, PurchaseRequest request) {
        Plan plan = planRepository.findById(request.planId())
                .orElseThrow(() -> new ResourceNotFoundException("Plan not found: " + request.planId()));
        if (!Boolean.TRUE.equals(plan.getActive())) {
            throw new BadRequestException("This plan is no longer available for purchase");
        }
        User user = userRepository.getReferenceById(userId);

        UserPlanCredit credit = UserPlanCredit.builder()
                .user(user)
                .plan(plan)
                .totalSessions(plan.getSessionCount())
                .remainingSessions(plan.getSessionCount())
                .pricePaid(plan.getPriceInr()) // CHANGE: snapshot price - future admin price edits never affect this purchase
                .status(CreditStatus.ACTIVE)
                .purchasedAt(java.time.Instant.now())
                .expiresAt(LocalDate.now().plusDays(plan.getValidityDays()))
                .build();
        return CreditResponse.from(creditRepository.save(credit));
    }

    @Transactional(readOnly = true)
    public List<CreditResponse> getMyCredits(Long userId) {
        return creditRepository.findByUserIdOrderByPurchasedAtDesc(userId).stream().map(CreditResponse::from).toList();
    }
}
