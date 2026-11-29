package bg.tuvarna.mechtech.repository;

import bg.tuvarna.mechtech.model.Car;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CarRepository extends JpaRepository<Car, Long> {

    Optional<Car> findByLicensePlateIgnoreCase(String licensePlate);

    boolean existsByLicensePlateIgnoreCase(String licensePlate);

    boolean existsByVinIgnoreCase(String vin);

    List<Car> findByOwnerIdOrderByLicensePlate(Long ownerId);

    @Query("select c from Car c join fetch c.owner order by c.licensePlate")
    List<Car> findAllWithOwner();

    @Query("""
            select c from Car c join fetch c.owner o
            where lower(c.licensePlate) like lower(concat('%', :q, '%'))
               or lower(c.make) like lower(concat('%', :q, '%'))
               or lower(c.model) like lower(concat('%', :q, '%'))
               or lower(c.vin) like lower(concat('%', :q, '%'))
            order by c.licensePlate
            """)
    List<Car> search(String q);
}
