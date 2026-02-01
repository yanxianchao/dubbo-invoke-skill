package com.example.dubboservice.dubbo.service;

import com.example.dubboservice.dubbo.api.DemoService;
import com.example.dubboservice.dubbo.model.*;
import org.apache.dubbo.config.annotation.DubboService;

import java.util.*;

@DubboService
public class DemoServiceImpl implements DemoService {

    @Override
    public String sayHello(String name) {
        return "Hello " + name;
    }

    @Override
    public String getUserInfo(int userId) {
        return "User ID: " + userId + ", Name: User" + userId;
    }

    @Override
    public String processOrder(String orderId, String userId, List<String> items) {
        // 模拟处理订单
        StringBuilder result = new StringBuilder();
        result.append("订单处理成功\n");
        result.append("订单号: ").append(orderId).append("\n");
        result.append("用户ID: ").append(userId).append("\n");
        result.append("商品列表: ").append(items.toString()).append("\n");
        result.append("处理时间: ").append(new Date());
        return result.toString();
    }

    @Override
    public List<String> batchGetUsers(List<Integer> userIds) {
        List<String> users = new ArrayList<>();
        for (Integer userId : userIds) {
            users.add("User" + userId + ": name" + userId + ", email: user" + userId + "@example.com");
        }
        return users;
    }

    @Override
    public Map<String, Object> getStatistics(String startDate, String endDate, String type) {
        Map<String, Object> stats = new HashMap<>();
        stats.put("startDate", startDate);
        stats.put("endDate", endDate);
        stats.put("type", type);
        stats.put("generatedAt", new Date().toString());
        
        if ("order".equals(type)) {
            stats.put("totalOrders", 1250);
            stats.put("totalAmount", 52890.50);
            stats.put("averageOrderValue", 42.31);
        } else if ("user".equals(type)) {
            stats.put("totalUsers", 5680);
            stats.put("activeUsers", 4230);
            stats.put("newUsers", 156);
        }
        
        return stats;
    }
    
    // 新增复杂对象方法实现
    @Override
    public User getUserDetail(Integer userId) {
        User user = new User();
        user.id = userId;
        user.name = "用户" + userId;
        user.email = "user" + userId + "@example.com";
        user.age = 25 + (userId % 20);
        user.createTime = new Date().getTime();
        
        Address address = new Address();
        address.province = "广东省";
        address.city = "深圳市";
        address.district = "南山区";
        address.street = "科技园路" + userId + "号";
        address.zipCode = "518000";
        user.address = address;
        
        return user;
    }
    
    @Override
    public String createUserWithAddress(String name, String email, int age, String city) {
        User user = new User();
        user.id = new Random().nextInt(10000) + 1;
        user.name = name;
        user.email = email;
        user.age = age;
        user.createTime = new Date().getTime();
        
        Address address = new Address();
        address.province = "广东省";
        address.city = city;
        address.district = "南山区";
        address.street = "测试路123号";
        address.zipCode = "518000";
        user.address = address;
        
        return "用户创建成功: ID=" + user.id + ", 姓名=" + name + ", 城市=" + city;
    }
    
    @Override
    public String createComplexOrder(Order order) {
        if (order.items == null || order.items.length == 0) {
            return "订单创建失败: 订单项不能为空";
        }
        
        // 计算总金额
        double totalAmount = 0.0;
        for (OrderItem item : order.items) {
            totalAmount += item.subtotal;
        }
        order.totalAmount = totalAmount;
        order.status = "CREATED";
        order.createTime = new Date().getTime();
        
        return "订单创建成功: 订单号=" + order.orderId + ", 总金额=" + totalAmount + ", 商品数量=" + order.items.length;
    }
    
    @Override
    public String batchCreateUsers(List<User> users) {
        if (users == null || users.isEmpty()) {
            return "批量创建用户失败: 用户列表不能为空";
        }
        
        int successCount = 0;
        for (User user : users) {
            if (user != null) {
                user.id = new Random().nextInt(10000) + 1;
                user.createTime = new Date().getTime();
                successCount++;
            }
        }
        
        return "批量创建用户完成: 成功" + successCount + "个，总数" + users.size() + "个";
    }
}