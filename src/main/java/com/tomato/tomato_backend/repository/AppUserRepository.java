package com.tomato.tomato_backend.repository;
import com.tomato.tomato_backend.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface AppUserRepository extends JpaRepository<AppUser,String> {
    List<AppUser> findByRoleAndOnlineTrue(Role role);
}