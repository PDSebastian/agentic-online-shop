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
    <Card as="article" className="flex flex-col" aria-label={product.name}>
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
        >
          Adaugă în coș
        </Button>
        {isAdmin && (
          <>
            <Button variant="outline" size="sm" asChild>
              <Link to={`/admin/products/${product.id}/edit`}>
                Editează
              </Link>
            </Button>
            <Button
              variant="destructive"
              size="sm"
              onClick={() => onDelete(product)}
            >
              Șterge
            </Button>
          </>
        )}
      </CardFooter>
    </Card>
  )
}
