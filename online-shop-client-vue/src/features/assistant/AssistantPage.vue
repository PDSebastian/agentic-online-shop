<script setup lang="ts">
import { ref } from 'vue';
import { errorMessage } from '@/core/api/api-error';
import UiAlert from '@/shared/ui/UiAlert.vue';
import UiButton from '@/shared/ui/UiButton.vue';
import UiCard from '@/shared/ui/UiCard.vue';
import UiCardContent from '@/shared/ui/UiCardContent.vue';
import UiInput from '@/shared/ui/UiInput.vue';
import { ask } from './assistant.api';
import type { Source } from './assistant.types';

interface Exchange {
  id: number;
  question: string;
  answer: string;
  sources: Source[];
}

const question = ref('');
const history = ref<Exchange[]>([]);
const loading = ref(false);
const error = ref<string | null>(null);

async function submit(): Promise<void> {
  const text = question.value.trim();
  if (!text) {
    return;
  }
  loading.value = true;
  error.value = null;
  try {
    const response = await ask(text);
    history.value = [
      { id: history.value.length + 1, question: text, ...response },
      ...history.value,
    ];
    question.value = '';
  } catch (e) {
    error.value = errorMessage(e);
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <div class="flex flex-col gap-4">
    <h1 class="text-2xl font-semibold">Asistent</h1>

    <form class="flex gap-2" @submit.prevent="submit">
      <UiInput
        v-model="question"
        class="w-full"
        aria-label="Întrebare"
        placeholder="Ce vrei să afli despre produse?"
      />
      <UiButton type="submit" :disabled="loading">
        {{ loading ? 'Se gândește...' : 'Întreabă' }}
      </UiButton>
    </form>

    <UiAlert v-if="error" variant="destructive">{{ error }}</UiAlert>

    <p v-if="history.length === 0 && !loading" class="text-muted-foreground">
      Pune o întrebare ca să începi.
    </p>

    <UiCard v-for="exchange in history" :key="exchange.id" as="article">
      <UiCardContent class="flex flex-col gap-3 pt-4">
        <p class="font-medium">{{ exchange.question }}</p>
        <p>{{ exchange.answer }}</p>
        <div v-if="exchange.sources.length > 0">
          <p class="text-sm font-medium text-muted-foreground">Surse</p>
          <ul class="mt-1 flex flex-col gap-2">
            <li v-for="source in exchange.sources" :key="source.title" class="rounded-md bg-muted p-2 text-sm">
              <p class="font-medium">{{ source.title }}</p>
              <p class="text-muted-foreground">{{ source.excerpt }}</p>
            </li>
          </ul>
        </div>
      </UiCardContent>
    </UiCard>
  </div>
</template>
