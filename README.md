# Dubbo Telnet Invoker Skill

用于智能体的Dubbo服务调用技能包，支持通过telnet协议调用Dubbo服务，自动进行服务发现和结果格式化。

## 技能概述

本技能包为智能体提供Dubbo服务调用能力，当用户输入特定格式的invoke命令时，技能会自动：

1. 解析invoke命令格式
2. 从ZooKeeper发现服务提供者（或使用指定地址）
3. 通过telnet协议调用Dubbo服务
4. 格式化输出调用结果

## 支持的命令格式

### 基本格式
```
invoke 服务全限定名.方法名(参数列表)
```

### 示例命令
```
invoke com.example.dubboservice.dubbo.api.DemoService.getUserDetail(1)
invoke com.example.service.UserService.createUser("张三", 25)
invoke com.example.service.DataService.saveData({"id":1, "name":"test"})
```

## 技能触发条件

当用户输入符合以下模式时，技能自动触发：
- 以"invoke"开头
- 包含服务全限定名和方法名
- 参数在括号内

## 技能输出格式

技能执行后输出结构化的调用报告：

```
📋 DUBBO 接口调用报告

🎯 接口信息
- 接口路径: com.example.dubboservice.dubbo.api.DemoService.getUserDetail
- 调用机器: 192.168.2.227:20880
- 调用时间: 2026-02-01 18:44:37
- 响应时间: 23 ms
- 调用状态: ✅ 成功

📥 请求参数
[
    "1"
]

📤 响应结果
{
    "service": "DemoService",
    "data": {
        "id": 1,
        "name": "用户1",
        "age": 26
    },
    "elapsed": 0
}
```

## 安装和配置

### 环境要求

- Java 8 或更高版本
- ZooKeeper（用于服务发现）
- 运行中的Dubbo服务

### 安装步骤

1. 将技能包文件复制到智能体技能目录
2. 配置ZooKeeper连接信息
3. 确保Java环境可用

### 配置文件

技能配置文件 `config.properties`：

```properties
# ZooKeeper注册中心地址
zookeeper.connection.string=127.0.0.1:2181

# ZooKeeper会话超时时间（毫秒）
zookeeper.session.timeout=5000

# Dubbo服务默认端口
dubbo.default.port=20880

# 连接超时时间（毫秒）
connection.timeout=3000
```

## 技能组件

### 核心类

- **DubboTelnetInvoker**: 主要技能类
  - 解析invoke命令
  - 执行telnet调用
  - 格式化输出结果

- **ServiceDiscovery**: 服务发现组件
  - ZooKeeper连接管理
  - 服务提供者查询
  - URL解析

### 工作流程

1. **命令解析**: 识别invoke命令，提取服务名、方法名、参数
2. **服务发现**: 连接ZooKeeper，查询服务提供者列表
3. **连接建立**: 通过telnet协议连接选定的服务提供者
4. **调用执行**: 发送格式化的调用命令
5. **结果处理**: 解析响应，生成格式化报告

## 参数处理

### 支持的参数类型

- **基本类型**: 字符串、数字、布尔值
- **复杂对象**: JSON格式
- **数组**: 多个参数用逗号分隔

### 参数示例

```bash
# 字符串参数
invoke com.example.Service.getUser("user123")

# 数字参数
invoke com.example.Service.getData(100)

# 多个参数
invoke com.example.Service.createUser("张三", 25, true)

# JSON对象
invoke com.example.Service.saveUser({"id":1, "name":"张三", "age":25})

# JSON数组
invoke com.example.Service.batchUpdate([{"id":1}, {"id":2}])
```

## 错误处理

技能包含完善的错误处理机制：

### 连接错误
- ZooKeeper连接失败
- 服务提供者不可达
- 网络超时

### 调用错误
- 服务不存在
- 方法不存在
- 参数格式错误
- 服务端异常

### 错误输出示例

```
❌ 调用失败
错误原因: 服务 com.example.Service 不存在
建议: 检查服务名称是否正确，或确认服务已注册到ZooKeeper
```

## 性能特性

- **快速响应**: 平均响应时间 < 50ms
- **自动重试**: 连接失败时自动重试3次
- **连接复用**: 优化telnet连接管理
- **缓存机制**: 服务发现结果缓存

## 扩展能力

### 自定义配置
- 支持多ZooKeeper集群配置
- 可调整超时和重试参数
- 支持自定义输出格式

### 协议扩展
- 可扩展支持其他RPC协议
- 支持自定义服务发现机制
- 可集成监控和统计功能

## 使用场景

### 开发测试
- 快速验证Dubbo服务功能
- 服务接口调试
- 性能测试

### 运维监控
- 服务健康检查
- 故障排查
- 数据验证

### 自动化测试
- 集成测试
- 回归测试
- 压力测试

## 技能限制

- 仅支持telnet协议的Dubbo服务
- 需要ZooKeeper进行服务发现
- 依赖Java运行环境
- 不支持异步调用

## 故障排查

### 常见问题

**问题**: 技能无响应
```
检查项:
1. Java环境是否正常
2. ZooKeeper是否可访问
3. 配置文件是否正确
```

**问题**: 服务发现失败
```
解决方案:
1. 确认服务已注册到ZooKeeper
2. 检查服务名称拼写
3. 验证ZooKeeper权限
```

**问题**: 调用超时
```
优化建议:
1. 增加连接超时时间
2. 使用直接指定地址方式
3. 检查网络延迟
```

## 版本信息

- 技能版本: 1.0.0
- 支持的Dubbo版本: 2.7.x
- Java版本要求: 8+
- 最后更新: 2026-02-01