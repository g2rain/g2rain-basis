# 文件库

> 依据：中央设计 [F6-file-library.md](../../../../spring-ai/foundation/F6-file-library.md)。本文只记 basis 落地要点。

## 存储包

```
config/
  FileProperties         g2rain.basis.file（含嵌套 Storage / Local / Multipart）
  FileConfiguration      注册配置、创建 StorageRegistry 并做启动校验
storage/
  FileStorage            整文件：platform()、write、open、delete
  MultipartStorage       extends FileStorage；分片五个方法
  StoragePart            record：partNumber、size
  StorageRegistry        current() / of(platform) / multipart(platform)
  local/
    LocalFileStorage     实现 MultipartStorage
```

- 只做字节读写与分片；业务权限与落库在 `FileObjectService`
- `file_object.storage` 记写入时的**实例名**；读、删按记录取实现
- 实例名非空、全局唯一、不超过 32 字符；`default-platform` 必须已配置
- 不支持分片的实例调 `multipart` → `FILE_MULTIPART_UNSUPPORTED`
- 不做类型白名单；Tika 只用于写入 `content_type`

## 配置

### 存储 `g2rain.basis.file.storage`

```yaml
g2rain:
  basis:
    file:
      storage:
        default-platform: local-main
        local:
          - platform: local-main
            root: ./data/files
```

### 文件库 `g2rain.basis.file`

| 配置项 | 缺省 | 说明 |
| --- | --- | --- |
| `max-size` | `10MB` | 直接上传单文件上限；与 `spring.servlet.multipart.max-*-size` 保持一致 |
| `link-ttl` | `1h` | 授权链接有效期 |
| `public-max-age` | `7d` | 公开链接缓存 |
| `sign-key` | 无 | Base64 签名密钥；未配置时签发授权链接 / 分片凭证报错 |
| `base-url` | `/basis` | 对外地址前缀 |
| `max-batch` | `200` | 按 ID 批量查询上限 |
| `multipart.max-size` | `2GB` | 分片上传整文件上限 |
| `multipart.part-size` | `5MB` | 分片大小 |
| `multipart.ttl` | `24h` | 上传凭证有效期 |

`sign-key`、本地 `root`、`base-url` 由部署环境在 Nacos 覆盖。

## 接口

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `POST` | `/file_object/upload` | 直接上传（multipart） |
| `POST` | `/file_object/by_ids` | 按 ID 批量查询 |
| `POST` | `/file_object/{id}/link` | 签发授权链接 |
| `POST` | `/file_object/{id}/publish` / `unpublish` | 公开 / 取消公开 |
| `POST` | `/file_object/{id}/rename` | 改名（body：`name`） |
| `DELETE` | `/file_object/{id}` | 删记录并删存储内容 |
| `GET` | `/file_object/{id}/content` | 鉴权取内容（服务间） |
| `POST/GET` | `/file_object/multipart/*` | 分片：initiate / part / parts / complete / abort |
| `GET` | `/file_object/public/{fileKey}` | 公开读（不进 Feign Api） |
| `GET` | `/file_object/signed/{fileKey}` | 授权读（不进 Feign Api） |

生成的 `save` / `add` / `edit` 保留但不挂权限；改名走 `rename`。

## 网关白名单要求

在 Nacos gateway 的 `pattern-paths` 增加：

- `/basis/file_object/public/*`
- `/basis/file_object/signed/*`

上传与分片仍走请求签名，不做豁免。网关 `max-in-memory-size` 不小于 `max-size` 与 `multipart.part-size` 中较大者。
