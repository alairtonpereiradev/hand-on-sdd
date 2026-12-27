package alairton.tec.open_spec_demo.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

	@Mock
	private UserRepository userRepository;

	private PasswordEncoder passwordEncoder;
	private UserService userService;

	@BeforeEach
	void setUp() {
		passwordEncoder = new BCryptPasswordEncoder();
		userService = new UserService(userRepository, passwordEncoder);
	}

	@Test
	void createShouldNormalizeFieldsHashPasswordAndPersistUser() {
		UUID generatedId = UUID.randomUUID();
		CreateUserRequest request = new CreateUserRequest(
			"  Maria Silva  ",
			"  Maria.Silva@Example.COM  ",
			"StrongPassword1!"
		);

		when(userRepository.existsByEmail("maria.silva@example.com")).thenReturn(false);
		when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> {
			User user = invocation.getArgument(0);
			ReflectionTestUtils.setField(user, "id", generatedId);
			return user;
		});

		UserResponse response = userService.create(request);

		ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).saveAndFlush(userCaptor.capture());

		User persisted = userCaptor.getValue();
		assertThat(persisted.getName()).isEqualTo("Maria Silva");
		assertThat(persisted.getEmail()).isEqualTo("maria.silva@example.com");
		assertThat(persisted.getPasswordHash()).isNotEqualTo("StrongPassword1!");
		assertThat(passwordEncoder.matches("StrongPassword1!", persisted.getPasswordHash())).isTrue();
		assertThat(persisted.getCreatedAt()).isNotNull();

		assertThat(response.id()).isEqualTo(generatedId);
		assertThat(response.name()).isEqualTo("Maria Silva");
		assertThat(response.email()).isEqualTo("maria.silva@example.com");
		assertThat(response.createdAt()).isEqualTo(persisted.getCreatedAt());
	}

	@Test
	void createShouldThrowWhenEmailAlreadyExists() {
		CreateUserRequest request = new CreateUserRequest("Ana", "ANA@Example.com", "StrongPassword1!");
		when(userRepository.existsByEmail("ana@example.com")).thenReturn(true);

		assertThatThrownBy(() -> userService.create(request))
			.isInstanceOf(EmailAlreadyExistsException.class)
			.hasMessageContaining("ana@example.com");

		verify(userRepository, never()).saveAndFlush(any(User.class));
	}

	@Test
	void createShouldTranslateDataIntegrityViolationToEmailAlreadyExistsException() {
		CreateUserRequest request = new CreateUserRequest("Ana", "ana@example.com", "StrongPassword1!");
		when(userRepository.existsByEmail("ana@example.com")).thenReturn(false);
		when(userRepository.saveAndFlush(any(User.class)))
			.thenThrow(new DataIntegrityViolationException("Unique index or primary key violation"));

		assertThatThrownBy(() -> userService.create(request))
			.isInstanceOf(EmailAlreadyExistsException.class)
			.hasMessageContaining("ana@example.com");
	}

	@Test
	void findAllShouldReturnEmptyListWhenNoUsersExist() {
		when(userRepository.findAllByOrderByCreatedAtAscIdAsc()).thenReturn(List.of());

		List<UserResponse> responses = userService.findAll();

		assertThat(responses).isEmpty();
	}

	@Test
	void findAllShouldReturnOrderedUserResponses() {
		UUID firstId = UUID.randomUUID();
		UUID secondId = UUID.randomUUID();
		Instant firstCreatedAt = Instant.parse("2026-12-27T10:00:00Z");
		Instant secondCreatedAt = Instant.parse("2026-12-27T10:05:00Z");

		User firstUser = new User("Ana", "ana@example.com", "hashed-1", firstCreatedAt);
		ReflectionTestUtils.setField(firstUser, "id", firstId);
		User secondUser = new User("Bruno", "bruno@example.com", "hashed-2", secondCreatedAt);
		ReflectionTestUtils.setField(secondUser, "id", secondId);

		when(userRepository.findAllByOrderByCreatedAtAscIdAsc()).thenReturn(List.of(firstUser, secondUser));

		List<UserResponse> responses = userService.findAll();

		assertThat(responses).containsExactly(
			new UserResponse(firstId, "Ana", "ana@example.com", firstCreatedAt),
			new UserResponse(secondId, "Bruno", "bruno@example.com", secondCreatedAt)
		);
	}

	@Test
	void findByIdShouldReturnUserResponseWhenFound() {
		UUID id = UUID.randomUUID();
		Instant createdAt = Instant.now();
		User user = new User("Maria Silva", "maria@example.com", "hashed-password", createdAt);
		ReflectionTestUtils.setField(user, "id", id);

		when(userRepository.findById(id)).thenReturn(Optional.of(user));

		UserResponse response = userService.findById(id);

		assertThat(response.id()).isEqualTo(id);
		assertThat(response.name()).isEqualTo("Maria Silva");
		assertThat(response.email()).isEqualTo("maria@example.com");
		assertThat(response.createdAt()).isEqualTo(createdAt);
	}

	@Test
	void findByIdShouldThrowWhenUserDoesNotExist() {
		UUID id = UUID.randomUUID();
		when(userRepository.findById(id)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> userService.findById(id))
			.isInstanceOf(UserNotFoundException.class)
			.hasMessageContaining(id.toString());
	}
}
