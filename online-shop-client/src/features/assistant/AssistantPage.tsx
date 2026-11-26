import { useState, type FormEvent } from 'react'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { errorMessage } from '@/lib/api'
import { ask } from './api'
import type { Source } from './types'

interface Exchange {
  question: string
  answer: string
  sources: Source[]
}

export function AssistantPage() {
  const [question, setQuestion] = useState('')
  const [history, setHistory] = useState<Exchange[]>([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    const text = question.trim()
    if (!text) return
    setLoading(true)
    setError(null)
    try {
      const response = await ask(text)
      setHistory([{ question: text, ...response }, ...history])
      setQuestion('')
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-2xl font-semibold">Asistent</h1>

      <form onSubmit={handleSubmit} className="flex gap-2">
        <Input
          aria-label="Întrebare"
          placeholder="Ce vrei să afli despre produse?"
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
          data-testid="question-input"
        />
        <Button type="submit" disabled={loading} data-testid="ask-submit">
          {loading ? 'Se gândește...' : 'Întreabă'}
        </Button>
      </form>

      {error && (
        <Alert variant="destructive" data-testid="assistant-error">
          {error}
        </Alert>
      )}

      {history.length === 0 && !loading && (
        <p className="text-muted-foreground" data-testid="assistant-empty">
          Pune o întrebare ca să începi.
        </p>
      )}

      {history.map((exchange, index) => (
        <Card key={history.length - index} data-testid="exchange">
          <CardContent className="flex flex-col gap-3 pt-4">
            <p className="font-medium">{exchange.question}</p>
            <p>{exchange.answer}</p>
            {exchange.sources.length > 0 && (
              <div>
                <p className="text-sm font-medium text-muted-foreground">Surse</p>
                <ul className="mt-1 flex flex-col gap-2">
                  {exchange.sources.map((source) => (
                    <li key={source.title} className="rounded-md bg-muted p-2 text-sm">
                      <p className="font-medium">{source.title}</p>
                      <p className="text-muted-foreground">{source.excerpt}</p>
                    </li>
                  ))}
                </ul>
              </div>
            )}
          </CardContent>
        </Card>
      ))}
    </div>
  )
}
