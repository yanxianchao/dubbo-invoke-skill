---
name: dubbo-telnet-invoker
description: Dubbo service invocation skill via telnet protocol. Automatically discovers service providers from ZooKeeper and executes invocations. Triggers when user inputs "invoke service.full.name.method(parameters)" format commands.
---

# Dubbo Telnet Invoker

## Usage

The invoke script is located in the same directory as this SKILL.md file.

### Basic invocation format
```bash
./invoke "invoke service.full.name.method(parameters)"
```

### Example
```bash
./invoke "invoke com.example.dubboservice.dubbo.api.DemoService.getUserInfo(1)"
```

## Specify service address

If the service address is known, specify it directly:

```bash
./invoke "invoke service.full.name.method(parameters)" host:port
```

### Example
```bash
./invoke "invoke com.example.service.UserService.getUser(1)" 127.0.0.1:20880
```

## Output format

Display results in the following structured format:

📋 DUBBO Interface Call Report

🎯 Interface Information
- Interface Path: com.example.dubboservice.dubbo.api.DemoService.getUserDetail
- Target Machine: 192.168.2.227:20880
- Call Time: 2026-02-01 13:36:09
- Response Time: 16 ms

📥 Request Parameters
[
    "1"
]

📤 Response Result
{
    "service": "DemoService",
    "data": {
        "address": {
            "city": "Shenzhen",
            "district": "Nanshan",
            "province": "Guangdong",
            "street": "Kejiyuan Road 1",
            "zipCode": "518000"
        },
        "age": 26,
        "createTime": 1769924169233,
        "email": "user1@example.com",
        "id": 1,
        "name": "User1"
    },
    "elapsed": 0
}

## Working principle

1. **Service Discovery**: If no service address is specified, automatically discover service providers from ZooKeeper
2. **Connection Test**: Verify service provider availability
3. **Execute Invocation**: Execute dubbo invocation via telnet protocol

## Configuration

Modify the `config.properties` file to configure:

```properties
# ZooKeeper registry address
zookeeper.connection.string=127.0.0.1:2181

# Default Dubbo service port
dubbo.default.port=20880

# Connection timeout (milliseconds)
connection.timeout=3000
```