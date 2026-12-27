import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', name: 'home', component: HomeView, meta: { title: 'Sound Emotion · 声绪' } },
    { path: '/discover', name: 'discover', component: () => import('../views/DiscoverView.vue'), meta: { title: '全部音乐 · Sound Emotion' } },
    { path: '/tracks/:slug', name: 'track', component: () => import('../views/TrackView.vue') },
    { path: '/about', name: 'about', component: () => import('../views/AboutView.vue'), meta: { title: '音乐与情绪 · Sound Emotion' } },
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition
    if (to.path !== from.path) return { top: 0, behavior: 'smooth' }
    return undefined
  },
})

router.afterEach((to) => {
  if (to.name !== 'track' && typeof to.meta.title === 'string') {
    document.title = to.meta.title
  }
})

export default router
