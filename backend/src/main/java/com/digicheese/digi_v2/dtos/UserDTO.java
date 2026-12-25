package com.digicheese.digi_v2.dtos;

import java.util.List;

public class UserDTO {

    private Integer id;
    private String firstname;
    private String lastname;
    private String email;
    private boolean active;
    private List<String> roles;

    public UserDTO() {}

    public UserDTO(Integer id, String firstname, String lastname, String email, boolean active, List<String> roles) {
        this.id = id;
        this.firstname = firstname;
        this.lastname = lastname;
        this.email = email;
        this.active = active;
        this.roles = roles;
    }

    public Integer getId() {
        return id;
    }

    public String getFirstname() {
        return firstname;
    }

    public String getLastname() {
        return lastname;
    }

    public String getEmail() {
        return email;
    }

    public boolean isActive() {
        return active;
    }

    public List<String> getRoles() {
        return roles;
    }
}
