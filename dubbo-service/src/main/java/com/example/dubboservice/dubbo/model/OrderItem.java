package com.example.dubboservice.dubbo.model;

public class OrderItem {
    public String productId;
    public String productName;
    public int quantity;
    public double unitPrice;
    public double subtotal;
    
    public OrderItem() {}
    
    public OrderItem(String productId, String productName, int quantity, double unitPrice) {
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.subtotal = unitPrice * quantity;
    }
}