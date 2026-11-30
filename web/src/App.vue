<script setup lang="ts">
import { RouterLink, RouterView } from 'vue-router'
import { useOnline } from '@/composables/useOnline'

const online = useOnline()
</script>

<template>
  <header class="topbar">
    <RouterLink to="/" class="brand">
      <img src="/logo.svg" alt="" width="28" height="28" />
      <span>Travel Cover</span>
    </RouterLink>
    <nav>
      <RouterLink to="/">Get a quote</RouterLink>
      <RouterLink to="/policies">Policies</RouterLink>
    </nav>
  </header>

  <p v-if="!online" class="offline" role="status">
    You're offline. Showing saved data where available.
  </p>

  <main class="container">
    <RouterView />
  </main>
</template>

<style scoped>
.topbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
  padding: 0.75rem 1rem;
  background: var(--color-primary);
  color: #fff;
}

.brand {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  color: inherit;
  font-weight: 700;
  text-decoration: none;
}

nav {
  display: flex;
  gap: 1rem;
}

nav a {
  color: rgb(255 255 255 / 0.85);
  text-decoration: none;
}

nav a.router-link-exact-active {
  color: #fff;
  text-decoration: underline;
  text-underline-offset: 4px;
}

.offline {
  padding: 0.5rem 1rem;
  background: #fef3c7;
  color: #92400e;
  text-align: center;
  font-size: 0.9rem;
}
</style>
