package com.example.dubboservice.dubbo.model;

import java.util.Date;

public class User {
    public Integer id;
    public String name;
    public String email;
    public Integer age;
    public Address address;
    public long createTime;
    
    public User() {}
    
    public User(Integer id, String name, String email, Integer age) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.age = age;
        this.createTime = new Date().getTime();
    }
}