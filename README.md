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

- 新建空库时，依次执行 [01_系统初始化.sql](sql/初始化/01_系统初始化.sql) 和 [02_Quartz初始化.sql](sql/初始化/02_Quartz初始化.sql)。初始化脚本包含建表和当前版本的完整默认数据，会重建同名表。
- 已有库按文件名前缀顺序执行尚未应用的升级脚本。[品牌调整](sql/升级/20261211_01_品牌调整.sql) · [导航调整](sql/升级/20261212_01_导航调整.sql) · [默认部门整理](sql/升级/20261212_02_默认部门整理.sql)。升级后重新登录以刷新菜单和会话。
- 后续表结构或默认数据有变化时，在 `sql/升级/` 新增独立脚本，并将升级后的结构和默认数据同步到 `sql/初始化/`。

## 打包与运行

```powershell
mvn -pl jiance-admin -am package
java -jar .\jiance-admin\target\jiance-admin.jar
```

Web 前端仓库为 [jiance 管理后台 Web](https://github.com/CodeLoomX/jiance_mall_web)。

## 开源许可

本项目基于 RuoYi-Vue，沿用 [MIT 许可](LICENSE)。
