# Mini Wallet on Kubernetes

Run Mini Wallet and MySQL on the Kubernetes cluster built into Docker Desktop.

用 Docker Desktop 自带的 Kubernetes 运行 Mini Wallet 和 MySQL。

Tested on 测试环境: Docker Desktop 4.41.2 (kubeadm, 1 node), Kubernetes v1.32.2, Intel Mac.

## Architecture 结构

```mermaid
flowchart LR
    B[Browser] -->|localhost:30080| S1[Service: mini-wallet<br/>NodePort]
    S1 --> P1[Pod: mini-wallet<br/>Spring Boot :8080]
    P1 -->|mysql:3306| S2[Service: mysql<br/>ClusterIP]
    S2 --> P2[Pod: mysql<br/>MySQL 8.4]
    P2 --> D[(PVC: mysql-data<br/>1Gi)]
    K[Secret: wallet-secret] -.-> P1
    K -.-> P2
```

## Files 文件

| File | Kind | 作用 |
| --- | --- | --- |
| `00-namespace.yaml` | Namespace | Keeps all resources together 把所有资源放在一起 |
| `01-secret.yaml.example` | Secret | Template for passwords and the JWT key 密码模板 |
| `02-mysql-pvc.yaml` | PersistentVolumeClaim | Disk for MySQL data MySQL 的硬盘 |
| `03-mysql-deployment.yaml` | Deployment | Runs MySQL 运行 MySQL |
| `04-mysql-service.yaml` | Service (ClusterIP) | Fixed address `mysql:3306`, inside the cluster only 只在集群内部可用 |
| `05-app-deployment.yaml` | Deployment | Runs Mini Wallet, with a readiness probe 运行程序，带就绪检查 |
| `06-app-service.yaml` | Service (NodePort) | Opens port 30080 to the outside 对外开放 30080 端口 |

## How to run 怎么运行

First enable Kubernetes in Docker Desktop (Settings > Kubernetes > kubeadm). Then run these from the project root:

先在 Docker Desktop 里打开 Kubernetes，再在项目根目录运行：

```bash
# 1. Build the image 打包镜像
docker build -t mini-wallet:1.0 .

# 2. Create your own secret file, then change the values 复制一份，再改成自己的密码
cp k8s/01-secret.yaml.example k8s/01-secret.yaml

# 3. Deploy everything 全部部署
kubectl config use-context docker-desktop
kubectl apply -f k8s/

# 4. Wait until both pods are 1/1 Running 等两个 Pod 都是 1/1 Running
kubectl get pods -n mini-wallet -w
```

Open 打开: http://localhost:30080/swagger-ui.html

On the first run the app may restart a few times while MySQL is still starting.
第一次运行时，MySQL 还没准备好，程序可能会先重启几次。

## Design decisions 设计要点

| Question 问题 | Choice 做法 |
| --- | --- |
| Pod IPs change after a restart. How does the app find MySQL? | It uses the Service name `mysql`, which stays the same |
| Will data survive if the MySQL pod is deleted? | Yes. `/var/lib/mysql` is on a PVC, not inside the container |
| Why is MySQL not open to the outside? | Only the app needs it, so its Service is `ClusterIP` |
| Why does MySQL use the `Recreate` strategy? | So two MySQL pods never use the same disk at the same time |
| When does a new app pod get traffic? | Only after the readiness probe on `/v3/api-docs` succeeds |
| Where are the passwords? | In a Secret. The real file is in `.gitignore`, because base64 is encoding, not encryption |

## Troubleshooting drills 排障练习

I broke the deployment on purpose in three ways, then found and fixed each problem.
我故意用 3 种方式弄坏它，再找到原因并修好。

### 1. Image does not exist 镜像不存在

- **Break 弄坏:** `kubectl set image deployment/mini-wallet mini-wallet=mini-wallet:9.9 -n mini-wallet`
- **Symptom 现象:** new pod shows `ErrImagePull` / `ImagePullBackOff`. The API still returned 200, because the rolling update kept the old pod.
- **Check 检查:** `kubectl describe pod <pod> -n mini-wallet`. Events say `repository does not exist`.
- **Fix 修复:** `kubectl apply -f k8s/05-app-deployment.yaml`

### 2. App crashes on startup 程序一启动就崩溃

- **Break 弄坏:** set `JWT_SECRET` to a short value, then restart the deployment.
- **Symptom 现象:** new pod stays `0/1` and `RESTARTS` keeps going up.
- **Check 检查:** `kubectl logs <pod> -n mini-wallet | grep "Caused by"`. The last line says `wallet.jwt.secret must be at least 32 bytes`.
- **Fix 修复:** `kubectl apply -f k8s/01-secret.yaml`, then `kubectl rollout restart deployment/mini-wallet -n mini-wallet`

### 3. Pods are healthy, but the site is down Pod 健康，网站却打不开

- **Break 弄坏:** change the Service selector to `app: mini-walet` (one `l` missing).
- **Symptom 现象:** every pod is `1/1 Running`, but the browser cannot connect.
- **Check 检查:** `kubectl get endpoints -n mini-wallet`. The `mini-wallet` row shows `<none>`.
- **Fix 修复:** `kubectl apply -f k8s/06-app-service.yaml`

**Quick rule 速查:** never started → `describe` · keeps crashing → `logs` · healthy but unreachable → `endpoints`

## Clean up 清理

```bash
# Stop, keep the data 停止，保留数据
kubectl scale deployment --all --replicas=0 -n mini-wallet

# Delete everything, including the data 全部删除，数据也会没
kubectl delete namespace mini-wallet
```

## Limits 限制

This is a local learning setup: one node, one MySQL pod, no backups, no HTTPS.
这是本机学习用的部署：单节点、单个 MySQL，没有备份，也没有 HTTPS。
