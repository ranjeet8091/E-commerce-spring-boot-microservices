package com.user_service.user_service.repository;

import com.user_service.user_service.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AddressRepository extends JpaRepository<Address, Long> {
    List<Address> findByUserProfileIdOrderByIdAsc(Long userId);

    Optional<Address> findByIdAndUserProfileId(Long addressId, Long userId);
}