/**
 * 操作日志动作描述：把后端记录的 "METHOD /api/..." 转换成可读的中文操作名，
 * 同时保留原始请求行作为次要信息，便于排查时对照接口。
 */
const RULES = [
  [/^POST \/api\/auth\/login$/, '登录后台'],
  [/^PUT \/api\/auth\/profile$/, '更新个人资料'],
  [/^PUT \/api\/auth\/password$/, '修改登录密码'],
  [/^POST \/api\/admin\/articles$/, '新建文章'],
  [/^PUT \/api\/admin\/articles\/\d+$/, '更新文章'],
  [/^DELETE \/api\/admin\/articles\/\d+$/, '文章移入回收站'],
  [/^PUT \/api\/admin\/articles\/\d+\/pin$/, '置顶 / 取消置顶文章'],
  [/^POST \/api\/admin\/articles\/batch$/, '批量操作文章'],
  [/^PUT \/api\/admin\/articles\/recycle-bin\/\d+\/restore$/, '恢复回收站文章'],
  [/^DELETE \/api\/admin\/articles\/recycle-bin\/\d+$/, '彻底删除文章'],
  [/^POST \/api\/admin\/import\/markdown\/batch$/, '批量导入 Markdown'],
  [/^POST \/api\/admin\/import\/markdown$/, '导入 Markdown'],
  [/^POST \/api\/admin\/comments\/\d+\/reply$/, '回复评论'],
  [/^PUT \/api\/admin\/comments\/\d+\/approve$/, '通过评论'],
  [/^PUT \/api\/admin\/comments\/\d+\/reject$/, '拒绝评论'],
  [/^DELETE \/api\/admin\/comments\/\d+$/, '删除评论'],
  [/^POST \/api\/admin\/comments\/batch$/, '批量处理评论'],
  [/^PUT \/api\/admin\/guestbook\/\d+\/reply$/, '回复留言'],
  [/^PUT \/api\/admin\/guestbook\/\d+\/status$/, '审核留言'],
  [/^DELETE \/api\/admin\/guestbook\/\d+$/, '删除留言'],
  [/^POST \/api\/admin\/categories$/, '新建分类'],
  [/^PUT \/api\/admin\/categories\/\d+$/, '更新分类'],
  [/^DELETE \/api\/admin\/categories\/\d+$/, '删除分类'],
  [/^POST \/api\/admin\/tags$/, '新建标签'],
  [/^PUT \/api\/admin\/tags\/\d+$/, '更新标签'],
  [/^DELETE \/api\/admin\/tags\/\d+$/, '删除标签'],
  [/^POST \/api\/admin\/friend-links$/, '新增友链'],
  [/^PUT \/api\/admin\/friend-links\/\d+\/status$/, '审核友链'],
  [/^DELETE \/api\/admin\/friend-links\/\d+$/, '删除友链'],
  [/^PUT \/api\/admin\/site-settings$/, '保存系统设置'],
  [/^POST \/api\/admin\/upload\/image$/, '上传图片'],
  [/^POST \/api\/admin\/upload\/audio$/, '上传音频'],
  [/^POST \/api\/admin\/media\/batch-delete$/, '批量删除素材'],
  [/^DELETE \/api\/admin\/media\/\d+$/, '删除素材']
]

const METHOD_LABELS = { GET: '查询', POST: '提交', PUT: '更新', DELETE: '删除', PATCH: '修改' }

export function describeOperation(action) {
  const raw = String(action || '').trim()
  if (!raw) return { label: '未知操作', raw: '' }
  for (const [pattern, label] of RULES) {
    if (pattern.test(raw)) return { label, raw }
  }
  const match = raw.match(/^(GET|POST|PUT|DELETE|PATCH)\s+(\S+)/)
  if (match) {
    return { label: `${METHOD_LABELS[match[1]]} ${match[2]}`, raw }
  }
  return { label: raw, raw }
}
