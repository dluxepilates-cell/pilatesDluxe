package com.pilatesdluxe.plan;

import com.pilatesdluxe.plan.dto.PlanRequest;
import com.pilatesdluxe.plan.dto.PlanResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// CHANGE: admin CRUD for plans - RBAC enforced by SecurityConfig (hasRole ADMIN on /v1/admin/**)
@Tag(name = "Admin: Plans")
@RestController
@RequestMapping("/v1/admin/plans")
@RequiredArgsConstructor
public class AdminPlanController {

    private final PlanService planService;

    @Operation(summary = "List every plan including inactive ones")
    @GetMapping
    public List<PlanResponse> listAll() {
        return planService.getAllPlans();
    }

    @Operation(summary = "Create a plan")
    @PostMapping
    public ResponseEntity<PlanResponse> create(@Valid @RequestBody PlanRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(planService.createPlan(request));
    }

    @Operation(summary = "Update a plan (name, sessions, validity, price, active toggle)")
    @PutMapping("/{id}")
    public PlanResponse update(@PathVariable Long id, @Valid @RequestBody PlanRequest request) {
        return planService.updatePlan(id, request);
    }

    @Operation(summary = "Delete a plan (blocked if purchase history exists)")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        planService.deletePlan(id);
        return ResponseEntity.noContent().build();
    }
}
