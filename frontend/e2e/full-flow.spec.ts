import { expect, test, type APIRequestContext } from '@playwright/test'

const teacherPassword = process.env.EXAMFLOW_TEACHER_PASSWORD || 'Teacher123!'
const studentPassword = process.env.EXAMFLOW_STUDENT_PASSWORD || 'Student123!'

function localDateTime(millisecondsFromNow: number) {
  const date = new Date(Date.now() + millisecondsFromNow)
  const pad = (value: number) => String(value).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

async function loginApi(
  request: APIRequestContext,
  username: string,
  password: string,
): Promise<{ token: string; user: { id: number } }> {
  const response = await request.post('/api/auth/login', { data: { username, password } })
  expect(response.ok()).toBeTruthy()
  return (await response.json()).data
}

test('教师发布快照后，学生完成断网重试、刷新恢复、交卷和成绩查看', async ({ page, request }) => {
  const teacher = await loginApi(request, 'teacher', teacherPassword)
  const student = await loginApi(request, 'student', studentPassword)
  const suffix = Date.now().toString().slice(-8)
  const auth = { Authorization: `Bearer ${teacher.token}` }

  const singleResponse = await request.post('/api/questions', {
    headers: auth,
    data: {
      content: `E2E 单题：HTTP 默认端口？${suffix}`,
      type: 'SINGLE',
      options: [
        { key: 'A', text: '80' },
        { key: 'B', text: '443' },
        { key: 'C', text: '22' },
        { key: 'D', text: '3306' },
      ],
      correctAnswers: ['A'],
      analysis: 'HTTP 默认端口为 80。',
      category: `E2E-${suffix}`,
      difficulty: 'EASY',
    },
  })
  expect(singleResponse.ok()).toBeTruthy()
  const single = (await singleResponse.json()).data

  const multiResponse = await request.post('/api/questions', {
    headers: auth,
    data: {
      content: `E2E 多题：哪些是传输层协议？${suffix}`,
      type: 'MULTIPLE',
      options: [
        { key: 'A', text: 'TCP' },
        { key: 'B', text: 'UDP' },
        { key: 'C', text: 'HTTP' },
        { key: 'D', text: 'IP' },
      ],
      correctAnswers: ['A', 'B'],
      analysis: 'TCP 和 UDP 属于传输层。',
      category: `E2E-${suffix}`,
      difficulty: 'MEDIUM',
    },
  })
  expect(multiResponse.ok()).toBeTruthy()
  const multiple = (await multiResponse.json()).data

  const paperResponse = await request.post('/api/papers', {
    headers: auth,
    data: {
      name: `E2E 试卷 ${suffix}`,
      description: 'Playwright 浏览器闭环',
      durationMinutes: 20,
      passScore: 6,
      questions: [
        { questionId: single.id, score: 10 },
        { questionId: multiple.id, score: 10 },
      ],
    },
  })
  expect(paperResponse.ok()).toBeTruthy()
  const paper = (await paperResponse.json()).data

  const examResponse = await request.post('/api/exams', {
    headers: auth,
    data: {
      paperId: paper.id,
      title: `E2E 浏览器闭环考试 ${suffix}`,
      description: '验证自动保存与刷新恢复',
      startTime: localDateTime(2500),
      endTime: localDateTime(15 * 60 * 1000),
      durationMinutes: 20,
      studentIds: [student.user.id],
    },
  })
  expect(examResponse.ok()).toBeTruthy()
  const exam = (await examResponse.json()).data
  const publish = await request.post(`/api/exams/${exam.id}/publish`, { headers: auth })
  expect(publish.ok()).toBeTruthy()

  await page.goto('/login')
  await page.getByPlaceholder('请输入用户名').fill('student')
  await page.getByPlaceholder('请输入密码').fill(studentPassword)
  await page.getByTestId('login-submit').click()
  await expect(page).toHaveURL(/\/dashboard/)
  await expect(page.getByRole('heading', { name: /好，演示学生/ })).toBeVisible()

  await page.goto('/my-exams')
  const card = page.locator('.exam-card').filter({ hasText: exam.title })
  await expect(card).toBeVisible()
  await page.waitForTimeout(3200)
  await page.reload()
  await card.getByRole('button', { name: '进入考试' }).click()
  await expect(page).toHaveURL(/\/take-exam\//)
  await expect(page.getByText(exam.title)).toBeVisible()

  let failedOnce = false
  await page.route('**/api/attempts/*/answers', async (route) => {
    if (!failedOnce && route.request().method() === 'PUT') {
      failedOnce = true
      await route.abort('failed')
      return
    }
    await route.continue()
  })

  await page.locator('.option').filter({ hasText: '80' }).click()
  await expect(page.getByText(/自动保存失败|本地已记录/)).toBeVisible()
  await page.evaluate(() => window.dispatchEvent(new Event('online')))
  await expect(page.getByText(/服务端已保存/)).toBeVisible()

  await page.getByRole('button', { name: '下一题' }).click()
  await page.locator('.multi-options .el-checkbox').filter({ hasText: 'TCP' }).click()
  await expect(page.getByText(/服务端已保存/)).toBeVisible()

  await page.reload()
  await expect(page.locator('.option.chosen').filter({ hasText: '80' })).toBeVisible()
  await page.getByRole('button', { name: '下一题' }).click()
  await expect(
    page.locator('.multi-options .el-checkbox.is-checked').filter({ hasText: 'TCP' }),
  ).toBeVisible()
  await expect(page.locator('.countdown strong')).toHaveText(/\d{2}:\d{2}/)

  await page.getByTestId('submit-exam').click()
  await page.getByRole('button', { name: '确认交卷' }).click()
  await expect(page).toHaveURL(/\/results\//, { timeout: 20_000 })
  await expect(page.getByRole('heading', { name: exam.title })).toBeVisible()
  await expect(page.locator('.score-ring strong')).toHaveText('10')
  await expect(page.getByText('回答正确')).toHaveCount(1)
  await expect(page.getByText('回答错误')).toHaveCount(1)
  await expect(page.locator('.el-loading-mask')).toHaveCount(0)
  await expect(page.locator('.el-message')).toHaveCount(0)

  await page.screenshot({
    path: '../docs/screenshots/browser-full-flow-result.png',
    fullPage: true,
  })
})
