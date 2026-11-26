import { Link } from 'react-router-dom'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardFooter, CardHeader, CardTitle } from '@/components/ui/card'
import { formatPrice } from '@/lib/format'
import type { Product } from './types'

interface ProductCardProps {
  product: Product
  isAdmin: boolean
  onAddToCart: (product: Product) => void
  onDelete: (product: Product) => void
}

export function ProductCard({ product, isAdmin, onAddToCart, onDelete }: ProductCardProps) {
  return (
    <Card className="flex flex-col" data-testid="product-card">
      <CardHeader>
        <Badge className="w-fit">{product.category.name}</Badge>
        <CardTitle>{product.name}</CardTitle>
      </CardHeader>
      <CardContent className="flex-1">
        <p className="text-sm text-muted-foreground">{product.description}</p>
        <p className="mt-3 text-lg font-semibold">{formatPrice(product.price)}</p>
        <p className="text-sm text-muted-foreground">
          {product.stock > 0 ? `În stoc: ${product.stock}` : 'Stoc epuizat'}
        </p>
      </CardContent>
      <CardFooter className="flex-wrap">
        <Button
          size="sm"
          disabled={product.stock === 0}
          onClick={() => onAddToCart(product)}
          data-testid={`add-to-cart-${product.id}`}
        >
          Adaugă în coș
        </Button>
        {isAdmin && (
          <>
            <Button variant="outline" size="sm" asChild>
              <Link to={`/admin/products/${product.id}/edit`} data-testid={`edit-${product.id}`}>
                Editează
              </Link>
            </Button>
            <Button
              variant="destructive"
              size="sm"
              onClick={() => onDelete(product)}
              data-testid={`delete-${product.id}`}
            >
              Șterge
            </Button>
          </>
        )}
      </CardFooter>
    </Card>
  )
}
