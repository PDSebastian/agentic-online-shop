import { useEffect, useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogClose,
  DialogContent,
  DialogDescription,
  DialogTitle,
} from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { errorMessage } from '@/lib/api'
import { useAuth } from '@/features/auth/useAuth'
import { addToCart } from '@/features/cart/api'
import { deleteProduct, getCategories, getProducts } from './api'
import { ProductCard } from './ProductCard'
import type { Category, PageResponse, Product, ProductQuery } from './types'

interface LoadedProducts {
  query: ProductQuery
  reload: number
  page: PageResponse<Product> | null
  error: string | null
}

const sortOptions = [
  { value: 'name,asc', label: 'Nume (A-Z)' },
  { value: 'name,desc', label: 'Nume (Z-A)' },
  { value: 'price,asc', label: 'Preț crescător' },
  { value: 'price,desc', label: 'Preț descrescător' },
  { value: 'createdAt,desc', label: 'Cele mai noi' },
]

export function ProductListPage() {
  const { user, can } = useAuth()
  const navigate = useNavigate()

  const [categories, setCategories] = useState<Category[]>([])
  const [query, setQuery] = useState<ProductQuery>({
    categoryId: '',
    search: '',
    sort: 'name',
    direction: 'asc',
    page: 0,
  })
  const [searchInput, setSearchInput] = useState('')
  const [loaded, setLoaded] = useState<LoadedProducts | null>(null)
  const [reload, setReload] = useState(0)
  const [actionError, setActionError] = useState<string | null>(null)
  const [message, setMessage] = useState<string | null>(null)
  const [toDelete, setToDelete] = useState<Product | null>(null)

  useEffect(() => {
    getCategories()
      .then(setCategories)
      .catch((e) => setActionError(errorMessage(e)))
  }, [])

  useEffect(() => {
    let cancelled = false
    getProducts(query)
      .then((page) => !cancelled && setLoaded({ query, reload, page, error: null }))
      .catch((e) => !cancelled && setLoaded({ query, reload, page: null, error: errorMessage(e) }))
    return () => {
      cancelled = true
    }
  }, [query, reload])

  const loading = loaded === null || loaded.query !== query || loaded.reload !== reload
  const result = loading ? null : loaded.page
  const error = actionError ?? (loading ? null : loaded.error)

  function changeQuery(changes: Partial<ProductQuery>) {
    setActionError(null)
    setQuery({ ...query, page: 0, ...changes })
  }

  function changePage(page: number) {
    setQuery({ ...query, page })
  }

  function handleSearch(event: FormEvent) {
    event.preventDefault()
    changeQuery({ search: searchInput })
  }

  function handleSort(value: string) {
    const [sort, direction] = value.split(',')
    changeQuery({ sort, direction })
  }

  async function handleAddToCart(product: Product) {
    if (!user) {
      navigate('/login', { state: { from: '/' } })
      return
    }
    setMessage(null)
    setActionError(null)
    try {
      await addToCart(product.id, 1)
      setMessage(`„${product.name}” a fost adăugat în coș.`)
    } catch (e) {
      setActionError(errorMessage(e))
    }
  }

  async function handleDelete() {
    if (!toDelete) return
    try {
      await deleteProduct(toDelete.id)
      setToDelete(null)
      setReload(reload + 1)
    } catch (e) {
      setToDelete(null)
      setActionError(errorMessage(e))
    }
  }

  const isAdmin = can('PRODUCT_WRITE')
  const products = result?.content ?? []

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h1 className="text-2xl font-semibold">Catalog</h1>
        {isAdmin && (
          <Button asChild>
            <Link to="/admin/products/new" data-testid="new-product">
              Produs nou
            </Link>
          </Button>
        )}
      </div>

      <div className="flex flex-wrap gap-2">
        <form onSubmit={handleSearch} className="flex flex-1 gap-2 sm:max-w-sm">
          <Input
            aria-label="Caută"
            placeholder="Caută produse..."
            value={searchInput}
            onChange={(e) => setSearchInput(e.target.value)}
            data-testid="search-input"
          />
          <Button type="submit" variant="outline" data-testid="search-submit">
            Caută
          </Button>
        </form>
        <Select
          aria-label="Categorie"
          value={query.categoryId}
          onChange={(e) => changeQuery({ categoryId: e.target.value })}
          data-testid="category-filter"
        >
          <option value="">Toate categoriile</option>
          {categories.map((category) => (
            <option key={category.id} value={category.id}>
              {category.name}
            </option>
          ))}
        </Select>
        <Select
          aria-label="Sortare"
          value={`${query.sort},${query.direction}`}
          onChange={(e) => handleSort(e.target.value)}
          data-testid="sort-select"
        >
          {sortOptions.map((option) => (
            <option key={option.value} value={option.value}>
              {option.label}
            </option>
          ))}
        </Select>
      </div>

      {message && <Alert data-testid="cart-message">{message}</Alert>}
      {error && (
        <Alert variant="destructive" data-testid="products-error">
          {error}
        </Alert>
      )}

      {loading && <p className="text-muted-foreground" data-testid="products-loading">Se încarcă produsele...</p>}

      {!loading && !error && products.length === 0 && (
        <p className="text-muted-foreground" data-testid="products-empty">
          Nu am găsit niciun produs.
        </p>
      )}

      {!loading && products.length > 0 && (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
          {products.map((product) => (
            <ProductCard
              key={product.id}
              product={product}
              isAdmin={isAdmin}
              onAddToCart={handleAddToCart}
              onDelete={setToDelete}
            />
          ))}
        </div>
      )}

      {result && result.totalPages > 1 && (
        <div className="flex items-center justify-center gap-3">
          <Button
            variant="outline"
            size="sm"
            disabled={query.page === 0}
            onClick={() => changePage(query.page - 1)}
            data-testid="prev-page"
          >
            Înapoi
          </Button>
          <span className="text-sm" data-testid="page-info">
            Pagina {result.page + 1} din {result.totalPages}
          </span>
          <Button
            variant="outline"
            size="sm"
            disabled={query.page + 1 >= result.totalPages}
            onClick={() => changePage(query.page + 1)}
            data-testid="next-page"
          >
            Înainte
          </Button>
        </div>
      )}

      <Dialog open={toDelete !== null} onOpenChange={(open) => !open && setToDelete(null)}>
        <DialogContent>
          <DialogTitle className="text-lg font-semibold">Ștergi produsul?</DialogTitle>
          <DialogDescription className="text-sm text-muted-foreground">
            „{toDelete?.name}” va fi șters definitiv.
          </DialogDescription>
          <div className="flex justify-end gap-2">
            <DialogClose asChild>
              <Button variant="outline">Anulează</Button>
            </DialogClose>
            <Button variant="destructive" onClick={handleDelete} data-testid="confirm-delete">
              Șterge
            </Button>
          </div>
        </DialogContent>
      </Dialog>
    </div>
  )
}
