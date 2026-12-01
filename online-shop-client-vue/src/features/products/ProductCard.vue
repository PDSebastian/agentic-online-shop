<script setup lang="ts">
import { computed } from 'vue';
import { RouterLink } from 'vue-router';
import { formatPrice } from '@/shared/format';
import { buttonClasses } from '@/shared/ui/button';
import UiBadge from '@/shared/ui/UiBadge.vue';
import UiButton from '@/shared/ui/UiButton.vue';
import UiCard from '@/shared/ui/UiCard.vue';
import UiCardContent from '@/shared/ui/UiCardContent.vue';
import UiCardFooter from '@/shared/ui/UiCardFooter.vue';
import UiCardHeader from '@/shared/ui/UiCardHeader.vue';
import UiCardTitle from '@/shared/ui/UiCardTitle.vue';
import type { Product } from './products.types';

const props = withDefaults(defineProps<{ product: Product; isAdmin?: boolean }>(), {
  isAdmin: false,
});

defineEmits<{ addToCart: [product: Product]; remove: [product: Product] }>();

const price = computed(() => formatPrice(props.product.price));
</script>

<template>
  <UiCard as="article" class="flex h-full flex-col" :aria-label="product.name">
    <UiCardHeader>
      <UiBadge class="w-fit">{{ product.category.name }}</UiBadge>
      <UiCardTitle>{{ product.name }}</UiCardTitle>
    </UiCardHeader>
    <UiCardContent class="flex-1">
      <p class="text-sm text-muted-foreground">{{ product.description }}</p>
      <p class="mt-3 text-lg font-semibold">{{ price }}</p>
      <p class="text-sm text-muted-foreground">
        <template v-if="product.stock > 0">În stoc: {{ product.stock }}</template>
        <template v-else>Stoc epuizat</template>
      </p>
    </UiCardContent>
    <UiCardFooter class="flex-wrap">
      <UiButton size="sm" type="button" :disabled="product.stock === 0" @click="$emit('addToCart', product)">
        Adaugă în coș
      </UiButton>
      <template v-if="isAdmin">
        <RouterLink :class="buttonClasses('outline', 'sm')" :to="`/admin/products/${product.id}/edit`">
          Editează
        </RouterLink>
        <UiButton variant="destructive" size="sm" type="button" @click="$emit('remove', product)">
          Șterge
        </UiButton>
      </template>
    </UiCardFooter>
  </UiCard>
</template>
