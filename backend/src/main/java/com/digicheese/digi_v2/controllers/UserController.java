package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.UserCreateDTO;
import com.digicheese.digi_v2.dtos.UserDTO;
import com.digicheese.digi_v2.dtos.UserUpdateDTO;
import com.digicheese.digi_v2.services.IUserService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for user accounts, available on /utilisateurs.
 * Every authenticated role can read, only administrators can write.
 */
@RestController
@RequestMapping("/utilisateurs")
public class UserController implements UserControllerSwaggerDoc {

    private final IUserService userService;

    public UserController(IUserService userService) {
        this.userService = userService;
    }

    /**
     * Returns all the users.
     *
     * @return the list of users
     */
    @Override
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OP_COLIS', 'OP_STOCK')")
    public List<UserDTO> getUsers() {
        return userService.getAllUsers();
    }

    /**
     * Returns a user from its identifier.
     *
     * @param id identifier of the user
     * @return the matching user
     */
    @Override
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'OP_COLIS', 'OP_STOCK')")
    public UserDTO getById(@PathVariable Integer id) {
        return userService.getById(id);
    }

    /**
     * Returns a user from its email.
     *
     * @param email email of the user
     * @return the matching user
     */
    @Override
    @GetMapping("/par-email")
    @PreAuthorize("hasAnyRole('ADMIN', 'OP_COLIS', 'OP_STOCK')")
    public UserDTO getByEmail(@RequestParam String email) {
        return userService.getByEmail(email);
    }

    /**
     * Creates a user.
     *
     * @param dto data of the user to create
     * @return the created user
     */
    @Override
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public UserDTO createUser(@Valid @RequestBody UserCreateDTO dto) {
        return userService.createUser(dto);
    }

    /**
     * Updates the provided fields of a user.
     *
     * @param id identifier of the user
     * @param dto fields to update
     * @return the updated user
     */
    @Override
    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public UserDTO updateUser(@PathVariable Integer id, @Valid @RequestBody UserUpdateDTO dto) {
        return userService.updateUser(id, dto);
    }

    /**
     * Deletes a user.
     *
     * @param id identifier of the user
     * @return an empty response
     */
    @Override
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteUser(@PathVariable Integer id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
}
