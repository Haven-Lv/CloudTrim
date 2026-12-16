## 构建
使用 PowerShell 7、JDK 21、Android SDK platforms/android-37.0 和 build-tools/37.0.0。设置 ANDROID_HOME、XPOSED_API_JAR（传统 Xposed API 82 jar 路径）及 CLOUDTRIM_PASS（自有密钥密码），在项目目录执行 ./build.ps1。签名密钥在 build/local.p12，妥善保管。发布包的密钥未包含在源码中，使用其他签名需先卸载原模块。请在干净目录构建。

## 规则测试
执行 javac -encoding UTF-8 -d tests src/Rule.java src/Guard.java src/Compat.java test/RuleTest.java test/GuardTest.java test/CompatTest.java 后运行 java -cp tests dev.haven.cloudtrim.RuleTest。覆盖基础规则、三栏和四栏布局、多选和冲突保护。另运行 java -cp tests dev.haven.cloudtrim.GuardTest 验证隐藏状态判定，并模拟配置同步、超时、旧回复、开关切换、持续显示、反复恢复、重建、重排和移除。执行 java -cp tests dev.haven.cloudtrim.CompatTest 检查版本选择、动态结构识别与异常布局回退。以上命令运行 JVM 测试。实测设备见 [README](../README.md#适配范围)。


## GitHub Actions 发布

正式包由 Android release 工作流在 GitHub 托管的临时环境中构建。发布前将 AndroidManifest.xml 中的 versionCode 递增，更新 versionName 和界面显示版本，并提交到 main。推送与 versionName 对应的 vX.Y.Z 标签即可触发测试、编译、签名和发布。请只给审核过的提交打发布标签。

重新构建已有标签时，在 Actions 中选 Android release，点击 Run workflow，选择 main 并填写完整标签。也可以在仓库目录运行以下命令。

```powershell
gh workflow run release.yml --ref main -f tag=v1.6.0
```

工作流使用指定标签的源码，生成 CloudTrim-X.Y.Z-cloud.apk。重复构建会更新同名附件，保留其他附件。仓库 Secrets 中的 CLOUDTRIM_KEYSTORE_BASE64 保存 PKCS#12 签名文件的 Base64，CLOUDTRIM_PASS 保存密码。签名后会核对原证书 SHA-256。云端不依赖本地文件，Secrets 无法通过设置页读回，请另行保留加密离线备份。不要把签名文件、密码或它们的编码提交到仓库。
