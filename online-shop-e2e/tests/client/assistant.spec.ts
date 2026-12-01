import { browserTest as test, expect } from '../../src/fixtures.ts'
import { env } from '../../src/env.ts'
import { signIn } from '../../src/ui.ts'

const QUESTION = 'Ce garanție au produsele?'

test('asistentul indisponibil arată un mesaj lizibil', async ({ page, customer, guard }) => {
  test.skip(env.assistant === 'real', 'ASSISTANT=real: întrebarea se pune în testul cu răspuns real')
  guard.allow(/\b503\b/)
  await page.route('**/api/assistant/ask', (route) =>
    route.fulfill({
      status: 503,
      contentType: 'application/problem+json',
      body: JSON.stringify({
        status: 503,
        title: 'Service Unavailable',
        detail: 'The assistant is not configured: ANTHROPIC_API_KEY is missing',
      }),
    }),
  )
  await signIn(page, customer)
  await page.getByRole('link', { name: 'Asistent' }).click()

  await page.getByLabel('Întrebare').fill(QUESTION)
  await page.getByRole('button', { name: 'Întreabă' }).click()

  const alert = page.getByRole('alert')
  await expect(alert).toContainText('The assistant is not configured')
  await expect(alert).not.toContainText(/undefined|\[object|stackTrace|<html/i)
})

test('asistentul real răspunde cu surse (un apel plătit)', async ({ page, customer }) => {
  test.skip(env.assistant !== 'real', 'ASSISTANT=off: apelul plătit se face doar cu ASSISTANT=real')
  await signIn(page, customer)
  await page.getByRole('link', { name: 'Asistent' }).click()
  await page.getByLabel('Întrebare').fill(QUESTION)

  const asked = page.waitForResponse((response) => response.url().includes('/api/assistant/ask'), { timeout: 90_000 })
  await page.getByRole('button', { name: 'Întreabă' }).click()
  const response = await asked

  expect(response.status()).toBe(200)
  const body = (await response.json()) as { answer: string; sources: { title: string }[] }
  expect(body.answer.length).toBeGreaterThan(20)
  expect(body.sources.length).toBeGreaterThan(0)
  const text = await page.locator('main, body').first().innerText()
  expect(text).toContain(body.answer.split('\n')[0]?.slice(0, 30) ?? '')
  for (const source of body.sources) {
    expect(text).toContain(source.title)
  }
})
