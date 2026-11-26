import { useEffect, useState, type FormEvent } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select } from '@/components/ui/select'
import { errorMessage, isApiError } from '@/lib/api'
import { createProduct, getCategories, getProduct, updateProduct } from './api'
import type { Category } from './types'

export function ProductFormPage() {
  const { id } = useParams()
  const navigate = useNavigate()

  const [categories, setCategories] = useState<Category[]>([])
  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [price, setPrice] = useState('')
  const [stock, setStock] = useState('')
  const [categoryId, setCategoryId] = useState('')
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})

  useEffect(() => {
    async function load() {
      try {
        setCategories(await getCategories())
        if (id) {
          const product = await getProduct(id)
          setName(product.name)
          setDescription(product.description)
          setPrice(String(product.price))
          setStock(String(product.stock))
          setCategoryId(String(product.category.id))
        }
      } catch (e) {
        setError(errorMessage(e))
      } finally {
        setLoading(false)
      }
    }
    load()
  }, [id])

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setSubmitting(true)
    setError(null)
    setFieldErrors({})
    const body = {
      name,
      description,
      price: Number(price),
      stock: Number(stock),
      categoryId: Number(categoryId),
    }
    try {
      if (id) {
        await updateProduct(id, body)
      } else {
        await createProduct(body)
      }
      navigate('/')
    } catch (e) {
      if (isApiError(e) && e.status === 400) {
        setFieldErrors(e.errors)
      } else {
        setError(errorMessage(e))
      }
    } finally {
      setSubmitting(false)
    }
  }

  if (loading) {
    return <p className="text-muted-foreground">Se încarcă...</p>
  }

  return (
    <Card className="mx-auto max-w-xl">
      <CardHeader>
        <CardTitle className="text-xl">{id ? 'Editează produsul' : 'Produs nou'}</CardTitle>
      </CardHeader>
      <CardContent>
        <form onSubmit={handleSubmit} className="flex flex-col gap-4" noValidate>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="name">Nume</Label>
            <Input id="name" value={name} onChange={(e) => setName(e.target.value)} data-testid="field-name" />
            {fieldErrors.name && (
              <p className="text-sm text-destructive" data-testid="error-name">{fieldErrors.name}</p>
            )}
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="description">Descriere</Label>
            <Input
              id="description"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              data-testid="field-description"
            />
            {fieldErrors.description && (
              <p className="text-sm text-destructive" data-testid="error-description">
                {fieldErrors.description}
              </p>
            )}
          </div>
          <div className="grid grid-cols-2 gap-4">
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="price">Preț (lei)</Label>
              <Input
                id="price"
                type="number"
                step="0.01"
                value={price}
                onChange={(e) => setPrice(e.target.value)}
                data-testid="field-price"
              />
              {fieldErrors.price && (
                <p className="text-sm text-destructive" data-testid="error-price">{fieldErrors.price}</p>
              )}
            </div>
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="stock">Stoc</Label>
              <Input
                id="stock"
                type="number"
                value={stock}
                onChange={(e) => setStock(e.target.value)}
                data-testid="field-stock"
              />
              {fieldErrors.stock && (
                <p className="text-sm text-destructive" data-testid="error-stock">{fieldErrors.stock}</p>
              )}
            </div>
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="categoryId">Categorie</Label>
            <Select
              id="categoryId"
              value={categoryId}
              onChange={(e) => setCategoryId(e.target.value)}
              data-testid="field-categoryId"
            >
              <option value="">Alege categoria</option>
              {categories.map((category) => (
                <option key={category.id} value={category.id}>
                  {category.name}
                </option>
              ))}
            </Select>
            {fieldErrors.categoryId && (
              <p className="text-sm text-destructive" data-testid="error-categoryId">
                {fieldErrors.categoryId}
              </p>
            )}
          </div>
          {error && <Alert variant="destructive" data-testid="form-error">{error}</Alert>}
          <div className="flex gap-2">
            <Button type="submit" disabled={submitting} data-testid="product-submit">
              {submitting ? 'Se salvează...' : 'Salvează'}
            </Button>
            <Button type="button" variant="outline" onClick={() => navigate('/')}>
              Anulează
            </Button>
          </div>
        </form>
      </CardContent>
    </Card>
  )
}
