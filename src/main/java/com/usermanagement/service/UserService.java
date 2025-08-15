package com.usermanagement.service;

import com.usermanagement.exception.CustomException;
import com.usermanagement.model.User;
import com.usermanagement.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Async
    @CacheEvict(value = {"users", "user"}, allEntries = true, condition = "#result != null")
    public CompletableFuture<User> createUser(User user) {
        try {
            log.debug("Attempting to create user with email: {}", user.getEmail());
            Objects.requireNonNull(user, "User cannot be null");
            validateUserFields(user);

            User savedUser = userRepository.save(user);
            log.info("Successfully created user with ID: {}", savedUser.getId());
            return CompletableFuture.completedFuture(savedUser);
        } catch (DataIntegrityViolationException e) {
            log.warn("Duplicate email detected: {}", user.getEmail());
            throw new CustomException("Email already exists: " + user.getEmail(), HttpStatus.CONFLICT);
        } catch (DataAccessException e) {
            log.error("Database error while creating user with email: {}\nStack Trace: ", user.getEmail(), e);
            throw new CustomException("Database error while creating user", e, HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (IllegalArgumentException e) {
            log.warn("Validation error while creating user: {}", e.getMessage());
            throw new CustomException(e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("Unexpected error while creating user with email: {}\nStack Trace: ", user.getEmail(), e);
            User savedUser = userRepository.save(user);
            log.warn("Created user without cache due to Redis failure");
            return CompletableFuture.completedFuture(savedUser);
        }
    }

    @Async
    @Cacheable(value = "users", unless = "#result.isEmpty()")
    public CompletableFuture<List<User>> getAllUsers() {
        try {
            log.debug("Attempting to fetch all users");
            List<User> users = userRepository.findAll();
            log.info("Successfully fetched {} users", users.size());
            return CompletableFuture.completedFuture(users);
        } catch (DataAccessException e) {
            log.error("Database error while fetching users\nStack Trace: ", e);
            throw new CustomException("Database error while fetching users", e, HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (Exception e) {
            log.error("Unexpected error while fetching users\nStack Trace: ", e);
            List<User> users = userRepository.findAll();
            log.warn("Fetched users without cache due to Redis failure");
            return CompletableFuture.completedFuture(users);
        }
    }

    @Async
    @Cacheable(value = "user", key = "#id", unless = "#result == null")
    public CompletableFuture<User> getUserById(Long id) {
        try {
            log.debug("Attempting to fetch user with ID: {}", id);
            Objects.requireNonNull(id, "User ID cannot be null");

            Optional<User> userOptional = userRepository.findById(id);
            User user = userOptional.orElse(null);
            if (user == null) {
                log.warn("User not found with ID: {}", id);
                throw new CustomException("User not found with ID: " + id, HttpStatus.NOT_FOUND);
            }
            log.info("Successfully fetched user with ID: {}", id);
            return CompletableFuture.completedFuture(user);
        } catch (CustomException e) {
            log.error("Error fetching user with ID: {}\nStack Trace: ", id, e);
            throw e;
        } catch (DataAccessException e) {
            log.error("Database error while fetching user with ID: {}\nStack Trace: ", id, e);
            throw new CustomException("Database error while fetching user", e, HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (IllegalArgumentException e) {
            log.warn("Validation error while fetching user with ID: {}", id);
            throw new CustomException("Invalid ID: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("Unexpected error while fetching user with ID: {}\nStack Trace: ", id, e);
            Optional<User> userOptional = userRepository.findById(id);
            User user = userOptional.orElse(null);
            log.warn("Fetched user by ID without cache due to Redis failure");
            return CompletableFuture.completedFuture(user);
        }
    }

    @Async
    @Cacheable(value = "user", key = "#email", unless = "#result == null")
    public CompletableFuture<User> getUserByEmail(String email) {
        try {
            log.debug("Attempting to fetch user with email: {}", email);
            Objects.requireNonNull(email, "Email cannot be null");

            Optional<User> userOptional = userRepository.findByEmail(email);
            User user = userOptional.orElse(null);
            if (user == null) {
                log.warn("User not found with email: {}", email);
                throw new CustomException("User not found with email: " + email, HttpStatus.NOT_FOUND);
            }
            log.info("Successfully fetched user with email: {}", email);
            return CompletableFuture.completedFuture(user);
        } catch (CustomException e) {
            log.error("Error fetching user with email: {}\nStack Trace: ", email, e);
            throw e;
        } catch (DataAccessException e) {
            log.error("Database error while fetching user with email: {}\nStack Trace: ", email, e);
            throw new CustomException("Database error while fetching user", e, HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (IllegalArgumentException e) {
            log.warn("Validation error while fetching user with email: {}", email);
            throw new CustomException("Invalid email: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("Unexpected error while fetching user with email: {}\nStack Trace: ", email, e);
            Optional<User> userOptional = userRepository.findByEmail(email);
            User user = userOptional.orElse(null);
            log.warn("Fetched user by email without cache due to Redis failure");
            return CompletableFuture.completedFuture(user);
        }
    }

    @Async
    @CacheEvict(value = {"users", "user"}, allEntries = true, condition = "#result != null")
    public CompletableFuture<User> updateUser(Long id, User userDetails) {
        try {
            log.debug("Attempting to update user with ID: {}", id);
            Objects.requireNonNull(id, "User ID cannot be null");
            Objects.requireNonNull(userDetails, "User details cannot be null");
            validateUserFields(userDetails);

            Optional<User> userOptional = userRepository.findById(id);
            if (userOptional.isEmpty()) {
                log.warn("User not found with ID: {}", id);
                throw new CustomException("User not found with ID: " + id, HttpStatus.NOT_FOUND);
            }

            User user = userOptional.get();
            user.setName(userDetails.getName());
            user.setEmail(userDetails.getEmail());
            user.setPhone(userDetails.getPhone());
            User updatedUser = userRepository.save(user);
            log.info("Successfully updated user with ID: {}", id);
            return CompletableFuture.completedFuture(updatedUser);
        } catch (DataIntegrityViolationException e) {
            log.warn("Duplicate email detected during update: {}", userDetails.getEmail());
            throw new CustomException("Email already exists: " + userDetails.getEmail(), HttpStatus.CONFLICT);
        } catch (CustomException e) {
            log.error("Error updating user with ID: {}\nStack Trace: ", id, e);
            throw e;
        } catch (DataAccessException e) {
            log.error("Database error while updating user with ID: {}\nStack Trace: ", id, e);
            throw new CustomException("Database error while updating user", e, HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (IllegalArgumentException e) {
            log.warn("Validation error while updating user with ID: {}", id);
            throw new CustomException("Invalid user data: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("Unexpected error while updating user with ID: {}\nStack Trace: ", id, e);
            Optional<User> userOptional = userRepository.findById(id);
            if (userOptional.isPresent()) {
                User user = userOptional.get();
                user.setName(userDetails.getName());
                user.setEmail(userDetails.getEmail());
                user.setPhone(userDetails.getPhone());
                User updatedUser = userRepository.save(user);
                log.warn("Updated user without cache due to Redis failure");
                return CompletableFuture.completedFuture(updatedUser);
            }
            log.warn("User not found with ID: {}", id);
            throw new CustomException("User not found with ID: " + id, HttpStatus.NOT_FOUND);
        }
    }

    private void validateUserFields(User user) {
        if (user.getName() == null || user.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Name cannot be empty");
        }
        if (user.getEmail() == null || user.getEmail().trim().isEmpty()) {
            throw new IllegalArgumentException("Email cannot be empty");
        }
        if (user.getPhone() == null || user.getPhone().trim().isEmpty()) {
            throw new IllegalArgumentException("Phone cannot be empty");
        }
    }
}