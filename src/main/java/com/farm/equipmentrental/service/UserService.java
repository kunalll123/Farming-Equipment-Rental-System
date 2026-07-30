package com.farm.equipmentrental.service;

import com.farm.equipmentrental.dto.UserRegistrationDTO;
import com.farm.equipmentrental.entity.User;
import com.farm.equipmentrental.enums.Role;
import com.farm.equipmentrental.enums.TransactionType;
import com.farm.equipmentrental.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class UserService implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TransactionLogService transactionLogService;

    /**
     * Register a new user with role USER
     */
    public User registerUser(UserRegistrationDTO registrationDTO) {
        if (userRepository.existsByUsername(registrationDTO.username())) {
            throw new RuntimeException("Username already exists");
        }

        if (userRepository.existsByEmail(registrationDTO.email())) {
            throw new RuntimeException("Email already exists");
        }

        User user = new User();
        user.setUsername(registrationDTO.username());
        user.setEmail(registrationDTO.email());
        user.setPassword(passwordEncoder.encode(registrationDTO.password()));
        user.setPhone(registrationDTO.phone());
        user.setRole(Role.USER); // default role USER

        User savedUser = userRepository.save(user);

        // Log user registration
        transactionLogService.logTransaction(
                savedUser,
                TransactionType.USER_REGISTERED,
                "User registered: " + savedUser.getUsername());

        return savedUser;
    }

    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }

    public List<User> findAllUsers() {
        return userRepository.findAll();
    }

    public List<User> findUsersByRole(Role role) {
        return userRepository.findByRole(role);
    }

    public void saveUser(User user) {
        userRepository.save(user);
    }

    /**
     * Delete user by id (Admin action)
     */
    public void deleteById(Long id, User performedBy) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id " + id));

        // Prevent admin deleting themselves
        if (performedBy != null && user.getUsername().equals(performedBy.getUsername())) {
            throw new RuntimeException("Admin cannot delete their own account!");
        }

        userRepository.deleteById(id);

        // Log transaction
        transactionLogService.logTransaction(
                performedBy,
                TransactionType.USER_DELETED,
                "Deleted user: " + user.getUsername());
    }

    /**
     * Admin delete (with object)
     */
    public void deleteUser(User user, User performedBy) {
        deleteById(user.getId(), performedBy);
    }

    /**
     * Create default admin account if it doesn't exist
     */
    public void createAdminIfNotExists() {
        if (!userRepository.existsByUsername("admin")) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setEmail("admin@farm.com");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setPhone("1234567890");
            admin.setRole(Role.ADMIN);
            admin.setEnabled(true);
            userRepository.save(admin);

            System.out.println("✅ Admin user created - username: admin, password: admin123");
        }
    }

    /**
     * Spring Security loads user and authorities here
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

        return new org.springframework.security.core.userdetails.User(
                user.getUsername(),
                user.getPassword(),
                user.isEnabled(), // ensure not disabled
                true,
                true,
                true,
                Collections.singletonList(
                        new SimpleGrantedAuthority("ROLE_" + user.getRole().name())));
    }
}
