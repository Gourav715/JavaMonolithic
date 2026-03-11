package com.rim.tms.auth.repo;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.rim.tms.auth.domain.Permission;
import com.rim.tms.auth.domain.Resource;
import com.rim.tms.auth.domain.Role;
import com.rim.tms.auth.domain.Scope;
@Repository
public interface PermissionRepo extends JpaRepository<Permission, UUID>{

	Optional<Permission> findByRoleAndResourceAndScopeAndActiveTrueAndPermissionStatusTrue(
	        Role role,
	        Resource resource,
	        Scope scope
	);

}
