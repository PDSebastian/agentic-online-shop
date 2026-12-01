<script setup lang="ts">
import { ref, watch } from 'vue';
import UiButton from './UiButton.vue';

const props = withDefaults(
  defineProps<{ open: boolean; title: string; description: string; confirmLabel?: string }>(),
  { confirmLabel: 'Confirmă' },
);

const emit = defineEmits<{ confirmed: []; cancelled: [] }>();

const dialog = ref<HTMLDialogElement | null>(null);

watch(
  () => props.open,
  (open) => {
    const element = dialog.value;
    if (!element) {
      return;
    }
    if (open && !element.open) {
      element.showModal();
    } else if (!open && element.open) {
      element.close();
    }
  },
  { flush: 'post' },
);
</script>

<template>
  <dialog
    ref="dialog"
    class="m-auto w-[calc(100%-2rem)] max-w-md rounded-lg bg-background p-6 backdrop:bg-black/40"
    aria-labelledby="confirm-dialog-title"
    aria-describedby="confirm-dialog-description"
    @close="emit('cancelled')"
  >
    <div class="flex flex-col gap-4">
      <h2 id="confirm-dialog-title" class="text-lg font-semibold">{{ title }}</h2>
      <p id="confirm-dialog-description" class="text-sm text-muted-foreground">{{ description }}</p>
      <div class="flex justify-end gap-2">
        <UiButton variant="outline" type="button" @click="emit('cancelled')">Anulează</UiButton>
        <UiButton variant="destructive" type="button" @click="emit('confirmed')">
          {{ confirmLabel }}
        </UiButton>
      </div>
    </div>
  </dialog>
</template>
