package com.pilatesdluxe.plan;

import com.pilatesdluxe.plan.dto.PlanResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Plans (public)")
@RestController
@RequestMapping("/v1/plans")
@RequiredArgsConstructor
public class PlanController {

    private final PlanService planService;
    private final PlanRepository planRepository;

    @Operation(summary = "Browse active plans (public, no login required)")
    @GetMapping
    public List<PlanResponse> listActivePlans() {
        return planService.getActivePlans();
    }

    @Operation(summary = "Single active plan by id (public)")
    @GetMapping("/{id}")
    public PlanResponse getPlan(@PathVariable Long id) {
        // CHANGE: dedicated repository lookup instead of filtering the full list (avoids loading all rows)
        Plan plan = planRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new com.pilatesdluxe.common.ResourceNotFoundException("Plan not found: " + id));
        return PlanResponse.from(plan);
    }
}
