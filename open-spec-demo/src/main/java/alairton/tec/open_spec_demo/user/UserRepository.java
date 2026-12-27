package alairton.tec.open_spec_demo.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

	boolean existsByEmail(String email);

	List<User> findAllByOrderByCreatedAtAscIdAsc();
}
