package alairton.tec.open_spec_demo.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Locale;

public record CreateUserRequest(
	@NotBlank(message = "Name is required")
	@Size(max = 120, message = "Name must be at most 120 characters")
	String name,

	@NotBlank(message = "Email is required")
	@Email(message = "Email must be a valid email address")
	@Size(max = 255, message = "Email must be at most 255 characters")
	String email,

	@NotBlank(message = "Password is required")
	@Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters")
	String password
) {
	public CreateUserRequest {
		name = name != null ? name.trim() : null;
		email = email != null ? email.trim().toLowerCase(Locale.ROOT) : null;
	}

	@Override
	public String toString() {
		return "CreateUserRequest[name=" + name + ", email=" + email + ", password=***]";
	}
}
