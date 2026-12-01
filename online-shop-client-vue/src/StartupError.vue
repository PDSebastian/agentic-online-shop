<script setup lang="ts">
defineProps<{ message: string }>();
</script>

<template>
  <div role="alert" data-testid="config-error" class="mx-auto max-w-xl p-8">
    <h1 class="text-xl font-semibold text-destructive">Aplicația nu a putut porni</h1>
    <p class="mt-2 text-sm">{{ message }}</p>
  </div>
</template>
