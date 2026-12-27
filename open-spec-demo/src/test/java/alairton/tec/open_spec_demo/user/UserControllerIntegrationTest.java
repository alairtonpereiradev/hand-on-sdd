package alairton.tec.open_spec_demo.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UserControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@BeforeEach
	void setUp() {
		userRepository.deleteAll();
	}

	@Test
	void shouldCreateUserNormalizeFieldsHashPasswordAndHideCredentials() throws Exception {
		String payload = """
			{
			  "name": "  Maria Silva  ",
			  "email": "  Maria.Silva@Example.COM  ",
			  "password": "StrongPassword1!"
			}
			""";

		MvcResult result = mockMvc.perform(post("/api/v1/users")
				.contentType(MediaType.APPLICATION_JSON)
				.content(payload))
			.andExpect(status().isCreated())
			.andExpect(header().exists("Location"))
			.andExpect(jsonPath("$.id").isNotEmpty())
			.andExpect(jsonPath("$.name").value("Maria Silva"))
			.andExpect(jsonPath("$.email").value("maria.silva@example.com"))
			.andExpect(jsonPath("$.createdAt").isNotEmpty())
			.andExpect(jsonPath("$.password").doesNotExist())
			.andExpect(jsonPath("$.passwordHash").doesNotExist())
			.andReturn();

		String location = result.getResponse().getHeader("Location");
		assertThat(location).isNotNull().startsWith("/api/v1/users/");

		UUID createdId = UUID.fromString(location.substring("/api/v1/users/".length()));
		User persisted = userRepository.findById(createdId).orElseThrow();
		assertThat(persisted.getName()).isEqualTo("Maria Silva");
		assertThat(persisted.getEmail()).isEqualTo("maria.silva@example.com");
		assertThat(persisted.getPasswordHash()).isNotEqualTo("StrongPassword1!");
		assertThat(passwordEncoder.matches("StrongPassword1!", persisted.getPasswordHash())).isTrue();
	}

	@Test
	void shouldRejectMissingOrBlankRequiredFields() throws Exception {
		String payload = """
			{
			  "name": "   ",
			  "email": "",
			  "password": ""
			}
			""";

		mockMvc.perform(post("/api/v1/users")
				.contentType(MediaType.APPLICATION_JSON)
				.content(payload))
			.andExpect(status().isBadRequest())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.errors[?(@.field == 'name')]").isNotEmpty())
			.andExpect(jsonPath("$.errors[?(@.field == 'email')]").isNotEmpty())
			.andExpect(jsonPath("$.errors[?(@.field == 'password')]").isNotEmpty());

		assertThat(userRepository.count()).isZero();
	}

	@Test
	void shouldRejectMalformedEmail() throws Exception {
		String payload = """
			{
			  "name": "Maria Silva",
			  "email": "invalid-email",
			  "password": "StrongPassword1!"
			}
			""";

		mockMvc.perform(post("/api/v1/users")
				.contentType(MediaType.APPLICATION_JSON)
				.content(payload))
			.andExpect(status().isBadRequest())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.errors[?(@.field == 'email')]").isNotEmpty());

		assertThat(userRepository.count()).isZero();
	}

	@Test
	void shouldRejectPasswordOutsideLengthBounds() throws Exception {
		String shortPasswordPayload = """
			{
			  "name": "Maria Silva",
			  "email": "maria@example.com",
			  "password": "short12"
			}
			""";

		mockMvc.perform(post("/api/v1/users")
				.contentType(MediaType.APPLICATION_JSON)
				.content(shortPasswordPayload))
			.andExpect(status().isBadRequest())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.errors[?(@.field == 'password')]").isNotEmpty());

		String longPasswordPayload = """
			{
			  "name": "Maria Silva",
			  "email": "maria@example.com",
			  "password": "%s"
			}
			""".formatted("a".repeat(73));

		mockMvc.perform(post("/api/v1/users")
				.contentType(MediaType.APPLICATION_JSON)
				.content(longPasswordPayload))
			.andExpect(status().isBadRequest())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.errors[?(@.field == 'password')]").isNotEmpty());

		assertThat(userRepository.count()).isZero();
	}

	@Test
	void shouldRejectDuplicateEmailRegardlessOfCasing() throws Exception {
		String firstPayload = """
			{
			  "name": "Ana",
			  "email": "ana@example.com",
			  "password": "StrongPassword1!"
			}
			""";

		mockMvc.perform(post("/api/v1/users")
				.contentType(MediaType.APPLICATION_JSON)
				.content(firstPayload))
			.andExpect(status().isCreated());

		String duplicatePayload = """
			{
			  "name": "Ana Duplicate",
			  "email": "ANA@Example.com",
			  "password": "AnotherPassword1!"
			}
			""";

		mockMvc.perform(post("/api/v1/users")
				.contentType(MediaType.APPLICATION_JSON)
				.content(duplicatePayload))
			.andExpect(status().isConflict())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

		assertThat(userRepository.count()).isEqualTo(1);
	}

	@Test
	void shouldReturnEmptyListWhenNoUsersExist() throws Exception {
		mockMvc.perform(get("/api/v1/users"))
			.andExpect(status().isOk())
			.andExpect(content().json("[]"));
	}

	@Test
	void shouldListAllRegisteredUsersInCreationOrderWithoutCredentials() throws Exception {
		User laterUser = userRepository.saveAndFlush(new User(
			"Bruno Costa",
			"bruno@example.com",
			passwordEncoder.encode("StrongPassword1!"),
			Instant.parse("2026-12-27T10:05:00Z")
		));
		User earlierUser = userRepository.saveAndFlush(new User(
			"Ana Lima",
			"ana@example.com",
			passwordEncoder.encode("StrongPassword1!"),
			Instant.parse("2026-12-27T10:00:00Z")
		));

		mockMvc.perform(get("/api/v1/users"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(2))
			.andExpect(jsonPath("$[0].id").value(earlierUser.getId().toString()))
			.andExpect(jsonPath("$[0].name").value("Ana Lima"))
			.andExpect(jsonPath("$[0].email").value("ana@example.com"))
			.andExpect(jsonPath("$[0].createdAt").value("2026-12-27T10:00:00Z"))
			.andExpect(jsonPath("$[0].password").doesNotExist())
			.andExpect(jsonPath("$[0].passwordHash").doesNotExist())
			.andExpect(jsonPath("$[1].id").value(laterUser.getId().toString()))
			.andExpect(jsonPath("$[1].name").value("Bruno Costa"))
			.andExpect(jsonPath("$[1].email").value("bruno@example.com"))
			.andExpect(jsonPath("$[1].createdAt").value("2026-12-27T10:05:00Z"))
			.andExpect(jsonPath("$[1].password").doesNotExist())
			.andExpect(jsonPath("$[1].passwordHash").doesNotExist());
	}

	@Test
	void shouldRetrieveExistingUserById() throws Exception {
		String payload = """
			{
			  "name": "João Pereira",
			  "email": "joao@example.com",
			  "password": "StrongPassword1!"
			}
			""";

		MvcResult createResult = mockMvc.perform(post("/api/v1/users")
				.contentType(MediaType.APPLICATION_JSON)
				.content(payload))
			.andExpect(status().isCreated())
			.andReturn();

		String location = createResult.getResponse().getHeader("Location");
		assertThat(location).isNotNull();
		String id = location.substring("/api/v1/users/".length());

		mockMvc.perform(get("/api/v1/users/{id}", id))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(id))
			.andExpect(jsonPath("$.name").value("João Pereira"))
			.andExpect(jsonPath("$.email").value("joao@example.com"))
			.andExpect(jsonPath("$.createdAt").isNotEmpty())
			.andExpect(jsonPath("$.password").doesNotExist())
			.andExpect(jsonPath("$.passwordHash").doesNotExist());
	}

	@Test
	void shouldReturn404ForUnknownUserId() throws Exception {
		mockMvc.perform(get("/api/v1/users/{id}", UUID.randomUUID()))
			.andExpect(status().isNotFound())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
	}

	@Test
	void shouldReturn400ForMalformedUserId() throws Exception {
		mockMvc.perform(get("/api/v1/users/{id}", "not-a-uuid"))
			.andExpect(status().isBadRequest())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
	}
}
