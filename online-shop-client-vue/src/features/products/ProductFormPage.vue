<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import { ApiError, errorMessage } from '@/core/api/api-error';
import UiAlert from '@/shared/ui/UiAlert.vue';
import UiButton from '@/shared/ui/UiButton.vue';
import UiCard from '@/shared/ui/UiCard.vue';
import UiCardContent from '@/shared/ui/UiCardContent.vue';
import UiCardHeader from '@/shared/ui/UiCardHeader.vue';
import UiCardTitle from '@/shared/ui/UiCardTitle.vue';
import UiInput from '@/shared/ui/UiInput.vue';
import UiLabel from '@/shared/ui/UiLabel.vue';
import UiSelect from '@/shared/ui/UiSelect.vue';
import { createProduct, getCategories, getProduct, updateProduct } from './products.api';
import type { Category, ProductRequest } from './products.types';

const props = defineProps<{ id?: string }>();

const router = useRouter();

const form = reactive({
  name: '',
  description: '',
  price: '' as string | number,
  stock: '' as string | number,
  categoryId: '',
});
const categories = ref<Category[]>([]);
const loading = ref(true);
const loadError = ref<string | null>(null);
const submitting = ref(false);
const submitError = ref<string | null>(null);
const fieldErrors = ref<Record<string, string>>({});

const error = computed(() => submitError.value ?? loadError.value);

async function load(id: string | undefined): Promise<void> {
  loading.value = true;
  loadError.value = null;
  Object.assign(form, { name: '', description: '', price: '', stock: '', categoryId: '' });
  try {
    const [loadedCategories, product] = await Promise.all([
      getCategories(),
      id ? getProduct(id) : Promise.resolve(null),
    ]);
    categories.value = loadedCategories;
    if (product) {
      Object.assign(form, {
        name: product.name,
        description: product.description,
        price: String(product.price),
        stock: String(product.stock),
        categoryId: String(product.category.id),
      });
    }
  } catch (e) {
    loadError.value = errorMessage(e);
  } finally {
    loading.value = false;
  }
}

async function submit(): Promise<void> {
  submitting.value = true;
  submitError.value = null;
  fieldErrors.value = {};
  const body: ProductRequest = {
    name: form.name,
    description: form.description,
    price: Number(form.price || 0),
    stock: Number(form.stock || 0),
    categoryId: Number(form.categoryId),
  };
  try {
    await (props.id ? updateProduct(props.id, body) : createProduct(body));
    await router.push('/');
  } catch (e) {
    if (e instanceof ApiError && e.status === 400) {
      fieldErrors.value = e.errors;
    } else {
      submitError.value = errorMessage(e);
    }
    submitting.value = false;
  }
}

function cancel(): void {
  void router.push('/');
}

watch(() => props.id, load, { immediate: true });
</script>

<template>
  <p v-if="loading" class="text-muted-foreground">Se încarcă...</p>
  <UiCard v-else as="section" class="mx-auto max-w-xl">
    <UiCardHeader>
      <UiCardTitle as="h1" class="text-xl">{{ id ? 'Editează produsul' : 'Produs nou' }}</UiCardTitle>
    </UiCardHeader>
    <UiCardContent>
      <form class="flex flex-col gap-4" novalidate @submit.prevent="submit">
        <div class="flex flex-col gap-1.5">
          <UiLabel for="name">Nume</UiLabel>
          <UiInput id="name" v-model="form.name" class="w-full" />
          <p v-if="fieldErrors['name']" class="text-sm text-destructive">{{ fieldErrors['name'] }}</p>
        </div>
        <div class="flex flex-col gap-1.5">
          <UiLabel for="description">Descriere</UiLabel>
          <UiInput id="description" v-model="form.description" class="w-full" />
          <p v-if="fieldErrors['description']" class="text-sm text-destructive">
            {{ fieldErrors['description'] }}
          </p>
        </div>
        <div class="grid grid-cols-2 gap-4">
          <div class="flex flex-col gap-1.5">
            <UiLabel for="price">Preț (lei)</UiLabel>
            <UiInput id="price" v-model="form.price" class="w-full" type="number" step="0.01" />
            <p v-if="fieldErrors['price']" class="text-sm text-destructive">{{ fieldErrors['price'] }}</p>
          </div>
          <div class="flex flex-col gap-1.5">
            <UiLabel for="stock">Stoc</UiLabel>
            <UiInput id="stock" v-model="form.stock" class="w-full" type="number" />
            <p v-if="fieldErrors['stock']" class="text-sm text-destructive">{{ fieldErrors['stock'] }}</p>
          </div>
        </div>
        <div class="flex flex-col gap-1.5">
          <UiLabel for="categoryId">Categorie</UiLabel>
          <UiSelect id="categoryId" v-model="form.categoryId">
            <option value="">Alege categoria</option>
            <option v-for="category in categories" :key="category.id" :value="String(category.id)">
              {{ category.name }}
            </option>
          </UiSelect>
          <p v-if="fieldErrors['categoryId']" class="text-sm text-destructive">
            {{ fieldErrors['categoryId'] }}
          </p>
        </div>
        <UiAlert v-if="error" variant="destructive">{{ error }}</UiAlert>
        <div class="flex gap-2">
          <UiButton type="submit" :disabled="submitting">
            {{ submitting ? 'Se salvează...' : 'Salvează' }}
          </UiButton>
          <UiButton variant="outline" type="button" @click="cancel">Anulează</UiButton>
        </div>
      </form>
    </UiCardContent>
  </UiCard>
</template>
