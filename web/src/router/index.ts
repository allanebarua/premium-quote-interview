import { createRouter, createWebHistory } from 'vue-router'
import QuoteCreateView from '@/views/QuoteCreateView.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    { path: '/', name: 'quote-create', component: QuoteCreateView },
    { path: '/quotes/new', redirect: (to) => ({ path: '/', query: to.query }) },
    {
      path: '/quotes/:id(\\d+)',
      name: 'quote-detail',
      component: () => import('@/views/QuoteDetailView.vue'),
    },
    {
      path: '/policies',
      name: 'policies',
      component: () => import('@/views/PolicyListView.vue'),
    },
    {
      path: '/:pathMatch(.*)*',
      name: 'not-found',
      component: () => import('@/views/NotFoundView.vue'),
    },
  ],
})

export default router
