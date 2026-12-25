import { describe, it, expect, beforeEach } from 'vitest'
import { updateSeoMeta, setJsonLd, clearJsonLd } from '../utils/seo'

describe('seo utils', () => {
  beforeEach(() => {
    document.head.innerHTML = ''
  })

  it('injects twitter cards and cleans json-ld on non-article pages', () => {
    updateSeoMeta({ title: '文章标题', description: '摘要', image: '/a.png', url: 'https://x.com/p', type: 'article' })
    setJsonLd({ '@type': 'BlogPosting', headline: '文章标题' })
    expect(document.querySelector('meta[name="twitter:card"]').getAttribute('content')).toBe('summary_large_image')
    expect(document.getElementById('blog-json-ld').textContent).toContain('BlogPosting')

    updateSeoMeta({ title: '首页', type: 'website' })
    expect(document.getElementById('blog-json-ld')).toBeNull()
    expect(document.querySelector('meta[name="twitter:card"]').getAttribute('content')).toBe('summary')
  })

  it('replaces json-ld instead of duplicating it', () => {
    setJsonLd({ '@type': 'BlogPosting', headline: '旧' })
    setJsonLd({ '@type': 'BlogPosting', headline: '新' })
    expect(document.querySelectorAll('#blog-json-ld').length).toBe(1)
    expect(document.getElementById('blog-json-ld').textContent).toContain('新')
    clearJsonLd()
    expect(document.getElementById('blog-json-ld')).toBeNull()
  })
})
