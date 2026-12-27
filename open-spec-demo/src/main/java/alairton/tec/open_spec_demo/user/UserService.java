package alairton.tec.open_spec_demo.user;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class UserService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional
	public UserResponse create(CreateUserRequest request) {
		String normalizedName = request.name().trim();
		String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);

		if (userRepository.existsByEmail(normalizedEmail)) {
			throw new EmailAlreadyExistsException(normalizedEmail);
		}

		String passwordHash = passwordEncoder.encode(request.password());
		User user = new User(normalizedName, normalizedEmail, passwordHash, Instant.now());

		try {
			User savedUser = userRepository.saveAndFlush(user);
			return UserResponse.from(savedUser);
		} catch (DataIntegrityViolationException ex) {
			throw new EmailAlreadyExistsException(normalizedEmail, ex);
		}
	}

	@Transactional(readOnly = true)
	public List<UserResponse> findAll() {
		return userRepository.findAllByOrderByCreatedAtAscIdAsc().stream()
			.map(UserResponse::from)
			.toList();
	}

	@Transactional(readOnly = true)
	public UserResponse findById(UUID id) {
		return userRepository.findById(id)
			.map(UserResponse::from)
			.orElseThrow(() -> new UserNotFoundException(id));
	}
}
