package com.user_service.user_service.repository;

import com.user_service.user_service.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AddressRepository extends JpaRepository<Address, Long> {
    List<Address> findByUserProfileId(Long userId);
}