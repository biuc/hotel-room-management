import { test, expect } from '@playwright/test'

// 前置：后端与前端已启动，且已通过接口完成「入住 301、交押金 500、退房」
// 房费 298 时，统计与投诉页全年营业额应为 ¥298，而不是押金抵账后的负数
test('押金退房后营业额按应收全额统计', async ({ page }) => {
  await page.goto('/statistics-complaint')
  await page.getByRole('button', { name: '统计' }).click()
  await expect(page.getByText('全年营业额 ¥298')).toBeVisible()
})
