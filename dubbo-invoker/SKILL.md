---
name: dubbo-invoker
description: 用于线下环境测试DUBBO接口，输入接口路径和参数，输出格式化的接口返回值。触发条件：当用户输入类似"invoke xxxx.XxxxFacade.method(parameters)"时触发此技能。
---

# Dubbo接口 调用器

## 工作原理

1. **服务发现**: 通过脚本调用java程序，从 ZooKeeper 发现服务提供者的ip地址和端口
2. **执行调用**: 通过脚本调用java程序，执行 dubbo 调用

## 脚本调用

```bash
~/.agents/skills/dubbo-invoker/scripts/invoke "invoke xxxx.XxxxFacade.method(parameters)"
```

## 核心功能

1. **自动服务发现** - 从 ZooKeeper 获取服务提供者
2. **方法调用** - 通过 telnet 协议执行调用
3. **结果格式化** - 结构化输出调用结果

## 输出格式

按以下结构化格式显示结果：

📋 DUBBO 接口调用报告

🎯 接口信息
- 接口路径: com.example.dubboservice.dubbo.api.DemoService.getUserDetail
- 目标机器: 192.168.2.227:20880
- 调用时间: 2026-02-01 13:36:09
- 响应时间: 16 ms

📥 请求参数
[
    "1"
]

📤 响应结果
{
    "service": "DemoService",
    "data": {
        "address": {
            "city": "深圳",
            "district": "南山",
            "province": "广东",
            "street": "科技园路1号",
            "zipCode": "518000"
        },
        "age": 26,
        "createTime": 1769924169233,
        "email": "user1@example.com",
        "id": 1,
        "name": "用户1"
    },
    "elapsed": 0
}
