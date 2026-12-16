package be.winx.lms_backend.common.security;

import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Every authenticated user may call the annotated service method, whatever their role (e.g. reading or updating their own profile).
 * <p>
 * Put it on <b>service</b> methods, not on controllers or MCP tools: both call the service, so a check here
 * protects every way in. Denied calls throw {@code AccessDeniedException} (403 over REST, an error result over MCP).
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@PreAuthorize("isAuthenticated()")
public @interface AuthenticatedUser {
}
