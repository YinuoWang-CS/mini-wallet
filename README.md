# Mini Wallet

A small wallet backend built with Java 21 and Spring Boot 3: users open accounts, deposit, withdraw and transfer money. Every money movement is recorded with double-entry bookkeeping and can be reconciled.

一个迷你钱包后端：开户、存款、取款、转账。每一笔钱的变动都用复式记账记录，可以对账。

## Tech stack 技术栈

Java 21 · Spring Boot 3.5 · Spring Data JPA · MySQL 8 · Flyway · Spring Security + JWT · JUnit 5 + MockMvc · Docker Compose

## How to run 怎么运行

### Option A：Docker（最简单）

需要先装 Docker Desktop。在项目文件夹里运行：

```bash
docker compose up --build
```

看到 `Started MiniWalletApplication` 就成功了，接口地址是 `http://localhost:8080`。

### Option B：IntelliJ

1. 只启动数据库：`docker compose up mysql`
2. IntelliJ 打开项目，Project SDK 选 **JDK 21**
3. 运行 `MiniWalletApplication`

### Run tests 跑测试

测试用内存数据库 H2，不需要 MySQL：

```bash
mvn test
```

或在 IntelliJ 里右键 `src/test/java` → Run 'All Tests'。

## Try it 试一试（curl）

```bash
# 1. 注册、登录
curl -X POST localhost:8080/api/auth/register -H "Content-Type: application/json" \
  -d '{"email":"alice@test.com","password":"password123"}'
curl -X POST localhost:8080/api/auth/login -H "Content-Type: application/json" \
  -d '{"email":"alice@test.com","password":"password123"}'
# 把返回的 token 复制下来：
TOKEN=粘贴到这里

# 2. 开户（返回的 id 就是账户 id，下面假设是 2）
curl -X POST localhost:8080/api/accounts -H "Authorization: Bearer $TOKEN"

# 3. 存 100
curl -X POST localhost:8080/api/accounts/2/deposit -H "Authorization: Bearer $TOKEN" \
  -H "Idempotency-Key: dep-001" -H "Content-Type: application/json" -d '{"amount":100}'

# 4. 取 500（余额不足，返回 422）
curl -X POST localhost:8080/api/accounts/2/withdraw -H "Authorization: Bearer $TOKEN" \
  -H "Idempotency-Key: wd-001" -H "Content-Type: application/json" -d '{"amount":500}'

# 5. 对账
curl localhost:8080/api/accounts/2/reconciliation -H "Authorization: Bearer $TOKEN"
```

## API

| Method | Path | 说明 |
| --- | --- | --- |
| POST | `/api/auth/register` | 注册 |
| POST | `/api/auth/login` | 登录，返回 JWT |
| POST | `/api/accounts` | 开户 |
| GET | `/api/accounts` | 我的所有账户 |
| GET | `/api/accounts/{id}` | 查账户和余额 |
| POST | `/api/accounts/{id}/deposit` | 存款（需要 `Idempotency-Key` 请求头） |
| POST | `/api/accounts/{id}/withdraw` | 取款（需要 `Idempotency-Key`） |
| POST | `/api/transfers` | 转账（需要 `Idempotency-Key`） |
| GET | `/api/accounts/{id}/transactions` | 交易记录 |
| GET | `/api/accounts/{id}/reconciliation` | 对账：余额 vs 分录 |

错误统一返回 `{"code": "...", "message": "..."}`。

## Design decisions 设计要点（面试会问）

| 问题 | 做法 | 在哪 |
| --- | --- | --- |
| 金额精度 | Java 用 `BigDecimal`，数据库 `DECIMAL(19,2)`，最多两位小数 | `WalletService.normalizeAmount` |
| 两个请求同时改一个账户 | `SELECT ... FOR UPDATE` 悲观锁，锁住之后再读余额、再检查 | `AccountRepository.findByIdForUpdate` |
| A→B 和 B→A 同时转账会死锁 | 永远按账户 id 从小到大加锁 | `WalletService.lockInIdOrder` |
| 网络重试导致重复扣款 | `Idempotency-Key`：先查，再加上数据库唯一约束 `(user_id, idempotency_key)` 兜底 | `findReplay`、`V1__init.sql` |
| 钱的来龙去脉要可查 | 复式记账：每笔交易两条分录，一条 DEBIT 一条 CREDIT，金额相等 | `WalletService.record` |
| 余额会不会算错 | 对账：余额 = CREDIT 总和 − DEBIT 总和 | `AccountService.reconcile` |
| 中途出错，钱扣了一半 | `@Transactional`：任何一步失败，整个操作回滚 | `WalletService` |
| 用户只能看自己的账户 | 每次都检查 `account.isOwnedBy(userId)`，不是自己的返回 404 | `requireOwned` |
| 密码安全 | BCrypt 加盐哈希 | `SecurityConfig` |

存款的钱从哪来？有一个系统账户（`SYSTEM`），代表"钱包外面的世界"。存款 = 系统账户 DEBIT、用户账户 CREDIT；取款反过来。

## Tests 测试覆盖

- 存款、取款、余额不足
- 同一个幂等键重复提交只生效一次；同一个键换了金额返回 409
- 负数、0、三位小数被拒绝
- 不能访问别人的账户；没有 token 返回 401
- 转账后余额正确、对账一致
- 并发：8 个线程互相转账 100 次，总金额不变、没有死锁、分录借贷平衡

## Not included yet 还没做

- Redis 缓存（余额永远以数据库为准，不能拿缓存做扣款依据）
- Refresh token、限流
- 多币种换汇

## Kubernetes

Runs on Docker Desktop Kubernetes: Deployments, Services, Secret, PVC and a readiness probe. See [k8s/README.md](k8s/README.md) for setup steps and 3 troubleshooting drills.

可以在 Docker Desktop 自带的 Kubernetes 上运行，步骤和 3 个排障练习见 [k8s/README.md](k8s/README.md)。
