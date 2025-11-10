package io.kilo.bss.coverage;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CoverageNodeRepository extends JpaRepository<CoverageNode, UUID> {

    List<CoverageNode> findByNameContainingIgnoreCase(String name);
}