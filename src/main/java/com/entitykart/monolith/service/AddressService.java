package com.entitykart.monolith.service;

import com.entitykart.monolith.dto.response.AddressDTO;
import com.entitykart.monolith.entity.AddressEntity;
import com.entitykart.monolith.mapper.AddressMapper;
import com.entitykart.monolith.repository.AddressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AddressService {

    private final AddressRepository addressRepository;
    private final AddressMapper addressMapper;

    @Transactional
    public AddressDTO addAddress(Long userId, AddressDTO dto) {
        AddressEntity entity = new AddressEntity();
        entity.setUserId(userId);
        entity.setFullName(dto.getFullName());
        entity.setPhone(dto.getPhone());
        entity.setStreetAddress(dto.getStreetAddress());
        entity.setCity(dto.getCity());
        entity.setState(dto.getState());
        entity.setZipCode(dto.getZipCode());
        entity.setIsDefault(dto.getIsDefault());

        if (Boolean.TRUE.equals(dto.getIsDefault())) {
            addressRepository.findByUserId(userId).forEach(addr -> {
                addr.setIsDefault(false);
                addressRepository.save(addr);
            });
        }
        AddressEntity saved = addressRepository.save(entity);
        return addressMapper.toDTO(saved);
    }

    @Transactional(readOnly = true)
    public List<AddressDTO> getUserAddresses(Long userId) {
        return addressRepository.findByUserId(userId)
                .stream().map(addressMapper::toDTO).collect(Collectors.toList());
    }

    @Transactional
    public void deleteAddress(Long userId, Long addressId) {
        AddressEntity entity = addressRepository.findById(addressId)
                .orElseThrow(() -> new RuntimeException("Address not found"));
        if (!entity.getUserId().equals(userId)) {
            throw new RuntimeException("Unauthorized");
        }
        entity.setDeleted(true);
        entity.setDeletedAt(java.time.LocalDateTime.now());
        addressRepository.save(entity);
    }

    @Transactional
    public AddressDTO updateAddress(Long userId, Long addressId, AddressDTO dto) {
        AddressEntity entity = addressRepository.findById(addressId)
                .orElseThrow(() -> new RuntimeException("Address not found"));
        if (!entity.getUserId().equals(userId)) {
            throw new RuntimeException("Unauthorized");
        }
        if (dto.getFullName() != null && !dto.getFullName().isBlank()) {
            entity.setFullName(dto.getFullName().trim());
        }
        if (dto.getPhone() != null && !dto.getPhone().isBlank()) {
            entity.setPhone(dto.getPhone().trim());
        }
        if (dto.getStreetAddress() != null && !dto.getStreetAddress().isBlank()) {
            entity.setStreetAddress(dto.getStreetAddress().trim());
        }
        if (dto.getCity() != null && !dto.getCity().isBlank()) {
            entity.setCity(dto.getCity().trim());
        }
        if (dto.getState() != null && !dto.getState().isBlank()) {
            entity.setState(dto.getState().trim());
        }
        if (dto.getZipCode() != null && !dto.getZipCode().isBlank()) {
            entity.setZipCode(dto.getZipCode().trim());
        }
        if (dto.getIsDefault() != null) {
            if (Boolean.TRUE.equals(dto.getIsDefault()) && !Boolean.TRUE.equals(entity.getIsDefault())) {
                addressRepository.findByUserId(userId).forEach(addr -> addr.setIsDefault(false));
                entity.setIsDefault(true);
            } else if (Boolean.FALSE.equals(dto.getIsDefault())) {
                entity.setIsDefault(false);
            }
        }
        return addressMapper.toDTO(addressRepository.save(entity));
    }
}
