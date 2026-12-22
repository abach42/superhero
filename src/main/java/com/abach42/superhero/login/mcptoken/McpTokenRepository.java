package com.abach42.superhero.login.mcptoken;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface McpTokenRepository extends JpaRepository<McpToken, UUID> {

    List<McpToken> findByUserEmailOrderByCreatedAtDesc(String email);

    Optional<McpToken> findByIdAndUserEmail(UUID id, String email);
}
