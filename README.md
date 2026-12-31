# jiance 后端

jiance 管理后台使用 Java 17、Spring Boot 3、MyBatis、MySQL 和 Redis。`jiance-admin` 是 Spring Boot 启动模块，其他 Maven 模块随它加载。

新增业务集中在 [jiance-business](jiance-business)。后端分包、Web 与小程序目录、接口权限和 SQL 维护方式见[开发指南](doc/开发指南.md)。

## 本地开发

1. 用 IntelliJ IDEA 导入根目录的 `pom.xml`，将项目 SDK 和 Maven Runner 设为 JDK 17。
2. 启动 MySQL 和 Redis。MySQL 连接配置见 [application-druid.yml](jiance-admin/src/main/resources/application-druid.yml)，Redis 默认使用 `localhost:6379`。
3. 按下文的数据库脚本说明准备开发库。
4. 运行 `com.jiance.JianceApplication`，后端监听 `http://localhost:8080`。

已有上传文件的环境用 `JIANCE_PROFILE` 指向原目录。

## 数据库脚本

- 新建空库按编号执行 [sql/初始化](sql/初始化) 中的 01 至 11。初始化脚本会重建部分同名表。
- 本地预览可在初始化后单独执行[建策展示示例](sql/演示/建策展示示例.sql)，补齐轮播、公告、课程、商品及公司和学院介绍。此脚本可重复执行，报价采用示例值。宣传片通过「内容展示 → 学院介绍 → 宣传视频」上传并发布。
- 已有库先备份，再按顺序执行 [sql/升级](sql/升级) 中尚未应用的脚本。已升级到 20261215_05 的库执行 [学院宣传视频](sql/升级/20261226_01_学院宣传视频.sql)、[移除学院统计](sql/升级/20261226_02_移除学院统计.sql)、[底部导航](sql/升级/20261227_01_底部导航.sql)、[业务菜单名称](sql/升级/20261227_02_业务菜单名称.sql)、[线下金额补录](sql/升级/20261227_03_线下金额补录.sql)、[小程序访问统计](sql/升级/20261227_04_小程序访问统计.sql)、[课程履约与排班通知](sql/升级/20261231_01_课程履约与排班通知.sql) 和 [班级课表与调班处理](sql/升级/20261231_02_班级课表与调班处理.sql)。
- 客户建档、关联访客单据、历史收款和班期补建见[客户台账操作说明](doc/商城、会员与模拟交易.md#客户台账)。本地联调用 `druid,local`，正式环境采用独立配置，关闭模拟支付与本机体验登录。
- 后续表结构或默认数据有变化时，在 `sql/升级/` 新增独立脚本，并将升级后的结构和默认数据同步到 `sql/初始化/`。

## 演练与教务通知

本地使用独立数据库 `jiance_rehearsal` 和 Redis 13，体验服默认使用 `jiance_trial_rehearsal` 和 Redis 14。正式环境保留原库和原缓存，不能使用上述保留区。升级前请核对运行配置及脚本顺序，详见[排班与演练环境](doc/排班与演练环境.md)。

## 小程序访问统计

在「客户档案 → 访问统计」按北京时间选择日期。访问按开始时间归入日期，冷启动或后台停留满 30 分钟后再进入记为新访问。同次访问的前台心跳、回到前台和登录更新同一条记录。统计关闭、网络失败或旧版客户端未上报时不计入访问次数。

访客总数按有效期 30 天的随机访客编号去重。选定期间有过登录态访问的编号计入已登录访客，其余计入未登录访客。明细身份筛选仅针对单次访问。更换设备、清理缓存及重置编号会影响人数估算。累计登录次数来自历史成功登录事件，和访问统计、到访预约分别计数。

部署时由可信反向代理覆盖转发头，应用读取容器解析后的来源地址。访问明细与登录 IP 保留 30 天，查询时过滤过期记录，定时任务每分钟分批清理。客户列表和详情仅返回脱敏地址。查看访问统计需要客户列表及操作日志权限。查看 IP 原文另需 `business:customer:ip`，逐条查询并记录操作人及记录编号，操作日志不保存返回的 IP。

## 打包与运行

```powershell
mvn -pl jiance-admin -am package
java -jar .\jiance-admin\target\jiance-admin.jar
```

Web 前端仓库为 [jiance 管理后台 Web](https://github.com/CodeLoomX/jiance_mall_web)。

## 学院宣传视频

后台在「学院介绍 → 宣传视频」上传 MP4 或 MOV。处理完成后可以预览、发布和下架。换片处理期间，访问者继续播放当前版本。

- 服务端需安装支持 H.264（libx264）和 AAC 的 FFmpeg 与 FFprobe。默认从 PATH 查找，可分别设置 `JIANCE_VIDEO_FFMPEG` 和 `JIANCE_VIDEO_FFPROBE`。
- 原片和成品默认保存到服务器上 `JIANCE_PROFILE` 的同级目录，目录名为原目录名加 `-academy-videos`。可用 `JIANCE_VIDEO_ROOT` 指定独立、持久化、有写权限的目录。多实例需访问同一份视频文件。默认限额为 200 MB、600 秒，可用 `JIANCE_VIDEO_MAX_SIZE_MB` 和 `JIANCE_VIDEO_MAX_DURATION_SECONDS` 调整。
- 反向代理将 `/admin/content/academy-video/upload` 和 `/miniapp/academy/` 转给后端。上传路由的请求体大小、请求超时需覆盖视频限额。媒体路由保留 Range 和 HTTP 206，微信体验版与正式版使用已配置的 HTTPS 服务域名。
- 媒体目录由后端读取。清单、切片和兼容视频逐个校验发布状态，响应禁止缓存。代理需保留该缓存策略，才能在下架时撤掉已有播放地址。

## 开源许可

本项目基于 RuoYi-Vue，沿用 [MIT 许可](LICENSE)。
