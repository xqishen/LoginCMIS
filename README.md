# Minecraft登录插件V2版使用说明

## 功能概述

本插件为Minecraft服务器提供安全的登录系统，V2版本特别增强了防绕过保护功能：

1. **账号注册与登录**：支持账号密码登录系统
2. **账号绑定**：账号首次登录需要绑定到玩家ID
3. **密码加密**：使用SHA-256算法加密存储密码
4. **防绕过保护**：防止玩家通过Velocity代理绕过登录服
5. **权限管理**：已登录玩家获得特殊权限，用于服务器访问控制

## 安装说明

1. 将编译好的插件放入服务器的`plugins`文件夹
2. 重启服务器，插件会自动生成配置文件
3. 配置Velocity服务器以配合插件工作（可选）

## 命令说明

### 玩家命令
- `/login [账号] [密码]` 或 `/l [账号] [密码]`：登录账号
- `/bind [账号] [密码]` 或 `/bd [账号] [密码]`：绑定账号到当前玩家ID
- `/password [新密码] [确认密码]`：修改已登录账号的密码

### 管理员命令
- `/password add [账号] [密码] [确认密码]`：添加新账号（仅控制台或OP可用）

## 防绕过保护功能

V2版本新增的防绕过保护功能可以有效防止玩家通过以下方式绕过登录验证：

1. **服务器切换命令拦截**：自动拦截未登录玩家的`/server`和`/sv`命令
2. **世界切换检测**：检测并阻止未登录玩家的世界切换行为
3. **权限控制**：通过权限系统与Velocity代理配合，限制服务器访问

## Velocity集成配置

为了获得最佳的防绕过保护效果，建议在Velocity的配置文件中进行以下设置：

在Velocity的`velocity.toml`配置文件中，为非登录服务器设置权限要求：

```toml
[servers]
login = "127.0.0.1:25566"
survival = "127.0.0.1:25567"
creative = "127.0.0.1:25568"

[servers.survival]
permission = "loginplugin.loggedin"

[servers.creative]
permission = "loginplugin.loggedin"
```

这样，只有拥有`loginplugin.loggedin`权限的玩家（即已登录玩家）才能进入这些服务器。

## 插件配置文件

插件会在首次启动时生成以下配置文件：

### config.yml
```yaml
login-world: "world"  # 登录世界名称
anti-bypass:
  enabled: true       # 是否启用防绕过保护
  block-server-command: true  # 是否拦截服务器切换命令
  block-world-change: true    # 是否阻止世界切换
  login-permission: "loginplugin.loggedin"  # 登录权限名称
```

### password.yml
```yaml
accounts:
  player1:
    password: "SHA-256加密后的密码"
    lastLogin: "2023-07-21 15:30:45"
    bound: true
    playerUUID: "玩家的UUID"
    playerName: "玩家名称"
```

## 安全特性

1. **密码加密**：所有密码使用SHA-256算法加密存储
2. **账号绑定**：每个账号只能绑定到一个玩家ID
3. **服务器切换限制**：未登录玩家无法使用`/server`命令切换服务器
4. **世界切换检测**：未登录玩家无法切换世界
5. **权限控制**：通过权限系统确保未登录玩家无法访问其他服务器
6. **登录状态跟踪**：实时跟踪玩家登录状态，自动清理离线玩家数据
7. **详细日志记录**：记录所有防绕过拦截行为，便于服务器管理

## 故障排除

### 玩家无法登录
- 检查账号密码是否正确
- 确认账号是否已绑定到该玩家ID
- 查看服务器日志是否有相关错误信息

### 防绕过功能问题
- 确认`config.yml`中`anti-bypass.enabled`设置为`true`
- 检查玩家登录后是否获得了`loginplugin.loggedin`权限
- 验证登录服务器名称是否与配置一致

### 其他问题
- 确保服务器使用Java 8或更高版本
- 检查插件是否与服务器版本兼容（支持1.12.2及以上版本）
- 查看服务器日志获取详细错误信息