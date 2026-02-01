package com.example.dubboservice.dubbo.model;

public class Order {
    public String orderId;
    public String userId;
    public OrderItem[] items;
    public double totalAmount;
    public String status;
    public long createTime;
    
    public Order() {}
    
    public Order(String orderId, String userId) {
        this.orderId = orderId;
        this.userId = userId;
        this.createTime = new java.util.Date().getTime();
        this.status = "PENDING";
    }
}