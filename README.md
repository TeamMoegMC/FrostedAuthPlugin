# FH登录验证（fhauth）

Spigot 1.16.5 登录验证插件，配合 [nLogin](https://github.com/nickuc/nLogin) 使用。玩家通过 nLogin 认证后，插件把加密的认证信息以标题（Title）形式下发给玩家客户端，供配套客户端/验证端使用；管理员也可以手动为在线玩家下发或重发。

## 功能

- 监听 nLogin 的 `AuthenticateEvent`，认证成功后立即发送认证标题，10 tick 后再发送一次"回传"标题。
- 维护已认证玩家集合（按 UUID）：认证事件或 `/fhauth auth` 加入，玩家退出时移除。
- 定时刷新认证标题，只发给已认证且在线的玩家。
- 提供 `auth`、`back`、`redirect` 三个管理员子命令。

## 环境要求

- Spigot 或 Paper 1.16.5
- 已安装 nLogin（`com.nickuc:login`）
- Java 9+（代码使用了 `List.of`，Maven 编译目标为 Java 8）

## 安装

1. 将构建出的 jar 放入服务端 `plugins/` 目录。
2. 安装并配置好 nLogin。
3. 启动一次服务端，编辑 `plugins/fhauth/config.yml`：
   - `key`：派生 AES 密钥的口令，必须与客户端/验证端一致。生产环境请改成自己的随机值，不要使用仓库默认值。
   - `timeout`：认证信息有效期（毫秒），默认 `14400000`（4 小时）。
4. 重启服务端。

## 命令

| 命令 | 说明 | 权限 |
| --- | --- | --- |
| `/fhauth auth <玩家>` | 将玩家标记为已认证，并立即下发认证标题 | `fhauth.admin` |
| `/fhauth back <玩家>` | 向玩家发送"回传"标题 | `fhauth.admin` |
| `/fhauth redirect <玩家> <地址> [temp]` | 向玩家下发重定向标题，可选 `temp` | `fhauth.admin` |

`fhauth.admin` 默认仅 OP 拥有。

## 认证消息格式

标题以 `Ｓｑ`（U+FF33 U+FF51）开头，后接全角标记位，再接 Base64 密文。密文是 AES/CBC/PKCS5Padding 加密后的 JSON：

```json
{
  "_ps": "<随机 UUID，填充>",
  "userName": "<玩家名>",
  "timeout": 1765000000000,
  "es_": "<随机 UUID，填充>"
}
```

密钥由 `PBKDF2WithHmacSHA256(key, "Frostedheart", 65536, 256)` 派生，IV 固定为全零。

## 构建

```bash
mvn package
```

产物为 `target/FH登录验证0.0.1-SNAPSHOT.jar`。依赖 `spigot-api 1.16.5` 与 nLogin API，仓库地址见 `pom.xml`。

## 注意

- `key` 是插件与验证端共享的密钥，泄露即可能被伪造认证标题；默认值仅用于开发。
- 认证信息目前以 bearer 形式使用，默认 4 小时有效；建议缩短有效期并配合一次性标识/玩家 UUID 绑定。
- 刷新任务周期使用 `timeout/2`，且按 tick 计算，与 `timeout` 的毫秒语义不一致，调整 `timeout` 时请留意。

## 许可

MIT License，见 [LICENSE](LICENSE)。
