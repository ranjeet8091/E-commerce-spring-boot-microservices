package com.user_service.user_service.service;

import com.user_service.user_service.dto.AddressRequest;
import com.user_service.user_service.dto.UpdateProfileRequest;
import com.user_service.user_service.entity.Address;
import com.user_service.user_service.entity.UserProfile;
import com.user_service.user_service.repository.AddressRepository;
import com.user_service.user_service.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserProfileRepository userProfileRepository;
    private final AddressRepository addressRepository;

    public UserProfile getProfileById(Long userId) {
        return userProfileRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User profile not found for id: " + userId));
    }

    @Transactional
    public UserProfile updateProfile(Long userId, UpdateProfileRequest request) {
        UserProfile profile = getProfileById(userId);
        profile.setFullName(request.getFullName());
        if (request.getPhone() != null) {
            profile.setPhone(request.getPhone());
        }
        if (request.getAvatarUrl() != null) {
            profile.setAvatarUrl(request.getAvatarUrl());
        }
        return userProfileRepository.save(profile);
    }

    @Transactional
    public Address addAddress(Long userId, AddressRequest request) {
        UserProfile profile = getProfileById(userId);

        if (Boolean.TRUE.equals(request.getIsDefault())) {
            List<Address> existing = addressRepository.findByUserProfileId(userId);
            existing.forEach(addr -> addr.setIsDefault(false));
            addressRepository.saveAll(existing);
        }

        Address address = Address.builder()
                .label(request.getLabel().toUpperCase())
                .street(request.getStreet())
                .city(request.getCity())
                .state(request.getState())
                .pincode(request.getPincode())
                .country(request.getCountry() != null ? request.getCountry() : "India")
                .isDefault(Boolean.TRUE.equals(request.getIsDefault()))
                .userProfile(profile)
                .build();

        return addressRepository.save(address);
    }

    public List<Address> getUserAddresses(Long userId) {
        return addressRepository.findByUserProfileId(userId);
    }

    @Transactional
    public String deleteAddress(Long userId, Long addressId) {
        Address address = addressRepository.findById(addressId)
                .orElseThrow(() -> new RuntimeException("Address not found with id: " + addressId));

        if (!address.getUserProfile().getId().equals(userId)) {
            throw new RuntimeException("Unauthorized: Address does not belong to this user");
        }

        addressRepository.delete(address);
        return "Address deleted successfully";
    }
}