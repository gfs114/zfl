# 拾光约拍前端

基于 Vue 3、Vite、Vue Router 和 Element Plus。

```powershell
npm ci
npm run dev
```

开发服务器默认运行在 `http://localhost:5173`，并将 `/api`、`/uploads` 代理到 `http://localhost:8080`。完整环境与数据库初始化步骤见仓库根目录的 [README](../README.md)。

生产构建：`npm run build`（产物输出到 `dist/`，不纳入版本控制）。
