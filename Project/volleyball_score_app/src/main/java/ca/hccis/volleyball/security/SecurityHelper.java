package ca.hccis.volleyball.security;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import java.util.Locale;

/** Email rule used by the secured reference-style endpoint.
 * @author John Aquino
 * @since 20261201
 */
@Component("securityHelper")
public class SecurityHelper {
    public boolean hasAllowedEmail(Jwt jwt) {
        if (jwt == null) { return false; }
        String email = jwt.getClaimAsString("email");
        return Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))
                && email != null && email.toLowerCase(Locale.ROOT).endsWith("@gmail.com");
    }
}
