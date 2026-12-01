<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { errorMessage } from '@/core/api/api-error';
import { formatPrice } from '@/shared/format';
import UiAlert from '@/shared/ui/UiAlert.vue';
import UiButton from '@/shared/ui/UiButton.vue';
import UiInput from '@/shared/ui/UiInput.vue';
import UiTable from '@/shared/ui/UiTable.vue';
import UiTableCell from '@/shared/ui/UiTableCell.vue';
import UiTableHead from '@/shared/ui/UiTableHead.vue';
import UiTableHeader from '@/shared/ui/UiTableHeader.vue';
import UiTableRow from '@/shared/ui/UiTableRow.vue';
import { placeOrder } from '../orders/orders.api';
import { getCart, removeItem, updateItem } from './cart.api';
import type { Cart } from './cart.types';

const router = useRouter();

const cart = ref<Cart | null>(null);
const loading = ref(true);
const ordering = ref(false);
const loadError = ref<string | null>(null);
const actionError = ref<string | null>(null);

const error = computed(() => actionError.value ?? loadError.value);

async function changeQuantity(productId: number, event: Event): Promise<void> {
  const quantity = Number((event.target as HTMLInputElement).value);
  if (!Number.isInteger(quantity) || quantity < 1) {
    return;
  }
  actionError.value = null;
  try {
    cart.value = await updateItem(productId, quantity);
  } catch (e) {
    actionError.value = errorMessage(e);
  }
}

async function remove(productId: number): Promise<void> {
  actionError.value = null;
  try {
    await removeItem(productId);
    cart.value = await getCart();
  } catch (e) {
    actionError.value = errorMessage(e);
  }
}

async function submitOrder(): Promise<void> {
  ordering.value = true;
  actionError.value = null;
  try {
    await placeOrder();
    await router.push('/orders');
  } catch (e) {
    actionError.value = errorMessage(e);
  } finally {
    ordering.value = false;
  }
}

onMounted(async () => {
  try {
    cart.value = await getCart();
  } catch (e) {
    loadError.value = errorMessage(e);
  } finally {
    loading.value = false;
  }
});
</script>

<template>
  <div class="flex flex-col gap-4">
    <h1 class="text-2xl font-semibold">Coșul meu</h1>

    <UiAlert v-if="error" variant="destructive">{{ error }}</UiAlert>

    <p v-if="loading" class="text-muted-foreground">Se încarcă coșul...</p>
    <template v-else-if="cart">
      <p v-if="cart.items.length === 0" class="text-muted-foreground">Coșul este gol.</p>
      <template v-else>
        <div class="w-full overflow-x-auto">
          <UiTable>
            <UiTableHeader>
              <UiTableRow>
                <UiTableHead>Produs</UiTableHead>
                <UiTableHead class="hidden sm:table-cell">Preț</UiTableHead>
                <UiTableHead>Cantitate</UiTableHead>
                <UiTableHead>Subtotal</UiTableHead>
                <UiTableHead><span class="sr-only">Acțiuni</span></UiTableHead>
              </UiTableRow>
            </UiTableHeader>
            <tbody>
              <UiTableRow v-for="item in cart.items" :key="item.productId">
                <UiTableCell class="font-medium">{{ item.name }}</UiTableCell>
                <UiTableCell class="hidden sm:table-cell">{{ formatPrice(item.unitPrice) }}</UiTableCell>
                <UiTableCell>
                  <UiInput
                    type="number"
                    min="1"
                    class="w-16"
                    :aria-label="`Cantitate ${item.name}`"
                    :model-value="String(item.quantity)"
                    @blur="changeQuantity(item.productId, $event)"
                  />
                </UiTableCell>
                <UiTableCell class="whitespace-nowrap">{{ formatPrice(item.lineTotal) }}</UiTableCell>
                <UiTableCell>
                  <UiButton
                    variant="outline"
                    size="sm"
                    type="button"
                    :aria-label="`Șterge ${item.name}`"
                    @click="remove(item.productId)"
                  >
                    Șterge
                  </UiButton>
                </UiTableCell>
              </UiTableRow>
            </tbody>
          </UiTable>
        </div>
        <div class="flex flex-wrap items-center justify-between gap-3">
          <p class="text-lg font-semibold">Total: {{ formatPrice(cart.total) }}</p>
          <UiButton type="button" :disabled="ordering" @click="submitOrder">
            {{ ordering ? 'Se plasează...' : 'Plasează comanda' }}
          </UiButton>
        </div>
      </template>
    </template>
  </div>
</template>
