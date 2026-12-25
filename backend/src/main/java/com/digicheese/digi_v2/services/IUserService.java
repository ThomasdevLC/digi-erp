package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.UserCreateDTO;
import com.digicheese.digi_v2.dtos.UserDTO;
import com.digicheese.digi_v2.dtos.UserUpdateDTO;
import java.util.List;

public interface IUserService {

    UserDTO createUser(UserCreateDTO dto);

    UserDTO getById(Integer id);

    UserDTO getByEmail(String email);

    List<UserDTO> getAllUsers();

    UserDTO updateUser(Integer id, UserUpdateDTO dto);

    void deleteUser(Integer id);
}
