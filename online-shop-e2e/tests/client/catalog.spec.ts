import { browserTest as test, expect } from '../../src/fixtures.ts'
import type { Product } from '../../src/types.ts'
import { cardTitles, search, signedInMarker, waitForCatalog } from '../../src/ui.ts'

const PAGE_SIZE = 12
const COUNT = 14

test.describe.configure({ mode: 'serial' })

let seeded: Product[] = []
let firstCategory = ''
let secondCategory = ''

function top(products: Product[], size = PAGE_SIZE): string[] {
  return products.slice(0, size).map((product) => product.name)
}

test.beforeAll(async ({ products, categories }) => {
  const [first, second] = categories
  if (!first || !second) {
    throw new Error('the catalog needs at least two categories')
  }
  firstCategory = first.name
  secondCategory = second.name
  seeded = []
  for (let i = 1; i <= COUNT; i++) {
    seeded.push(
      await products.create(`p${String(i).padStart(2, '0')}`, {
        price: 10 + ((i * 5) % 14),
        categoryId: i % 2 === 1 ? first.id : second.id,
      }),
    )
  }
})

test('vizitatorul vede catalogul și butoanele de cont', async ({ page }) => {
  await page.goto('/')

  await waitForCatalog(page)
  await expect(page.locator('article').first()).toBeVisible()
  await expect(page.getByRole('button', { name: 'Autentificare' })).toBeVisible()
  await expect(page.getByRole('button', { name: 'Creează cont' })).toBeVisible()
  await expect(signedInMarker(page)).toHaveCount(0)
})

test('căutarea ignoră majusculele și aduce 12 + 2 produse pe două pagini', async ({ page, products }) => {
  await page.goto('/')

  await search(page, products.prefix.toUpperCase())

  await expect(page.locator('article')).toHaveCount(PAGE_SIZE)
  await expect(page.getByText('Pagina 1 din 2')).toBeVisible()
})

test('paginarea merge înainte și înapoi', async ({ page, products }) => {
  await page.goto('/')
  await search(page, products.prefix)
  await expect(page.getByText('Pagina 1 din 2')).toBeVisible()

  await page.getByRole('button', { name: 'Înainte' }).click()

  await expect(page.getByText('Pagina 2 din 2')).toBeVisible()
  await expect(page.locator('article')).toHaveCount(COUNT - PAGE_SIZE)
  await expect(page.getByRole('button', { name: 'Înainte' })).toBeDisabled()
  await page.getByRole('button', { name: 'Înapoi' }).click()
  await expect(page.getByText('Pagina 1 din 2')).toBeVisible()
  await expect(page.locator('article')).toHaveCount(PAGE_SIZE)
})

test('sortarea după preț și după nume', async ({ page, products }) => {
  await page.goto('/')
  await search(page, products.prefix)
  await expect(page.getByText('Pagina 1 din 2')).toBeVisible()

  await page.getByLabel('Sortare').selectOption({ label: 'Preț descrescător' })
  const byPriceDesc = [...seeded].sort((a, b) => b.price - a.price)
  await expect.poll(() => cardTitles(page)).toEqual(top(byPriceDesc))

  await page.getByLabel('Sortare').selectOption({ label: 'Preț crescător' })
  const byPriceAsc = [...seeded].sort((a, b) => a.price - b.price)
  await expect.poll(() => cardTitles(page)).toEqual(top(byPriceAsc))

  await page.getByLabel('Sortare').selectOption({ label: 'Nume (Z-A)' })
  const byNameDesc = [...seeded].sort((a, b) => b.name.localeCompare(a.name))
  await expect.poll(() => cardTitles(page)).toEqual(top(byNameDesc))

  await page.getByLabel('Sortare').selectOption({ label: 'Nume (A-Z)' })
  const byNameAsc = [...seeded].sort((a, b) => a.name.localeCompare(b.name))
  await expect.poll(() => cardTitles(page)).toEqual(top(byNameAsc))
})

test('filtrul de categorie păstrează doar produsele categoriei', async ({ page, products }) => {
  await page.goto('/')
  await search(page, products.prefix)
  await expect(page.getByText('Pagina 1 din 2')).toBeVisible()

  await page.getByLabel('Categorie').selectOption({ label: secondCategory })

  await expect(page.locator('article')).toHaveCount(COUNT / 2)
  for (const article of await page.locator('article').all()) {
    await expect(article).toContainText(secondCategory)
  }
  await page.getByLabel('Categorie').selectOption({ label: firstCategory })
  await expect(page.locator('article')).toHaveCount(COUNT / 2)
  await expect(page.locator('article').first()).toContainText(firstCategory)
})

test('căutarea fără rezultate arată mesajul de gol', async ({ page, products }) => {
  await page.goto('/')

  await search(page, `${products.prefix}nu-exista`)

  await expect(page.getByText('Nu am găsit niciun produs.')).toBeVisible()
  await expect(page.locator('article')).toHaveCount(0)
})
