package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.UserCreateDTO;
import com.digicheese.digi_v2.dtos.UserDTO;
import com.digicheese.digi_v2.dtos.UserUpdateDTO;
import com.digicheese.digi_v2.exceptions.DuplicateResourceException;
import com.digicheese.digi_v2.exceptions.ResourceNotFoundException;
import com.digicheese.digi_v2.mappers.UserMapper;
import com.digicheese.digi_v2.models.User;
import com.digicheese.digi_v2.repositories.UserRepository;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserService implements IUserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public UserDTO createUser(UserCreateDTO dto) {
        User user = UserMapper.toEntity(dto);

        if (userRepository.existsByEmail(user.getEmail())) {
            throw new DuplicateResourceException("L'email " + user.getEmail() + " est déjà utilisé");
        }

        user.setPassword(passwordEncoder.encode(dto.getPassword()));

        User saved = userRepository.save(user);
        return UserMapper.toDTO(saved);
    }

    @Override
    public UserDTO getById(Integer id) {
        User user = userRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun utilisateur avec l'identifiant " + id));

        return UserMapper.toDTO(user);
    }

    @Override
    public UserDTO getByEmail(String email) {
        User user = userRepository
                .findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun utilisateur avec l'email " + email));

        return UserMapper.toDTO(user);
    }

    @Override
    public List<UserDTO> getAllUsers() {
        return userRepository.findAll().stream().map(UserMapper::toDTO).toList();
    }

    @Override
    @Transactional
    public UserDTO updateUser(Integer id, UserUpdateDTO dto) {
        User user = userRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun utilisateur avec l'identifiant " + id));

        if (dto.getFirstname() != null && !dto.getFirstname().trim().isEmpty()) {
            user.setFirstname(dto.getFirstname().trim());
        }

        if (dto.getLastname() != null && !dto.getLastname().trim().isEmpty()) {
            user.setLastname(dto.getLastname().trim());
        }

        if (dto.getEmail() != null && !dto.getEmail().trim().isEmpty()) {
            String normalizedEmail = dto.getEmail().trim();

            userRepository.findByEmail(normalizedEmail).ifPresent(existingUser -> {
                if (!existingUser.getId().equals(user.getId())) {
                    throw new DuplicateResourceException("L'email " + normalizedEmail + " est déjà utilisé");
                }
            });

            user.setEmail(normalizedEmail);
        }

        if (dto.getPassword() != null && !dto.getPassword().trim().isEmpty()) {
            user.setPassword(passwordEncoder.encode(dto.getPassword().trim()));
        }

        User updated = userRepository.save(user);
        return UserMapper.toDTO(updated);
    }

    @Override
    @Transactional
    public void deleteUser(Integer id) {
        User user = userRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun utilisateur avec l'identifiant " + id));

        userRepository.delete(user);
    }
}
