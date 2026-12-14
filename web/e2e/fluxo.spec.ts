import { expect, test } from '@playwright/test'

/** "R$ 2.303,04" vira 230304 centavos (com sinal), para comparar sem erro de ponto flutuante. */
function centavos(texto: string): number {
  const numero = Number(texto.replace(/[^\d]/g, ''))
  return /[-−]/.test(texto) ? -numero : numero
}

test('visitante entra como demo, lança uma despesa e o saldo do painel cai no mesmo valor', async ({ page }) => {
  const erros: string[] = []
  page.on('console', (mensagem) => {
    if (mensagem.type() === 'error') erros.push(mensagem.text())
  })
  page.on('pageerror', (erro) => erros.push(erro.message))

  await page.goto('/')
  await page.getByRole('button', { name: 'Testar com dados fictícios' }).click()

  const saldo = page.getByTestId('saldo')
  await expect(saldo).toBeVisible()
  const antes = centavos(await saldo.innerText())

  await page.getByRole('link', { name: 'Lançamentos' }).first().click()
  await page.getByRole('button', { name: 'Novo lançamento' }).click()
  const formulario = page.getByRole('dialog')
  await formulario.getByLabel('Valor (R$)').pressSequentially('10000')
  await expect(formulario.getByLabel('Valor (R$)')).toHaveValue('100,00')
  await formulario.getByLabel('Descrição').fill('Jantar de teste')
  await formulario.getByLabel('Categoria').selectOption({ label: 'Lazer' })
  await formulario.getByRole('button', { name: 'Salvar' }).click()
  await expect(page.getByText('Jantar de teste', { exact: true })).toBeVisible()

  await page.getByRole('link', { name: 'Painel' }).first().click()
  await expect.poll(async () => centavos(await saldo.innerText())).toBe(antes - 10_000)

  expect(erros, 'o console do navegador deve ficar limpo').toEqual([])
})

test('sem sessão, as telas internas levam para a entrada', async ({ page }) => {
  await page.goto('/lancamentos')
  await expect(page).toHaveURL(/\/entrar$/)
  await expect(page.getByRole('button', { name: 'Testar com dados fictícios' })).toBeVisible()
})
