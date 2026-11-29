package com.pilatesdluxe.plan;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlanRepository extends JpaRepository<Plan, Long> {

    // CHANGE: public catalogue shows only active plans (purchaseable), admin sees all
    List<Plan> findAllByActiveTrueOrderByPriceInrAsc();

    List<Plan> findAllByOrderByIdAsc();

    // CHANGE: single-row lookup for the public detail endpoint (active only)
    Optional<Plan> findByIdAndActiveTrue(Long id);

    boolean existsByNameIgnoreCase(String name);

    // CHANGE: duplicate-name guard that ignores the plan being edited itself
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
