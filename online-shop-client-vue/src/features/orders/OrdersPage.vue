<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { errorMessage } from '@/core/api/api-error';
import { formatDate, formatPrice } from '@/shared/format';
import UiAlert from '@/shared/ui/UiAlert.vue';
import UiBadge from '@/shared/ui/UiBadge.vue';
import UiCard from '@/shared/ui/UiCard.vue';
import UiCardContent from '@/shared/ui/UiCardContent.vue';
import UiCardTitle from '@/shared/ui/UiCardTitle.vue';
import { getOrders } from './orders.api';
import { orderStatusLabel } from './order-status';
import type { Order } from './orders.types';

const orders = ref<Order[] | null>(null);
const loading = ref(true);
const error = ref<string | null>(null);

onMounted(async () => {
  try {
    orders.value = await getOrders();
  } catch (e) {
    error.value = errorMessage(e);
  } finally {
    loading.value = false;
  }
});
</script>

<template>
  <div class="flex flex-col gap-4">
    <h1 class="text-2xl font-semibold">Comenzile mele</h1>

    <UiAlert v-if="error" variant="destructive">{{ error }}</UiAlert>

    <p v-if="loading" class="text-muted-foreground">Se încarcă comenzile...</p>
    <template v-else-if="orders">
      <p v-if="orders.length === 0" class="text-muted-foreground">Nu ai nicio comandă.</p>
      <UiCard v-for="order in orders" :key="order.id" as="article" :aria-label="`Comanda ${order.id}`">
        <div class="flex flex-wrap items-center justify-between gap-1 p-4">
          <UiCardTitle as="h2">Comanda #{{ order.id }} · {{ formatDate(order.createdAt) }}</UiCardTitle>
          <UiBadge>{{ orderStatusLabel(order.status) }}</UiBadge>
        </div>
        <UiCardContent>
          <ul class="flex flex-col gap-1 text-sm">
            <li
              v-for="item in order.items"
              :key="item.productName + item.unitPrice"
              class="flex justify-between gap-2"
            >
              <span>{{ item.productName }} × {{ item.quantity }}</span>
              <span>{{ formatPrice(item.lineTotal) }}</span>
            </li>
          </ul>
          <p class="mt-3 font-semibold">Total: {{ formatPrice(order.total) }}</p>
        </UiCardContent>
      </UiCard>
    </template>
  </div>
</template>
