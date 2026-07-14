# Flowora HR Git 提交规范

> 本规范适用于 Flowora HR 仓库的所有人工提交和 AI Agent 提交。目标是让提交历史可读、可检索、可回溯，并为后续自动生成 Change Log 提供稳定输入。

## 1. 基本原则

- 每个提交只完成一个清晰目的，保证可以独立理解、审查和回退。
- 提交说明必须描述“本次提交做了什么”，不得使用 `update`、`修改一下`、`临时提交`、`WIP` 等无有效语义的描述。
- 提交前检查暂存区，只提交与当前目的有关的文件；不要混入本地配置、构建产物、密钥或无关格式化。
- 中文或英文均可，但同一条提交说明中保持语言和术语一致。
- 禁止使用 `git commit --no-verify` 绕过提交校验。校验失败时应修正提交说明或代码，而不是关闭 Hook。
- AI Agent 未经用户明确授权不得自行创建提交；获得授权后也必须遵守本规范。

## 2. Commit message 格式

普通提交使用：

```text
<type>(<scope>): <subject>
```

`scope` 可省略：

```text
<type>: <subject>
```

要求：

- `type` 必填，使用小写英文。
- `scope` 选填，使用小写英文，表示主要影响模块或工程范围。
- 冒号使用英文半角 `:`，冒号后必须有一个空格。
- `subject` 必填，简洁描述实际变更，不以句号结尾，建议不超过 72 个字符。
- 一般提交只写一行标题；当变更原因、兼容影响或迁移方式无法由标题说明时，可增加正文和 footer。

完整形式为：

```text
<type>(<scope>): <subject>

[body]

[footer]
```

## 3. Type 类型

| Type | 使用场景 | 示例 |
| --- | --- | --- |
| `feat` | 新增用户可见能力或业务功能 | `feat(employee): 新增员工档案分页查询` |
| `fix` | 修复缺陷或错误行为 | `fix(auth): 修复刷新令牌失效判断` |
| `docs` | 仅修改文档或注释 | `docs(repo): 添加 Git 提交规范` |
| `style` | 仅调整代码格式，不改变运行行为 | `style(backend): 统一 Java 导入顺序` |
| `refactor` | 不新增功能、不修复缺陷的代码重构 | `refactor(backend): 按业务模块重组后端目录` |
| `perf` | 性能优化 | `perf(report): 优化月度报表聚合查询` |
| `test` | 新增或调整测试 | `test(attendance): 补充重复打卡并发测试` |
| `chore` | 日常维护、辅助工具或非产品代码变更 | `chore(repo): 更新忽略文件规则` |
| `revert` | 回退已有提交 | `revert: 回退员工导入批处理改动` |
| `build` | 构建、打包、依赖或构建配置变更 | `build(frontend): 更新 Vite 构建配置` |

注意：

- 页面样式、布局或交互发生实际变化时使用 `feat` 或 `fix`，不能因为修改的是 CSS 就一律使用 `style`。
- 依赖升级影响构建或产物时使用 `build`；仅维护仓库辅助配置时使用 `chore`。
- 同时包含功能与测试时，通常按主要目的使用 `feat` 或 `fix`，不必额外创建一个 `test` 提交；独立补充测试时才使用 `test`。

## 4. Scope 范围

`scope` 不强制填写，但建议在模块明确时填写。优先使用以下范围：

| 类别 | 推荐 Scope |
| --- | --- |
| 工程范围 | `repo`、`backend`、`frontend`、`api`、`database`、`deploy`、`docs`、`deps` |
| 后端业务模块 | `auth`、`permission`、`organization`、`employee`、`transfer`、`approval`、`attendance`、`salary` |
| 横向与聚合模块 | `profile`、`notification`、`file`、`report`、`ai`、`system` |

选择规则：

- 使用最能代表提交主要目的的一个 scope，不使用 `frontend,backend` 等多 scope 拼接。
- 同时调整前后端接口契约时使用 `api`；全仓库结构或协作规则变更使用 `repo`。
- 数据库迁移属于某一明确业务模块时优先使用业务模块，例如 `feat(employee)`；独立数据库基础设施变更使用 `database`。
- 新增 scope 前应确认现有范围无法准确表达，避免同义词并存。

## 5. Subject 编写规则

Subject 应直接说明动作和对象：

```text
feat(organization): 增加部门合并预检接口
fix(salary): 修复重复审批导致批次状态覆盖
docs(backend): 补充模块间事件协作规则
build(deps): 升级 Spring Boot 至 3.5.16
```

以下写法不合格：

```text
修改代码
feat: update
fix(auth): bug fix
docs : 更新文档
feat(employee): 新功能。
```

不合格原因依次为：缺少 type、描述无具体语义、没有说明修复对象、冒号位置错误、结尾使用句号。

## 6. 正文、关联事项与破坏性变更

简单提交不要求正文。出现以下情况时应增加正文：

- 代码行为与标题无法完整说明；
- 需要解释为什么这样修改；
- 存在数据库迁移、部署步骤、兼容策略或已知限制；
- 修改了模块间契约或安全边界。

正文说明背景、关键取舍和影响，不重复粘贴标题或堆砌文件列表。关联任务可放在 footer：

```text
fix(auth): 修复权限变更后旧会话仍然有效

权限事件消费成功后递增 tokenVersion，并清理刷新令牌与权限缓存。

Refs: HRMS-128
```

不兼容变更必须显式标记，并在提交前完成团队确认：

```text
feat(api)!: 统一分页响应字段

BREAKING CHANGE: 列表响应由 items 调整为 records，前端必须同步升级。
```

不得把普通重构或内部实现调整标记为破坏性变更。

## 7. Revert 与 Merge

使用 `git revert` 回退提交，保留原提交信息，并在必要时补充原因：

```text
revert: 回退员工导入批处理改动

Refs: 1a2b3c4
```

标准 Git merge commit 可以保留，不要求手工改写为 Conventional Commit。功能分支合并前应整理无意义的 `WIP`、`fix typo` 和反复试错提交，避免 Change Log 出现大量重复条目。

## 8. 提交拆分与协作

- 功能代码、无关格式化和依赖升级应拆分提交。
- 数据库迁移与依赖该迁移的代码必须保持在同一可用提交中，或按可部署顺序拆分。
- 前后端同时修改同一接口时，可以放在一个 `feat(api)` 或 `fix(api)` 提交中；互不依赖的前后端工作应分别提交。
- 不提交 `backend/.env`、真实云端配置、`target/`、`node_modules/`、`dist/`、日志、密钥或证书。
- 提交前至少执行受影响模块规定的测试和构建命令，并确认 `git diff --cached` 只包含预期改动。

## 9. 提交前检查清单

```text
[ ] 一个提交只有一个主要目的
[ ] type 和 scope 选择准确
[ ] 冒号后有一个空格
[ ] subject 具体、简短且无句号
[ ] 暂存区没有无关文件、密钥和构建产物
[ ] 必要的测试、构建和迁移校验已通过
[ ] 不兼容变更已标记并完成协作确认
```

## 10. 自动化校验方案（后续启用）

当前仓库尚未安装 commitlint、Husky、Commitizen 或 Conventional Changelog。本节记录后续实施边界，不代表这些命令当前已经可用。

提交校验应配置在仓库根目录，使前端、后端和文档提交遵守同一规则。建议采用：

- commitlint + `@commitlint/config-conventional` 校验格式，并将允许的 type 固定为本规范列出的十种；关闭 `subject-case`，允许中英文 subject。
- Husky 9 的 `.husky/commit-msg` Hook 执行 `npx commitlint --edit "$1"`。不要使用旧版 `package.json.husky.hooks` 或已经废弃的 `HUSKY_GIT_PARAMS`。
- Commitizen 仅作为可选的交互式输入助手；它不能代替 commitlint 的强制校验，也不要求开发者全局安装后才能提交。
- Conventional Changelog 在发布时从规范提交生成 `CHANGELOG.md`；发布前允许人工补充说明，但不得修改历史提交来伪造发布内容。

启用自动化时，应在独立任务中统一新增根目录 Node 工具配置、锁文件、commitlint 配置和 Husky Hook，并在 Windows 与 Unix Shell 上验证。禁止只在 `frontend/` 安装 Hook 工具，否则后端或文档提交可能绕过仓库级校验。

## 11. Agent 提交要求

Agent 在获得提交授权后必须：

1. 读取本规范并检查当前暂存区；
2. 根据实际改动选择 type 和 scope，不照抄任务标题；
3. 提交前验证 message；若 Hook 拒绝，按错误规则修正；
4. 不使用 `--no-verify`，不擅自 amend、rebase、force push 或修改用户提交；
5. 提交后向用户报告 commit hash、message 和验证结果。
