import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore, type Role } from '@/stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue') },
    {
      path: '/',
      component: () => import('@/layouts/AppLayout.vue'),
      redirect: '/dashboard',
      children: [
        {
          path: 'dashboard',
          name: 'dashboard',
          component: () => import('@/views/DashboardView.vue'),
          meta: { title: '数据总览', roles: ['ADMIN', 'TEACHER', 'STUDENT'] },
        },
        {
          path: 'questions',
          name: 'questions',
          component: () => import('@/views/QuestionsView.vue'),
          meta: { title: '题库管理', roles: ['ADMIN', 'TEACHER'] },
        },
        {
          path: 'papers',
          name: 'papers',
          component: () => import('@/views/PapersView.vue'),
          meta: { title: '试卷管理', roles: ['ADMIN', 'TEACHER'] },
        },
        {
          path: 'exams',
          name: 'exams',
          component: () => import('@/views/ExamsView.vue'),
          meta: { title: '考试管理', roles: ['ADMIN', 'TEACHER'] },
        },
        {
          path: 'my-exams',
          name: 'myExams',
          component: () => import('@/views/StudentExamsView.vue'),
          meta: { title: '我的考试', roles: ['STUDENT'] },
        },
        {
          path: 'take-exam/:attemptId',
          name: 'takeExam',
          component: () => import('@/views/TakeExamView.vue'),
          meta: { title: '在线答题', roles: ['STUDENT'], fullscreen: true },
        },
        {
          path: 'results/:attemptId',
          name: 'result',
          component: () => import('@/views/ResultView.vue'),
          meta: { title: '成绩详情', roles: ['ADMIN', 'TEACHER', 'STUDENT'] },
        },
        {
          path: 'exam-results',
          name: 'examResults',
          component: () => import('@/views/ExamResultsView.vue'),
          meta: { title: '成绩管理', roles: ['ADMIN', 'TEACHER'] },
        },
        {
          path: 'wrong-questions',
          name: 'wrongQuestions',
          component: () => import('@/views/WrongQuestionsView.vue'),
          meta: { title: '错题本', roles: ['STUDENT'] },
        },
        {
          path: 'users',
          name: 'users',
          component: () => import('@/views/UsersView.vue'),
          meta: { title: '用户管理', roles: ['ADMIN'] },
        },
      ],
    },
    { path: '/:pathMatch(.*)*', redirect: '/dashboard' },
  ],
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.name === 'login') {
    return auth.isAuthenticated ? '/dashboard' : true
  }
  if (!auth.isAuthenticated) return { name: 'login', query: { redirect: to.fullPath } }
  const roles = to.meta.roles as Role[] | undefined
  if (roles && auth.user && !roles.includes(auth.user.role)) return '/dashboard'
  return true
})

export default router
