package bg.tuvarna.mechtech.service;

import bg.tuvarna.mechtech.exception.NotFoundException;
import bg.tuvarna.mechtech.model.Customer;
import bg.tuvarna.mechtech.repository.CustomerRepository;
import bg.tuvarna.mechtech.security.CurrentUserService;
import bg.tuvarna.mechtech.web.form.CustomerForm;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final CurrentUserService currentUser;
    private final EventLogService eventLog;

    public CustomerService(CustomerRepository customerRepository,
                           CurrentUserService currentUser,
                           EventLogService eventLog) {
        this.customerRepository = customerRepository;
        this.currentUser = currentUser;
        this.eventLog = eventLog;
    }

    @Transactional(readOnly = true)
    public List<Customer> search(String query) {
        if (query == null || query.isBlank()) {
            return customerRepository.findAllByOrderByLastNameAscFirstNameAsc();
        }
        return customerRepository.search(query.trim());
    }

    @Transactional(readOnly = true)
    public Customer findById(Long id) {
        return customerRepository.findById(id).orElseThrow(() -> new NotFoundException("Клиент", id));
    }

    /** Зарежда клиента заедно с колите му (за детайлната страница). */
    @Transactional(readOnly = true)
    public Customer findWithCars(Long id) {
        Customer customer = findById(id);
        customer.getCars().size();
        return customer;
    }

    @Transactional
    public Customer create(CustomerForm form) {
        Customer customer = new Customer();
        apply(customer, form);
        customer.setCreatedBy(currentUser.find().orElse(null));
        customerRepository.save(customer);
        eventLog.log("CUSTOMER_CREATED", "#" + customer.getId() + " " + customer.getFullName());
        return customer;
    }

    @Transactional
    public Customer update(Long id, CustomerForm form) {
        Customer customer = findById(id);
        apply(customer, form);
        eventLog.log("CUSTOMER_UPDATED", "#" + id + " " + customer.getFullName());
        return customer;
    }

    public CustomerForm toForm(Customer c) {
        CustomerForm form = new CustomerForm();
        form.setFirstName(c.getFirstName());
        form.setLastName(c.getLastName());
        form.setPhone(c.getPhone());
        form.setEmail(c.getEmail());
        return form;
    }

    private void apply(Customer customer, CustomerForm form) {
        customer.setFirstName(form.getFirstName().trim());
        customer.setLastName(form.getLastName().trim());
        customer.setPhone(form.getPhone().trim());
        customer.setEmail(form.getEmail() == null || form.getEmail().isBlank() ? null : form.getEmail().trim());
    }
}
