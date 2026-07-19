import { readFileSync, readdirSync } from 'node:fs'
import { join } from 'node:path'
import { describe, expect, it } from 'vitest'

const sourceRoot = join(process.cwd(), 'src')
const componentFile = join(sourceRoot, 'shared', 'components', 'FloworaEmptyState.tsx')

function sourceFiles(directory: string): string[] {
  return readdirSync(directory, { withFileTypes: true }).flatMap((entry) => {
    const path = join(directory, entry.name)
    return entry.isDirectory() ? sourceFiles(path) : entry.name.endsWith('.tsx') ? [path] : []
  })
}

describe('Flowora empty-state boundary', () => {
  it('uses the local semantic SVG set for global fallbacks', () => {
    const source = readFileSync(componentFile, 'utf8')
    expect(source).toContain('empty-no-config.svg?url')
    expect(source).toContain('empty-no-data.svg?url')
    expect(source).toContain('empty-no-records.svg?url')
    expect(source).toContain("variant={isCollection ? 'records' : 'data'}")
  })

  it('does not allow business pages to bypass the shared empty-state component', () => {
    const offenders = sourceFiles(sourceRoot)
      .filter((path) => path !== componentFile)
      .filter((path) => /\bEmpty\b/.test(readFileSync(path, 'utf8')))
    expect(offenders).toEqual([])
  })
})
