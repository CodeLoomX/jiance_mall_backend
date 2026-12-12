# jiance 后端

jiance 管理后台使用 Java 17、Spring Boot 3、MyBatis、MySQL 和 Redis。`jiance-admin` 是 Spring Boot 启动模块，其他 Maven 模块随它加载。

## 本地开发

1. 用 IntelliJ IDEA 导入根目录的 `pom.xml`，将项目 SDK 和 Maven Runner 设为 JDK 17。
2. 启动 MySQL 和 Redis。MySQL 连接配置见 [application-druid.yml](jiance-admin/src/main/resources/application-druid.yml)，Redis 默认使用 `localhost:6379`。
3. 新建开发库时，按顺序导入 [初始化脚本](sql/jiance_20261117.sql)和 [Quartz 表脚本](sql/quartz.sql)。
4. 运行 `com.jiance.JianceApplication`，后端监听 `http://localhost:8080`。

已有开发库可执行 [品牌升级脚本](sql/upgrade_jiance.sql)，更新默认品牌数据和旧 Java 包引用。升级后重新登录以刷新 Redis 中的会话类型。已有上传文件的环境用 `JIANCE_PROFILE` 指向原目录。

## 打包与运行

```powershell
mvn -pl jiance-admin -am package
java -jar .\jiance-admin\target\jiance-admin.jar
```

Web 前端仓库为 [jiance 管理后台 Web](https://github.com/CodeLoomX/jiance_mall_web)。

## 开源许可

本项目基于 RuoYi-Vue，沿用 [MIT 许可](LICENSE)。
