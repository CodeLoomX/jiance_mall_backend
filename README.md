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

- 新建空库按编号执行 [sql/初始化](sql/初始化) 中的 01 至 06，包含系统、调度、业务、商城、客户台账、接待、联系方式和图库。初始化脚本会重建同名表。
- 已有库先备份，再按顺序执行 [sql/升级](sql/升级) 中尚未应用的脚本。已执行 20261215_03 的库依次执行 [联系方式与图库](sql/升级/20261215_04_联系方式与图库.sql) 和 [先购课后排班](sql/升级/20261215_05_先购课后排班.sql)。已执行 04 的只需执行 05。重新登录后，在角色管理中为员工分配业务范围和操作权限。
- 客户建档、关联访客单据、历史收款和班期补建见[客户台账操作说明](doc/商城、会员与模拟交易.md#客户台账)。本地联调用 `druid,local`，正式环境采用独立配置，关闭模拟支付与本机体验登录。
- 后续表结构或默认数据有变化时，在 `sql/升级/` 新增独立脚本，并将升级后的结构和默认数据同步到 `sql/初始化/`。

## 打包与运行

```powershell
mvn -pl jiance-admin -am package
java -jar .\jiance-admin\target\jiance-admin.jar
```

Web 前端仓库为 [jiance 管理后台 Web](https://github.com/CodeLoomX/jiance_mall_web)。

## 开源许可

本项目基于 RuoYi-Vue，沿用 [MIT 许可](LICENSE)。
