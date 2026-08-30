package com.backend.service;

import com.backend.entity.UserRole;
import org.springframework.stereotype.Service;

import com.backend.repository.RoleRepository;

@Service
public class RoleService {
    private RoleRepository roleRepository;

    public RoleService(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    public void addRole(UserRole role){
        roleRepository.save(role);
    }
}
