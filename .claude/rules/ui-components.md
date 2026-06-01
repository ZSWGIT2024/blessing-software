# UI Components

## Technology Stack

- Vue 3 with Composition API (`<script setup>`)
- Element Plus (ELMessage, ElMessageBox, ElDialog, ElForm, etc.)
- Pinia for state management
- Vue Router for navigation
- Axios for HTTP

## Component Organization

- `views/` — page-level components, route targets
- `components/` — reusable UI widgets
- `components/admin/` — admin dashboard sub-components
- `composables/` — shared Vue composables (e.g., `useOssUpload`)

## Component Conventions

- Single-file components (`.vue`) with `<template>`, `<script setup>`, `<style scoped>` order
- Props defined with `defineProps`, emits with `defineEmits`
- Async operations show loading states, errors use `ELMessage`
- Dialogs use `ElMessageBox.confirm` for destructive actions

## Styling

- Scoped styles per component
- Element Plus components customized via CSS variables or class overrides
- Consistent spacing, color, and typography via design tokens
