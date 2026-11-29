package bg.tuvarna.mechtech.repository;

import bg.tuvarna.mechtech.model.MechanicProfile;
import bg.tuvarna.mechtech.model.enums.Specialization;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface MechanicProfileRepository extends JpaRepository<MechanicProfile, Long> {

    Optional<MechanicProfile> findByUserId(Long userId);

    @Query("select m from MechanicProfile m join fetch m.user u where u.username = :username")
    Optional<MechanicProfile> findByUserUsername(String username);

    @Query("select m from MechanicProfile m join fetch m.user where m.id = :id")
    Optional<MechanicProfile> findWithUserById(Long id);

    @Query("select m from MechanicProfile m join fetch m.user u where u.enabled = true order by u.fullName")
    List<MechanicProfile> findAllActive();

    @Query("""
            select m from MechanicProfile m join fetch m.user u
            where u.enabled = true and m.available = true and m.specialization = :specialization
            """)
    List<MechanicProfile> findAvailableBySpecialization(Specialization specialization);

    @Query("select m from MechanicProfile m join fetch m.user u where u.enabled = true and m.available = true")
    List<MechanicProfile> findAllAvailable();
}
