package realestateparent.authservice.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(

        @JsonProperty("email")
        @Email @NotBlank String email,

        @JsonProperty("password")
        @NotBlank String password
) {
}

/*
 * Record (Java 14+, stable in Java 16)
 * - Special class for immutable data carriers
 * - Declare fields ("record components") only
 * - Compiler auto-generates:
 *      • private final fields
 *      • all-args constructor
 *      • getters (field name methods)
 *      • equals(), hashCode(), toString()
 * - Purpose: reduce boilerplate for simple data classes
 */

