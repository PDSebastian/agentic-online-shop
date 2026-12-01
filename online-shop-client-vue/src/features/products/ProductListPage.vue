<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue';
import { RouterLink } from 'vue-router';
import { errorMessage } from '@/core/api/api-error';
import { useAuth } from '@/core/auth/use-auth';
import { buttonClasses } from '@/shared/ui/button';
import ConfirmDialog from '@/shared/ui/ConfirmDialog.vue';
import UiAlert from '@/shared/ui/UiAlert.vue';
import UiButton from '@/shared/ui/UiButton.vue';
import UiInput from '@/shared/ui/UiInput.vue';
import UiSelect from '@/shared/ui/UiSelect.vue';
import { addToCart } from '../cart/cart.api';
import ProductCard from './ProductCard.vue';
import { deleteProduct, getCategories, getProducts } from './products.api';
import type { Category, PageResponse, Product, ProductQuery } from './products.types';

const sortOptions = [
  { value: 'name,asc', label: 'Nume (A-Z)' },
  { value: 'name,desc', label: 'Nume (Z-A)' },
  { value: 'price,asc', label: 'Preț crescător' },
  { value: 'price,desc', label: 'Preț descrescător' },
  { value: 'createdAt,desc', label: 'Cele mai noi' },
];

const auth = useAuth();

const query = reactive<ProductQuery>({
  categoryId: '',
  search: '',
  sort: 'name',
  direction: 'asc',
  page: 0,
});
const searchText = ref('');
const sortValue = ref('name,asc');

const categories = ref<Category[]>([]);
const page = ref<PageResponse<Product> | null>(null);
const loading = ref(true);
const loadError = ref<string | null>(null);
const actionError = ref<string | null>(null);
const message = ref<string | null>(null);
const toDelete = ref<Product | null>(null);

let requestId = 0;

const items = computed(() => page.value?.content ?? []);
const totalPages = computed(() => page.value?.totalPages ?? 0);
const isAdmin = computed(() => auth.can('PRODUCT_WRITE'));
const error = computed(() => actionError.value ?? loadError.value);

async function loadProducts(): Promise<void> {
  const current = ++requestId;
  loading.value = true;
  loadError.value = null;
  try {
    const result = await getProducts({ ...query });
    if (current === requestId) {
      page.value = result;
    }
  } catch (e) {
    if (current === requestId) {
      loadError.value = errorMessage(e);
    }
  } finally {
    if (current === requestId) {
      loading.value = false;
    }
  }
}

async function loadCategories(): Promise<void> {
  try {
    categories.value = await getCategories();
  } catch (e) {
    loadError.value = errorMessage(e);
  }
}

function changeQuery(changes: Partial<ProductQuery>): void {
  actionError.value = null;
  Object.assign(query, { page: 0 }, changes);
}

function changePage(next: number): void {
  query.page = next;
}

function search(): void {
  changeQuery({ search: searchText.value });
}

function changeSort(value: string | undefined): void {
  const [sort = 'name', direction = 'asc'] = (value ?? '').split(',');
  sortValue.value = `${sort},${direction}`;
  changeQuery({ sort, direction });
}

async function onAddToCart(product: Product): Promise<void> {
  if (!auth.authenticated.value) {
    await auth.login('/');
    return;
  }
  message.value = null;
  actionError.value = null;
  try {
    await addToCart(product.id, 1);
    message.value = `„${product.name}” a fost adăugat în coș.`;
  } catch (e) {
    actionError.value = errorMessage(e);
  }
}

async function confirmDelete(): Promise<void> {
  const product = toDelete.value;
  if (!product) {
    return;
  }
  toDelete.value = null;
  try {
    await deleteProduct(product.id);
    await loadProducts();
  } catch (e) {
    actionError.value = errorMessage(e);
  }
}

watch(query, loadProducts);
onMounted(() => {
  void loadCategories();
  void loadProducts();
});
</script>

<template>
  <div class="flex flex-col gap-4">
    <div class="flex flex-wrap items-center justify-between gap-2">
      <h1 class="text-2xl font-semibold">Catalog</h1>
      <RouterLink v-if="isAdmin" :class="buttonClasses()" to="/admin/products/new">Produs nou</RouterLink>
    </div>

    <div class="flex flex-wrap gap-2">
      <form class="flex flex-1 gap-2 sm:max-w-sm" @submit.prevent="search">
        <UiInput v-model="searchText" class="w-full" aria-label="Caută" placeholder="Caută produse..." />
        <UiButton variant="outline" type="submit">Caută</UiButton>
      </form>
      <UiSelect
        aria-label="Categorie"
        :model-value="query.categoryId"
        @update:model-value="changeQuery({ categoryId: $event ?? '' })"
      >
        <option value="">Toate categoriile</option>
        <option v-for="category in categories" :key="category.id" :value="String(category.id)">
          {{ category.name }}
        </option>
      </UiSelect>
      <UiSelect aria-label="Sortare" :model-value="sortValue" @update:model-value="changeSort">
        <option v-for="option in sortOptions" :key="option.value" :value="option.value">
          {{ option.label }}
        </option>
      </UiSelect>
    </div>

    <UiAlert v-if="message">{{ message }}</UiAlert>
    <UiAlert v-if="error" variant="destructive">{{ error }}</UiAlert>

    <p v-if="loading" class="text-muted-foreground">Se încarcă produsele...</p>
    <p v-else-if="!error && items.length === 0" class="text-muted-foreground">
      Nu am găsit niciun produs.
    </p>

    <div v-if="!loading && items.length > 0" class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
      <ProductCard
        v-for="product in items"
        :key="product.id"
        :product="product"
        :is-admin="isAdmin"
        @add-to-cart="onAddToCart"
        @remove="toDelete = $event"
      />
    </div>

    <div v-if="totalPages > 1" class="flex items-center justify-center gap-3">
      <UiButton
        variant="outline"
        size="sm"
        type="button"
        :disabled="query.page === 0"
        @click="changePage(query.page - 1)"
      >
        Înapoi
      </UiButton>
      <span class="text-sm">Pagina {{ query.page + 1 }} din {{ totalPages }}</span>
      <UiButton
        variant="outline"
        size="sm"
        type="button"
        :disabled="query.page + 1 >= totalPages"
        @click="changePage(query.page + 1)"
      >
        Înainte
      </UiButton>
    </div>

    <ConfirmDialog
      :open="toDelete !== null"
      title="Ștergi produsul?"
      :description="`„${toDelete?.name ?? ''}” va fi șters definitiv.`"
      confirm-label="Șterge"
      @confirmed="confirmDelete"
      @cancelled="toDelete = null"
    />
  </div>
</template>
