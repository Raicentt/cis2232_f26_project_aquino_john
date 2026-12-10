package ca.hccis.volleyball.rest;

import ca.hccis.volleyball.jpa.entity.VolleyballMatch;
import ca.hccis.volleyball.service.VolleyballMatchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Secured Get All REST service using the existing Google JWT configuration.
 * @author John Aquino
 * @since 20261210
 */
@RestController
@RequestMapping("/apisecure/volleyballmatches/v1")
public class VolleyballMatchServiceSecure {
    private final VolleyballMatchService service;

    public VolleyballMatchServiceSecure(VolleyballMatchService service) {
        this.service = service;
    }

    /**
     * Return all matches to an authenticated user with a verified Gmail account.
     * @return JSON match list, including an empty list when no matches exist
     */
    @Operation(summary = "Secured service to get all volleyball matches")
    @SecurityRequirement(name = "googleBearer")
    @GetMapping({"", "/"})
    @PreAuthorize("@securityHelper.hasAllowedEmail(authentication.principal)")
    public ResponseEntity<List<VolleyballMatch>> getAll() {
        return ResponseEntity.ok(service.getAll());
    }
}
