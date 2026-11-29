package com.pilatesdluxe.plan;

import com.pilatesdluxe.common.ConflictException;
import com.pilatesdluxe.common.ResourceNotFoundException;
import com.pilatesdluxe.credit.UserPlanCreditRepository;
import com.pilatesdluxe.plan.dto.PlanRequest;
import com.pilatesdluxe.plan.dto.PlanResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// CHANGE: live plan/pricing CRUD - admin edits take effect instantly, no redeploy (replaces demo's local state edit)
@Service
@RequiredArgsConstructor
public class PlanService {

    private final PlanRepository planRepository;
    private final UserPlanCreditRepository creditRepository;

    @Transactional(readOnly = true)
    public List<PlanResponse> getActivePlans() {
        return planRepository.findAllByActiveTrueOrderByPriceInrAsc().stream().map(PlanResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<PlanResponse> getAllPlans() {
        return planRepository.findAllByOrderByIdAsc().stream().map(PlanResponse::from).toList();
    }

    @Transactional
    public PlanResponse createPlan(PlanRequest request) {
        if (planRepository.existsByNameIgnoreCase(request.name())) {
            throw new ConflictException("A plan with this name already exists");
        }
        Plan plan = Plan.builder()
                .name(request.name().trim())
                .description(request.description())
                .sessionCount(request.sessionCount())
                .validityDays(request.validityDays())
                .priceInr(request.priceInr())
                .badge(request.badge())
                .active(request.active() == null || request.active()) // CHANGE: default to active unless explicitly false
                .build();
        return PlanResponse.from(planRepository.save(plan));
    }

    @Transactional
    public PlanResponse updatePlan(Long id, PlanRequest request) {
        Plan plan = planRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Plan not found: " + id));
        if (planRepository.existsByNameIgnoreCaseAndIdNot(request.name(), id)) {
            throw new ConflictException("A plan with this name already exists");
        }
        plan.setName(request.name().trim());
        plan.setDescription(request.description());
        plan.setSessionCount(request.sessionCount());
        plan.setValidityDays(request.validityDays());
        plan.setPriceInr(request.priceInr());
        plan.setBadge(request.badge());
        if (request.active() != null) plan.setActive(request.active());
        return PlanResponse.from(planRepository.save(plan));
    }

    @Transactional
    public void deletePlan(Long id) {
        Plan plan = planRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Plan not found: " + id));
        // CHANGE: plans referenced by purchases cannot be deleted (audit trail) - deactivate instead
        if (creditRepository.existsByPlanId(id)) {
            throw new ConflictException("Plan has active purchase history; deactivate it instead of deleting");
        }
        planRepository.delete(plan);
    }
}
