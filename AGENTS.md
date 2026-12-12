# AGENTS.md

## 验证

改完代码运行 `.\tools\verify.ps1`。它执行编译、全部 JVM 单测和机械约定校验（注释白名单、字符串中英对齐与占位符、Compose 状态收集、颜色字面量、分层依赖、版本历史、对比度/字号/间距不变量）。`-Assemble` 才产出 APK；`-Connected` 才跑需要真机的 UI 测试（会卸载 App，只能指向专用测试机）。

## 版本号

只在用户明确要求发布时运行 `.\tools\release.ps1 -Version X.Y.Z -Commit`；脚本校验 SemVer、递增 versionCode、按约定生成 release 提交。
语义判断：MAJOR = 不兼容或需要重置数据；MINOR = 用户可感知的新功能或行为变化；PATCH = 修复、性能、文案、重构、依赖升级。

## 注释

默认零注释。唯一例外登记在 `tools/conventions/comment-allowlist.txt`；`verify.ps1` 会拦住任何未登记注释。

## 提交

`type(scope): 中文摘要`，type ∈ feat/fix/refactor/test/chore/docs；commit-msg hook 会校验。
