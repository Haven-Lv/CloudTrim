# 云乐简栏 1.2.0

适配网易云音乐 com.netease.cloudmusic 9.6.43 (9006043)。原 APK SHA-256 为 B59D5BE4E57549F05C4B8E923E6A79B210DAA2F887005DBF1499D6DAD2221629。模块为独立应用，不修改原包。面向 Android 17，需兼容传统 Xposed API 82 的 LSPosed 环境。

## 使用
1. 安装后打开云乐简栏，保持隐藏开关开启。
2. 在 LSPosed 启用模块，作用域仅选网易云音乐。
3. 从模块打开网易云音乐应用信息，强行停止后重新启动网易云音乐，进入简洁模式首页。
4. 检查关注是否消失，点击其他标签确认跳转正确。回到模块查看最近一次运行，可导出 TXT。关闭开关或停用模块后重启网易云音乐即可恢复。

## 实现和限制
首页创建前使用主活动的类加载器挂接 NavigationTabLayout.q()。自动模式通过 k(int)、g0.j()、g0.h() 和 hg0.p.a2() 核对标签、按钮及标题。优先匹配关注文字，再匹配 follow。三项底栏标题为空时也尝试 social，可能误认其他社交入口。可手动指定原三项底栏中从左到右的位置，跳过文字判断。仅对选中按钮设置 GONE。视图挂载时注册绘制前检查，脱离窗口时移除。首页恢复时重新查找底栏，子项变化后重新判断。可见数量根据底栏直接子视图的 isShown、宽高和透明度统计，无法判断遮挡或独立浮层。设置在进程内缓存，修改后需强行停止网易云音乐再打开。日志包括底栏标识和标题。不调整分页、滑动、深链接和关注功能。使用同一底栏和标识的其他模式也受影响。网络权限和存储权限均未申请。

设置和事件通过显式广播传递，接收端验证发送应用及 UID。配置无应答时保留原样。如模块无记录，检查作用域、版本、后台启动限制，并在 LSPosed 日志中查找 CloudTrim。TXT 只导出本模块的本地记录。未在 Android 17 实机验证注入、跨进程通信、视觉效果和导出。

## 构建
使用 PowerShell 7、JDK 21、Android SDK platforms/android-37.0 和 build-tools/37.0.0。设置 ANDROID_HOME、XPOSED_API_JAR（传统 Xposed API 82 jar 路径）及 CLOUDTRIM_PASS（自有密钥密码），在项目目录执行 ./build.ps1。签名密钥在 build/local.p12，妥善保管。发布包的密钥未包含在源码中，使用其他签名需先卸载原模块。请在干净目录构建。

## 规则测试
执行 javac -encoding UTF-8 -d tests src/Rule.java src/Guard.java test/RuleTest.java test/GuardTest.java 后运行 java -cp tests dev.haven.cloudtrim.RuleTest。20 项用例测试按钮选择规则。另运行 java -cp tests dev.haven.cloudtrim.GuardTest 模拟持续显示、反复恢复、重建、重排和移除。以上均为 JVM 测试，未经真机验证。


