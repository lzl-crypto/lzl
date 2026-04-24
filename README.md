# JT808 Gateway (Netty + Spring Boot)

## 功能
- 严格 JT808 帧封装：`7E` 分隔、转义、校验码 XOR、消息头解析。
- 终端接入链路：
  - `0100` 终端注册 -> `8100` 注册应答
  - `0102` 鉴权 -> `8001` 平台通用应答
  - `0200` 位置信息上报 -> `8001` 平台通用应答
- 平台下发链路（新增）：
  - `8103` 设置终端参数
  - `8202` 临时位置跟踪控制
  - `8300` 文本信息下发
  - 终端 `0001` 通用应答回执匹配（按平台下发流水号）

## 运行
### 1) 启动网关服务（生产形态）
```bash
mvn -DskipTests "-Dmaven.repo.local=.m2repo" spring-boot:run
```

或打包后运行：
```bash
mvn -DskipTests "-Dmaven.repo.local=.m2repo" clean package
java -jar target/paas-jt808-gateway-1.0.0.jar
```

### 2) 启动模拟终端
```bash
mvn -DskipTests "-Dmaven.repo.local=.m2repo" exec:java "-Dexec.mainClass=com.example.jt808.client.Jt808DemoTerminalClient" "-Dexec.args=127.0.0.1 7611 13912345678"
```

## HTTP 下发接口
基础路径：`/api/v1/jt808`

- 查询在线会话
```http
GET /api/v1/jt808/sessions
```

- 下发 `8300` 文本信息
```http
POST /api/v1/jt808/commands/text
Content-Type: application/json

{
  "terminalPhone": "13912345678",
  "flag": 1,
  "text": "车辆请靠边停车",
  "timeoutMs": 10000
}
```

- 下发 `8202` 临时位置跟踪
```http
POST /api/v1/jt808/commands/track
Content-Type: application/json

{
  "terminalPhone": "13912345678",
  "intervalSeconds": 3,
  "validSeconds": 60,
  "timeoutMs": 10000
}
```

- 下发 `8103` 设置终端参数（值使用十六进制）
```http
POST /api/v1/jt808/commands/params
Content-Type: application/json

{
  "terminalPhone": "13912345678",
  "params": [
    {"id": 1, "valueHex": "0000000A"},
    {"id": 2, "valueHex": "00000014"}
  ],
  "timeoutMs": 10000
}
```

## 配置
`src/main/resources/application.yml`
- `jt808.gateway-port`：JT808 TCP 端口
- `jt808.auth-code`：鉴权码
- `jt808.command-timeout-ms`：下发等待终端 `0001` 超时时间
