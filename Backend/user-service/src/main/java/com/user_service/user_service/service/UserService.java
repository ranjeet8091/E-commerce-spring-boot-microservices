package com.user_service.user_service.service;

import com.user_service.user_service.dto.AddressRequest;
import com.user_service.user_service.dto.UpdateProfileRequest;
import com.user_service.user_service.entity.Address;
import com.user_service.user_service.entity.UserProfile;
import com.user_service.user_service.repository.AddressRepository;
import com.user_service.user_service.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserProfileRepository userProfileRepository;
    private final AddressRepository addressRepository;

    @Transactional(readOnly = true)
    public UserProfile getProfileById(Long userId) {
        return userProfileRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User profile not found for id: " + userId));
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
        List<Address> existing = addressRepository.findByUserProfileIdOrderByIdAsc(userId);
        boolean makeDefault = Boolean.TRUE.equals(request.getIsDefault()) || existing.isEmpty();

        if (makeDefault) {
            existing.forEach(addr -> addr.setIsDefault(false));
            addressRepository.saveAll(existing);
        }

        Address address = Address.builder()
                .label(request.getLabel().trim().toUpperCase(Locale.ROOT))
                .street(request.getStreet())
                .city(request.getCity())
                .state(request.getState())
                .pincode(request.getPincode())
                .country(request.getCountry() == null || request.getCountry().isBlank()
                        ? "India" : request.getCountry().trim())
                .isDefault(makeDefault)
                .userProfile(profile)
                .build();

        return addressRepository.save(address);
    }

    @Transactional
    public Address updateAddress(Long userId, Long addressId, AddressRequest request) {
        Address address = addressRepository.findByIdAndUserProfileId(addressId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Address not found with id: " + addressId));

        List<Address> existing = addressRepository.findByUserProfileIdOrderByIdAsc(userId);
        boolean makeDefault = Boolean.TRUE.equals(request.getIsDefault())
                || Boolean.TRUE.equals(address.getIsDefault());
        if (makeDefault) {
            existing.forEach(item -> item.setIsDefault(false));
            addressRepository.saveAll(existing);
        }

        address.setLabel(request.getLabel().trim().toUpperCase(Locale.ROOT));
        address.setStreet(request.getStreet().trim());
        address.setCity(request.getCity().trim());
        address.setState(request.getState().trim());
        address.setPincode(request.getPincode().trim());
        address.setCountry(request.getCountry() == null || request.getCountry().isBlank()
                ? "India" : request.getCountry().trim());
        address.setIsDefault(makeDefault);
        return addressRepository.save(address);
    }

    @Transactional(readOnly = true)
    public List<Address> getUserAddresses(Long userId) {
        getProfileById(userId);
        return addressRepository.findByUserProfileIdOrderByIdAsc(userId);
    }

    @Transactional
    public String deleteAddress(Long userId, Long addressId) {
        Address address = addressRepository.findByIdAndUserProfileId(addressId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Address not found with id: " + addressId));
        boolean wasDefault = Boolean.TRUE.equals(address.getIsDefault());
        addressRepository.delete(address);
        if (wasDefault) {
            addressRepository.findByUserProfileIdOrderByIdAsc(userId).stream()
                    .findFirst()
                    .ifPresent(nextDefault -> {
                        nextDefault.setIsDefault(true);
                        addressRepository.save(nextDefault);
                    });
        }
        return "Address deleted successfully";
    }
}