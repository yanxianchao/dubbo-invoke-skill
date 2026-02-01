package com.example.dubboservice.dubbo.model;

public class Address {
    public String province;
    public String city;
    public String district;
    public String street;
    public String zipCode;
    
    public Address() {}
    
    public Address(String province, String city, String district, String street, String zipCode) {
        this.province = province;
        this.city = city;
        this.district = district;
        this.street = street;
        this.zipCode = zipCode;
    }
}