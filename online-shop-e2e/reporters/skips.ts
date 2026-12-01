import type { FullResult, Reporter, TestCase, TestResult } from '@playwright/test/reporter'

export default class SkipsReporter implements Reporter {
  private readonly reasons = new Map<string, string[]>()

  onTestEnd(test: TestCase, result: TestResult): void {
    if (result.status !== 'skipped') {
      return
    }
    const reason =
      test.annotations.find((annotation) => annotation.type === 'skip')?.description ?? 'skipped without a reason'
    const titles = this.reasons.get(reason) ?? []
    titles.push(`${test.parent.project()?.name ?? ''} ${test.titlePath().slice(2).join(' > ')}`.trim())
    this.reasons.set(reason, titles)
  }

  onEnd(_result: FullResult): void {
    for (const [reason, titles] of this.reasons) {
      console.log(`\nskipped (${titles.length}): ${reason}`)
      for (const title of titles) {
        console.log(`  - ${title}`)
      }
    }
  }
}
