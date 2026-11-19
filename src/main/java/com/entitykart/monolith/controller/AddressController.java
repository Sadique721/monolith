package com.entitykart.monolith.controller;

import com.entitykart.monolith.dto.response.AddressDTO;
import com.entitykart.monolith.service.AddressService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users/addresses")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    @PostMapping
    public AddressDTO addAddress(@RequestHeader("X-Customer-Id") Long userId,
                                 @RequestBody AddressDTO dto) {
        return addressService.addAddress(userId, dto);
    }

    @GetMapping
    public List<AddressDTO> getAddresses(@RequestHeader("X-Customer-Id") Long userId) {
        return addressService.getUserAddresses(userId);
    }

    @DeleteMapping("/{addressId}")
    public void deleteAddress(@RequestHeader("X-Customer-Id") Long userId,
                              @PathVariable Long addressId) {
        addressService.deleteAddress(userId, addressId);
    }

    @RequestMapping(value = "/{addressId}", method = {RequestMethod.PATCH, RequestMethod.PUT})
    public AddressDTO updateAddress(@RequestHeader("X-Customer-Id") Long userId,
                                    @PathVariable Long addressId,
                                    @RequestBody AddressDTO dto) {
        return addressService.updateAddress(userId, addressId, dto);
    }
}
