package bg.tuvarna.mechtech.service;

import bg.tuvarna.mechtech.exception.NotFoundException;
import bg.tuvarna.mechtech.model.MechanicProfile;
import bg.tuvarna.mechtech.model.enums.OrderStatus;
import bg.tuvarna.mechtech.repository.MechanicProfileRepository;
import bg.tuvarna.mechtech.repository.RepairOrderRepository;
import bg.tuvarna.mechtech.service.dto.MechanicWorkload;
import bg.tuvarna.mechtech.web.form.MechanicProfileForm;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Поддържане на профилите на механиците - специализация и заетост. */
@Service
public class MechanicService {

    private final MechanicProfileRepository mechanicRepository;
    private final RepairOrderRepository orderRepository;
    private final EventLogService eventLog;

    public MechanicService(MechanicProfileRepository mechanicRepository,
                           RepairOrderRepository orderRepository,
                           EventLogService eventLog) {
        this.mechanicRepository = mechanicRepository;
        this.orderRepository = orderRepository;
        this.eventLog = eventLog;
    }

    @Transactional(readOnly = true)
    public List<MechanicWorkload> findAllWithWorkload() {
        return mechanicRepository.findAllActive().stream()
                .map(this::toWorkload)
                .toList();
    }

    @Transactional(readOnly = true)
    public MechanicProfile findById(Long id) {
        return mechanicRepository.findWithUserById(id).orElseThrow(() -> new NotFoundException("Механик", id));
    }

    @Transactional(readOnly = true)
    public Optional<MechanicProfile> findByUsername(String username) {
        return mechanicRepository.findByUserUsername(username);
    }

    @Transactional(readOnly = true)
    public long activeOrdersCount(Long mechanicId) {
        return orderRepository.countByMechanicIdAndStatusIn(mechanicId, OrderStatus.active());
    }

    @Transactional(readOnly = true)
    public MechanicWorkload workload(MechanicProfile profile) {
        return toWorkload(profile);
    }

    @Transactional
    public void updateProfile(Long id, MechanicProfileForm form) {
        MechanicProfile profile = findById(id);
        profile.setSpecialization(form.getSpecialization());
        profile.setHourlyRate(form.getHourlyRate());
        profile.setMaxActiveOrders(form.getMaxActiveOrders());
        profile.setAvailable(form.isAvailable());
        eventLog.log("MECHANIC_PROFILE_UPDATED", profile.getUser().getUsername()
                + " -> " + form.getSpecialization() + ", капацитет " + form.getMaxActiveOrders());
    }

    /** Механикът сам отбелязва дали е на работа (отпуск, болничен и т.н.). */
    @Transactional
    public void setAvailability(String username, boolean available) {
        MechanicProfile profile = mechanicRepository.findByUserUsername(username)
                .orElseThrow(() -> new NotFoundException("Механик", username));
        profile.setAvailable(available);
        eventLog.log("MECHANIC_AVAILABILITY", username + " -> " + (available ? "на линия" : "не е на линия"));
    }

    public MechanicProfileForm toForm(MechanicProfile profile) {
        MechanicProfileForm form = new MechanicProfileForm();
        form.setSpecialization(profile.getSpecialization());
        form.setHourlyRate(profile.getHourlyRate());
        form.setMaxActiveOrders(profile.getMaxActiveOrders());
        form.setAvailable(profile.isAvailable());
        return form;
    }

    private MechanicWorkload toWorkload(MechanicProfile profile) {
        return new MechanicWorkload(profile, activeOrdersCount(profile.getId()));
    }
}
