// 与 pvz-trainer-mod 相同的骨架：一行 loom 插件供齐全部类路径与 runClient，模组零手动依赖。
plugins {
    id("io.github.pvzjre.loom") version "1.0.16"
}

dependencies {
    // api-resource 的 ModImages：加载模组自带 PNG/JPG；api-events 的 GameLifecycleEvents：
    // 游戏退出事件（临时关进度恢复兜底）；api-base 是 api-events 的编译依赖
    // （运行时均由 fabric-api 聚合包提供）
    compileOnly("io.github.pvzjre:api-resource:1.2.2")
    compileOnly("io.github.pvzjre:api-events:1.2.2")
    compileOnly("io.github.pvzjre:api-base:1.2.2")
    pvz("io.github.pvzjre:pvz-portable:1.2.5")
    // JUnit 由模组自行声明（loom 只配 useJUnitPlatform），版本对齐工作区测试栈
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

group = "io.github.pvzjre"
version = "1.0.0"
