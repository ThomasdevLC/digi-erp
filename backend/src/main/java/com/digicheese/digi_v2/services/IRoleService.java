package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.RoleCreateDTO;
import com.digicheese.digi_v2.dtos.RoleDTO;
import com.digicheese.digi_v2.dtos.RoleUpdateDTO;
import java.util.List;

public interface IRoleService {

    RoleDTO createRole(RoleCreateDTO dto);

    List<RoleDTO> getAllRoles();

    RoleDTO getById(Integer id);

    RoleDTO getByRoleLabel(String roleLabel);

    RoleDTO updateRole(Integer id, RoleUpdateDTO dto);

    void deleteRole(Integer id);
}
