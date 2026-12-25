package com.order_service.order_service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ShippingAddress {
    @Column(name = "shipping_full_name")
    private String fullName;

    @Column(name = "shipping_phone")
    private String phone;

    @Column(name = "shipping_label")
    private String label;

    @Column(name = "shipping_street")
    private String street;

    @Column(name = "shipping_city")
    private String city;

    @Column(name = "shipping_state")
    private String state;

    @Column(name = "shipping_pincode")
    private String pincode;

    @Column(name = "shipping_country")
    private String country;
}
