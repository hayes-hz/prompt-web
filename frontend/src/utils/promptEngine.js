/**
 * 提示词本地规则引擎
 * 职责：不依赖任何大模型，纯前端对提示词做多维度体检，并生成结构化专业版。
 *
 * 对外能力：
 *  - analyze(prompt)      多维度诊断（得分 / 问题 / 建议 / 可复制片段）
 *  - buildPro(prompt)     基于原文生成结构化专业版提示词 + 改写说明
 *  - diagnoseText(result) 把诊断结果拼成纯文本，供 AI 深度优化时作为上下文
 *  - scoreLevel(score)    分数档位（文案 + 颜色）
 */

// 8 个评分维度，满分合计 100
export const DIMENSIONS = [
  { key: 'role', name: '角色设定', max: 10, tip: '告诉模型"你是谁"，专业视角能显著提升回答质量' },
  { key: 'task', name: '任务明确', max: 15, tip: '用动词讲清要做什么，一次只安排一件事' },
  { key: 'context', name: '背景上下文', max: 15, tip: '交代场景、受众与目的，模型才知道深浅' },
  { key: 'input', name: '输入说明', max: 10, tip: '需要处理的素材和变量用 {{占位符}} 标出，便于复用' },
  { key: 'format', name: '输出格式', max: 15, tip: '指定结构（Markdown / JSON / 表格）与字数，结果可直接使用' },
  { key: 'constraint', name: '约束条件', max: 15, tip: '写清边界：长度、语气、禁忌，以及信息不足时怎么办' },
  { key: 'example', name: '示例引导', max: 10, tip: '给 1-2 个输入输出示例，模型会照葫芦画瓢' },
  { key: 'reasoning', name: '思考步骤', max: 10, tip: '复杂任务要求先分析再作答，能明显减少出错' }
]

// 每个维度缺失时提供的可复制片段
export const SNIPPETS = {
  role: '你是一位 {{领域}} 资深专家，拥有 {{N}} 年一线经验，擅长 {{核心技能}}。回答时保持专业、严谨，必要时主动指出风险。',
  task: '【任务】请完成：{{用一句话说清最终要做成什么}}。只做这一件事，不要扩展到其他任务。',
  context: '【背景】这份内容将用于 {{使用场景}}，阅读者是 {{目标受众}}，我希望达到的效果是 {{期望效果}}。',
  input: '【输入】\n{{在此粘贴需要处理的素材；有多段时请编号，例如：\n[1] xxx\n[2] xxx}}',
  format: '【输出要求】\n- 使用 Markdown 输出，包含小标题与要点列表\n- 代码放入代码块并标注语言\n- 总长度控制在 {{500}} 字以内\n- 结构：结论 → 理由 → 可执行建议',
  constraint: '【约束】\n- 不要 {{编造原文中没有的内容}}\n- 语气 {{简洁、面向初学者}}\n- 如果信息不足以判断，请先列出你需要补充的信息，不要猜测',
  example: '【示例】\n输入：{{示例输入}}\n输出：{{示例输出}}',
  reasoning: '【思考方式】请先分步骤分析，再给出结论：\n1) 理解需求与约束 2) 拆解为子问题 3) 逐步推导 4) 自检答案是否满足全部要求'
}

const clamp = (v, min, max) => Math.max(min, Math.min(max, v))

/* ---------------- 单维度打分 ---------------- */

function scoreRole(p) {
  if (/(你是|作为)\s*一?[位名个]?/.test(p) || /假设你是/.test(p) || /扮演/.test(p)) {
    const m = p.match(/(?:你是|作为|扮演)\s*一?[位名个]?([^，。；,.\n]{2,24})/)
    const specific = m && /专家|工程师|架构师|开发者|程序员|老师|教授|研究员|学者|分析师|设计师|作家|编辑|翻译|顾问|教练|医生|律师|产品经理|测试|运维|运维工程师|面试官/.test(m[1])
    return specific ? 10 : 7
  }
  if (/role\s*[:：]/i.test(p)) return 6
  return 0
}

function scoreTask(p) {
  const verbs = /写|生成|总结|翻译|解释|分析|改写|润色|优化|设计|实现|编写|创建|列出|整理|对比|评估|审查|修复|重构|提取|分类|规划|制作|给出|推荐|检查|测试|搭建|部署/
  let s = 0
  if (verbs.test(p)) s = 9
  if (p.trim().length >= 25 && verbs.test(p)) s = 12
  if (/输出|生成一份|写一份|给出.{0,6}方案|返回|产出|交付|目标是|最终要/.test(p)) s = Math.max(s, 13)
  if (/帮我看看|帮我弄|随便|一点点|之类的|什么的|看看能|搞一下|弄个/.test(p)) s -= 4
  if (p.trim().length < 12) s = Math.min(s, 5)
  return clamp(s, 0, 15)
}

function scoreContext(p) {
  let s = 0
  if (/背景|场景|上下文|现状|正在做/.test(p)) s += 6
  if (/受众|读者|用户是|面向|给学生|给同事|给领导|给客户|给面试官/.test(p)) s += 5
  if (/目的|是为了|用于|想要|希望|目标/.test(p)) s += 4
  if (p.length >= 120) s += 2
  return clamp(s, 0, 15)
}

function scoreInput(p) {
  if (/\{\{[^}]+\}\}/.test(p)) return 10
  let s = 0
  if (/以下|如下|输入|素材|原文|待处理|数据[:：]|代码[:：]|内容[:：]|文本[:：]|材料/.test(p)) s += 6
  if (/[「『“"][^」』”"]{8,}[」』”"]/.test(p)) s += 3
  if (/```/.test(p)) s += 3
  return clamp(s, 0, 10)
}

function scoreFormat(p) {
  let s = 0
  if (/格式|输出结构|结构如下|按.{0,8}(结构|格式)|排版/.test(p)) s += 6
  if (/Markdown|markdown|JSON|json|表格|列表|分点|编号|要点|代码块|YAML|yaml|CSV|csv|标题|字段/.test(p)) s += 5
  if (/\d+\s*字/.test(p)) s += 4
  if (/小节|步骤|示例格式|模板|层级/.test(p)) s += 3
  return clamp(s, 0, 15)
}

function scoreConstraint(p) {
  let s = 0
  if (/不要|禁止|避免|不得|严禁/.test(p)) s += 5
  if (/不超过|至少|最多|限制在|控制在|字数/.test(p)) s += 4
  if (/语气|风格|口吻|正式|口语|幽默|严谨|通俗|简洁|专业|亲切/.test(p)) s += 4
  if (/如果.{0,12}(无法|不清楚|不确定|不足|缺失)|信息不足|不确定时|若有必要/.test(p)) s += 4
  return clamp(s, 0, 15)
}

function scoreExample(p) {
  let s = 0
  if (/例如|举例|示例|比如|样例|参考以下|像这样|示范/.test(p)) s += 6
  if (/(输入|示例|样例|例如)\s*[:：]/.test(p) || /```/.test(p)) s += 4
  return clamp(s, 0, 10)
}

function scoreReasoning(p) {
  let s = 0
  if (/一步步|逐步|分步|分步骤|拆解|先.{0,30}再.{0,30}最后/.test(p)) s += 6
  if (/思考|推理|分析后|思维链|step by step/i.test(p)) s += 4
  if (/验证|检查|复核|自检|回顾/.test(p)) s += 3
  return clamp(s, 0, 10)
}

const SCORERS = {
  role: scoreRole,
  task: scoreTask,
  context: scoreContext,
  input: scoreInput,
  format: scoreFormat,
  constraint: scoreConstraint,
  example: scoreExample,
  reasoning: scoreReasoning
}

// 每个维度未达标时的建议文案
const ADVICE = {
  role: '缺少角色设定，模型只能用"通用口吻"回答。加一句身份描述，专业度会立刻提升。',
  task: '任务不够聚焦，模型容易答偏或写得太泛。用动词明确"要做什么、做成什么样"。',
  context: '没有交代背景与受众，回答深浅只能靠猜。补上使用场景、读者对象和期望效果。',
  input: '没有说明输入素材与变量，提示词无法复用。把需要处理的内容或 {{占位符}} 写清楚。',
  format: '没有约定输出格式，结果往往需要二次整理。指定结构、字段与字数。',
  constraint: '缺少约束与兜底，模型可能编造或跑题。写清长度、语气、禁忌，以及信息不足时怎么办。',
  example: '没有给出示例，模型的发挥随机性大。补 1-2 个"输入 → 输出"样例最有效。',
  reasoning: '复杂任务没有要求分步思考，容易一步跳错。加一句"先分析再作答"即可。'
}

/* ---------------- 对外 API ---------------- */

/**
 * 诊断提示词
 * @returns {{ score:number, level:object, items:Array, suggestions:Array, summary:string, length:number }}
 */
export function analyze(prompt) {
  const p = (prompt || '').trim()
  const items = DIMENSIONS.map((d) => {
    const score = p ? SCORERS[d.key](p) : 0
    return {
      ...d,
      score,
      ratio: score / d.max,
      ok: score >= d.max * 0.7
    }
  })
  const score = items.reduce((sum, it) => sum + it.score, 0)
  const suggestions = items
    .filter((it) => !it.ok)
    .sort((a, b) => a.ratio - b.ratio)
    .map((it) => ({
      key: it.key,
      title: `${it.name} ${it.score}/${it.max}`,
      desc: ADVICE[it.key],
      snippet: SNIPPETS[it.key]
    }))

  let summary = ''
  if (!p) summary = '输入一条提示词，开始体检。'
  else if (p.length < 15) summary = '提示词过短，模型只能靠猜，建议先补齐"角色 + 任务 + 输出要求"。'
  else if (score < 55) summary = '基础要素缺得较多，按下方建议逐条补齐，分数会有明显提升。'
  else if (score < 75) summary = '已经能跑出结果，补上格式与约束，稳定性会更好。'
  else summary = '结构相当完整，可以再压缩冗余表述，或补示例来锁定风格。'

  return { score, level: scoreLevel(score), items, suggestions, summary, length: p.length }
}

/** 分数档位 */
export function scoreLevel(score) {
  if (score >= 85) return { label: '优秀', color: '#34d399' }
  if (score >= 75) return { label: '良好', color: '#22d3ee' }
  if (score >= 60) return { label: '及格', color: '#fbbf24' }
  return { label: '待提升', color: '#fb7185' }
}

/**
 * 生成结构化专业版提示词
 * @returns {{ text:string, notes:string[] }}
 */
export function buildPro(prompt) {
  const raw = (prompt || '').trim()
  const notes = []
  const analysis = analyze(raw)
  const has = (key) => analysis.items.find((i) => i.key === key)?.ok

  // 1) 尝试从原文中抽出角色句，避免与任务段重复
  let role = ''
  let rest = raw
  const roleMatch = raw.match(/(?:你是一位|你是一名|你是|作为一位|作为一名|作为|扮演)[^。！？\n]{2,40}[。！？]?/)
  if (roleMatch) {
    role = roleMatch[0].trim().replace(/[。！？]$/, '') + '。'
    rest = raw.replace(roleMatch[0], '').trim()
    if (rest.length < 8) rest = raw
  }

  const blocks = []
  // 角色
  if (role) {
    blocks.push(`# 角色\n${role}`)
    notes.push('沿用你已有的角色设定，并把它独立成段')
  } else {
    blocks.push(`# 角色\n${SNIPPETS.role}`)
    notes.push('补充了角色设定，让模型以专家视角作答')
  }
  // 背景
  blocks.push(`# 背景\n${has('context') ? '（沿用原提示词中的背景描述，可在此处进一步细化）' : SNIPPETS.context.replace('【背景】', '')}`)
  if (!has('context')) notes.push('补充了背景与受众说明，回答深浅更贴合场景')
  // 任务
  blocks.push(`# 任务\n${rest || SNIPPETS.task}`)
  notes.push('把核心诉求独立为「任务」段，避免与其他要求混在一起')
  // 输入
  if (has('input')) {
    blocks.push('# 输入\n（沿用原提示词中的输入说明）')
  } else {
    blocks.push(`# 输入\n${SNIPPETS.input.replace('【输入】\n', '')}`)
    notes.push('增加了输入素材占位符，替换内容即可复用')
  }
  // 输出要求
  blocks.push(`# 输出要求\n${has('format') ? '（沿用原提示词中的格式要求，可补充字数与结构）' : SNIPPETS.format.replace('【输出要求】\n', '')}`)
  if (!has('format')) notes.push('明确了输出结构、字数与排版，结果可直接使用')
  // 约束
  blocks.push(`# 约束\n${has('constraint') ? '（沿用原提示词中的约束条件）' : SNIPPETS.constraint.replace('【约束】\n', '')}`)
  if (!has('constraint')) notes.push('补充了约束与"信息不足先追问"的兜底策略')
  // 示例
  if (has('example')) {
    blocks.push('# 示例\n（沿用原提示词中的示例，建议至少给 1 组"输入 → 输出"）')
  } else {
    blocks.push(`# 示例\n${SNIPPETS.example.replace('【示例】\n', '')}`)
    notes.push('预留了示例区块，填入 1 组样例可显著稳定输出风格')
  }
  // 推理（仅当任务偏复杂或原文已涉及）
  if (has('reasoning') || rest.length > 80) {
    blocks.push(`# 思考方式\n${SNIPPETS.reasoning.replace('【思考方式】', '').trim()}`)
    if (!has('reasoning')) notes.push('任务偏复杂，追加了"先分析再作答"的要求')
  }

  return { text: blocks.join('\n\n'), notes }
}

/** 把诊断结果拼成纯文本，供 AI 深度优化作为上下文传入 */
export function diagnoseText(result) {
  const lines = [`综合得分：${result.score}/100（${result.level.label}）`]
  result.items.forEach((it) => {
    lines.push(`- ${it.name} ${it.score}/${it.max}${it.ok ? '' : '（偏弱）'}`)
  })
  if (result.suggestions.length) {
    lines.push('优先改进：')
    result.suggestions.slice(0, 4).forEach((s) => lines.push(`- ${s.title}：${s.desc}`))
  }
  return lines.join('\n')
}

/** 将建议片段追加到提示词末尾（一键应用） */
export function applySnippet(prompt, snippet) {
  const p = (prompt || '').trim()
  return p ? `${p}\n\n${snippet}` : snippet
}