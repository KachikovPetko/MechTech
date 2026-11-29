package bg.tuvarna.mechtech.service;

import bg.tuvarna.mechtech.exception.BusinessException;
import bg.tuvarna.mechtech.exception.NotFoundException;
import bg.tuvarna.mechtech.model.AppUser;
import bg.tuvarna.mechtech.model.MechanicProfile;
import bg.tuvarna.mechtech.model.enums.Role;
import bg.tuvarna.mechtech.repository.AppUserRepository;
import bg.tuvarna.mechtech.repository.MechanicProfileRepository;
import bg.tuvarna.mechtech.web.form.UserForm;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final AppUserRepository userRepository;
    private final MechanicProfileRepository mechanicRepository;
    private final PasswordEncoder passwordEncoder;
    private final EventLogService eventLog;

    public UserService(AppUserRepository userRepository,
                       MechanicProfileRepository mechanicRepository,
                       PasswordEncoder passwordEncoder,
                       EventLogService eventLog) {
        this.userRepository = userRepository;
        this.mechanicRepository = mechanicRepository;
        this.passwordEncoder = passwordEncoder;
        this.eventLog = eventLog;
    }

    @Transactional(readOnly = true)
    public List<AppUser> findAll() {
        return userRepository.findAllByOrderByRoleAscFullNameAsc();
    }

    @Transactional(readOnly = true)
    public AppUser findById(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new NotFoundException("Потребител", id));
    }

    /**
     * Администраторът създава рецепционисти и механици.
     * За механик веднага се създава и профил със специализация.
     */
    @Transactional
    public AppUser createStaff(UserForm form) {
        if (form.getRole() == Role.ADMIN) {
            throw new BusinessException("Може да се създават само рецепционисти и механици");
        }
        if (userRepository.existsByUsername(form.getUsername())) {
            throw new BusinessException("Потребителското име \"" + form.getUsername() + "\" е заето");
        }
        if (form.getRole() == Role.MECHANIC) {
            if (form.getSpecialization() == null) {
                throw new BusinessException("За механик трябва да се избере специализация");
            }
            if (form.getHourlyRate() == null) {
                throw new BusinessException("За механик трябва да се въведе часова ставка");
            }
        }

        AppUser user = new AppUser();
        user.setUsername(form.getUsername().trim());
        user.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        user.setFullName(form.getFullName().trim());
        user.setEmail(blankToNull(form.getEmail()));
        user.setPhone(blankToNull(form.getPhone()));
        user.setRole(form.getRole());
        userRepository.save(user);

        if (form.getRole() == Role.MECHANIC) {
            MechanicProfile profile = new MechanicProfile();
            profile.setUser(user);
            profile.setSpecialization(form.getSpecialization());
            profile.setHourlyRate(form.getHourlyRate());
            profile.setMaxActiveOrders(form.getMaxActiveOrders() != null ? form.getMaxActiveOrders() : 3);
            mechanicRepository.save(profile);
        }

        eventLog.log("USER_CREATED", user.getRole() + " " + user.getUsername());
        return user;
    }

    /** Създава администратор - ползва се само при първоначално стартиране. */
    @Transactional
    public AppUser createAdmin(String username, String rawPassword, String fullName) {
        AppUser admin = new AppUser();
        admin.setUsername(username);
        admin.setPasswordHash(passwordEncoder.encode(rawPassword));
        admin.setFullName(fullName);
        admin.setRole(Role.ADMIN);
        return userRepository.save(admin);
    }

    @Transactional
    public void setEnabled(Long userId, boolean enabled, String currentUsername) {
        AppUser user = findById(userId);
        if (user.getUsername().equals(currentUsername)) {
            throw new BusinessException("Не можеш да деактивираш собствения си акаунт");
        }
        user.setEnabled(enabled);
        eventLog.log(enabled ? "USER_ENABLED" : "USER_DISABLED", user.getUsername());
    }

    @Transactional
    public void resetPassword(Long userId, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new BusinessException("Паролата трябва да е поне 6 символа");
        }
        AppUser user = findById(userId);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        eventLog.log("PASSWORD_RESET", user.getUsername());
    }

    @Transactional(readOnly = true)
    public boolean adminExists() {
        return userRepository.countByRole(Role.ADMIN) > 0;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
