package bg.tuvarna.mechtech.repository;

import bg.tuvarna.mechtech.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    @Query("""
            select c from Customer c
            where lower(c.firstName) like lower(concat('%', :q, '%'))
               or lower(c.lastName) like lower(concat('%', :q, '%'))
               or c.phone like concat('%', :q, '%')
            order by c.lastName, c.firstName
            """)
    List<Customer> search(String q);

    List<Customer> findAllByOrderByLastNameAscFirstNameAsc();
}
