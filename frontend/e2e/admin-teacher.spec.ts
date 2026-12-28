import { expect, test, type Page } from '@playwright/test'

const adminPassword = process.env.EXAMFLOW_ADMIN_PASSWORD || 'Admin123!'
const teacherPassword = process.env.EXAMFLOW_TEACHER_PASSWORD || 'Teacher123!'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const fixtureDirectory = path.dirname(fileURLToPath(import.meta.url))

function localDateTime(minutesFromNow: number) {
  const date = new Date(Date.now() + minutesFromNow * 60_000)
  const pad = (value: number) => String(value).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

async function loginUi(page: Page, username: string, password: string) {
  await page.goto('/login')
  await page.getByPlaceholder('请输入用户名').fill(username)
  await page.getByPlaceholder('请输入密码').fill(password)
  await page.getByTestId('login-submit').click()
  await expect(page).toHaveURL(/\/dashboard/)
}

function formItem(scope: ReturnType<Page['locator']>, label: string) {
  return scope.locator('.el-form-item').filter({ hasText: label }).first()
}

test('管理员在浏览器中查看真实统计并创建、停用、启用用户', async ({ page }) => {
  const suffix = Date.now().toString().slice(-8)
  const username = `browser_${suffix}`

  await loginUi(page, 'admin', adminPassword)
  await expect(page.getByText('系统用户')).toBeVisible()
  const userTotal = page
    .locator('.stat-card')
    .filter({ hasText: '系统用户' })
    .locator('.stat-value')
  await expect(userTotal).not.toHaveText('0')
  await expect(page.locator('.el-message')).toHaveCount(0)
  await page.screenshot({
    path: '../docs/screenshots/admin-dashboard.png',
    fullPage: true,
  })

  await page.goto('/users')
  await page.getByRole('button', { name: '创建用户' }).click()
  const dialog = page.locator('.el-dialog').filter({ hasText: '创建用户' })
  await formItem(dialog, '用户名').locator('input').fill(username)
  await formItem(dialog, '姓名').locator('input').fill('浏览器验收用户')
  await formItem(dialog, '初始密码').locator('input').fill('BrowserPass123!')
  await dialog.getByRole('button', { name: '创建账号' }).click()
  await expect(page.getByText('用户已创建')).toBeVisible()

  const row = page.locator('.el-table__row').filter({ hasText: username })
  await expect(row).toBeVisible()
  const toggle = row.locator('.el-switch')
  await toggle.click()
  await page.getByRole('button', { name: '确认停用' }).click()
  await expect(page.getByText('账号已停用')).toBeVisible()
  await expect(toggle).not.toHaveClass(/is-checked/)

  await toggle.click()
  await expect(page.getByText('账号已启用')).toBeVisible()
  await expect(toggle).toHaveClass(/is-checked/)
})

test('教师在浏览器中完成 Excel 导入、手动组卷、随机组卷和发布考试', async ({ page }) => {
  const suffix = Date.now().toString().slice(-8)
  const category = `浏览器验收-${suffix}`
  const questionContent = `浏览器创建的单选题 ${suffix}`
  const manualPaperName = `浏览器手动试卷 ${suffix}`
  const randomPaperName = `浏览器随机试卷 ${suffix}`
  const examTitle = `浏览器验收考试 ${suffix}`

  await loginUi(page, 'teacher', teacherPassword)
  await page.goto('/questions')

  await page.getByTestId('new-question').click()
  const questionDialog = page.locator('.el-dialog').filter({ hasText: '新建题目' })
  await formItem(questionDialog, '题目内容').locator('textarea').fill(questionContent)
  await formItem(questionDialog, '分类').locator('input').fill(category)
  const optionInputs = questionDialog.locator('.option-row input')
  await optionInputs.nth(0).fill('正确选项')
  await optionInputs.nth(1).fill('干扰选项一')
  await optionInputs.nth(2).fill('干扰选项二')
  await optionInputs.nth(3).fill('干扰选项三')
  await questionDialog.locator('.el-radio').filter({ hasText: 'A' }).first().click()
  await page.getByTestId('save-question').click()
  await expect(page.getByText('题目已创建')).toBeVisible()
  await expect(page.locator('.el-table__row').filter({ hasText: questionContent })).toBeVisible()

  const fileInput = page.locator('input[type="file"]')
  await fileInput.setInputFiles(path.join(fixtureDirectory, 'fixtures', 'questions.xlsx'))
  const importMessage = page.locator('.el-message-box').filter({ hasText: '导入结果' })
  await expect(importMessage).toContainText('成功 1 条，失败 1 条')
  await expect(importMessage).toContainText('第 3 行')
  await importMessage.getByRole('button', { name: '确定' }).click()

  await page.goto('/papers')
  await page.getByTestId('new-paper').click()
  const paperDialog = page.locator('.el-dialog').filter({ hasText: '创建试卷' })
  await formItem(paperDialog, '试卷名称').locator('input').fill(manualPaperName)
  await formItem(paperDialog, '及格分').locator('input').fill('2')
  const questionRow = paperDialog.locator('.el-table__row').filter({ hasText: questionContent })
  await expect(questionRow).toBeVisible()
  await questionRow.locator('.el-checkbox').click()
  await page.getByTestId('save-paper').click()
  await expect(page.getByText('试卷已生成')).toBeVisible()
  await expect(page.locator('.el-table__row').filter({ hasText: manualPaperName })).toBeVisible()

  await page.getByRole('button', { name: '随机组卷' }).click()
  const randomDialog = page.locator('.el-dialog').filter({ hasText: '创建试卷' })
  await formItem(randomDialog, '试卷名称').locator('input').fill(randomPaperName)
  await formItem(randomDialog, '及格分').locator('input').fill('2')
  const rule = randomDialog.locator('.rule-row').first()
  await rule.locator('input').first().fill(category)
  await rule.locator('.el-input-number').first().locator('input').fill('1')
  await rule.locator('.el-input-number').nth(1).locator('input').fill('5')
  await randomDialog.getByRole('button', { name: '随机生成试卷' }).click()
  await expect(page.getByText(/随机组卷成功/)).toBeVisible()
  await expect(page.locator('.el-table__row').filter({ hasText: randomPaperName })).toBeVisible()

  await page.goto('/exams')
  await page.getByTestId('new-exam').click()
  const examDialog = page.locator('.el-dialog').filter({ hasText: '创建考试' })
  await page.getByTestId('exam-title').fill(examTitle)
  await formItem(examDialog, '试卷').locator('.el-select__wrapper').click()
  await page.locator('.el-select-dropdown__item').filter({ hasText: manualPaperName }).click()
  await formItem(examDialog, '开始时间').locator('input').fill(localDateTime(2))
  await formItem(examDialog, '开始时间').locator('input').press('Enter')
  await formItem(examDialog, '结束时间').locator('input').fill(localDateTime(30))
  await formItem(examDialog, '结束时间').locator('input').press('Enter')
  await formItem(examDialog, '参加学生').locator('.el-select__wrapper').click()
  await page.locator('.el-select-dropdown__item').filter({ hasText: '演示学生' }).click()
  await page.keyboard.press('Escape')
  await page.getByTestId('save-exam').click()
  await expect(page.getByText('考试草稿已创建')).toBeVisible()

  const examRow = page.locator('.el-table__row').filter({ hasText: examTitle })
  await examRow.getByRole('button', { name: '发布' }).click()
  await page.getByRole('button', { name: '确认发布' }).click()
  await expect(page.getByText(/考试已发布/)).toBeVisible()
  await expect(examRow.getByText('已发布')).toBeVisible()
  await expect(page.locator('.el-message')).toHaveCount(0)
  await page.screenshot({
    path: '../docs/screenshots/teacher-exam-management.png',
    fullPage: true,
  })
})
