package ca.hccis.volleyball.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/** Google JWT protected service
 * @author John Aquino
 * @since 20261201
 */
@RestController
@RequestMapping("/apisecure/v1")
@SecurityScheme(name = "googleBearer", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class TestSecureRestController {
    @GetMapping("/user-profile")
    @Operation(summary = "Read the Google profile with a valid ID token")
    @SecurityRequirement(name = "googleBearer")
    @PreAuthorize("@securityHelper.hasAllowedEmail(authentication.principal)")
    public Map<String, Object> getUserProfile(@AuthenticationPrincipal Jwt jwt) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "Authenticated via Google!");
        result.put("googleID", jwt.getSubject());
        result.put("email", jwt.getClaimAsString("email"));
        result.put("name", jwt.getClaimAsString("name"));
        return result;
    }
}
