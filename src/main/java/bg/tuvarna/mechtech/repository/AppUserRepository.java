package bg.tuvarna.mechtech.repository;

import bg.tuvarna.mechtech.model.AppUser;
import bg.tuvarna.mechtech.model.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByUsername(String username);

    boolean existsByUsername(String username);

    List<AppUser> findByRoleOrderByFullName(Role role);

    List<AppUser> findAllByOrderByRoleAscFullNameAsc();

    long countByRole(Role role);
}
