# 拾光约拍前端

基于 Vue 3、Vite、Vue Router 和 Element Plus。

```powershell
npm ci
npm run dev
```

开发服务器默认运行在 `http://localhost:5173`，并将 `/api`、`/uploads` 代理到公网后端 `https://shiguang.nineone.site`，其他人的电脑不需要额外安装后端。若想连接本机 8080 后端，可在启动前设置 `$env:VITE_DEV_PROXY_TARGET = "http://localhost:8080"`。

在线展示：[https://gfs114.github.io/zfl/](https://gfs114.github.io/zfl/)。推送到 `main` 后由 GitHub Actions 自动部署；Pages 构建使用 `/zfl/` 基础路径、hash 路由，并调用公网后端 `https://shiguang.nineone.site/api/`。

生产构建：`npm run build`（产物输出到 `dist/`，不纳入版本控制）。
