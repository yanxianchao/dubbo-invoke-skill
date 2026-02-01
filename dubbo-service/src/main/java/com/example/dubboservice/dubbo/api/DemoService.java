package com.example.dubboservice.dubbo.api;

import com.example.dubboservice.dubbo.model.*;
import java.util.*;

public interface DemoService {
    String sayHello(String name);
    
    String getUserInfo(int userId);
    
    // 复杂接口：处理订单
    String processOrder(String orderId, String userId, List<String> items);
    
    // 复杂接口：批量查询用户
    List<String> batchGetUsers(List<Integer> userIds);
    
    // 复杂接口：获取统计数据
    Map<String, Object> getStatistics(String startDate, String endDate, String type);
    
    // 新增复杂对象接口
    User getUserDetail(Integer userId);
    
    String createUserWithAddress(String name, String email, int age, String city);
    
    String createComplexOrder(Order order);
    
    String batchCreateUsers(List<User> users);
}