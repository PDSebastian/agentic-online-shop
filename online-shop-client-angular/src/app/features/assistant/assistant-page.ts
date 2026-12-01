import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { errorMessage } from '../../core/api/api-error';
import { AlertDirective } from '../../shared/ui/alert';
import { ButtonDirective } from '../../shared/ui/button';
import { CardContentDirective, CardDirective } from '../../shared/ui/card';
import { InputDirective } from '../../shared/ui/input';
import { AssistantApi } from './assistant.api';
import { Source } from './assistant.types';

interface Exchange {
  id: number;
  question: string;
  answer: string;
  sources: Source[];
}

@Component({
  imports: [
    ReactiveFormsModule,
    AlertDirective,
    ButtonDirective,
    CardDirective,
    CardContentDirective,
    InputDirective,
  ],
  template: `
    <div class="flex flex-col gap-4">
      <h1 class="text-2xl font-semibold">Asistent</h1>

      <form [formGroup]="form" (ngSubmit)="submit()" class="flex gap-2">
        <input
          appInput
          class="w-full"
          aria-label="Întrebare"
          placeholder="Ce vrei să afli despre produse?"
          formControlName="question"
        />
        <button appButton type="submit" [disabled]="loading()">
          {{ loading() ? 'Se gândește...' : 'Întreabă' }}
        </button>
      </form>

      @if (error()) {
        <div appAlert variant="destructive">{{ error() }}</div>
      }

      @if (history().length === 0 && !loading()) {
        <p class="text-muted-foreground">Pune o întrebare ca să începi.</p>
      }

      @for (exchange of history(); track exchange.id) {
        <article appCard>
          <div appCardContent class="flex flex-col gap-3 pt-4">
            <p class="font-medium">{{ exchange.question }}</p>
            <p>{{ exchange.answer }}</p>
            @if (exchange.sources.length > 0) {
              <div>
                <p class="text-sm font-medium text-muted-foreground">Surse</p>
                <ul class="mt-1 flex flex-col gap-2">
                  @for (source of exchange.sources; track source.title) {
                    <li class="rounded-md bg-muted p-2 text-sm">
                      <p class="font-medium">{{ source.title }}</p>
                      <p class="text-muted-foreground">{{ source.excerpt }}</p>
                    </li>
                  }
                </ul>
              </div>
            }
          </div>
        </article>
      }
    </div>
  `,
})
export class AssistantPage {
  private readonly api = inject(AssistantApi);

  protected readonly form = new FormGroup({
    question: new FormControl('', { nonNullable: true }),
  });
  protected readonly history = signal<Exchange[]>([]);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);

  protected async submit(): Promise<void> {
    const text = this.form.controls.question.value.trim();
    if (!text) {
      return;
    }
    this.loading.set(true);
    this.error.set(null);
    try {
      const response = await firstValueFrom(this.api.ask(text));
      this.history.update((history) => [
        { id: history.length + 1, question: text, ...response },
        ...history,
      ]);
      this.form.reset();
    } catch (e) {
      this.error.set(errorMessage(e));
    } finally {
      this.loading.set(false);
    }
  }
}
