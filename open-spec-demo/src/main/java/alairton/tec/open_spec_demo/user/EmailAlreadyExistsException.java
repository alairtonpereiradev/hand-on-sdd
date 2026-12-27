package alairton.tec.open_spec_demo.user;

public class EmailAlreadyExistsException extends RuntimeException {

	public EmailAlreadyExistsException(String email) {
		super("User with email '" + email + "' already exists");
	}

	public EmailAlreadyExistsException(String email, Throwable cause) {
		super("User with email '" + email + "' already exists", cause);
	}
}
